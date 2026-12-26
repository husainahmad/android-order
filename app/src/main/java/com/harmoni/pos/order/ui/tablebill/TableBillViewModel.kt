package com.harmoni.pos.order.ui.tablebill

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.core.printer.ReceiptFormatter
import com.harmoni.pos.order.core.printer.ReceiptPrinter
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.PaymentMethods
import com.harmoni.pos.order.data.model.TableDiscountRequest
import com.harmoni.pos.order.data.model.TableIdentity
import com.harmoni.pos.order.data.model.TablePaymentRequest
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.R
import com.harmoni.pos.order.core.strings.StringResolver
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import com.harmoni.pos.order.util.TimeFormat
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BillItem(
    val name: String,
    val quantity: Double,
    val price: Double,
    val amount: Double,
    val customizations: String,
)

data class BillBatch(
    val key: String,
    val orderId: Int,
    val round: Int,
    val time: String,
    val status: String,
    val items: List<BillItem>,
    val total: Double,
)

data class BillSummary(
    val subtotal: Double = 0.0,
    val serviceCharge: Double = 0.0,
    val tax: Double = 0.0,
    val total: Double = 0.0,
)

data class TableBillUiState(
    val table: DiningTable? = null,
    val orders: List<Order> = emptyList(),
    val batches: List<BillBatch> = emptyList(),
    val bill: BillSummary = BillSummary(),
    val customer: String = "",
    val masterTableNumber: String = "",
    val memberTableNumbers: List<String> = emptyList(),
    val loading: Boolean = true,
    val submitting: Boolean = false,
    val paidEvent: Long = 0L,
    val error: String? = null,
)

