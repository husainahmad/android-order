package com.harmoni.pos.order.data.printer

import com.harmoni.pos.order.core.printer.ReceiptFormatter
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.PrintUtils
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidReceiptFormatter @Inject constructor() : ReceiptFormatter {

    override fun orderReceipt(order: Order): String = PrintUtils.buildReceiptText(order)

    override fun orderKitchen(order: Order): String = PrintUtils.buildKitchenText(order)

    override fun orderKitchenTickets(order: Order): List<String> =
        PrintUtils.buildKitchenTexts(order)

    override fun cartKitchen(items: List<CartItem>, customer: String): String {
        val builder = StringBuilder()
        builder.append("KOPI HARMONI - KP\n")
        builder.append("----------------------------\n")
        builder.append("Cust : ").append(customer).append("\n\n")
        items.groupBy { it.productId }.values.forEach { group ->
            builder.append(group.first().productName).append("\n")
            group.forEach { item ->
                builder.append("  ").append(item.skuName).append(" x ")
                    .append(item.quantity).append("\n")
                if (item.customizationSummary.isNotEmpty()) {
                    builder.append("    - ").append(item.customizationSummary).append("\n")
                }
            }
        }
        builder.append("----------------------------\n")
        return builder.toString()
    }

    override fun tableReceipt(
        table: String?,
        orders: List<Order>,
        subtotal: Double,
        serviceCharge: Double,
        tax: Double,
        total: Double,
        customer: String,
        paymentName: String,
    ): String = PrintUtils.buildTableReceiptText(
        table.orEmpty(),
        orders,
        subtotal,
        serviceCharge,
        tax,
        total,
        customer,
        paymentName,
    )

    override fun settlement(settlement: Settlement): String = buildString {
        append("== SETTLEMENT REPORT ==")
        append("\nTotal Orders : ").append(settlement.totalOrders)
        append("\nTotal Sales : ").append(CurrencyUtils.formatRp2(settlement.totalSales))
        append("\nTotal Discounts : ")
            .append(CurrencyUtils.formatRp2(settlement.getTotalDiscounts()))
        append("\nTotal Tax : ").append(CurrencyUtils.formatRp2(settlement.totalTax))
        append("\nTotal Net Sales : ")
            .append(CurrencyUtils.formatRp2(settlement.totalNetSales))
        append("\n\nPayment Breakdown:")
        settlement.paymentBreakdown?.forEach { (method, amount) ->
            append("\n").append(method).append(" : ")
                .append(CurrencyUtils.formatRp2(amount))
        }
    }
}
