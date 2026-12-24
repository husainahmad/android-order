package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/** One selectable group of a combo product, for example "Side" or "Drink". */
class ProductComboGroup {
    @SerializedName("id")
    var id: Int = 0
    @SerializedName("productId")
    var productId: Int? = null
        private set
    @SerializedName("name")
    private var nameValue: String? = null
    @SerializedName("required")
    private var requiredValue: Boolean? = null
    @SerializedName("minSelect")
    var minSelect: Int? = null
        private set
    @SerializedName("maxSelect")
    var maxSelect: Int? = null
        private set
    @SerializedName("sortOrder")
    var sortOrder: Int? = null
        private set
    @SerializedName("items")
    var items: List<ProductComboGroupItem>? = null
        private set

    val name: String get() = nameValue ?: ""
    val required: Boolean? get() = requiredValue

    val sortedItems: List<ProductComboGroupItem>
        get() = items.orEmpty().sortedWith(
            compareBy<ProductComboGroupItem>({ it.sortOrder ?: 0 }, { it.id }),
        )

    /** Fewest distinct components the customer must pick; a required group needs at least one. */
    val minCount: Int
        get() = maxOf(0, minSelect ?: 0, if (requiredValue == true) 1 else 0)

    /** Most distinct components the customer may pick. */
    val maxCount: Int
        get() = maxOf(1, maxSelect ?: sortedItems.size)

    val allowsMultiple: Boolean get() = maxCount > 1
}
