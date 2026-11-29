package com.harmoni.pos.order.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.DeviceConfiguration
import com.harmoni.pos.order.data.remote.DeviceAddressManager
import com.harmoni.pos.order.data.remote.DeviceModeManager
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.data.repository.AuthRepository
import com.harmoni.pos.order.data.repository.DeviceRepository
import com.harmoni.pos.order.data.repository.DeviceValidation
import com.harmoni.pos.order.data.repository.MenuRepository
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
                    it.copy(isLoading = false, error = loginFailureMessage(throwable))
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
                    it.copy(isLoading = false, error = userFailureMessage(userFailure))
                }
                return@launch
            }

            when (val validation = deviceRepository.validate(DeviceAddressManager.get())) {
                DeviceValidation.QuickOrder -> {
                    MenuRepository.onAuthenticated(username)
                    MenuRepository.prefetchCategories()
                    _state.update { it.copy(isLoading = false, error = null) }
                    _events.send(LoginEvent.LoggedIn)
                }

                is DeviceValidation.TableOrder -> {
                    MenuRepository.onAuthenticated(username)
                    MenuRepository.prefetchCategories()
                    DeviceModeManager.save(DeviceConfiguration.MODE_TABLE_ORDER)
                    _state.update { it.copy(isLoading = false, error = null) }
                    _events.send(LoginEvent.TableOrderMode)
                }

                DeviceValidation.MissingAddress -> {
                    TokenManager.clearTokens()
                    DeviceModeManager.clear()
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = strings.get(R.string.device_address_required_before_login),
                        )
                    }
                    _events.send(LoginEvent.NeedsDeviceAddress)
                }

                is DeviceValidation.Unsupported -> {
                    TokenManager.clearTokens()
                    DeviceModeManager.save(validation.mode)
                    _state.update { it.copy(isLoading = false, error = null) }
                    val displayMode = validation.mode.ifEmpty {
                        strings.get(R.string.device_mode_unknown)
                    }
                    _events.send(LoginEvent.UnsupportedMode(displayMode))
                }

                is DeviceValidation.Failure -> {
                    TokenManager.clearTokens()
                    DeviceModeManager.clear()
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

    private fun loginFailureMessage(throwable: Throwable?): String =
        if (throwable is ApiException) {
            "Login failed: HTTP ${throwable.code}"
        } else {
            "Network error: ${throwable?.message.orEmpty()}"
        }

    private fun userFailureMessage(throwable: Throwable): String =
        if (throwable is ApiException) {
            "Failed to load user: HTTP ${throwable.code}"
        } else {
            "Network error: ${throwable.message.orEmpty()}"
        }

    private fun deviceFailureMessage(detail: String): String {
        val safeDetail = detail.ifBlank { strings.get(R.string.device_validation_unknown) }
        return strings.get(R.string.device_validation_failed, safeDetail)
    }

    private companion object {
        const val EMPTY_CREDENTIALS = "Please enter username and password"
    }
}
