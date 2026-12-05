package com.harmoni.pos.order.domain.usecase

import com.google.gson.Gson
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.OrderRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderUseCasesTest {

    private val buildDetails = BuildOrderDetailsUseCase()
    private val buildRequest = BuildOrderRequestUseCase(buildDetails)
    private val calculateTotals = CalculateCartTotalsUseCase()

    @Test
    fun totalsSubtractDiscountAndClampAtZero() {
        val items = listOf(
            cartItem(productId = 1, skuId = 11, price = 10_000.0, quantity = 2),
            cartItem(productId = 2, skuId = 21, price = 5_000.0, quantity = 1),
        )

        val totals = calculateTotals(items, 5_000.0)

        assertEquals(25_000.0, totals.subtotal, 0.001)
        assertEquals(5_000.0, totals.discountValue, 0.001)
        assertEquals(20_000.0, totals.total, 0.001)

        val overDiscounted = calculateTotals(items, 99_000.0)
        assertEquals(0.0, overDiscounted.total, 0.001)
    }

    @Test
    fun detailsGroupByProductAndRemark() {
        val items = listOf(
            cartItem(productId = 1, skuId = 11, price = 10_000.0, remark = null),
            cartItem(productId = 1, skuId = 12, price = 12_000.0, remark = "no sugar"),
            cartItem(productId = 1, skuId = 13, price = 11_000.0, remark = null),
        )

        val details = buildDetails(items)

        assertEquals(2, details.size)
        val plain = details.first { it.remark.isNullOrEmpty() }
        assertEquals(2, plain.orderDetailSkus.size)
        val noted = details.first { it.remark == "no sugar" }
        assertEquals(1, noted.orderDetailSkus.size)
        assertEquals("12", noted.orderDetailSkus[0].skuId.toString())
    }

    @Test
    fun requestMapsLinkedCustomerAndFields() {
        val customer = Gson().fromJson(
            """{"id":7,"name":"Ana","phone":"0812"}""",
            Customer::class.java,
        )

        val request = buildRequest(
            items = listOf(cartItem(productId = 1, skuId = 11, price = 10_000.0)),
            customerName = "Ana",
            discount = "1000",
            remark = "table note",
            orderType = 1,
            linkedCustomer = customer,
        )

        assertEquals("Ana", request.customerName)
        assertEquals(7, request.customerId)
        assertEquals("0812", request.customerPhone)
        assertEquals("1000", request.discount)
        assertEquals("table note", request.remark)
        assertEquals(1, request.storeServiceTypesId)
        assertTrue(request.orderDetails.size == 1)
    }

    @Test
    fun requestWithoutLinkedCustomerUsesNoCustomerId() {
        val request = buildRequest(
            items = listOf(cartItem(productId = 1, skuId = 11, price = 10_000.0)),
            customerName = "",
            discount = "0",
            remark = "",
            orderType = 1,
            linkedCustomer = null,
        )

        assertEquals(OrderRequest.NO_CUSTOMER_ID, request.customerId)
        assertEquals("", request.customerPhone)
    }

    private fun cartItem(
        productId: Int,
        skuId: Int,
        price: Double,
        quantity: Int = 1,
        remark: String? = null,
    ): CartItem = CartItem(
        productId,
        "Product $productId",
        1,
        skuId,
        "SKU $skuId",
        price,
        quantity,
        emptyList(),
        remark,
    )
}
