package com.harmoni.pos.order.data.remote

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized 401/403 session-expiration bus.
 *
 * ApiClient's SessionExpiredInterceptor posts here from OkHttp threads.
 * The UI observes and navigates to login exactly once per expiration burst
 * (throttled to avoid N dialogs when N parallel requests get 403).
 */
object SessionManager {

    private val EXPIRED_EVENT = MutableLiveData<String?>()
    // Throttle: only one dialog per burst; reset after UI handles it or after timeout
    private val PENDING = AtomicBoolean(false)
    private val MAIN = Handler(Looper.getMainLooper())
    private const val RESET_DELAY_MS = 2000L

    @JvmStatic
    fun getSessionExpiredEvent(): LiveData<String?> = EXPIRED_EVENT

    /**
     * Called from OkHttp interceptor (background thread safe via postValue).
     *
     * @param debugMessage optional debug, e.g. "Forbidden (403)" – shown to user in a friendly form
     */
    @JvmStatic
    fun notifySessionExpired(debugMessage: String?) {
        if (!PENDING.compareAndSet(false, true)) {
            return // already notifying – suppress duplicate dialogs in same burst
        }
        val msg = debugMessage ?: "Session expired"
        // postValue is safe from any thread
        EXPIRED_EVENT.postValue(msg)
        // Auto-reset throttle so a *new* expiration later can still be shown
        MAIN.postDelayed({ PENDING.set(false) }, RESET_DELAY_MS)
    }

    /** Call after UI has handled the event to allow next burst immediately. */
    @JvmStatic
    fun onHandled() {
        EXPIRED_EVENT.setValue(null)
        // Keep PENDING throttled for RESET_DELAY_MS to absorb parallel 403s,
        // but allow immediate reset if UI explicitly wants it:
        // PENDING will auto-reset via delayed post; we don't clear it eagerly.
    }

    /** Force reset throttle (e.g. after successful login). */
    @JvmStatic
    fun resetThrottle() {
        PENDING.set(false)
        MAIN.removeCallbacksAndMessages(null)
        EXPIRED_EVENT.setValue(null)
    }
}
