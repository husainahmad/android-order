package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class Chain {
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameValue: String? = null
    var brand: Brand? = null
        private set

    val name: String get() = nameValue ?: ""
}
