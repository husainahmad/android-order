package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class Sku {
    @SerializedName("id")
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameValue: String? = null
    @SerializedName("tierPrice")
    var tierPrice: TierPrice? = null
        private set
    @SerializedName("trackInventory")
    var trackInventory: Boolean? = null
        private set
    @SerializedName("availableQuantity")
    var availableQuantity: Double? = null
        private set
    @SerializedName("outOfStock")
    var outOfStock: Boolean? = null
        private set
    @SerializedName("orderable")
    var orderable: Boolean? = null
        private set
    @SerializedName("backorderAllowed")
    var backorderAllowed: Boolean? = null
        private set

    val name: String get() = nameValue ?: ""
    val price: Double get() = tierPrice?.price ?: 0.0

    /** Older responses omit inventory fields; those SKUs stay sellable. */
    fun isOrderable(): Boolean = orderable ?: (outOfStock != true)
}
