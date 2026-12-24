package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class OrderDetailSkuRequest(
    @SerializedName("skuId") val skuId: Int,
    @SerializedName("skuName") val skuName: String,
    @SerializedName("quantity") val quantity: Int,
    customizations: List<OrderCustomizationGroupRequest>?,
    comboSelections: List<OrderComboGroupRequest>? = null,
) {
    @SerializedName("customizations")
    val customizations: List<OrderCustomizationGroupRequest> = customizations ?: emptyList()

    @SerializedName("comboSelections")
    val comboSelections: List<OrderComboGroupRequest> = comboSelections ?: emptyList()

    constructor(
        skuId: Int,
        skuName: String,
        quantity: Int,
    ) : this(skuId, skuName, quantity, null)

    constructor(
        skuId: Int,
        skuName: String,
        quantity: Int,
        customizations: List<OrderCustomizationGroupRequest>?,
    ) : this(skuId, skuName, quantity, customizations, null)
}
