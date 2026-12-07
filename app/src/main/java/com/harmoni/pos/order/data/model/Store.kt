package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class Store {
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameValue: String? = null
    var chain: Chain? = null
        private set

    val name: String get() = nameValue ?: ""
}
