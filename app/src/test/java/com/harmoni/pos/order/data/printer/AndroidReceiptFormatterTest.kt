package com.harmoni.pos.order.data.printer

import com.google.gson.Gson
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Settlement
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidReceiptFormatterTest {

    private val formatter = AndroidReceiptFormatter()

    @Test
    fun cartKitchenIncludesProductSkuAndCustomer() {
        val text = formatter.cartKitchen(
            items = listOf(
                CartItem(1, "Kopi Susu", 1, 11, "Regular", 18_000.0, 2),
            ),
            customer = "Ana",
        )

        assertTrue(text.contains("Cust : Ana"))
        assertTrue(text.contains("Kopi Susu"))
        assertTrue(text.contains("Regular x 2"))
    }

    @Test
    fun settlementIncludesTotalsAndPaymentBreakdown() {
        val settlement = Gson().fromJson(
            """
            {
              "totalOrders": 4,
              "totalSales": 100000.0,
              "totalDiscounts": 5000.0,
              "totalTax": 10000.0,
              "totalNetSales": 105000.0,
              "paymentBreakdown": {"CASH": 60000.0, "QR": 40000.0}
            }
            """,
            Settlement::class.java,
        )

        val text = formatter.settlement(settlement)

        assertTrue(text.contains("SETTLEMENT REPORT"))
        assertTrue(text.contains("Total Orders : 4"))
        assertTrue(text.contains("CASH"))
        assertTrue(text.contains("QR"))
    }
}
