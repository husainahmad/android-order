package com.harmoni.pos.order.util

import android.content.Context
import com.harmoni.pos.order.PosApplication
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderCustomizationLine
import com.harmoni.pos.order.data.model.OrderDetail
import com.harmoni.pos.order.data.model.OrderDetailComboSelection
import com.harmoni.pos.order.data.model.OrderDetailSku
import java.util.LinkedHashMap
import java.util.Locale

object PrintUtils {

    private const val WIDTH = 32
    private const val AMOUNT_WIDTH = 10
    private const val ITEM_GAP = 1

    private const val BRAND = "KOPI HARMONI"
    private const val KITCHEN_BRAND = "KOPI HARMONI - KP"
    private const val LABEL_ORDER = "Order"
    private const val LABEL_DATE = "Date"
    private const val LABEL_CUSTOMER = "Cust"
    private const val LABEL_TYPE = "Type"
    private const val LABEL_TABLE = "Table"
    private const val LABEL_PAYMENT = "Payment"
    private const val LABEL_NOTE = "Note"
    private const val LABEL_SUBTOTAL = "Sub Total"
    private const val LABEL_DISCOUNT = "Discount"
    private const val LABEL_SERVICE = "Service"
    private const val LABEL_TAX = "Tax"
    private const val LABEL_TOTAL = "TOTAL"
    private const val LABEL_CATEGORY = "CATEGORY "

    @JvmStatic
    fun buildReceiptText(order: Order?): String {
        if (order == null) return ""

        val sb = StringBuilder()

        sb.append(center(BRAND)).append('\n')
        sb.append(divider()).append('\n')

        appendInfo(sb, LABEL_ORDER, order.orderNo)
        appendInfo(sb, LABEL_DATE, TimeUtils.toJakarta(order.createdAt))
        appendInfo(sb, LABEL_CUSTOMER, order.customerName)
        appendInfo(sb, LABEL_TYPE, order.serviceTypeName)

        sb.append(divider()).append('\n')

        appendItems(sb, order)

        sb.append(divider()).append('\n')

        sb.append(labelAmount(LABEL_SUBTOTAL, currency(order.subTotal))).append('\n')

        val discount = Math.round(order.discountTotal)
        if (discount > 0) {
            sb.append(labelAmount(LABEL_DISCOUNT, "-" + currency(discount))).append('\n')
        }

        sb.append(doubleDivider()).append('\n')
        sb.append(labelAmount(LABEL_TOTAL, currency(order.grandTotal))).append('\n')
        sb.append(doubleDivider()).append('\n')

        appendInfo(sb, LABEL_PAYMENT, order.paymentName)

        val remark = safe(order.remark)
        if (remark.isNotEmpty()) {
            appendWrappedInfo(sb, LABEL_NOTE, remark)
        }

        sb.append(divider()).append('\n')
        val footer = footerText()
        sb.append(center(footer[0])).append('\n')
        sb.append(center(footer[1])).append('\n')

        return sb.toString()
    }

    @JvmStatic
    fun buildTableReceiptText(
        table: String?,
        orders: List<Order>?,
        subtotal: Double,
        serviceCharge: Double,
        tax: Double,
        total: Double,
        customer: String?,
        paymentName: String?,
    ): String {
        val sb = StringBuilder()
        val safeOrders = orders ?: emptyList()

        sb.append(center(BRAND)).append('\n')
        sb.append(divider()).append('\n')

        appendInfo(sb, LABEL_TABLE, safe(table))
        val createdAt = if (safeOrders.isEmpty()) "" else safe(safeOrders[0].createdAt)
        appendInfo(sb, LABEL_DATE, TimeUtils.toJakarta(createdAt))
        appendInfo(sb, LABEL_CUSTOMER, safe(customer))
        appendInfo(sb, LABEL_PAYMENT, safe(paymentName))

        sb.append(divider()).append('\n')
        for (order in safeOrders) {
            if (order == null) continue
            appendInfo(sb, LABEL_ORDER, order.orderNo)
            appendItems(sb, order)
            sb.append(divider()).append('\n')
        }

        sb.append(labelAmount(LABEL_SUBTOTAL, currency(subtotal))).append('\n')
        var discount = 0.0
        for (order in safeOrders) {
            if (order != null) discount += order.discountTotal
        }
        if (discount > 0) {
            sb.append(labelAmount(LABEL_DISCOUNT, "-" + currency(discount))).append('\n')
        }
        if (serviceCharge > 0) {
            sb.append(labelAmount(LABEL_SERVICE, currency(serviceCharge))).append('\n')
        }
        if (tax > 0) {
            sb.append(labelAmount(LABEL_TAX, currency(tax))).append('\n')
        }
        sb.append(doubleDivider()).append('\n')
        sb.append(labelAmount(LABEL_TOTAL, currency(total))).append('\n')
        sb.append(doubleDivider()).append('\n')

        val footer = footerText()
        sb.append(center(footer[0])).append('\n')
        sb.append(center(footer[1])).append('\n')
        return sb.toString()
    }

