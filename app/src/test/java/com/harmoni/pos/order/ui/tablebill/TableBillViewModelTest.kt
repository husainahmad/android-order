package com.harmoni.pos.order.ui.tablebill

import androidx.lifecycle.SavedStateHandle
import com.google.gson.Gson
import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.model.TableIdentity
import com.harmoni.pos.order.data.model.TableOrdersResponse
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import com.harmoni.pos.order.ui.FakeReceiptFormatter
import com.harmoni.pos.order.ui.FakeReceiptPrinter
import com.harmoni.pos.order.ui.FakeStringResolver
import com.harmoni.pos.order.ui.login.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TableBillViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun payingAllOrdersClearsTable() = runTest {
        val tableRepository = FakeTableRepository()
        val orderRepository = FakeOrderRepository(
            tableOrders = tableOrders(paid = 2, unpaid = 0),
            paymentResult = Result.success(tableOrders(paid = 2, unpaid = 0).orders),
        )
        val viewModel = viewModel(tableRepository, orderRepository)
        advanceUntilIdle()

        viewModel.payOrders(1)
        advanceUntilIdle()

        assertEquals(listOf(DiningTable.STATUS_AVAILABLE), tableRepository.statusUpdates)
        assertEquals(1L, viewModel.state.value.paidEvent)
    }

    @Test
    fun payingMergedGroupClearsMasterAndMembers() = runTest {
        val tableRepository = FakeTableRepository()
        val orderRepository = FakeOrderRepository(
            tableOrders = mergedTableOrders(),
            paymentResult = Result.success(tableOrders(paid = 1, unpaid = 0).orders),
        )
        val viewModel = viewModel(tableRepository, orderRepository)
        advanceUntilIdle()

        viewModel.payOrders(1)
        advanceUntilIdle()

        assertEquals(2, tableRepository.statusUpdates.size)
        assertTrue(tableRepository.statusUpdates.all { it == DiningTable.STATUS_AVAILABLE })
    }

    @Test
    fun partialPaymentKeepsTableOccupied() = runTest {        val tableRepository = FakeTableRepository()
        val orderRepository = FakeOrderRepository(
            tableOrders = tableOrders(paid = 0, unpaid = 2),
            paymentResult = Result.success(tableOrders(paid = 1, unpaid = 1).orders),
        )
        val viewModel = viewModel(tableRepository, orderRepository)
        advanceUntilIdle()

        viewModel.payOrders(1, setOf(1))
        advanceUntilIdle()

        assertTrue(tableRepository.statusUpdates.isEmpty())
        assertEquals(0L, viewModel.state.value.paidEvent)
    }

    private fun viewModel(
        tableRepository: TableRepository,
        orderRepository: OrderRepository,
    ): TableBillViewModel = TableBillViewModel(
        tableRepository,
        orderRepository,
        FakeReceiptPrinter(),
        FakeReceiptFormatter(),
        FakeStringResolver(),
        SavedStateHandle(mapOf(TableIdentity.ARG to TABLE_ID)),
    )

    private class FakeTableRepository : TableRepository {

        val statusUpdates = mutableListOf<String>()

        override suspend fun loadFloors(storeId: Int): Result<List<DiningFloor>> =
            Result.success(emptyList())

        override suspend fun loadTables(storeId: Int): Result<List<DiningTable>> =
            Result.success(emptyList())

        override suspend fun loadTable(tableId: Int): Result<DiningTable> =
            Result.success(table())

        override suspend fun updateTableStatus(
            tableId: Int,
            status: String,
            guestCount: Int?,
            reason: String?,
        ): Result<DiningTable> {
            statusUpdates += status
            return Result.success(table(status = status))
        }
    }

    private class FakeOrderRepository(
        private val tableOrders: TableOrdersResponse,
        private val paymentResult: Result<List<com.harmoni.pos.order.data.model.Order>>,
    ) : OrderRepository {

        override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun voidOrder(id: Int): Result<Unit> = Result.success(Unit)

        override suspend fun loadTableOrders(tableNumber: String): Result<TableOrdersResponse> =
            Result.success(tableOrders)

        override suspend fun payTableOrders(
            request: com.harmoni.pos.order.data.model.TablePaymentRequest,
        ): Result<List<com.harmoni.pos.order.data.model.Order>> = paymentResult
    }

    private companion object {
        const val TABLE_ID = 5

        fun table(status: String = DiningTable.STATUS_OCCUPIED): DiningTable = Gson().fromJson(
            """
            {
              "id": $TABLE_ID,
              "name": "T1",
              "status": "$status",
              "capacity": 4,
              "guestCount": 2
            }
            """.trimIndent(),
            DiningTable::class.java,
        )

        fun tableOrders(paid: Int, unpaid: Int): TableOrdersResponse {
            val orders = buildList {
                repeat(paid) { index -> add(orderJson(index + 1, "PAID")) }
                repeat(unpaid) { index -> add(orderJson(paid + index + 1, "CONFIRMED")) }
            }
            return Gson().fromJson(
                """
                {
                  "orders": [${orders.joinToString(",")}],
                  "runningTotal": 0.0
                }
                """.trimIndent(),
                TableOrdersResponse::class.java,
            )
        }

        fun mergedTableOrders(): TableOrdersResponse = Gson().fromJson(
            """
            {
              "orders": [${orderJson(1, "CONFIRMED")}],
              "runningTotal": 10000.0,
              "masterTableNumber": "$TABLE_ID",
              "memberTableNumbers": ["2"]
            }
            """.trimIndent(),
            TableOrdersResponse::class.java,
        )

        fun orderJson(id: Int, status: String): String =
            """{"id":$id,"orderNo":"ORD$id","status":"$status","grandTotal":10000.0}"""
    }
}
