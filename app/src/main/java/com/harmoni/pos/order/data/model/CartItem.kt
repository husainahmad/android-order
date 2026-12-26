package com.harmoni.pos.order.data.model

import java.util.Collections
import java.util.LinkedHashMap

class CartItem(
    val productId: Int,
    val productName: String,
    val categoryId: Int,
    val skuId: Int,
    val skuName: String,
    /** Base SKU price, before customization surcharges and combo extra charges. */
    val price: Double,
    quantity: Int,
    customizations: List<SelectedCustomization>?,
    remark: String?,
) {
    private val customizationList: MutableList<SelectedCustomization> =
        customizations?.toMutableList() ?: ArrayList()
    private var remarkValue: String? = normalizeRemark(remark)

    /** Combo components picked for this line when the product is a combo bundle. */
    var comboSelections: List<SelectedComboComponent> = emptyList()
        private set

    var quantity: Int = quantity
        private set

    /** Read-only view; mutations happen through [CartLines] or [addQuantity]. */
    val customizations: List<SelectedCustomization> get() = Collections.unmodifiableList(customizationList)

    /** Kitchen instruction for this line, or an empty string when none. */
    val remark: String get() = remarkValue ?: ""

    val isCombo: Boolean get() = comboSelections.isNotEmpty()

    val comboSummary: String get() = comboSelections.displaySummary

    constructor(
        productId: Int,
        productName: String,
        categoryId: Int,
        skuId: Int,
        skuName: String,
        price: Double,
        quantity: Int,
    ) : this(productId, productName, categoryId, skuId, skuName, price, quantity, null, null)

    constructor(
        productId: Int,
        productName: String,
        categoryId: Int,
        skuId: Int,
        skuName: String,
        price: Double,
        quantity: Int,
        customizations: List<SelectedCustomization>?,
    ) : this(productId, productName, categoryId, skuId, skuName, price, quantity, customizations, null)

    constructor(
        productId: Int,
        productName: String,
        categoryId: Int,
        skuId: Int,
        skuName: String,
        price: Double,
        quantity: Int,
        customizations: List<SelectedCustomization>?,
        comboSelections: List<SelectedComboComponent>?,
        remark: String?,
    ) : this(productId, productName, categoryId, skuId, skuName, price, quantity, customizations, remark) {
        this.comboSelections = comboSelections?.toList() ?: emptyList()
    }

    /**
     * Identity of the line, not of the product. Two lines of the same SKU with
     * different customization choices, combo components or notes are different
     * lines and must never merge.
     */
    val lineKey: String
        get() = lineKey(productId, skuId, customizationOptionIds, remarkValue, comboKeys)

    val comboKeys: List<String> get() = comboSelections.comboKeys

    /** Sorted, with each choice repeated once per unit, so order of picking does not matter. */
    val customizationOptionIds: List<Int>
        get() {
            val ids = ArrayList<Int>()
            for (c in customizationList) {
                ids.addAll(c.repeatedOptionIds)
            }
            ids.sort()
            return ids
        }

    /**
     * The chosen options in the shape the order request carries them: grouped by
     * customization, one entry per option carrying how many units were chosen.
     */
    val customizationRequests: List<OrderCustomizationGroupRequest>
        get() {
            val grouped = LinkedHashMap<Int, MutableList<SelectedCustomization>>()
            for (c in customizationList) {
                grouped.getOrPut(c.customizationId) { ArrayList() }.add(c)
            }
            val result = ArrayList<OrderCustomizationGroupRequest>()
            for (groupId in grouped.keys.sorted()) {
                val choices = grouped[groupId] ?: continue
                choices.sortBy { it.optionId }
                val options = choices.map {
                    OrderCustomizationRequest(it.optionId, maxOf(1, it.quantity))
                }
                result.add(OrderCustomizationGroupRequest(groupId, options))
            }
            return result
        }

    /** Combo components in the shape the order service expects. */
    val comboRequests: List<OrderComboGroupRequest> get() = comboSelections.comboRequests

    /** Display-only estimate of the per-unit customization surcharge. */
    val unitSurcharge: Double
        get() {
            var total = 0.0
            for (c in customizationList) {
                total += c.price * maxOf(1, c.quantity)
            }
            return total
        }

    /** Display-only estimate of the per-unit combo extra charge. */
    val comboExtraCharge: Double
        get() = comboSelections.sumOf { it.lineExtra }

    /** Unit price including estimated customization surcharge and combo extra charge. */
    val unitPrice: Double get() = price + unitSurcharge + comboExtraCharge

    val lineTotal: Double get() = unitPrice * quantity

    /** One line per group, e.g. "Sugar: Less Sugar x2 • Milk: Oat". */
    val customizationSummary: String
        get() {
            if (customizationList.isEmpty()) return ""
            val grouped = LinkedHashMap<Int, MutableList<SelectedCustomization>>()
            for (c in customizationList) {
                grouped.getOrPut(c.customizationId) { ArrayList() }.add(c)
            }
            val sb = StringBuilder()
            for (groupId in grouped.keys.sorted()) {
                val choices = grouped[groupId] ?: continue
                choices.sortBy { it.optionId }
                for (c in choices) {
                    if (sb.isNotEmpty()) sb.append(" • ")
                    if (c.customizationName.isNotEmpty()) {
                        sb.append(c.customizationName).append(": ")
                    }
                    sb.append(c.displayName)
                }
            }
            return sb.toString()
        }

    /** Combined display summary of customizations and combo components. */
    val optionsSummary: String
        get() = listOf(customizationSummary, comboSummary).filter { it.isNotEmpty() }.joinToString(" • ")

    fun addQuantity(delta: Int) {
        quantity = maxOf(0, quantity + delta)
    }

    fun copy(): CartItem = CartItem(
        productId,
        productName,
        categoryId,
        skuId,
        skuName,
        price,
        quantity,
        customizationList,
        comboSelections,
        remarkValue,
    )

    companion object {
        @JvmStatic
        fun lineKey(productId: Int, skuId: Int, optionIds: List<Int>): String =
            lineKey(productId, skuId, optionIds, null, emptyList())

        /**
         * Identity of the line. The note is part of the key: two lines of the same
         * SKU and options with different kitchen instructions must not merge, or one
         * instruction would silently replace the other.
         */
        @JvmStatic
        fun lineKey(productId: Int, skuId: Int, optionIds: List<Int>, remark: String?): String =
            lineKey(productId, skuId, optionIds, remark, emptyList())

        @JvmStatic
        fun lineKey(
            productId: Int,
            skuId: Int,
            optionIds: List<Int>,
            remark: String?,
            comboKeys: List<String>?,
        ): String {
            val sorted = optionIds.sorted()
            val sb = StringBuilder()
            sb.append(productId).append('-').append(skuId)
            for (id in sorted) sb.append('-').append(id)
            if (!comboKeys.isNullOrEmpty()) {
                sb.append("|c:").append(comboKeys.sorted().joinToString("_"))
            }
            val note = normalizeRemark(remark)
            if (!note.isNullOrEmpty()) sb.append("|r:").append(note)
            return sb.toString()
        }

        private fun normalizeRemark(value: String?): String? {
            if (value == null) return null
            val trimmed = value.trim()
            return trimmed.ifEmpty { null }
        }
    }
}
