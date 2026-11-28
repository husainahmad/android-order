package com.harmoni.pos.order.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.SalesReportRow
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

data class SalesReportUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val rows: List<SalesReportRow> = emptyList(),
)

@HiltViewModel
class SalesReportViewModel @Inject constructor(
    private val orderService: OrderService,
) : ViewModel() {

    private val _state = MutableStateFlow(SalesReportUiState())
    val state: StateFlow<SalesReportUiState> = _state.asStateFlow()

    fun load(startDate: String, endDate: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val start = "${startDate}T00:00:00"
            val end = "${endDate}T23:59:59"
            orderService.salesReport(start, end).awaitResult().fold(
                onSuccess = { response ->
                    _state.update {
                        it.copy(loading = false, rows = response.data ?: emptyList(), error = null)
                    }
                },
                onFailure = { throwable ->
                    _state.update { it.copy(loading = false, error = reportError(throwable)) }
                },
            )
        }
    }

    private fun reportError(throwable: Throwable): String? = when {
        throwable is ApiException && (throwable.code == 401 || throwable.code == 403) -> null
        throwable is ApiException -> "Failed to load report: HTTP ${throwable.code}"
        else -> "Network error: ${throwable.message}"
    }
}
