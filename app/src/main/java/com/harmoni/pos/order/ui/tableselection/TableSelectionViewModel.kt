package com.harmoni.pos.order.ui.tableselection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.TableLayoutRequest
import com.harmoni.pos.order.data.model.TableMergeGroup
import com.harmoni.pos.order.data.repository.ApiErrorMapper
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.core.storage.TokenStore
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import com.harmoni.pos.order.ui.error.AppErrorHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TableSelectionUiState(
    val tables: List<DiningTable> = emptyList(),
    val floors: List<DiningFloor> = emptyList(),
    val orderTotalsByTableId: Map<Int, Double> = emptyMap(),
    val customersByTableId: Map<Int, String> = emptyMap(),
    val selectedFloorId: Int? = null,
    val selectedTableId: Int? = null,
    val isLoading: Boolean = false,
    val isUpdatingStatus: Boolean = false,
    val layoutEditMode: Boolean = false,
    val savingLayout: Boolean = false,
    val mergeGroups: List<TableMergeGroup> = emptyList(),
    val merging: Boolean = false,
    val mergeEvent: Long = 0L,
    val mergeEventMessage: String? = null,
    val statusEvent: Long = 0L,
    val statusEventMessage: String? = null,
    val error: String? = null,
) {
    val selectedFloor: DiningFloor?
        get() = floors.firstOrNull { it.id == selectedFloorId }

    val selectedCustomerName: String
        get() = selectedTableId?.let { customersByTableId[it] }.orEmpty()

    val visibleTables: List<DiningTable>
        get() {
            val floor = selectedFloor ?: return emptyList()
            return tables.filter { it.belongsTo(floor) }
        }

    fun groupFor(tableId: Int): TableMergeGroup? {
        val key = tableId.toString()
        return mergeGroups.firstOrNull { group ->
            group.masterTableNumber == key || group.memberTableNumbers.contains(key)
        }
    }

    fun isMergedMember(tableId: Int): Boolean {
        val key = tableId.toString()
        return groupFor(tableId)?.memberTableNumbers?.contains(key) == true
    }

    fun masterTableId(tableId: Int): Int =
        groupFor(tableId)?.masterTableNumber?.toIntOrNull() ?: tableId
}

private fun DiningTable.belongsTo(floor: DiningFloor): Boolean {
    val nested = this.floor
    if (nested != null && nested.id > 0 && floor.id > 0) return nested.id == floor.id
    val id = floorId
    if (id != null && id > 0 && floor.id > 0) return id == floor.id
    val name = floorName.ifBlank { nested?.name.orEmpty() }
    if (name.isNotBlank() && floor.name.isNotBlank()) return name == floor.name
    return floor.name.isNotBlank() && zone == floor.name
}

