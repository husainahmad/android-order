package com.harmoni.pos.order.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface AppEvent {
    data object NavigateToLogin : AppEvent
}

class AppViewModel : ViewModel() {

    private val _events = Channel<AppEvent>(Channel.BUFFERED)
    val events: Flow<AppEvent> = _events.receiveAsFlow()

    fun navigateToLogin() {
        _events.trySend(AppEvent.NavigateToLogin)
    }
}
