package com.harmoni.pos.order.core.printer

import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.Settlement

/**
 * Turns domain data into ESC/POS receipt text. Kept separate from the printer so
 * receipts can be previewed, tested and reused without touching the device layer.
 */
interface ReceiptFormatter {

    fun orderReceipt(order: Order): String

    fun orderKitchen(order: Order): String

    fun orderKitchenTickets(order: Order): List<String>

    fun cartKitchen(items: List<CartItem>, customer: String): String

    fun tableReceipt(
        table: String?,
        orders: List<Order>,
        subtotal: Double,
        serviceCharge: Double,
        tax: Double,
        total: Double,
        customer: String,
        paymentName: String,
    ): String

    fun settlement(settlement: Settlement): String
}
