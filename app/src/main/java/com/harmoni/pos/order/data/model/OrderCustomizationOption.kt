package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

/** One chosen option on an order line, as the order service stores it. */
class OrderCustomizationOption : Serializable {
    @SerializedName("id")
    private var id: Long? = null
    @SerializedName("customizationOptionsId")
    private var customizationOptionsId: Int? = null
    @SerializedName("customizationOptionName")
    private var customizationOptionName: String? = null
    @SerializedName("quantity")
    private var quantity: Int? = null
    @SerializedName("price")
    private var price: Double? = null
    @SerializedName("amount")
    private var amount: Double? = null

    /** Some payloads name the field without the plural "s". */
    @SerializedName("name")
    private var name: String? = null

    val optionId: Int
        get() = customizationOptionsId ?: id?.toInt() ?: 0

    val optionNameValue: String
        get() {
            val direct = customizationOptionName?.trim() ?: ""
            if (direct.isNotEmpty()) return direct
            return name?.trim() ?: ""
        }

    val quantityValue: Int get() = (quantity ?: 1).coerceAtLeast(1)

    val priceValue: Double get() = price ?: 0.0

    val amountValue: Double get() = amount ?: (priceValue * quantityValue)

    /** The option as a receipt should name it; the count appears only above one. */
    val displayName: String
        get() {
            val n = optionNameValue
            return if (quantityValue > 1) "$n x$quantityValue" else n
        }
}
