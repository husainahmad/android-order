package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class ApiResponse<T> {
    @SerializedName("data")
    var data: T? = null
        private set
    @SerializedName("message")
    private var messageValue: String? = null
    var code: Int = 0
        private set

    val message: String get() = messageValue ?: ""
}
