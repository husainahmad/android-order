package com.harmoni.pos.order.ui.tableselection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.data.repository.OrderRepository
import com.harmoni.pos.order.data.repository.TableRepository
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
    val selectedFloorId: Int? = null,
    val selectedTableId: Int? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val selectedFloor: DiningFloor?
        get() = floors.firstOrNull { it.id == selectedFloorId }

    val visibleTables: List<DiningTable>
        get() {
            val floor = selectedFloor ?: return emptyList()
            return tables.filter { it.belongsTo(floor) }
        }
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
) : ViewModel() {

    private val _state = MutableStateFlow(TableSelectionUiState())
    val state: StateFlow<TableSelectionUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        if (_state.value.isLoading) return
        val storeId = TokenManager.getStoreId()
        if (storeId <= 0) {
            _state.update { it.copy(error = "Store not found") }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val floorsResult = tableRepository.loadFloors(storeId)
            val floors = floorsResult.getOrNull()
            if (floors == null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = floorsResult.exceptionOrNull()?.message
                            ?.takeIf { message -> message.isNotBlank() }
                            ?: "Failed to load floors",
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
                        error = tablesResult.exceptionOrNull()?.message
                            ?.takeIf { message -> message.isNotBlank() }
                            ?: "Failed to load tables",
                    )
                }
                return@launch
            }

            val orderTotals = coroutineScope {
                tables.map { table ->
                    async { table.id to loadRunningTotal(table.id) }
                }.associate { it.await() }
            }

            _state.update { current ->
                val selectedFloorId = current.selectedFloorId
                    ?.takeIf { id -> floors.any { floor -> floor.id == id } }
                    ?: floors.firstOrNull()?.id
                val floor = floors.firstOrNull { it.id == selectedFloorId }
                val selectedTableId = current.selectedTableId?.takeIf { id ->
                    val table = tables.firstOrNull { it.id == id } ?: return@takeIf false
                    floor != null && table.belongsTo(floor)
                }
                current.copy(
                    tables = tables,
                    floors = floors,
                    orderTotalsByTableId = orderTotals,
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
