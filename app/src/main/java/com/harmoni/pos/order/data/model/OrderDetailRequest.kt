package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class OrderDetailRequest(
    @SerializedName("productId") val productId: Int,
    @SerializedName("productName") val productName: String,
    @SerializedName("categoryId") val categoryId: Int,
    orderDetailSkus: List<OrderDetailSkuRequest>?,
    remark: String?,
) {
    @SerializedName("orderDetailSkus")
    val orderDetailSkus: List<OrderDetailSkuRequest> = orderDetailSkus ?: emptyList()

    /**
     * Kitchen instruction for this product group. Lines of the same product with
     * different notes travel as separate groups, because the order service stores
     * the note on the order detail, not on the SKU line.
     */
    @SerializedName("remark")
    val remark: String? = remark?.trim()?.takeIf { it.isNotEmpty() }

    constructor(
        productId: Int,
        productName: String,
        categoryId: Int,
        orderDetailSkus: List<OrderDetailSkuRequest>?,
    ) : this(productId, productName, categoryId, orderDetailSkus, null)
}
