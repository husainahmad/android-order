package com.harmoni.pos.order.data.remote

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale

object DeviceModeManager {

    private const val PREFS = "device_prefs"
    private const val KEY_MODE = "mode"

    @Volatile
    private var prefs: SharedPreferences? = null
    private val LOCK = Any()

    @JvmStatic
    fun init(context: Context) {
        if (prefs != null) return
        synchronized(LOCK) {
            if (prefs != null) return
            prefs = context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    @JvmStatic
    fun get(): String {
        val p = prefs ?: return ""
        val value = p.getString(KEY_MODE, "")
        return value?.trim() ?: ""
    }

    @JvmStatic
    fun save(mode: String?) {
        val p = prefs ?: return
        val clean = mode?.trim()?.uppercase(Locale.ROOT) ?: ""
        if (clean.isEmpty()) {
            p.edit().remove(KEY_MODE).apply()
        } else {
            p.edit().putString(KEY_MODE, clean).apply()
        }
    }

    @JvmStatic
    fun clear() {
        val p = prefs ?: return
        p.edit().remove(KEY_MODE).apply()
    }
}
