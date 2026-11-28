package com.harmoni.pos.order.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.OrderVolume
import com.harmoni.pos.order.data.remote.OrderService
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.data.repository.awaitResult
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
    private val orderService: OrderService,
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

    fun load(startDate: String, endDate: String) {
        val start = "${startDate}T00:00:00"
        val end = "${endDate}T23:59:59"
        loadRows(start, end)
        loadVolume(start, end)
    }

    private fun loadRows(start: String, end: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            orderService.dailyReport(start, end).awaitResult().fold(
                onSuccess = { response ->
                    val rows = response.data.orEmpty().flatMap { day ->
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
                    _state.update { it.copy(loading = false, error = reportError(throwable)) }
                },
            )
        }
    }

    private fun loadVolume(start: String, end: String) {
        viewModelScope.launch {
            orderService.orderVolume(start, end).awaitResult().onSuccess { response ->
                _state.update { it.copy(volume = response.data) }
            }
        }
    }

    private fun reportError(throwable: Throwable): String? = when {
        throwable is ApiException && (throwable.code == 401 || throwable.code == 403) -> null
        throwable is ApiException -> "Failed to load report: HTTP ${throwable.code}"
        else -> "Network error: ${throwable.message}"
    }
}
