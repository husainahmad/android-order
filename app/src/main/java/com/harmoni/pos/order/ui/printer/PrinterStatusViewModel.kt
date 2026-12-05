package com.harmoni.pos.order.ui.printer

import androidx.lifecycle.ViewModel
import com.harmoni.pos.order.core.printer.ReceiptPrinter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class PrinterStatusViewModel @Inject constructor(
    private val printer: ReceiptPrinter,
) : ViewModel() {

    private val _ready = MutableStateFlow(printer.isReady())
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    fun refresh() {
        _ready.value = printer.isReady()
    }
}
