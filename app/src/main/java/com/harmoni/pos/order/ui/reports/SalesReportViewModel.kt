package com.harmoni.pos.order.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.SalesReportRow
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.domain.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SalesReportUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val rows: List<SalesReportRow> = emptyList(),
)

@HiltViewModel
class SalesReportViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SalesReportUiState())
    val state: StateFlow<SalesReportUiState> = _state.asStateFlow()

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun load(startDate: String, endDate: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val start = "${startDate}T00:00:00"
            val end = "${endDate}T23:59:59"
            orderRepository.loadSalesReport(start, end).fold(
                onSuccess = { response ->
                    _state.update {
                        it.copy(loading = false, rows = response, error = null)
                    }
                },
                onFailure = { throwable ->
                    _state.update { it.copy(loading = false, error = throwable.toUserMessage("Failed to load report")) }
                },
            )
        }
    }
}
