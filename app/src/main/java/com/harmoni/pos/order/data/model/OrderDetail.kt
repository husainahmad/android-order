package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class OrderDetail : Serializable {
    @SerializedName("id")
    var id: Int? = null
        private set
    @SerializedName("orderId")
    var orderId: Int? = null
        private set
    @SerializedName("orderBatchId")
    var orderBatchId: Int? = null
        private set
    @SerializedName("productId")
    var productId: Int? = null
        private set
    @SerializedName("productName")
    private var productNameValue: String? = null
    @SerializedName("categoryId")
    var categoryId: Int = 0
        private set
    @SerializedName("categoryName")
    private var categoryNameValue: String? = null

    /** Kitchen instruction stored on the product line by the order service. */
    @SerializedName("remark")
    private var remarkValue: String? = null
    @SerializedName("amount")
    var amount: Double = 0.0
        private set
    @SerializedName("discountAmount")
    var discountAmount: Double = 0.0
        private set
    @SerializedName("orderDetailSkus")
    private var orderDetailSkusValue: List<OrderDetailSku>? = null
    @SerializedName("customizations")
    private var customizationsValue: List<OrderDetailCustomization>? = null
    @SerializedName("comboSelections")
    private var comboSelectionsValue: List<OrderDetailComboSelection>? = null

    val productName: String get() = productNameValue ?: ""
    val categoryName: String get() = categoryNameValue ?: ""
    val remark: String get() = remarkValue ?: ""
    val orderDetailSkus: List<OrderDetailSku> get() = orderDetailSkusValue ?: emptyList()
    val customizations: List<OrderDetailCustomization>
        get() = customizationsValue ?: emptyList()
    val comboSelections: List<OrderDetailComboSelection>
        get() = comboSelectionsValue ?: emptyList()

    /** Every chosen option on the line, flattened out of its group. */
    val allCustomizations: List<OrderCustomizationLine>
        get() = linesFor(customizations)

    /**
     * The choices made on one SKU line. Groups with no line (orders written before the
     * link existed) are left to {@link #unattachedCustomizations}.
     */
    fun getCustomizationsForSku(sku: OrderDetailSku?): List<OrderCustomizationLine> {
        val result = ArrayList<OrderCustomizationLine>()
        if (sku == null) return result
        val key = sku.customizationKey ?: return result
        return linesFor(customizations.filter { it.orderDetailSkuId != null && it.orderDetailSkuId == key })
    }

    /** Choices that could not be tied to a line, kept for orders written before the link. */
    val unattachedCustomizations: List<OrderCustomizationLine>
        get() = linesFor(customizations.filter { it.orderDetailSkuId == null })

    fun hasCustomizations(): Boolean =
        allCustomizations.isNotEmpty() || comboSelections.isNotEmpty()

    /** Combo components chosen on one SKU line. */
    fun getComboSelectionsForSku(sku: OrderDetailSku?): List<OrderDetailComboSelection> {
        if (sku == null) return emptyList()
        val key = sku.customizationKey ?: return emptyList()
        return comboSelections.filter { it.orderDetailSkuId != null && it.orderDetailSkuId == key }
    }

    /** Combo components that could not be tied to a line. */
    val unattachedComboSelections: List<OrderDetailComboSelection>
        get() = comboSelections.filter { it.orderDetailSkuId == null }

    /** One line per combo group, e.g. "Side: French Fries x1 • Drink: Cola". */
    val groupedComboNames: String
        get() {
            val grouped = LinkedHashMap<Int, MutableList<OrderDetailComboSelection>>()
            for (selection in comboSelections) {
                val key = selection.groupId ?: 0
                grouped.getOrPut(key) { ArrayList() }.add(selection)
            }
            val sb = StringBuilder()
            for (groupId in grouped.keys.sorted()) {
                val choices = grouped[groupId] ?: continue
                val groupName = choices.first().groupName
                val names = choices.sortedBy { it.componentSkuId ?: 0 }
                    .joinToString(", ") { it.displayName }
                if (sb.isNotEmpty()) sb.append(" • ")
                if (groupName.isNotEmpty()) sb.append(groupName).append(": ")
                sb.append(names)
            }
            return sb.toString()
        }

    /** All customization and combo choices, for compact line summaries. */
    val groupedOptionNames: String
        get() = listOf(groupedCustomizationNames, groupedComboNames)
            .filter { it.isNotEmpty() }
            .joinToString(" • ")

    /** One line per group, e.g. "Sugar: Less • Milk: Oat". */
    val groupedCustomizationNames: String
        get() {
            val sb = StringBuilder()
            for (line in allCustomizations) {
                val name = line.groupedDisplayName
                if (name.isEmpty()) continue
                if (sb.isNotEmpty()) sb.append(" • ")
                sb.append(name)
            }
            return sb.toString()
        }

    private fun linesFor(groups: List<OrderDetailCustomization>): List<OrderCustomizationLine> {
        val result = ArrayList<OrderCustomizationLine>()
        for (group in groups) {
            for (option in group.items) {
                result.add(
                    OrderCustomizationLine(
                        group.customizationNameValue,
                        option.optionNameValue,
                        option.priceValue,
                        option.quantityValue,
                        option.amountValue,
                    ),
                )
            }
        }
        return result
    }
}
