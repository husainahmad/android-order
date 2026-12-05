package com.harmoni.pos.order.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.core.printer.ReceiptFormatter
import com.harmoni.pos.order.core.printer.ReceiptPrinter
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.util.Pagination
import com.harmoni.pos.order.util.TimeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OrderFilter { ALL, PAID, CONFIRMED, VOID }

data class OrdersUiState(
    val orders: List<Order> = emptyList(),
    val filter: OrderFilter = OrderFilter.ALL,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
    val settlement: Settlement? = null,
    val isLoadingSettlement: Boolean = false,
    val dialogError: String? = null,
) {
    val visibleOrders: List<Order>
        get() = when (filter) {
            OrderFilter.ALL -> orders
            OrderFilter.PAID -> orders.filter { it.isPaid }
            OrderFilter.CONFIRMED -> orders.filter { it.isConfirmed }
            OrderFilter.VOID -> orders.filter { it.isVoid }
        }

    val isFiltering: Boolean get() = filter != OrderFilter.ALL
}

@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
    private val printer: ReceiptPrinter,
    private val formatter: ReceiptFormatter,
) : ViewModel() {

    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    private var nextCursor: Int? = null

    fun loadOrders() {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            orderRepository.loadOrdersPage(Pagination.PAGE_SIZE, null).fold(
                onSuccess = { page ->
                    nextCursor = page.getNextCursor()
                    _state.update {
                        it.copy(
                            orders = page.getOrders(),
                            isLoading = false,
                            hasMore = page.hasMore(),
                            error = null,
                        )
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.toUserMessage("Failed to load orders"),
                        )
                    }
                },
            )
        }
    }

    fun loadMore() {
        val current = _state.value
        val cursor = nextCursor ?: return
        if (!current.hasMore || current.isLoadingMore || current.isLoading) return
        _state.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            orderRepository.loadOrdersPage(Pagination.PAGE_SIZE, cursor).fold(
                onSuccess = { page ->
                    val existing = _state.value.orders
                    val known = existing.mapTo(HashSet()) { it.id }
                    val merged = ArrayList(existing)
                    page.getOrders().forEach { order ->
                        if (known.add(order.id)) merged.add(order)
                    }
                    nextCursor = page.getNextCursor()
                    _state.update {
                        it.copy(
                            orders = merged,
                            isLoadingMore = false,
                            hasMore = page.hasMore(),
                        )
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            isLoadingMore = false,
                            error = throwable.toUserMessage("Failed to load more"),
                        )
                    }
                },
            )
        }
    }

    fun refresh() = loadOrders()

    fun setFilter(filter: OrderFilter) {
        _state.update { it.copy(filter = filter) }
    }

    fun loadSettlement() {
        if (_state.value.isLoadingSettlement) return
        _state.update { it.copy(isLoadingSettlement = true, dialogError = null) }
        val today = TimeUtils.todayDate()
        viewModelScope.launch {
            orderRepository.loadSettlement("${today}T00:00:00", "${today}T23:59:59").fold(
                onSuccess = { settlement ->
                    _state.update {
                        it.copy(isLoadingSettlement = false, settlement = settlement)
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            isLoadingSettlement = false,
                            dialogError = throwable.toUserMessage("Failed to load settlement"),
                        )
                    }
                },
            )
        }
    }

    fun needsPrintPermission(): Boolean = printer.needsBluetoothPermission()

    fun printSettlement(settlement: Settlement, onResult: (Boolean, String?) -> Unit) {
        printer.print(
            text = formatter.settlement(settlement),
            onSuccess = { onResult(true, null) },
            onError = { message -> onResult(false, message) },
        )
    }

    fun dismissSettlement() {
        _state.update { it.copy(settlement = null) }
    }

    fun dismissDialogError() {
        _state.update { it.copy(dialogError = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
