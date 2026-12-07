package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class OrderItemsRequest(
    @SerializedName("orderId") val orderId: Int,
    @SerializedName("orderDetails") val orderDetails: List<OrderDetailRequest>,
)
