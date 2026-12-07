package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class Product {
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameValue: String? = null
    var categoryId: Int = 0
        private set
    @SerializedName("skus")
    var skus: List<Sku>? = null
        private set
    @SerializedName("productImage")
    var productImage: ProductImage? = null
        private set
    @SerializedName("badge")
    private var badgeValue: String? = null
    @SerializedName("outOfStock")
    var isOutOfStock: Boolean = false
        private set
    @SerializedName("orderable")
    var orderable: Boolean? = null
        private set

    val name: String get() = nameValue ?: ""
    val badge: String get() = badgeValue ?: ""
}