@HiltViewModel
class TableBillViewModel @Inject constructor(
    private val tableRepository: TableRepository,
    private val orderRepository: OrderRepository,
    private val printer: ReceiptPrinter,
    private val formatter: ReceiptFormatter,
    private val stringResolver: StringResolver,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val tableId: Int = savedStateHandle.get<Int>(TableIdentity.ARG) ?: TableIdentity.INVALID_ID
    private val _state = MutableStateFlow(TableBillUiState())
    val state: StateFlow<TableBillUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        if (tableId <= 0) {
            _state.update {
                it.copy(loading = false, error = stringResolver.string(R.string.error_invalid_table))
            }
            return
        }
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val table = tableRepository.loadTable(tableId).getOrNull()
            if (table == null) {
                _state.update {
                    it.copy(loading = false, error = stringResolver.string(R.string.error_table_load_failed))
                }
                return@launch
            }
            orderRepository.loadTableOrders(table.id.toString()).fold(
                onSuccess = { response ->
                    applyOrders(response.orders, response.runningTotal) { state ->
                        state.copy(
                            table = table,
                            loading = false,
                            masterTableNumber = response.masterTableNumber,
                            memberTableNumbers = response.memberTableNumbers,
                        )
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            table = table,
                            loading = false,
                            error = throwable.toUserMessage(
                                stringResolver.string(R.string.error_table_bill_load_failed)
                            ) ?: stringResolver.string(R.string.error_table_bill_load_failed),
                        )
                    }
                },
            )
        }
    }

    fun needsPrintPermission(): Boolean = printer.needsBluetoothPermission()

    fun printTableReceipt(onResult: (Boolean, String?) -> Unit) {
        val paymentName = _state.value.orders.firstOrNull { it.isPaid() }?.paymentName
            ?: PaymentMethods.PAYMENT_UNPAID
        val text = formatter.tableReceipt(
            table = _state.value.table?.name,
            orders = _state.value.orders,
            subtotal = _state.value.bill.subtotal,
            serviceCharge = _state.value.bill.serviceCharge,
            tax = _state.value.bill.tax,
            total = _state.value.bill.total,
            customer = _state.value.customer,
            paymentName = paymentName,
        )
        printer.print(
            text = text,
            onSuccess = { onResult(true, null) },
            onError = { message -> onResult(false, message) },
        )
    }

    fun setCustomer(name: String) {
        _state.update { it.copy(customer = name) }
    }

    fun setError(message: String?) {
        _state.update { it.copy(error = message) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun payOrders(paymentId: Int, orderIds: Set<Int> = emptySet()) {
        val tableNumber = _state.value.table?.id?.toString()
        if (tableNumber.isNullOrBlank()) {
            _state.update {
                it.copy(error = stringResolver.string(R.string.error_table_info_unavailable))
            }
            return
        }
        _state.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            orderRepository.payTableOrders(
                TablePaymentRequest(
                    tableNumber,
                    paymentId,
                    orderIds.toList().takeIf { ids -> ids.isNotEmpty() },
                ),
            ).fold(
                onSuccess = { orders ->
                    val allPaid = orders.isNotEmpty() && orders.all { order -> order.isPaid() }
                    val clearError = if (allPaid) clearTableAfterPayment() else null
                    applyOrders(orders, transform = { state ->
                        state.copy(
                            submitting = false,
                            paidEvent = if (allPaid) {
                                state.paidEvent + 1
                            } else {
                                state.paidEvent
                            },
                        )
                    })
                    if (clearError != null) {
                        _state.update {
                            it.copy(
                                error = stringResolver.string(
                                    R.string.error_table_paid_but_not_cleared,
                                    clearError,
                                ),
                            )
                        }
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = throwable.toUserMessage(
                                stringResolver.string(R.string.error_table_bill_pay_failed)
                            ) ?: stringResolver.string(R.string.error_table_bill_pay_failed),
                        )
                    }
                },
            )
        }
    }

    fun applyDiscount(amount: Double) {
        val tableNumber = _state.value.table?.id?.toString()
        if (tableNumber.isNullOrBlank()) {
            _state.update {
                it.copy(error = stringResolver.string(R.string.error_table_info_unavailable))
            }
            return
        }
        if (amount <= 0.0) {
            _state.update {
                it.copy(error = stringResolver.string(R.string.error_table_discount_must_be_positive))
            }
            return
        }
        _state.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch {
            orderRepository.applyTableDiscount(TableDiscountRequest(tableNumber, amount, null)).fold(
                onSuccess = {
                    _state.update { it.copy(submitting = false, error = null) }
                    load()
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = throwable.toUserMessage(
                                stringResolver.string(R.string.error_table_discount_apply_failed)
                            ) ?: stringResolver.string(R.string.error_table_discount_apply_failed),
                        )
                    }
                },
            )
        }
    }

    private suspend fun clearTableAfterPayment(): String? {
        val targets = buildSet {
            add(tableId)
            _state.value.masterTableNumber.toIntOrNull()?.let { add(it) }
            _state.value.memberTableNumbers.mapNotNull { it.toIntOrNull() }.forEach { add(it) }
        }
        for (id in targets) {
            val failure = tableRepository.updateTableStatus(
                id,
                DiningTable.STATUS_AVAILABLE,
            ).exceptionOrNull() ?: continue
            return failure.toUserMessage(
                stringResolver.string(R.string.error_table_clear_failed),
                silentAuth = false,
            ) ?: stringResolver.string(R.string.error_table_clear_failed)
        }
        return null
    }

    private fun applyOrders(
        orders: List<Order>,
        runningTotal: Double? = null,
        transform: (TableBillUiState) -> TableBillUiState = { it },
    ) {
        val sorted = orders.sortedBy { it.id }
        _state.update { state ->
            transform(state).copy(
                orders = sorted,
                batches = buildBatches(sorted),
                bill = buildBill(sorted, runningTotal),
                error = null,
            )
        }
    }

    private fun buildBatches(orders: List<Order>): List<BillBatch> {
        val batches = ArrayList<BillBatch>()
        orders.forEach { order ->
            val details = order.orderDetails.orEmpty()
            val orderBatches = order.orderBatches.orEmpty().sortedBy { it.batchNumber }
            if (orderBatches.isEmpty()) {
                batches.add(buildBatch(order, null, details))
                return@forEach
            }

            val assignedDetailIds = HashSet<Int>()
            orderBatches.forEach { batch ->
                val batchDetails = details.filter { detail ->
                    batch.id != null && detail.orderBatchId == batch.id
                }
                assignedDetailIds.addAll(batchDetails.mapNotNull { it.id })
                batches.add(buildBatch(order, batch, batchDetails))
            }
            val unassigned = details.filter { detail -> detail.id !in assignedDetailIds }
            if (unassigned.isNotEmpty()) {
                val index = batches.indexOfFirst { it.orderId == order.id }
                if (index >= 0) {
                    val existing = batches[index]
                    val merged = existing.items + mapItems(unassigned)
                    batches[index] = existing.copy(
                        items = merged,
                        total = merged.sumOf { item -> item.amount },
                    )
                } else {
                    batches.add(buildBatch(order, null, unassigned))
                }
            }
        }
        return batches
    }

    private fun buildBatch(
        order: Order,
        batch: com.harmoni.pos.order.data.model.OrderBatch?,
        details: List<com.harmoni.pos.order.data.model.OrderDetail>,
    ): BillBatch {
        val items = mapItems(details)
        val key = batch?.id?.let { "${order.id}-$it" } ?: "order-${order.id}"
        return BillBatch(
            key = key,
            orderId = order.id,
            round = batch?.batchNumber ?: 1,
            time = formatTime(batch?.createdAt?.takeIf { it.isNotBlank() } ?: order.createdAt),
            status = batch?.status?.takeIf { it.isNotBlank() } ?: order.status,
            items = items,
            total = items.sumOf { it.amount },
        )
    }

    private fun mapItems(
        details: List<com.harmoni.pos.order.data.model.OrderDetail>,
    ): List<BillItem> = details.map { detail ->
        val skuQuantity = detail.orderDetailSkus.sumOf { sku -> sku.quantity }
        val quantity = if (skuQuantity > 0.0) skuQuantity else 1.0
        BillItem(
            name = detail.productName,
            quantity = quantity,
            price = if (quantity > 0.0) detail.amount / quantity else detail.amount,
            amount = detail.amount,
            customizations = detail.groupedOptionNames,
        )
    }

    private fun buildBill(orders: List<Order>, runningTotal: Double?): BillSummary {
        val subtotal = orders.sumOf { order ->
            val gross = if (order.subTotal > 0.0) {
                order.subTotal
            } else {
                order.orderDetails.orEmpty().sumOf { it.amount }
            }
            (gross - order.discountTotal).coerceAtLeast(0.0)
        }
        val serviceCharge = orders.sumOf { it.serviceChargeTotal }
        val tax = orders.sumOf { it.taxTotal }
        val orderTotal = orders.sumOf { it.grandTotal }
        return BillSummary(
            subtotal = subtotal,
            serviceCharge = serviceCharge,
            tax = tax,
            total = runningTotal?.takeIf { it > 0.0 }
                ?: orderTotal.takeIf { it > 0.0 }
                ?: subtotal + serviceCharge + tax,
        )
    }

    private fun formatTime(value: String): String = TimeFormat.formatClock(value)
}
