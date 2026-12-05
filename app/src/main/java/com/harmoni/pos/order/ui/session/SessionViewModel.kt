package com.harmoni.pos.order.ui.session

import androidx.lifecycle.ViewModel
import com.harmoni.pos.order.core.storage.DeviceStore
import com.harmoni.pos.order.core.storage.TokenStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Read-only view of the signed-in session for the presentation layer.
 * Data is sourced from the injected stores rather than global singletons.
 */
@HiltViewModel
class SessionViewModel @Inject constructor(
    private val tokenStore: TokenStore,
    private val deviceStore: DeviceStore,
) : ViewModel() {

    val username: String get() = tokenStore.username()
    val storeName: String get() = tokenStore.storeName()
    val chainName: String get() = tokenStore.chainName()
    val brandName: String get() = tokenStore.brandName()
    val deviceAddress: String get() = deviceStore.address()
}
