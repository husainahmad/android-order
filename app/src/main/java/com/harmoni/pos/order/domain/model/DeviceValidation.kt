package com.harmoni.pos.order.domain.model

sealed interface DeviceValidation {
    data object QuickOrder : DeviceValidation
    data class TableOrder(val tableIds: List<Int>) : DeviceValidation
    data class Unsupported(val mode: String) : DeviceValidation
    data object MissingAddress : DeviceValidation
    data class Failure(
        val httpCode: Int?,
        val detail: String,
        val promptForAddress: Boolean,
    ) : DeviceValidation
}
