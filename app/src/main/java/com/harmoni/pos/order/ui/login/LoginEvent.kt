package com.harmoni.pos.order.ui.login

sealed interface LoginEvent {
    data object LoggedIn : LoginEvent
    data object TableOrderMode : LoginEvent
    data class UnsupportedMode(val mode: String) : LoginEvent
    data object NeedsDeviceAddress : LoginEvent
}
