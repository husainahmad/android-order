package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

/** One customization group chosen on an order line, with the options picked in it. */
class OrderDetailCustomization : Serializable {
    @SerializedName("id")
    private var idValue: Long? = null
    @SerializedName("orderDetailSkuId")
    private var orderDetailSkuIdValue: Int? = null
    @SerializedName("customizationId")
    private var customizationIdValue: Int? = null
    @SerializedName("customizationName")
    private var customizationName: String? = null
    @SerializedName("options")
    private var optionsValue: List<OrderCustomizationOption>? = null

    val id: Long? get() = idValue
    val orderDetailSkuId: Int? get() = orderDetailSkuIdValue
    val customizationId: Int? get() = customizationIdValue
    val customizationNameValue: String get() = customizationName?.trim() ?: ""
    val options: List<OrderCustomizationOption> get() = optionsValue ?: emptyList()

    val items: List<OrderCustomizationOption>
        get() = options.filter { it.optionNameValue.isNotEmpty() }
}
