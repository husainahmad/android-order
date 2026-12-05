package com.harmoni.pos.order.data.local

import com.harmoni.pos.order.core.storage.DeviceStore
import com.harmoni.pos.order.data.remote.DeviceAddressManager
import com.harmoni.pos.order.data.remote.DeviceModeManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SharedPrefsDeviceStore @Inject constructor() : DeviceStore {

    override fun address(): String = DeviceAddressManager.get()

    override fun saveAddress(address: String) = DeviceAddressManager.save(address)

    override fun clearAddress() = DeviceAddressManager.clear()

    override fun mode(): String = DeviceModeManager.get()

    override fun saveMode(mode: String?) = DeviceModeManager.save(mode)

    override fun clearMode() = DeviceModeManager.clear()
}
