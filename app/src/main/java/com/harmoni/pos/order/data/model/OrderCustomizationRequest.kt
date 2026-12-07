package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * One customization choice on a line. Three extra shots is a single entry with
 * {@code quantity = 3}, not three entries. Only the option id travels: the order
 * service resolves the names and prices at the operator's tier.
 */
class OrderCustomizationRequest(
    @SerializedName("customizationOptionId") val customizationOptionId: Int,
    quantity: Int,
) {
    @SerializedName("quantity")
    var quantity: Int = quantity.coerceAtLeast(1)
        private set
}
