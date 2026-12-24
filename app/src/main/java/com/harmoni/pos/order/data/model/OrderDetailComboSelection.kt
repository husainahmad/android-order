package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

/** One combo component the order service snapshotted on an order line. */
class OrderDetailComboSelection : Serializable {
    @SerializedName("orderDetailSkuId")
    var orderDetailSkuId: Int? = null
        private set
    @SerializedName("groupId")
    var groupId: Int? = null
        private set
    @SerializedName("groupName")
    private var groupNameValue: String? = null
    @SerializedName("componentProductId")
    var componentProductId: Int? = null
        private set
    @SerializedName("componentProductName")
    private var componentProductNameValue: String? = null
    @SerializedName("componentSkuId")
    var componentSkuId: Int? = null
        private set
    @SerializedName("componentSkuName")
    private var componentSkuNameValue: String? = null
    @SerializedName("quantity")
    var quantity: Int? = null
        private set
    @SerializedName("extraCharge")
    var extraCharge: Double? = null
        private set

    val groupName: String get() = groupNameValue?.trim() ?: ""
    val componentProductName: String get() = componentProductNameValue?.trim() ?: ""
    val componentSkuName: String get() = componentSkuNameValue?.trim() ?: ""
    val quantityValue: Int get() = maxOf(1, quantity ?: 1)
    val extraChargeValue: Double get() = extraCharge ?: 0.0

    val displayName: String
        get() {
            val base = when {
                componentProductName.isEmpty() -> componentSkuName
                componentSkuName.isEmpty() -> componentProductName
                else -> "$componentProductName $componentSkuName"
            }
            return if (quantityValue > 1) "$base x$quantityValue" else base
        }

    val groupedDisplayName: String
        get() = if (groupName.isEmpty()) displayName else "$groupName: $displayName"
}
