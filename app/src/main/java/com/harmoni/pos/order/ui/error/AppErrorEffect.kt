package com.harmoni.pos.order.ui.error

import com.harmoni.pos.order.domain.error.AppError

/** One-time error presentation commands collected by the global host. */
sealed interface AppErrorEffect {
    data class ShowSnackbar(
        val error: AppError,
        val onRetry: (() -> Unit)? = null,
    ) : AppErrorEffect
}

/** State for the single global error dialog. */
data class AppErrorDialogState(
    val error: AppError,
    val title: String? = null,
    val primaryLabel: String? = null,
    val onPrimary: (() -> Unit)? = null,
    val secondaryLabel: String? = null,
    val onSecondary: (() -> Unit)? = null,
    val dismissible: Boolean = true,
)
