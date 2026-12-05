package com.harmoni.pos.order.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.OrderVolume
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.domain.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DailyReportUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val rows: List<DailyReportViewModel.Row> = emptyList(),
    val volume: OrderVolume? = null,
)

@HiltViewModel
class DailyReportViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
) : ViewModel() {

    data class Row(
        val date: String,
        val productName: String,
        val quantity: Int,
        val netSales: Double,
        val discount: Double,
    )

    private val _state = MutableStateFlow(DailyReportUiState())
    val state: StateFlow<DailyReportUiState> = _state.asStateFlow()

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun load(startDate: String, endDate: String) {
        val start = "${startDate}T00:00:00"
        val end = "${endDate}T23:59:59"
        loadRows(start, end)
        loadVolume(start, end)
    }

    private fun loadRows(start: String, end: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            orderRepository.loadDailyReport(start, end).fold(
                onSuccess = { response ->
                    val rows = response.flatMap { day ->
                        day.products.orEmpty().map { product ->
                            Row(
                                date = day.date,
                                productName = product.productName,
                                quantity = product.quantity,
                                netSales = product.netSales,
                                discount = product.discount,
                            )
                        }
                    }
                    _state.update { it.copy(loading = false, rows = rows, error = null) }
                },
                onFailure = { throwable ->
                    _state.update { it.copy(loading = false, error = throwable.toUserMessage("Failed to load report")) }
                },
            )
        }
    }

    private fun loadVolume(start: String, end: String) {
        viewModelScope.launch {
            orderRepository.loadOrderVolume(start, end).onSuccess { volume ->
                _state.update { it.copy(volume = volume) }
            }
        }
    }
}
