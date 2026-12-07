package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class CreateCustomerRequest(
    @SerializedName("name") val name: String,
    @SerializedName("phone") val phone: String,
    @SerializedName("email") val email: String?,
)
