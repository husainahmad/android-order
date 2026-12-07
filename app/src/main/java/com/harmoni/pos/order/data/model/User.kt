package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class User {
    var id: Int = 0
        private set
    @SerializedName("username")
    private var usernameValue: String? = null
    var store: Store? = null
        private set

    val username: String get() = usernameValue ?: ""
    val storeName: String get() = store?.name ?: ""
    val chainName: String get() = store?.chain?.name ?: ""
    val brandName: String get() = store?.chain?.brand?.name ?: ""
}