    private fun appendItems(sb: StringBuilder, order: Order) {
        val details = order.orderDetails ?: return
        var first = true
        for (detail in details) {
            if (detail == null) continue

            if (!first) sb.append('\n')
            first = false

            appendWrappedLine(sb, detail.productName)

            for (sku in detail.orderDetailSkus) {
                if (sku == null) continue
                appendSku(sb, sku)
                for (line in detail.getCustomizationsForSku(sku)) {
                    appendCustomizationLine(sb, line, true)
                }
                for (combo in detail.getComboSelectionsForSku(sku)) {
                    appendComboLine(sb, combo, true)
                }
            }
            for (line in detail.unattachedCustomizations) {
                appendCustomizationLine(sb, line, true)
            }
            for (combo in detail.unattachedComboSelections) {
                appendComboLine(sb, combo, true)
            }
        }
    }

    /**
     * One kitchen ticket per category, each with the customer, service type, note and
     * the customization choices (without prices, which the kitchen does not need).
     */
    @JvmStatic
    fun buildKitchenTexts(order: Order?): List<String> {
        val tickets = ArrayList<String>()
        val details = order?.orderDetails
        if (order == null || details == null || details.isEmpty()) {
            return tickets
        }
        val grouped = LinkedHashMap<Int, MutableList<OrderDetail>>()
        for (detail in details) {
            if (detail == null) continue
            grouped.getOrPut(detail.categoryId) { ArrayList() }.add(detail)
        }
        for ((categoryId, group) in grouped) {
            val sb = StringBuilder()
            sb.append(center(KITCHEN_BRAND)).append('\n')
            sb.append(divider()).append('\n')
            appendInfo(sb, LABEL_ORDER, order.orderNo)
            appendInfo(sb, LABEL_TYPE, order.serviceTypeName)
            appendInfo(sb, LABEL_CUSTOMER, order.customerName)
            val remark = safe(order.remark)
            if (remark.isNotEmpty()) appendWrappedInfo(sb, LABEL_NOTE, remark)
            sb.append(divider()).append('\n')

            var categoryName = if (group.isEmpty()) "" else group[0].categoryName
            if (categoryName.isEmpty()) categoryName = LABEL_CATEGORY + categoryId
            sb.append(center("== $categoryName ==")).append('\n')

            for (detail in group) {
                appendWrappedLine(sb, detail.productName)
                val detailNote = safe(detail.remark)
                if (detailNote.isNotEmpty()) appendWrappedInfo(sb, "  " + LABEL_NOTE, detailNote)
                for (sku in detail.orderDetailSkus) {
                    if (sku == null) continue
                    appendWrappedLine(
                        sb,
                        "  " + safe(sku.skuName) + " x " + quantity(sku.quantity),
                    )
                    for (line in detail.getCustomizationsForSku(sku)) {
                        appendCustomizationLine(sb, line, false)
                    }
                    for (combo in detail.getComboSelectionsForSku(sku)) {
                        appendComboLine(sb, combo, false)
                    }
                }
                for (line in detail.unattachedCustomizations) {
                    appendCustomizationLine(sb, line, false)
                }
                for (combo in detail.unattachedComboSelections) {
                    appendComboLine(sb, combo, false)
                }
            }
            sb.append(divider()).append('\n')
            tickets.add(sb.toString())
        }
        return tickets
    }

    /** Combined kitchen text for preview (all category tickets joined). */
    @JvmStatic
    fun buildKitchenText(order: Order?): String {
        val tickets = buildKitchenTexts(order)
        if (tickets.isNotEmpty()) {
            val sb = StringBuilder()
            for (ticket in tickets) sb.append(ticket)
            return sb.toString()
        }
        val sb = StringBuilder()
        sb.append(center(KITCHEN_BRAND)).append('\n')
        sb.append(divider()).append('\n')
        if (order != null) {
            appendInfo(sb, LABEL_ORDER, order.orderNo)
            appendInfo(sb, LABEL_TYPE, order.serviceTypeName)
        }
        sb.append(divider()).append('\n')
        return sb.toString()
    }

    private fun appendSku(sb: StringBuilder, sku: OrderDetailSku) {
        val skuName = safe(sku.skuName)
        val qty = quantity(sku.quantity)
        val price = unitPrice(sku.price)
        val amount = plainCurrency(sku.amount)

        val descriptionWidth = WIDTH - AMOUNT_WIDTH - ITEM_GAP

        val detail = "  " + skuName + "  " + qty + "x" + price

        if (detail.length <= descriptionWidth) {
            sb.append(padRight(detail, descriptionWidth))
            sb.append(spaces(ITEM_GAP))
            sb.append(padLeft(amount, AMOUNT_WIDTH))
            sb.append('\n')
            return
        }

        val prefix = "  "
        val availableSkuWidth = descriptionWidth - prefix.length
        if (availableSkuWidth <= 0) return

        if (skuName.length > availableSkuWidth) {
            var start = 0
            while (start < skuName.length) {
                val end = Math.min(start + availableSkuWidth, skuName.length)
                sb.append(prefix).append(skuName.substring(start, end)).append('\n')
                start += availableSkuWidth
            }
        } else {
            sb.append(prefix).append(skuName).append('\n')
        }

        val quantityPrice = "  " + qty + "x" + price
        sb.append(padRight(quantityPrice, descriptionWidth))
        sb.append(spaces(ITEM_GAP))
        sb.append(padLeft(amount, AMOUNT_WIDTH))
        sb.append('\n')
    }

