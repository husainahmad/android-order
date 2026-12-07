package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/** One page of products plus the cursor for the next one. */
class ProductPageResponse {
    @SerializedName("products")
    private var productsValue: List<Product>? = null
    @SerializedName("nextCursor")
    var nextCursor: Int? = null
        private set
    @SerializedName("hasMore")
    private var hasMoreValue: Boolean? = null

    val products: List<Product> get() = productsValue ?: emptyList()

    fun hasMore(): Boolean = hasMoreValue ?: (nextCursor != null)
}
