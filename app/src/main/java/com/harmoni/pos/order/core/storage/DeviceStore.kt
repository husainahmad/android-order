package com.harmoni.pos.order.core.storage

interface DeviceStore {
    fun address(): String
    fun saveAddress(address: String)
    fun clearAddress()
    fun mode(): String
    fun saveMode(mode: String?)
    fun clearMode()
}
