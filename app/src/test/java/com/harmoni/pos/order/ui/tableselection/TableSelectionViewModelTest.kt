package com.harmoni.pos.order.ui.tableselection

import com.google.gson.Gson
import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.model.TableLayoutRequest
import com.harmoni.pos.order.data.model.TableMergeGroup
import com.harmoni.pos.order.data.model.TableOrdersResponse
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import com.harmoni.pos.order.ui.FakeTokenStore
import com.harmoni.pos.order.ui.error.AppErrorEffect
import com.harmoni.pos.order.ui.error.AppErrorHandler
import com.harmoni.pos.order.ui.login.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TableSelectionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun seatTable_sendsOccupiedWithGuestCount() = runTest {
        val repository = FakeTableRepository()
        val viewModel = TableSelectionViewModel(repository, EmptyOrderRepository(), FakeTokenStore(), AppErrorHandler())

        viewModel.seatTable(7, 4)
        advanceUntilIdle()

        val update = repository.updates.single()
        assertEquals(7, update.tableId)
        assertEquals(DiningTable.STATUS_OCCUPIED, update.status)
        assertEquals(4, update.guestCount)
        assertFalse(viewModel.state.value.isUpdatingStatus)
        assertEquals(1L, viewModel.state.value.statusEvent)
        assertNull(viewModel.state.value.statusEventMessage)
    }

    @Test
    fun failedStatusUpdateShowsGlobalSnackbar() = runTest {
        val repository = FakeTableRepository(
            updateResult = Result.failure(ApiException(400, "cannot change table status")),
        )
        val handler = AppErrorHandler()
        val effects = mutableListOf<AppErrorEffect>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            handler.effects.toList(effects)
        }
        val viewModel = TableSelectionViewModel(
            repository,
            EmptyOrderRepository(),
            FakeTokenStore(),
            handler,
        )

        viewModel.markBillRequested(3)
        advanceUntilIdle()
        runCurrent()

        assertEquals(0L, viewModel.state.value.statusEvent)
        assertNull(viewModel.state.value.statusEventMessage)
        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.isUpdatingStatus)
        val snackbar = effects.single() as AppErrorEffect.ShowSnackbar
        assertEquals("cannot change table status", snackbar.error.userMessage)
        job.cancelAndJoin()
    }

    @Test
    fun refreshClearsCustomerWhenPaidTableBecomesAvailable() = runTest {
        val tableRepository = FakeTableRepository(
            floors = listOf(floor()),
            tables = listOf(table(DiningTable.STATUS_OCCUPIED)),
        )
        val orderRepository = RunningTotalOrderRepository(runningTotal = 100.0)
        val viewModel = TableSelectionViewModel(
            tableRepository,
            orderRepository,
            FakeTokenStore(storeIdValue = 1),
            AppErrorHandler(),
        )
        advanceUntilIdle()

        viewModel.selectTable(TABLE_ID)
        viewModel.setCustomer("Alice")
        assertEquals("Alice", viewModel.state.value.selectedCustomerName)

        orderRepository.runningTotal = 0.0
        tableRepository.tables = listOf(table(DiningTable.STATUS_AVAILABLE))
        viewModel.refresh()
        advanceUntilIdle()

        assertNull(viewModel.state.value.customersByTableId[TABLE_ID])
        assertEquals("", viewModel.state.value.selectedCustomerName)
    }

    @Test
    fun clearingTableRemovesItsCustomer() = runTest {        val tableRepository = FakeTableRepository(
            updateResult = Result.success(table(DiningTable.STATUS_AVAILABLE)),
            floors = listOf(floor()),
            tables = listOf(table(DiningTable.STATUS_OCCUPIED)),
        )
        val viewModel = TableSelectionViewModel(
            tableRepository,
            EmptyOrderRepository(),
            FakeTokenStore(storeIdValue = 1),
            AppErrorHandler(),
        )
        advanceUntilIdle()

        viewModel.selectTable(TABLE_ID)
        viewModel.setCustomer("Bob")

        viewModel.clearTable(TABLE_ID)
        advanceUntilIdle()

        assertNull(viewModel.state.value.customersByTableId[TABLE_ID])
    }

    @Test
    fun movingAndResizingClampsWithinCanvas() = runTest {
        val tableRepository = FakeTableRepository(
            tables = listOf(table(DiningTable.STATUS_OCCUPIED)),
        )
        val viewModel = TableSelectionViewModel(
            tableRepository,
            EmptyOrderRepository(),
            FakeTokenStore(storeIdValue = 1),
            AppErrorHandler(),
        )
        advanceUntilIdle()

        viewModel.moveTable(TABLE_ID, posX = 95, posY = 95)
        var table = viewModel.state.value.tables.first { it.id == TABLE_ID }
        assertEquals(88, table.posX ?: -1)
        assertEquals(88, table.posY ?: -1)

        viewModel.resizeTable(TABLE_ID, width = 2, height = 200)
        table = viewModel.state.value.tables.first { it.id == TABLE_ID }
        assertEquals(5, table.width ?: -1)
        assertEquals(12, table.height ?: -1)
    }

    @Test
    fun savingLayoutSendsPercentagesToRepository() = runTest {
        val tableRepository = FakeTableRepository(
            tables = listOf(table(DiningTable.STATUS_OCCUPIED)),
        )
        val viewModel = TableSelectionViewModel(
            tableRepository,
            EmptyOrderRepository(),
            FakeTokenStore(storeIdValue = 1),
            AppErrorHandler(),
        )
        advanceUntilIdle()

        viewModel.moveTable(TABLE_ID, posX = 20, posY = 30)
        viewModel.resizeTable(TABLE_ID, width = 25, height = 15)
        viewModel.saveTableLayout(TABLE_ID)
        advanceUntilIdle()

        val request = tableRepository.layoutUpdates.single()
        assertEquals(20, request.posX ?: -1)
        assertEquals(30, request.posY ?: -1)
        assertEquals(25, request.width ?: -1)
        assertEquals(15, request.height ?: -1)
    }

    @Test
    fun mergingTablesLoadsGroupAndUpdatesTargetStatus() = runTest {
        val tableRepository = FakeTableRepository(
            floors = listOf(floor()),
            tables = listOf(
                table(7, DiningTable.STATUS_OCCUPIED),
                table(8, DiningTable.STATUS_OCCUPIED),
            ),
        )
        val orderRepository = MergeOrderRepository()
        val viewModel = TableSelectionViewModel(
            tableRepository,
            orderRepository,
            FakeTokenStore(storeIdValue = 1),
            AppErrorHandler(),
        )
        advanceUntilIdle()

        viewModel.mergeTables(7, 8)
        advanceUntilIdle()

        assertEquals("7" to "8", orderRepository.merged)
        assertEquals(1, viewModel.state.value.mergeGroups.size)
        assertEquals(8, viewModel.state.value.mergeGroups.first().masterTableNumber.toInt())
        assertTrue(tableRepository.updates.any { it.tableId == 8 })
    }

    @Test
    fun unmergingTableClearsGroup() = runTest {
        val tableRepository = FakeTableRepository(
            floors = listOf(floor()),
            tables = listOf(
                table(7, DiningTable.STATUS_OCCUPIED),
                table(8, DiningTable.STATUS_OCCUPIED),
            ),
        )
        val orderRepository = MergeOrderRepository().apply {
            groups = listOf(group(8, 7))
        }
        val viewModel = TableSelectionViewModel(
            tableRepository,
            orderRepository,
            FakeTokenStore(storeIdValue = 1),
            AppErrorHandler(),
        )
        advanceUntilIdle()

        viewModel.unmergeTable(8)
        advanceUntilIdle()

        assertEquals("8", orderRepository.unmerged)
        assertTrue(viewModel.state.value.mergeGroups.isEmpty())
    }

    @Test
    fun layoutSaveFailureShowsSnackbarNotInlineBanner() = runTest {
        val tableRepository = FakeTableRepository(
            layoutResult = Result.failure(ApiException(500, "boom")),
            tables = listOf(table(DiningTable.STATUS_OCCUPIED)),
        )
        val handler = AppErrorHandler()
        val effects = mutableListOf<AppErrorEffect>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            handler.effects.toList(effects)
        }
        val viewModel = TableSelectionViewModel(
            tableRepository,
            EmptyOrderRepository(),
            FakeTokenStore(storeIdValue = 1),
            handler,
        )
        advanceUntilIdle()

        viewModel.saveTableLayout(TABLE_ID)
        advanceUntilIdle()
        runCurrent()

        assertNull(viewModel.state.value.error)
        assertFalse(viewModel.state.value.savingLayout)
        val snackbar = effects.single() as AppErrorEffect.ShowSnackbar
        assertEquals(500, snackbar.error.httpStatus)
        job.cancelAndJoin()
    }

    private data class Update(
        val tableId: Int,
        val status: String,
        val guestCount: Int?,
        val reason: String?,
    )

    private class FakeTableRepository(
        private val updateResult: Result<DiningTable> = Result.success(DiningTable()),
        private val layoutResult: Result<Unit> = Result.success(Unit),
        private val floors: List<DiningFloor> = emptyList(),
        var tables: List<DiningTable> = emptyList(),
    ) : TableRepository {

        val updates = mutableListOf<Update>()
        val layoutUpdates = mutableListOf<TableLayoutRequest>()

        override suspend fun loadFloors(storeId: Int): Result<List<DiningFloor>> =
            Result.success(floors)

        override suspend fun loadTables(storeId: Int): Result<List<DiningTable>> =
            Result.success(tables)

        override suspend fun loadTable(tableId: Int): Result<DiningTable> =
            Result.success(DiningTable())

        override suspend fun updateTableStatus(
            tableId: Int,
            status: String,
            guestCount: Int?,
            reason: String?,
        ): Result<DiningTable> {
            updates += Update(tableId, status, guestCount, reason)
            return updateResult
        }

        override suspend fun updateTableLayouts(layouts: List<TableLayoutRequest>): Result<Unit> {
            layoutUpdates += layouts
            return layoutResult
        }
    }

    private class RunningTotalOrderRepository(
        var runningTotal: Double = 0.0,
    ) : OrderRepository {

        override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun voidOrder(id: Int): Result<Unit> = Result.success(Unit)

        override suspend fun loadTableOrders(tableNumber: String): Result<TableOrdersResponse> =
            Result.success(
                Gson().fromJson(
                    """{"orders":[],"runningTotal":$runningTotal}""",
                    TableOrdersResponse::class.java,
                ),
            )
    }

    private class EmptyOrderRepository : OrderRepository {

        override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun voidOrder(id: Int): Result<Unit> = Result.success(Unit)
    }

    private class MergeOrderRepository : OrderRepository {
        var groups: List<TableMergeGroup> = emptyList()
        var merged: Pair<String, String>? = null
        var unmerged: String? = null

        override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun voidOrder(id: Int): Result<Unit> = Result.success(Unit)

        override suspend fun mergeTables(
            sourceTableNumber: String,
            targetTableNumber: String,
        ): Result<TableMergeGroup> {
            merged = sourceTableNumber to targetTableNumber
            val group = group(targetTableNumber.toInt(), sourceTableNumber.toInt())
            groups = listOf(group)
            return Result.success(group)
        }

        override suspend fun unmergeTable(tableNumber: String): Result<TableMergeGroup> {
            unmerged = tableNumber
            groups = emptyList()
            return Result.success(group(tableNumber.toInt()))
        }

        override suspend fun loadMergeGroups(): Result<List<TableMergeGroup>> =
            Result.success(groups)
    }

    private companion object {
        const val TABLE_ID = 7

        fun floor(): DiningFloor = Gson().fromJson(
            """{"id":1,"name":"Main"}""",
            DiningFloor::class.java,
        )

        fun group(master: Int, vararg members: Int): TableMergeGroup {
            val memberJson = members.joinToString(",") { "\"$it\"" }
            return Gson().fromJson(
                """{"masterTableNumber":"$master","memberTableNumbers":[$memberJson]}""",
                TableMergeGroup::class.java,
            )
        }

        fun table(status: String): DiningTable = Gson().fromJson(
            """{"id":$TABLE_ID,"name":"T1","status":"$status","capacity":4,"floorId":1,"guestCount":2}""",
            DiningTable::class.java,
        )

        fun table(id: Int, status: String): DiningTable = Gson().fromJson(
            """{"id":$id,"name":"T$id","status":"$status","capacity":4,"floorId":1,"guestCount":2}""",
            DiningTable::class.java,
        )
    }
}
