package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/** One component chosen inside a combo group. */
class OrderComboComponentRequest(
    @SerializedName("componentProductId") val componentProductId: Int,
    @SerializedName("componentSkuId") val componentSkuId: Int,
    @SerializedName("quantity") val quantity: Int,
)