@HiltViewModel
class TableSelectionViewModel @Inject constructor(
    private val tableRepository: TableRepository,
    private val orderRepository: OrderRepository,
    private val tokenStore: TokenStore,
    private val appErrorHandler: AppErrorHandler,
) : ViewModel() {

    private val _state = MutableStateFlow(TableSelectionUiState())
    val state: StateFlow<TableSelectionUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_state.value.isLoading) return
        val storeId = tokenStore.storeId()
        if (storeId <= 0) {
            _state.update { it.copy(error = "Store not found") }
            return
        }

        val previousTables = _state.value.tables
        val previousTotals = _state.value.orderTotalsByTableId
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val floorsResult = tableRepository.loadFloors(storeId)
            val floors = floorsResult.getOrNull()
            if (floors == null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = floorsResult.exceptionOrNull().toUserMessage(
                            "Failed to load floors",
                            silentAuth = false,
                        ) ?: "Failed to load floors",
                    )
                }
                return@launch
            }

            val tablesResult = tableRepository.loadTables(storeId)
            val tables = tablesResult.getOrNull()
            if (tables == null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = tablesResult.exceptionOrNull().toUserMessage(
                            "Failed to load tables",
                            silentAuth = false,
                        ) ?: "Failed to load tables",
                    )
                }
                return@launch
            }

            val orderTotals = coroutineScope {
                tables.map { table ->
                    async { table.id to loadRunningTotal(table.id) }
                }.associate { it.await() }
            }
            val mergeGroups = orderRepository.loadMergeGroups().getOrNull()
                ?: _state.value.mergeGroups

            _state.update { current ->
                val selectedFloorId = current.selectedFloorId
                    ?.takeIf { id -> floors.any { floor -> floor.id == id } }
                    ?: floors.firstOrNull()?.id
                val floor = floors.firstOrNull { it.id == selectedFloorId }
                val selectedTableId = current.selectedTableId?.takeIf { id ->
                    val table = tables.firstOrNull { it.id == id } ?: return@takeIf false
                    floor != null && table.belongsTo(floor)
                }
                val clearedTableIds = tables
                    .filter { table ->
                        table.isAvailable() && (
                            (previousTotals[table.id] ?: 0.0) > 0.0 ||
                                previousTables.any { previous ->
                                    previous.id == table.id && previous.isOccupied()
                                }
                            )
                    }
                    .map { it.id }
                    .toSet()
                val tableIds = tables.map { table -> table.id }.toSet()
                val customersByTableId = current.customersByTableId.filterKeys { id ->
                    id in tableIds && id !in clearedTableIds
                }
                current.copy(
                    tables = tables,
                    floors = floors,
                    orderTotalsByTableId = orderTotals,
                    customersByTableId = customersByTableId,
                    mergeGroups = mergeGroups,
                    selectedFloorId = selectedFloorId,
                    selectedTableId = selectedTableId,
                    isLoading = false,
                    error = null,
                )
            }
        }
    }

    fun selectFloor(floorId: Int) {
        _state.update { current ->
            val floor = current.floors.firstOrNull { it.id == floorId }
            val selectedTableId = current.selectedTableId?.takeIf { id ->
                val table = current.tables.firstOrNull { it.id == id } ?: return@takeIf false
                floor != null && table.belongsTo(floor)
            }
            current.copy(selectedFloorId = floorId, selectedTableId = selectedTableId)
        }
    }

    fun selectTable(tableId: Int) {
        _state.update { it.copy(selectedTableId = tableId) }
        refreshTableTotal(tableId)
    }

    fun selectedTable(): DiningTable? {
        val id = _state.value.selectedTableId ?: return null
        return _state.value.tables.firstOrNull { it.id == id }
    }

    fun setCustomer(name: String) {
        val tableId = _state.value.selectedTableId ?: return
        val value = name.trim()
        _state.update { current ->
            val customers = if (value.isEmpty()) {
                current.customersByTableId - tableId
            } else {
                current.customersByTableId + (tableId to value)
            }
            current.copy(customersByTableId = customers)
        }
    }

    fun setLayoutEditMode(enabled: Boolean) {
        _state.update { it.copy(layoutEditMode = enabled, error = if (enabled) null else it.error) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun mergeTables(sourceTableId: Int, targetTableId: Int) {
        if (sourceTableId == targetTableId || _state.value.merging) return
        val source = _state.value.tables.firstOrNull { it.id == sourceTableId } ?: return
        val target = _state.value.tables.firstOrNull { it.id == targetTableId } ?: return
        _state.update { it.copy(merging = true, error = null) }
        viewModelScope.launch {
            orderRepository.mergeTables(sourceTableId.toString(), targetTableId.toString()).fold(
                onSuccess = {
                    val guests = (source.guestCount + target.guestCount).takeIf { count -> count > 0 }
                    val status = target.status.ifBlank { DiningTable.STATUS_OCCUPIED }
                    tableRepository.updateTableStatus(targetTableId, status, guests)
                    _state.update { current ->
                        current.copy(
                            merging = false,
                            mergeEvent = current.mergeEvent + 1,
                            mergeEventMessage = null,
                            selectedTableId = targetTableId,
                        )
                    }
                    refresh()
                },
                onFailure = { throwable ->
                    appErrorHandler.showSnackbar(
                        ApiErrorMapper.map(throwable),
                        onRetry = { mergeTables(sourceTableId, targetTableId) },
                    )
                    _state.update { current -> current.copy(merging = false) }
                },
            )
        }
    }

    fun unmergeTable(tableId: Int) {
        if (_state.value.merging) return
        _state.update { it.copy(merging = true, error = null) }
        viewModelScope.launch {
            orderRepository.unmergeTable(tableId.toString()).fold(
                onSuccess = {
                    _state.update { current ->
                        current.copy(
                            merging = false,
                            mergeEvent = current.mergeEvent + 1,
                            mergeEventMessage = null,
                        )
                    }
                    refresh()
                },
                onFailure = { throwable ->
                    appErrorHandler.showSnackbar(
                        ApiErrorMapper.map(throwable),
                        onRetry = { unmergeTable(tableId) },
                    )
                    _state.update { current -> current.copy(merging = false) }
                },
            )
        }
    }

    fun moveTable(tableId: Int, posX: Int, posY: Int) {
        _state.update { current ->
            current.copy(
                tables = current.tables.map { table ->
                    if (table.id != tableId) {
                        table
                    } else {
                        val width = table.layoutWidth()
                        val height = table.layoutHeight()
                        table.withLayout(
                            posX.coerceIn(0, 100 - width),
                            posY.coerceIn(0, 100 - height),
                            width,
                            height,
                        )
                    }
                },
            )
        }
    }

    fun resizeTable(tableId: Int, width: Int, height: Int) {
        _state.update { current ->
            current.copy(
                tables = current.tables.map { table ->
                    if (table.id != tableId) {
                        table
                    } else {
                        table.withLayout(
                            table.layoutX(),
                            table.layoutY(),
                            width.coerceIn(MIN_TABLE_SIZE, 100 - table.layoutX()),
                            height.coerceIn(MIN_TABLE_SIZE, 100 - table.layoutY()),
                        )
                    }
                },
            )
        }
    }

    fun saveTableLayout(tableId: Int) {
        val table = _state.value.tables.firstOrNull { it.id == tableId } ?: return
        val request = TableLayoutRequest(
            tableId,
            table.layoutX(),
            table.layoutY(),
            table.layoutWidth(),
            table.layoutHeight(),
        )
        _state.update { it.copy(savingLayout = true, error = null) }
        viewModelScope.launch {
            tableRepository.updateTableLayouts(listOf(request)).fold(
                onSuccess = {
                    _state.update { it.copy(savingLayout = false) }
                },
                onFailure = { throwable ->
                    appErrorHandler.showSnackbar(
                        ApiErrorMapper.map(throwable),
                        onRetry = { saveTableLayout(tableId) },
                    )
                    _state.update { it.copy(savingLayout = false) }
                },
            )
        }
    }

    fun seatTable(tableId: Int, guestCount: Int? = null) =
        updateTableStatus(tableId, DiningTable.STATUS_OCCUPIED, guestCount, null)

    fun markBillRequested(tableId: Int) =
        updateTableStatus(tableId, DiningTable.STATUS_BILL_REQUESTED)

    fun checkoutReservation(tableId: Int, reason: String? = null) =
        updateTableStatus(tableId, DiningTable.STATUS_OCCUPIED, null, reason)

    fun clearTable(tableId: Int) =
        updateTableStatus(tableId, DiningTable.STATUS_AVAILABLE)

    private fun updateTableStatus(
        tableId: Int,
        status: String,
        guestCount: Int? = null,
        reason: String? = null,
    ) {
        if (_state.value.isUpdatingStatus) return
        _state.update { it.copy(isUpdatingStatus = true, error = null) }
        viewModelScope.launch {
            tableRepository.updateTableStatus(tableId, status, guestCount, reason).fold(
                onSuccess = { updated ->
                    _state.update { current ->
                        val customersByTableId = if (updated.isAvailable()) {
                            current.customersByTableId - updated.id
                        } else {
                            current.customersByTableId
                        }
                        current.copy(
                            tables = current.tables.map { table ->
                                if (table.id == updated.id) updated else table
                            },
                            customersByTableId = customersByTableId,
                            isUpdatingStatus = false,
                            statusEvent = current.statusEvent + 1,
                            statusEventMessage = null,
                            error = null,
                        )
                    }
                },
                onFailure = { throwable ->
                    appErrorHandler.showSnackbar(
                        ApiErrorMapper.map(throwable),
                        onRetry = { updateTableStatus(tableId, status, guestCount, reason) },
                    )
                    _state.update { it.copy(isUpdatingStatus = false) }
                },
            )
        }
    }

    private fun refreshTableTotal(tableId: Int) {
        viewModelScope.launch {
            val runningTotal = loadRunningTotal(tableId)
            _state.update { current ->
                if (current.selectedTableId == tableId) {
                    current.copy(
                        orderTotalsByTableId = current.orderTotalsByTableId + (tableId to runningTotal),
                    )
                } else {
                    current
                }
            }
        }
    }

    private suspend fun loadRunningTotal(tableId: Int): Double =
        orderRepository.loadRunningTotal(tableId.toString()).getOrNull() ?: 0.0
}

private const val MIN_TABLE_SIZE = 5

private fun DiningTable.layoutX(): Int = posX ?: 10

private fun DiningTable.layoutY(): Int = posY ?: 10

private fun DiningTable.layoutWidth(): Int = (width ?: 12).coerceIn(MIN_TABLE_SIZE, 100)

private fun DiningTable.layoutHeight(): Int = (height ?: 12).coerceIn(MIN_TABLE_SIZE, 100)
