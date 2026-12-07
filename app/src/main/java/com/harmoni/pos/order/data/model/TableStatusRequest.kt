package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class TableStatusRequest(
    @SerializedName("status") val status: String,
    @SerializedName("guestCount") val guestCount: Int?,
    @SerializedName("reason") val reason: String?,
)
