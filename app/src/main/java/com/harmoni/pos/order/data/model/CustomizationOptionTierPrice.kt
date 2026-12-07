package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class CustomizationOptionTierPrice {
    @SerializedName("id")
    var id: Int? = null
        private set
    @SerializedName("customizationOptionId")
    var customizationOptionId: Int? = null
        private set
    @SerializedName("tierId")
    var tierId: Int? = null
        private set
    @SerializedName("price")
    private var priceRaw: Double? = null
    @SerializedName("deleted")
    private var deletedRaw: Boolean? = null

    val price: Double get() = priceRaw ?: 0.0
    val isDeleted: Boolean get() = deletedRaw == true

    /** A live price row, used when the operator's tier cannot be matched client side. */
    val priceValue: Double get() = priceRaw?.takeIf { it > 0 } ?: 0.0
}
