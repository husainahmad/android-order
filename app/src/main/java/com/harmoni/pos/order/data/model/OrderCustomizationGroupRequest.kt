package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * One customization group on a line, matching the order service shape:
 * {@code { "customizationId": 5, "options": [{ "customizationOptionId": 11, "quantity": 1 }] }}.
 */
class OrderCustomizationGroupRequest(
    @SerializedName("customizationId") val customizationId: Int,
    @SerializedName("options") val options: List<OrderCustomizationRequest>,
)
