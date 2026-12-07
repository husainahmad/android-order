package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class OrderDetailSkuRequest(
    @SerializedName("skuId") val skuId: Int,
    @SerializedName("skuName") val skuName: String,
    @SerializedName("quantity") val quantity: Int,
    customizations: List<OrderCustomizationGroupRequest>?,
) {
    @SerializedName("customizations")
    val customizations: List<OrderCustomizationGroupRequest> = customizations ?: emptyList()

    constructor(
        skuId: Int,
        skuName: String,
        quantity: Int,
    ) : this(skuId, skuName, quantity, null)
}
