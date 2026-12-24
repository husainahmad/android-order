package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/** One component product/SKU offered inside a combo group. */
class ProductComboGroupItem {
    @SerializedName("id")
    var id: Int = 0
    @SerializedName("groupId")
    var groupId: Int? = null
        private set
    @SerializedName("componentProductId")
    var componentProductId: Int = 0
        private set
    @SerializedName("componentSkuId")
    var componentSkuId: Int = 0
        private set
    @SerializedName("defaultQty")
    var defaultQty: Int? = null
        private set
    @SerializedName("minQty")
    var minQty: Int? = null
        private set
    @SerializedName("maxQty")
    var maxQty: Int? = null
        private set
    @SerializedName("sortOrder")
    var sortOrder: Int? = null
        private set
    @SerializedName("componentProductName")
    private var componentProductNameValue: String? = null
    @SerializedName("componentSkuName")
    private var componentSkuNameValue: String? = null
    @SerializedName("componentSkuPrice")
    var componentSkuPrice: Double? = null
        private set
    @SerializedName("extraCharge")
    private var extraChargeValue: Double? = null

    val componentProductName: String get() = componentProductNameValue ?: ""
    val componentSkuName: String get() = componentSkuNameValue ?: ""
    val extraCharge: Double get() = extraChargeValue ?: 0.0

    val displayName: String
        get() = when {
            componentProductName.isNotEmpty() && componentSkuName.isNotEmpty() ->
                "$componentProductName · $componentSkuName"
            componentProductName.isNotEmpty() -> componentProductName
            componentSkuName.isNotEmpty() -> componentSkuName
            else -> "Item $componentSkuId"
        }

    val minQuantity: Int get() = maxOf(1, minQty ?: 1)
    val maxQuantity: Int get() = maxOf(minQuantity, maxQty ?: minQuantity)
    val defaultQuantity: Int
        get() = (defaultQty ?: minQuantity).coerceIn(minQuantity, maxQuantity)
}
