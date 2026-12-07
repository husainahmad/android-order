package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class TableDiscountRequest(
    @SerializedName("tableNumber") val tableNumber: String,
    @SerializedName("discountTotal") val discountTotal: Double,
    @SerializedName("orderIds") val orderIds: List<Int>?,
)
