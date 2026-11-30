package com.harmoni.pos.order.ui.payment

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.PaymentMethods
import com.harmoni.pos.order.data.model.PaymentRequest
import com.harmoni.pos.order.data.remote.OrderService
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.data.repository.awaitResult
import com.harmoni.pos.order.print.PrinterManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaymentUiState(
    val selectedMethod: Int = PaymentViewModel.METHOD_CASH,
    val cashReceived: Long = 0,
    val working: Boolean = false,
    val paidOrder: Order? = null,
    val error: String? = null,
    val printerReady: Boolean = false,
)

@HiltViewModel
class PaymentViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val orderService: OrderService,
) : ViewModel() {

    private val _state = MutableStateFlow(PaymentUiState())
    val state: StateFlow<PaymentUiState> = _state.asStateFlow()

    fun refreshPrinterStatus() {
        var ready = PrinterManager.getAddress().orEmpty().isNotBlank()
        if (PrinterManager.TYPE_BLUETOOTH == PrinterManager.getType()) {
            ready = ready && PrinterManager.isBluetoothPermissionGranted()
        }
        _state.update { it.copy(printerReady = ready) }
    }

    fun selectMethod(method: Int) {
        _state.update {
            it.copy(
                selectedMethod = method,
                cashReceived = if (method == METHOD_CASH) 0 else it.cashReceived,
            )
        }
    }

    fun appendCashDigit(key: String) {
        if (!key.all(Char::isDigit)) return
        val current = _state.value.cashReceived
        val next = (if (current <= 0) "" else current.toString()) + key
        val value = next.toLongOrNull() ?: return
        _state.update { it.copy(cashReceived = value) }
    }

    fun backspace() {
        _state.update { it.copy(cashReceived = it.cashReceived / 10) }
    }

    fun setCash(amount: Long) {
        _state.update { it.copy(cashReceived = amount) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun consumePaidOrder() {
        _state.update { it.copy(paidOrder = null) }
    }

    fun pay(order: Order) {
        val current = _state.value
        if (current.working || current.paidOrder != null) return
        if (current.selectedMethod == METHOD_CASH && current.cashReceived < order.grandTotal) {
            _state.update { it.copy(error = context.getString(R.string.insufficient_cash)) }
            return
        }
        _state.update { it.copy(working = true, error = null) }
        viewModelScope.launch {
            val request = PaymentRequest(order.id, current.selectedMethod)
            orderService.payOrder(request).awaitResult().fold(
                onSuccess = { response ->
                    _state.update { it.copy(working = false, paidOrder = response.data) }
                },
                onFailure = { throwable ->
                    val message = when (throwable) {
                        is ApiException -> context.getString(
                            R.string.payment_failed_http,
                            throwable.code,
                        )
                        else -> context.getString(
                            R.string.network_error_message,
                            throwable.message.orEmpty(),
                        )
                    }
                    _state.update { it.copy(working = false, error = message) }
                },
            )
        }
    }

    companion object {
        const val METHOD_CASH = PaymentMethods.METHOD_CASH
        const val METHOD_QR = PaymentMethods.METHOD_QR
        const val METHOD_CARD = PaymentMethods.METHOD_CARD
    }
}
