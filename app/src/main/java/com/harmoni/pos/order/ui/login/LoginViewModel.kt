package com.harmoni.pos.order.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.R
import com.harmoni.pos.order.core.storage.DeviceStore
import com.harmoni.pos.order.core.storage.TokenStore
import com.harmoni.pos.order.data.model.DeviceConfiguration
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.domain.model.DeviceValidation
import com.harmoni.pos.order.domain.repository.AuthRepository
import com.harmoni.pos.order.domain.repository.DeviceRepository
import com.harmoni.pos.order.domain.repository.MenuRepository
import com.harmoni.pos.order.util.StringProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val strings: StringProvider,
    private val authRepository: AuthRepository,
    private val deviceRepository: DeviceRepository,
    private val menuRepository: MenuRepository,
    private val tokenStore: TokenStore,
    private val deviceStore: DeviceStore,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onUsernameChange(value: String) {
        _state.update { it.copy(username = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _state.update { it.copy(password = value, error = null) }
    }

    fun onTogglePasswordVisibility() {
        _state.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun login() {
        val current = _state.value
        if (current.isLoading) return
        val username = current.username.trim()
        val password = current.password
        if (username.isEmpty() || password.isEmpty()) {
            _state.update { it.copy(error = EMPTY_CREDENTIALS) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }

            val loginResult = authRepository.login(username, password)
            val auth = loginResult.getOrNull()
            if (auth == null) {
                val throwable = loginResult.exceptionOrNull()
                _state.update {
                    it.copy(isLoading = false, error = throwable.toUserMessage("Login failed", silentAuth = false))
                }
                return@launch
            }
            if (auth.getAccessToken().isEmpty()) {
                _state.update { it.copy(isLoading = false, error = "Login failed: HTTP 200") }
                return@launch
            }

            val userResult = authRepository.fetchUser(username)
            val userFailure = userResult.exceptionOrNull()
            if (userFailure != null) {
                if (userFailure is ApiException &&
                    (userFailure.code == 401 || userFailure.code == 403)
                ) {
                    _state.update { it.copy(isLoading = false) }
                    return@launch
                }
                _state.update {
                    it.copy(isLoading = false, error = userFailure.toUserMessage("Failed to load user", silentAuth = false))
                }
                return@launch
            }

            when (val validation = deviceRepository.validate(deviceStore.address())) {
                DeviceValidation.QuickOrder -> {
                    menuRepository.onAuthenticated(username)
                    menuRepository.prefetch()
                    _state.update { it.copy(isLoading = false, error = null) }
                    _events.send(LoginEvent.LoggedIn)
                }

                is DeviceValidation.TableOrder -> {
                    menuRepository.onAuthenticated(username)
                    menuRepository.prefetch()
                    deviceStore.saveMode(DeviceConfiguration.MODE_TABLE_ORDER)
                    _state.update { it.copy(isLoading = false, error = null) }
                    _events.send(LoginEvent.TableOrderMode)
                }

                DeviceValidation.MissingAddress -> {
                    tokenStore.clear()
                    deviceStore.clearMode()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = strings.get(R.string.device_address_required_before_login),
                        )
                    }
                    _events.send(LoginEvent.NeedsDeviceAddress)
                }

                is DeviceValidation.Unsupported -> {
                    tokenStore.clear()
                    deviceStore.saveMode(validation.mode)
                    _state.update { it.copy(isLoading = false, error = null) }
                    val displayMode = validation.mode.ifEmpty {
                        strings.get(R.string.device_mode_unknown)
                    }
                    _events.send(LoginEvent.UnsupportedMode(displayMode))
                }

                is DeviceValidation.Failure -> {
                    tokenStore.clear()
                    deviceStore.clearMode()
                    _state.update {
                        it.copy(isLoading = false, error = deviceFailureMessage(validation.detail))
                    }
                    if (validation.promptForAddress) {
                        _events.send(LoginEvent.NeedsDeviceAddress)
                    }
                }
            }
        }
    }

    private fun deviceFailureMessage(detail: String): String {
        val safeDetail = detail.ifBlank { strings.get(R.string.device_validation_unknown) }
        return strings.get(R.string.device_validation_failed, safeDetail)
    }

    private companion object {
        const val EMPTY_CREDENTIALS = "Please enter username and password"
    }
}
