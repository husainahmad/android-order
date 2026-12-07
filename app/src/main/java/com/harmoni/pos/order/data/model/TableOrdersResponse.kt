package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class TableOrdersResponse {
    @SerializedName("orders")
    private var ordersValue: List<Order>? = null
    @SerializedName("runningTotal")
    var runningTotal: Double = 0.0
        private set
    @SerializedName("masterTableNumber")
    private var masterTableNumberValue: String? = null
    @SerializedName("memberTableNumbers")
    private var memberTableNumbersValue: List<String>? = null

    val orders: List<Order> get() = ordersValue ?: emptyList()
    val masterTableNumber: String get() = masterTableNumberValue ?: ""
    val memberTableNumbers: List<String> get() = memberTableNumbersValue ?: emptyList()
}
