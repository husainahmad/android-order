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
    /** Product sell type as the catalogue sends it, "SIMPLE" or "COMBO". */
    @SerializedName("type")
    var type: String? = null
    /** Combo group definitions for COMBO products; absent on simple products. */
    @SerializedName("comboGroups")
    var comboGroups: List<ProductComboGroup>? = null

    val name: String get() = nameValue ?: ""
    val badge: String get() = badgeValue ?: ""

    val isCombo: Boolean
        get() = if (!type.isNullOrEmpty()) {
            type.equals("COMBO", ignoreCase = true)
        } else {
            !comboGroups.isNullOrEmpty()
        }

    val sortedComboGroups: List<ProductComboGroup>
        get() = comboGroups.orEmpty().sortedWith(
            compareBy<ProductComboGroup>({ it.sortOrder ?: 0 }, { it.id }),
        )
}
