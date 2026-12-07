package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class Brand {
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameValue: String? = null

    val name: String get() = nameValue ?: ""
}
