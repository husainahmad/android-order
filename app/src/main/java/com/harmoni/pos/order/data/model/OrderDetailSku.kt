package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class OrderDetailSku : Serializable {
    /** The order_detail_skus row id. This is what customization groups reference. */
    @SerializedName("id")
    var id: Int? = null
        private set

    /** The catalogue SKU id. */
    @SerializedName("skuId")
    var skuId: Int? = null
        private set
    @SerializedName("skuName")
    private var skuNameValue: String? = null
    @SerializedName("quantity")
    var quantity: Double = 0.0
        private set
    @SerializedName("price")
    var price: Double = 0.0
        private set
    @SerializedName("amount")
    var amount: Double = 0.0
        private set
    @SerializedName("discountAmount")
    var discountAmount: Double = 0.0
        private set

    val skuName: String get() = skuNameValue ?: ""

    /** The id a customization group can reference, or null when the response carried neither. */
    val customizationKey: Int? get() = id ?: skuId
}
