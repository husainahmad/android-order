package com.harmoni.pos.order.domain.repository

import com.harmoni.pos.order.domain.model.DeviceValidation

interface DeviceRepository {
    suspend fun validate(address: String): DeviceValidation
}
