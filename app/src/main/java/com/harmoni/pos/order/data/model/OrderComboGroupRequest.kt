package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/** One combo group selection, matching the order service `comboSelections` shape. */
class OrderComboGroupRequest(
    @SerializedName("groupId") val groupId: Int,
    @SerializedName("items") val items: List<OrderComboComponentRequest>,
)
