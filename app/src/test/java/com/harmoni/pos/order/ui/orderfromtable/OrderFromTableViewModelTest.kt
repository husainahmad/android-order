package com.harmoni.pos.order.ui.orderfromtable

import androidx.lifecycle.SavedStateHandle
import com.google.gson.Gson
import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.data.model.TableIdentity
import com.harmoni.pos.order.data.model.TableOrdersResponse
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import com.harmoni.pos.order.domain.usecase.BuildOrderDetailsUseCase
import com.harmoni.pos.order.domain.usecase.LoadProductCustomizationsUseCase
import com.harmoni.pos.order.domain.usecase.SendTableOrderUseCase
import com.harmoni.pos.order.ui.FakeMenuRepository
import com.harmoni.pos.order.ui.FakeStringResolver
import com.harmoni.pos.order.ui.login.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderFromTableViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun sendingFirstOrderOccupiesAvailableTableWithGuestCount() = runTest {
        val tableRepository = FakeTableRepository(
            initialTable = diningTable(status = DiningTable.STATUS_AVAILABLE, guestCount = 3),
        )
        val orderRepository = FakeOrderRepository(createdOrder = order())
        val viewModel = OrderFromTableViewModel(
            SavedStateHandle(mapOf(TableIdentity.ARG to TABLE_ID)),
            tableRepository,
            orderRepository,
            SendTableOrderUseCase(orderRepository, tableRepository, BuildOrderDetailsUseCase()),
            LoadProductCustomizationsUseCase(FakeMenuRepository()),
            FakeStringResolver(),
        )
        advanceUntilIdle()

        viewModel.addToCart(product(), sku())
        viewModel.sendToKitchen()
        advanceUntilIdle()

        val update = tableRepository.updates.single()
        assertEquals(TABLE_ID, update.tableId)
        assertEquals(DiningTable.STATUS_OCCUPIED, update.status)
        assertEquals(3, update.guestCount)
    }

    private data class Update(val tableId: Int, val status: String, val guestCount: Int?)

    private class FakeTableRepository(private val initialTable: DiningTable) : TableRepository {

        val updates = mutableListOf<Update>()

        override suspend fun loadFloors(storeId: Int): Result<List<DiningFloor>> =
            Result.success(emptyList())

        override suspend fun loadTables(storeId: Int): Result<List<DiningTable>> =
            Result.success(listOf(initialTable))

        override suspend fun loadTable(tableId: Int): Result<DiningTable> =
            Result.success(initialTable)

        override suspend fun updateTableStatus(
            tableId: Int,
            status: String,
            guestCount: Int?,
            reason: String?,
        ): Result<DiningTable> {
            updates += Update(tableId, status, guestCount)
            return Result.success(diningTable(status = status, guestCount = guestCount ?: 0))
        }
    }

    private class FakeOrderRepository(private val createdOrder: Order) : OrderRepository {

        override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun voidOrder(id: Int): Result<Unit> = Result.success(Unit)

        override suspend fun loadTableOrders(tableNumber: String): Result<TableOrdersResponse> =
            Result.success(Gson().fromJson("""{"orders":[],"runningTotal":0.0}""", TableOrdersResponse::class.java))

        override suspend fun createOrder(request: OrderRequest, idempotencyKey: String): Result<Order> =
            Result.success(createdOrder)
    }

    private companion object {
        const val TABLE_ID = 5


        fun diningTable(status: String, guestCount: Int): DiningTable = Gson().fromJson(
            """
            {
              "id": $TABLE_ID,
              "name": "T1",
              "status": "$status",
              "capacity": 4,
              "guestCount": $guestCount
            }
            """.trimIndent(),
            DiningTable::class.java,
        )

        fun order(): Order = Gson().fromJson(
            """{"id":99,"orderNo":"ORD99","status":"CONFIRMED","grandTotal":17000.0}""",
            Order::class.java,
        )

        fun product(): Product = Gson().fromJson(
            """{"id":1,"name":"Kopi","categoryId":1}""",
            Product::class.java,
        )

        fun sku(): Sku = Gson().fromJson(
            """{"id":11,"name":"Regular","tierPrice":{"price":17000.0}}""",
            Sku::class.java,
        )
    }
}
