package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/** One page of orders plus the cursor for the next one. */
class OrderPageResponse {
    @SerializedName("orders")
    private var ordersValue: List<Order>? = null
    @SerializedName("nextCursor")
    var nextCursor: Int? = null
        private set
    @SerializedName("hasMore")
    private var hasMoreValue: Boolean? = null

    val orders: List<Order> get() = ordersValue ?: emptyList()

    fun hasMore(): Boolean = hasMoreValue ?: (nextCursor != null)
}
