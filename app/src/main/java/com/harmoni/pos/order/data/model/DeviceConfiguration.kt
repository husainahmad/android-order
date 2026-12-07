package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.util.Locale

class DeviceConfiguration {
    @SerializedName("deviceMode")
    private var deviceModeRaw: String? = null
    @SerializedName("payments")
    private var paymentsRaw: List<String>? = null
    @SerializedName("orderTypes")
    private var orderTypesRaw: List<String>? = null
    @SerializedName("tableIds")
    private var tableIdsRaw: List<Int>? = null
    @SerializedName("label")
    private var labelRaw: String? = null

    val payments: List<String> get() = paymentsRaw ?: emptyList()

    val orderTypes: List<String> get() = orderTypesRaw ?: emptyList()

    val tableIds: List<Int> get() = tableIdsRaw ?: emptyList()

    val label: String get() = labelRaw ?: ""

    val deviceMode: String get() = (deviceModeRaw ?: "").trim()

    fun resolveMode(): String {
        val explicit = deviceMode
        if (explicit.isNotEmpty()) {
            return explicit.uppercase(Locale.ROOT)
        }
        if (label.isNotEmpty()) {
            return MODE_QUICK_ORDER
        }
        if (payments.isNotEmpty()) {
            return MODE_CASHIER_POS
        }
        if (tableIds.isNotEmpty()) {
            return MODE_TABLE_ORDER
        }
        if (orderTypes.isNotEmpty()) {
            return MODE_SELF_ORDER_KIOSK
        }
        return ""
    }

    fun isQuickOrder(): Boolean = MODE_QUICK_ORDER == resolveMode()

    companion object {
        const val MODE_CASHIER_POS = "CASHIER_POS"
        const val MODE_TABLE_ORDER = "TABLE_ORDER"
        const val MODE_SELF_ORDER_KIOSK = "SELF_ORDER_KIOSK"
        const val MODE_QUICK_ORDER = "QUICK_ORDER"
    }
}
