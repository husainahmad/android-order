package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class Category {
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameValue: String? = null
    var iconRes: Int = 0
        private set

    val name: String get() = nameValue ?: ""
}
