package com.harmoni.pos.order.ui.orderdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.domain.repository.OrderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderDetailUiState(
    val isVoiding: Boolean = false,
    val voided: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val orderRepository: OrderRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OrderDetailUiState())
    val state: StateFlow<OrderDetailUiState> = _state.asStateFlow()

    fun voidOrder(id: Int) {
        if (_state.value.isVoiding) return
        _state.update { it.copy(isVoiding = true, error = null) }
        viewModelScope.launch {
            orderRepository.voidOrder(id).fold(
                onSuccess = {
                    _state.update { it.copy(isVoiding = false, voided = true) }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(isVoiding = false, error = throwable.toUserMessage("Void failed", silentAuth = false))
                    }
                },
            )
        }
    }

    fun consumeVoided() {
        _state.update { it.copy(voided = false) }
    }

    fun consumeError() {
        _state.update { it.copy(error = null) }
    }
}
