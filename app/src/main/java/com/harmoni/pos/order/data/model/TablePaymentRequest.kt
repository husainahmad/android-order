package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class TablePaymentRequest(
    @SerializedName("tableNumber") val tableNumber: String,
    @SerializedName("paymentId") val paymentId: Int,
    @SerializedName("orderIds") val orderIds: List<Int>?,
)
