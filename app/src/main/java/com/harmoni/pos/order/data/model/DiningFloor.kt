package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class DiningFloor : Serializable {
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameValue: String? = null

    val name: String get() = nameValue ?: ""
}
