package com.harmoni.pos.order.ui.error

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Exposes the singleton [AppErrorHandler] to Compose without reaching into Hilt
 * from a plain composable.
 */
@HiltViewModel
class AppErrorViewModel @Inject constructor(
    val handler: AppErrorHandler,
) : ViewModel()