    /** Group header, e.g. "    * Sugar", then the option line under it. */
    private fun appendCustomizationLine(
        sb: StringBuilder,
        line: OrderCustomizationLine,
        showPrice: Boolean,
    ) {
        val indent = "    - "
        val text = indent + line.groupedDisplayName
        if (showPrice && line.amount > 0) {
            val right = "+" + plainCurrency(line.amount)
            val leftWidth = WIDTH - right.length - 1
            if (text.length <= leftWidth) {
                sb.append(padRight(text, leftWidth)).append(' ').append(right).append('\n')
                return
            }
        }
        appendWrappedLine(sb, text)
    }

    /** One combo component under its group, e.g. "    - Side: French Fries x2  +Rp5.000". */
    private fun appendComboLine(
        sb: StringBuilder,
        selection: OrderDetailComboSelection,
        showPrice: Boolean,
    ) {
        val indent = "    - "
        val text = indent + selection.groupedDisplayName
        if (showPrice && selection.extraChargeValue > 0) {
            val right = "+" + plainCurrency(selection.extraChargeValue)
            val leftWidth = WIDTH - right.length - 1
            if (text.length <= leftWidth) {
                sb.append(padRight(text, leftWidth)).append(' ').append(right).append('\n')
                return
            }
        }
        appendWrappedLine(sb, text)
    }

    private fun appendInfo(sb: StringBuilder, label: String, value: String?) {
        val line = String.format(Locale.US, "%-6s: %s", label, safe(value))
        appendWrappedLine(sb, line)
    }

    private fun appendWrappedInfo(sb: StringBuilder, label: String, value: String?) {
        val prefix = String.format(Locale.US, "%-6s: ", label)
        val remaining = safe(value)
        val available = WIDTH - prefix.length

        if (remaining.length <= available) {
            sb.append(prefix).append(remaining).append('\n')
            return
        }

        sb.append(prefix).append(remaining.substring(0, available)).append('\n')

        var start = available
        while (start < remaining.length) {
            val end = Math.min(start + WIDTH, remaining.length)
            sb.append(spaces(prefix.length))
            sb.append(remaining.substring(start, end)).append('\n')
            start = end
        }
    }

    private fun appendWrappedLine(sb: StringBuilder, value: String?) {
        val clean = safe(value)
        if (clean.length <= WIDTH) {
            sb.append(clean).append('\n')
            return
        }

        var start = 0
        while (start < clean.length) {
            val end = Math.min(start + WIDTH, clean.length)
            sb.append(clean.substring(start, end)).append('\n')
            start += WIDTH
        }
    }

    private fun safe(value: String?): String = value?.trim() ?: ""

    private fun spaces(count: Int): String = if (count <= 0) "" else " ".repeat(count)

    private fun repeat(c: Char, count: Int): String =
        if (count <= 0) "" else c.toString().repeat(count)

    private fun divider(): String = repeat('-', WIDTH)

    private fun doubleDivider(): String = repeat('=', WIDTH)

    private fun center(value: String?): String {
        val clean = safe(value)
        if (clean.length >= WIDTH) return clean.substring(0, WIDTH)

        val totalPadding = WIDTH - clean.length
        val left = totalPadding / 2
        val right = totalPadding - left

        return spaces(left) + clean + spaces(right)
    }

    private fun padRight(value: String?, width: Int): String {
        val clean = safe(value)
        if (clean.length >= width) return clean.substring(0, width)
        return clean + spaces(width - clean.length)
    }

    private fun padLeft(value: String?, width: Int): String {
        val clean = safe(value)
        if (clean.length >= width) return clean.substring(clean.length - width)
        return spaces(width - clean.length) + clean
    }

    private fun currency(value: Long): String = CurrencyUtils.formatRp(value.toDouble())

    private fun currency(value: Double): String = CurrencyUtils.formatRp(Math.round(value).toDouble())

    private fun plainCurrency(value: Long): String = CurrencyUtils.formatPlain(value.toDouble())

    private fun plainCurrency(value: Double): String = CurrencyUtils.formatPlain(value)

    private fun unitPrice(value: Double): String = plainCurrency(value)

    private fun quantity(value: Double): String {
        if (value == value.toLong().toDouble()) return value.toLong().toString()
        return String.format(Locale.US, "%.2f", value)
            .replace(Regex("0+$"), "")
            .replace(Regex("\\.$"), "")
    }

    private fun labelAmount(label: String, amount: String): String {
        val labelWidth = WIDTH - AMOUNT_WIDTH
        return padRight(label, labelWidth) + padLeft(amount, AMOUNT_WIDTH)
    }

    private fun footerText(): Array<String> {
        var context: Context? = null
        try {
            context = PosApplication.getAppContext()
        } catch (ignored: Exception) {
            // Not running under the application (e.g. a unit test): fall back to the default.
        }
        return ReceiptLanguage.footer(context)
    }
}
