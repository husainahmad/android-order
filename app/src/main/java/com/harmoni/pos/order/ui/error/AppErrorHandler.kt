package com.harmoni.pos.order.ui.error

import com.harmoni.pos.order.data.repository.ApiErrorMapper
import com.harmoni.pos.order.domain.error.AppError
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Central coordinator for error presentation.
 *
 * - Snackbars are one-shot [AppErrorEffect]s (lifecycle-aware collector).
 * - Dialogs use a single [dialog] state, so two dialogs can never stack.
 * - A short de-duplication window suppresses the same error burst.
 * - [dismissDialog] is called on navigation so stale problems do not reappear.
 */
@Singleton
class AppErrorHandler @Inject constructor() {

    private val _effects = MutableSharedFlow<AppErrorEffect>(
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val effects: SharedFlow<AppErrorEffect> = _effects.asSharedFlow()

    private val _dialog = MutableStateFlow<AppErrorDialogState?>(null)
    val dialog: StateFlow<AppErrorDialogState?> = _dialog.asStateFlow()

    private var lastKey: Pair<String, Long>? = null

    fun showSnackbar(error: AppError, onRetry: (() -> Unit)? = null) {
        if (!shouldEmit(error)) return
        _effects.tryEmit(AppErrorEffect.ShowSnackbar(error, onRetry))
    }

    fun showSnackbar(throwable: Throwable?, onRetry: (() -> Unit)? = null) {
        showSnackbar(ApiErrorMapper.map(throwable), onRetry)
    }

    fun showDialog(state: AppErrorDialogState) {
        if (_dialog.value != null) return
        _dialog.value = state
    }

    fun showDialog(
        error: AppError,
        title: String? = null,
        primaryLabel: String? = null,
        onPrimary: (() -> Unit)? = null,
        secondaryLabel: String? = null,
        onSecondary: (() -> Unit)? = null,
        dismissible: Boolean = true,
    ) {
        showDialog(
            AppErrorDialogState(
                error = error,
                title = title,
                primaryLabel = primaryLabel,
                onPrimary = onPrimary,
                secondaryLabel = secondaryLabel,
                onSecondary = onSecondary,
                dismissible = dismissible,
            ),
        )
    }

    fun dismissDialog() {
        _dialog.value = null
    }

    /** Clears transient/global state when the screen context changes. */
    fun clear() {
        _dialog.value = null
    }

    private fun shouldEmit(error: AppError): Boolean {
        val now = System.currentTimeMillis()
        val key = "${error::class.simpleName}|${error.httpStatus}|${error.userMessage}"
        val previous = lastKey
        if (previous != null && previous.first == key && now - previous.second < DEDUPE_WINDOW_MS) {
            return false
        }
        lastKey = key to now
        return true
    }

    private companion object {
        const val DEDUPE_WINDOW_MS = 1_500L
    }
}
