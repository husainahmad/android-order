package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class PaymentRequest(
    @SerializedName("orderId") val orderId: Int,
    @SerializedName("paymentId") val paymentId: Int,
)
