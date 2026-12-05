package com.harmoni.pos.order.ui

import androidx.lifecycle.ViewModel
import com.harmoni.pos.order.data.remote.ApiClient
import com.harmoni.pos.order.data.remote.SessionManager
import com.harmoni.pos.order.domain.repository.AuthRepository
import com.harmoni.pos.order.domain.repository.MenuRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface AppEvent {
    data object NavigateToLogin : AppEvent
}

@HiltViewModel
class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val menuRepository: MenuRepository,
) : ViewModel() {

    private val _events = Channel<AppEvent>(Channel.BUFFERED)
    val events: Flow<AppEvent> = _events.receiveAsFlow()

    fun logout() {
        authRepository.logout()
        menuRepository.clearCache()
        _events.trySend(AppEvent.NavigateToLogin)
    }

    fun clearSession() {
        authRepository.logout()
        ApiClient.reset()
        SessionManager.onHandled()
    }
}
