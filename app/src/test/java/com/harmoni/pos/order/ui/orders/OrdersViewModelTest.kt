package com.harmoni.pos.order.ui.orders

import com.google.gson.Gson
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.ui.FakeReceiptFormatter
import com.harmoni.pos.order.ui.FakeReceiptPrinter
import com.harmoni.pos.order.ui.login.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrdersViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loadOrdersPopulatesState() = runTest {
        val repository = FakeOrderRepository(
            pageResults = mutableListOf(
                Result.success(
                    page(
                        orders = listOf(order(1, "PAID"), order(2, "CONFIRMED")),
                        next = 2,
                        hasMore = true,
                    ),
                ),
            ),
        )
        val viewModel = OrdersViewModel(repository, FakeReceiptPrinter(), FakeReceiptFormatter())

        viewModel.loadOrders()
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.orders.size)
        assertEquals(2, viewModel.state.value.visibleOrders.size)
        assertTrue(viewModel.state.value.hasMore)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun filterLimitsVisibleOrders() = runTest {
        val repository = FakeOrderRepository(
            pageResults = mutableListOf(
                Result.success(
                    page(
                        orders = listOf(
                            order(1, "PAID"),
                            order(2, "CONFIRMED"),
                            order(3, "VOID"),
                        ),
                        next = null,
                        hasMore = false,
                    ),
                ),
            ),
        )
        val viewModel = OrdersViewModel(repository, FakeReceiptPrinter(), FakeReceiptFormatter())

        viewModel.loadOrders()
        advanceUntilIdle()

        viewModel.setFilter(OrderFilter.PAID)
        assertEquals(1, viewModel.state.value.visibleOrders.size)
        assertEquals("ORD1", viewModel.state.value.visibleOrders.first().getOrderNo())

        viewModel.setFilter(OrderFilter.ALL)
        assertEquals(3, viewModel.state.value.visibleOrders.size)
    }

    @Test
    fun loadMoreAppendsAndDeduplicates() = runTest {
        val repository = FakeOrderRepository(
            pageResults = mutableListOf(
                Result.success(
                    page(
                        orders = listOf(order(1, "PAID"), order(2, "PAID")),
                        next = 2,
                        hasMore = true,
                    ),
                ),
                Result.success(
                    page(
                        orders = listOf(order(2, "PAID"), order(3, "PAID")),
                        next = null,
                        hasMore = false,
                    ),
                ),
            ),
        )
        val viewModel = OrdersViewModel(repository, FakeReceiptPrinter(), FakeReceiptFormatter())

        viewModel.loadOrders()
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(3, viewModel.state.value.orders.size)
        assertEquals(listOf(1, 2, 3), viewModel.state.value.orders.map { it.getId() })
        assertFalse(viewModel.state.value.hasMore)
    }

    @Test
    fun settlementSuccessSetsDialogState() = runTest {
        val repository = FakeOrderRepository(settlementResult = Result.success(settlement()))
        val viewModel = OrdersViewModel(repository, FakeReceiptPrinter(), FakeReceiptFormatter())

        viewModel.loadSettlement()
        advanceUntilIdle()

        assertNotNull(viewModel.state.value.settlement)
        assertFalse(viewModel.state.value.isLoadingSettlement)
        assertNull(viewModel.state.value.dialogError)
    }

    @Test
    fun settlementFailureSetsDialogError() = runTest {
        val repository = FakeOrderRepository(
            settlementResult = Result.failure(ApiException(500, "boom")),
        )
        val viewModel = OrdersViewModel(repository, FakeReceiptPrinter(), FakeReceiptFormatter())

        viewModel.loadSettlement()
        advanceUntilIdle()

        assertEquals(
            "Failed to load settlement: HTTP 500",
            viewModel.state.value.dialogError,
        )
        assertNull(viewModel.state.value.settlement)
    }

    @Test
    fun sessionFailureIsSuppressed() = runTest {
        val repository = FakeOrderRepository(
            pageResults = mutableListOf(Result.failure(ApiException(401, "expired"))),
        )
        val viewModel = OrdersViewModel(repository, FakeReceiptPrinter(), FakeReceiptFormatter())

        viewModel.loadOrders()
        advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isLoading)
    }

    private class FakeOrderRepository(
        val pageResults: MutableList<Result<OrderPageResponse>> = mutableListOf(),
        var settlementResult: Result<Settlement> = Result.success(settlement()),
    ) : OrderRepository {

        override suspend fun loadOrdersPage(
            limit: Int,
            beforeId: Int?,
        ): Result<OrderPageResponse> =
            if (pageResults.isNotEmpty()) {
                pageResults.removeAt(0)
            } else {
                Result.failure(ApiException(0, "No page queued"))
            }

        override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
            settlementResult

        override suspend fun voidOrder(id: Int): Result<Unit> = Result.success(Unit)
    }

    private companion object {
        fun order(id: Int, status: String): Order = Gson().fromJson(
            """
            {
              "id": $id,
              "orderNo": "ORD$id",
              "customerName": "",
              "status": "$status",
              "subTotal": 1000.0,
              "discountTotal": 0.0,
              "grandTotal": 1000.0,
              "createdAt": "2026-01-01T00:00:00",
              "storeServiceTypesId": 1
            }
            """.trimIndent(),
            Order::class.java,
        )

        fun page(orders: List<Order>, next: Int?, hasMore: Boolean): OrderPageResponse {
            val ordersJson = orders.joinToString(",") { Gson().toJson(it) }
            val json = """
                {
                  "orders": [$ordersJson],
                  "nextCursor": ${next ?: "null"},
                  "hasMore": $hasMore
                }
            """.trimIndent()
            return Gson().fromJson(json, OrderPageResponse::class.java)
        }

        fun settlement(): Settlement = Gson().fromJson(
            """
            {
              "totalOrders": 3,
              "totalSales": 3000.0,
              "totalDiscounts": 0.0,
              "totalTax": 0.0,
              "totalNetSales": 3000.0,
              "paymentBreakdown": {"CASH": 3000.0}
            }
            """.trimIndent(),
            Settlement::class.java,
        )
    }
}
