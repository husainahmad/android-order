package com.harmoni.pos.order.ui.orderfromtable

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.SelectedComboComponent
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.data.model.TableIdentity
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.R
import com.harmoni.pos.order.core.strings.StringResolver
import com.harmoni.pos.order.ui.common.ProductCustomizationCallback
import com.harmoni.pos.order.ui.common.loadProductCustomizations
import com.harmoni.pos.order.domain.cart.CartLines
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import com.harmoni.pos.order.domain.usecase.SendTableOrderUseCase
import com.harmoni.pos.order.domain.usecase.LoadProductCustomizationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderFromTableUiState(
    val table: DiningTable? = null,
    val activeOrderId: Int? = null,
    val activeOrderResolved: Boolean = false,
    val previousOrders: List<Order> = emptyList(),
    val runningTotal: Double = 0.0,
    val cart: List<CartItem> = emptyList(),
    val customer: String = "",
    val submitting: Boolean = false,
    val error: String? = null,
    val lastSentOrder: Order? = null,
)

@HiltViewModel
class OrderFromTableViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tableRepository: TableRepository,
    private val orderRepository: OrderRepository,
    private val sendTableOrder: SendTableOrderUseCase,
    private val loadProductCustomizations: LoadProductCustomizationsUseCase,
    private val stringResolver: StringResolver,
) : ViewModel() {

    private val _state = MutableStateFlow(
        OrderFromTableUiState(
            customer = savedStateHandle.get<String>(TableIdentity.CUSTOMER_ARG).orEmpty(),
        ),
    )
    val state: StateFlow<OrderFromTableUiState> = _state.asStateFlow()

    private val tableId: Int = savedStateHandle.get<Int>(TableIdentity.ARG) ?: TableIdentity.INVALID_ID
    private val cart = ArrayList<CartItem>()
    private var idempotencyKey = UUID.randomUUID().toString()

    init {
        load()
    }

    fun load() {
        if (tableId <= 0) {
            _state.update { it.copy(error = stringResolver.string(R.string.error_invalid_table)) }
            return
        }
        _state.update { it.copy(error = null, activeOrderResolved = false) }
        viewModelScope.launch {
            val tableResult = tableRepository.loadTable(tableId)
            val table = tableResult.getOrNull()
            if (table == null) {
                _state.update {
                    it.copy(
                        error = tableResult.exceptionOrNull().toUserMessage(
                            stringResolver.string(R.string.error_table_load_failed),
                            silentAuth = false,
                        ) ?: stringResolver.string(R.string.error_table_load_failed),
                    )
                }
                return@launch
            }

            orderRepository.loadTableOrders(table.id.toString()).fold(
                onSuccess = { response ->
                    val orders = response.orders
                    val activeOrders = orders.filter { it.isOutstanding() }
                    val activeOrderId = activeOrders.maxByOrNull { it.id }?.id
                    _state.update {
                        it.copy(
                            table = table,
                            activeOrderId = activeOrderId,
                            activeOrderResolved = true,
                            previousOrders = orders,
                            runningTotal = response.runningTotal,
                            error = null,
                        )
                    }
                },
                onFailure = { throwable ->
                    val activeOrderId = table.activeOrderId
                    val detail = throwable.toUserMessage(
                        stringResolver.string(R.string.error_table_orders_load_failed),
                        silentAuth = false,
                    ) ?: stringResolver.string(R.string.error_table_orders_load_failed)
                    _state.update {
                        it.copy(
                            table = table,
                            activeOrderId = activeOrderId,
                            activeOrderResolved = activeOrderId != null,
                            previousOrders = emptyList(),
                            runningTotal = 0.0,
                            error = if (activeOrderId == null) {
                                stringResolver.string(R.string.error_table_orders_cannot_tell, detail)
                            } else {
                                stringResolver.string(R.string.error_table_orders_using_active, detail)
                            },
                        )
                    }
                },
            )
        }
    }

    fun loadCustomizations(productId: Int, callback: ProductCustomizationCallback) {
        viewModelScope.loadProductCustomizations(loadProductCustomizations, productId, callback)
    }

    fun addToCart(product: Product, sku: Sku) {
        addToCart(product, sku, emptyList(), 1, null)
    }

    fun addToCart(
        product: Product,
        sku: Sku,
        customizations: List<SelectedCustomization>,
        quantity: Int,
        remark: String?,
    ) {
        addToCart(product, sku, customizations, emptyList(), quantity, remark)
    }

    fun addToCart(
        product: Product,
        sku: Sku,
        customizations: List<SelectedCustomization>,
        comboSelections: List<SelectedComboComponent>,
        quantity: Int,
        remark: String?,
    ) {
        CartLines.add(cart, product, sku, customizations, comboSelections, quantity, remark)
        invalidatePendingOrder()
    }

    fun increment(lineKey: String) {
        CartLines.increment(cart, lineKey)
        invalidatePendingOrder()
    }

    fun decrement(lineKey: String) {
        CartLines.decrement(cart, lineKey)
        invalidatePendingOrder()
    }

    fun removeLine(lineKey: String) {
        CartLines.remove(cart, lineKey)
        invalidatePendingOrder()
    }

    fun clearNewItems() {
        cart.clear()
        invalidatePendingOrder()
    }

    fun setCustomer(value: String) {
        _state.update { it.copy(customer = value) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun sendToKitchen() {
        val snapshot = _state.value
        if (snapshot.submitting) return
        if (snapshot.table == null) {
            _state.update { it.copy(error = stringResolver.string(R.string.error_table_not_loaded)) }
            return
        }
        if (!snapshot.activeOrderResolved) {
            _state.update { it.copy(error = stringResolver.string(R.string.error_table_orders_retry)) }
            return
        }
        if (cart.isEmpty()) {
            _state.update { it.copy(error = stringResolver.string(R.string.cart_empty)) }
            return
        }

        _state.update { it.copy(submitting = true, error = null) }
        val table = snapshot.table ?: return
        val activeOrderId = snapshot.activeOrderId
        viewModelScope.launch {
            val result = sendTableOrder(
                table = table,
                customer = snapshot.customer,
                items = cart.toList(),
                activeOrderId = activeOrderId,
                idempotencyKey = idempotencyKey,
            )

            result.fold(
                onSuccess = { submission ->
                    cart.clear()
                    idempotencyKey = UUID.randomUUID().toString()
                    val runningTotal = orderRepository.loadRunningTotal(tableId.toString())
                        .getOrNull()
                    _state.update { state ->
                        val orders = state.previousOrders
                            .filter { item -> item.id != submission.order.id } + submission.order
                        state.copy(
                            activeOrderId = submission.order.id.takeIf { id -> id > 0 }
                                ?: activeOrderId,
                            activeOrderResolved = true,
                            previousOrders = orders,
                            runningTotal = runningTotal ?: state.runningTotal,
                            cart = emptyList(),
                            submitting = false,
                            error = null,
                            lastSentOrder = submission.order,
                            table = submission.updatedTable ?: state.table,
                        )
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = throwable.toUserMessage(
                                stringResolver.string(R.string.error_order_send_failed),
                                silentAuth = false,
                            ) ?: stringResolver.string(R.string.error_order_send_failed),
                        )
                    }
                },
            )
        }
    }

    private fun invalidatePendingOrder() {
        idempotencyKey = UUID.randomUUID().toString()
        _state.update { it.copy(cart = cart.map { item -> item.copy() }, error = null, lastSentOrder = null) }
    }
}
