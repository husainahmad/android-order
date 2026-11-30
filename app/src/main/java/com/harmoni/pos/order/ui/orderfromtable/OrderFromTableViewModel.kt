package com.harmoni.pos.order.ui.orderfromtable

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderDetailRequest
import com.harmoni.pos.order.data.model.OrderDetailSkuRequest
import com.harmoni.pos.order.data.model.OrderItemsRequest
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.TableIdentity
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.data.remote.MenuService
import com.harmoni.pos.order.data.repository.OrderRepository
import com.harmoni.pos.order.data.repository.TableRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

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
    private val menuService: MenuService,
) : ViewModel() {

    interface CustomizationCallback {
        @JvmSuppressWildcards
        fun onSuccess(data: List<ProductCustomization>)
        fun onError(message: String?)
    }

    private val _state = MutableStateFlow(OrderFromTableUiState())
    val state: StateFlow<OrderFromTableUiState> = _state.asStateFlow()

    private val tableId: Int = savedStateHandle.get<Int>(TableIdentity.ARG) ?: TableIdentity.INVALID_ID
    private val cart = ArrayList<CartItem>()
    private val customizationsByProductId = HashMap<Int, List<ProductCustomization>>()
    private var idempotencyKey = UUID.randomUUID().toString()

    init {
        load()
    }

    fun load() {
        if (tableId <= 0) {
            _state.update { it.copy(error = "Invalid table") }
            return
        }
        _state.update { it.copy(error = null, activeOrderResolved = false) }
        viewModelScope.launch {
            val tableResult = tableRepository.loadTable(tableId)
            val table = tableResult.getOrNull()
            if (table == null) {
                _state.update {
                    it.copy(error = tableResult.exceptionOrNull()?.message ?: "Failed to load table")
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
                    val detail = throwable.message?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""
                    _state.update {
                        it.copy(
                            table = table,
                            activeOrderId = activeOrderId,
                            activeOrderResolved = activeOrderId != null,
                            previousOrders = emptyList(),
                            runningTotal = 0.0,
                            error = if (activeOrderId == null) {
                                "Could not load table orders$detail; cannot tell whether this is a new order"
                            } else {
                                "Could not load table orders$detail; using the active order from the table"
                            },
                        )
                    }
                },
            )
        }
    }

    fun loadCustomizations(productId: Int, callback: CustomizationCallback) {
        val cached = customizationsByProductId[productId]
        if (cached != null) {
            callback.onSuccess(cached)
            return
        }
        menuService.productCustomizations(productId)
            .enqueue(object : Callback<ApiResponse<List<ProductCustomization>>> {
                override fun onResponse(
                    call: Call<ApiResponse<List<ProductCustomization>>>,
                    response: Response<ApiResponse<List<ProductCustomization>>>,
                ) {
                    val data = response.body()?.data
                    if (response.isSuccessful && data != null) {
                        customizationsByProductId[productId] = data
                        callback.onSuccess(data)
                    } else {
                        callback.onError("HTTP ${response.code()}")
                    }
                }

                override fun onFailure(
                    call: Call<ApiResponse<List<ProductCustomization>>>,
                    t: Throwable,
                ) {
                    callback.onError(t.message)
                }
            })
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
        val qty = maxOf(1, quantity)
        val note = remark?.trim()?.ifEmpty { null }
        val optionIds = ArrayList<Int>()
        customizations.forEach { optionIds.addAll(it.repeatedOptionIds) }
        val key = CartItem.lineKey(product.id, sku.id, optionIds, note)
        val existing = cart.firstOrNull { key == it.lineKey }
        if (existing != null) {
            existing.addQuantity(qty)
        } else {
            cart.add(
                CartItem(
                    product.id,
                    product.name,
                    product.categoryId,
                    sku.id,
                    sku.name,
                    sku.price,
                    qty,
                    customizations,
                    note,
                ),
            )
        }
        invalidatePendingOrder()
    }

    fun increment(lineKey: String) {
        val item = cart.firstOrNull { lineKey == it.lineKey } ?: return
        item.addQuantity(1)
        invalidatePendingOrder()
    }

    fun decrement(lineKey: String) {
        val item = cart.firstOrNull { lineKey == it.lineKey } ?: return
        item.addQuantity(-1)
        if (item.quantity <= 0) cart.remove(item)
        invalidatePendingOrder()
    }

    fun removeLine(lineKey: String) {
        cart.removeAll { lineKey == it.lineKey }
        invalidatePendingOrder()
    }

    fun clearNewItems() {
        cart.clear()
        invalidatePendingOrder()
    }

    fun setCustomer(value: String) {
        _state.update { it.copy(customer = value) }
    }

    fun sendToKitchen() {
        val snapshot = _state.value
        if (snapshot.submitting) return
        if (snapshot.table == null) {
            _state.update { it.copy(error = "Table is not loaded") }
            return
        }
        if (!snapshot.activeOrderResolved) {
            _state.update { it.copy(error = "Could not load table orders; retry before sending items") }
            return
        }
        if (cart.isEmpty()) {
            _state.update { it.copy(error = "Cart is empty") }
            return
        }

        _state.update { it.copy(submitting = true, error = null) }
        val details = buildDetails()
        val activeOrderId = snapshot.activeOrderId
        viewModelScope.launch {
            val result = if (activeOrderId == null) {
                orderRepository.createOrder(
                    OrderRequest(
                        tableId,
                        tableId.toString(),
                        OrderRequest.SERVICE_TYPE_DINE_IN,
                        snapshot.customer,
                        OrderRequest.NO_CUSTOMER_ID,
                        "",
                        "",
                        details,
                        OrderRequest.NO_DISCOUNT,
                    ),
                    idempotencyKey,
                )
            } else {
                orderRepository.appendOrderItems(OrderItemsRequest(activeOrderId, details))
            }

            result.fold(
                onSuccess = { order ->
                    cart.clear()
                    idempotencyKey = UUID.randomUUID().toString()
                    val runningTotal = orderRepository.loadRunningTotal(tableId.toString())
                        .getOrNull()
                    _state.update { state ->
                        val orders = state.previousOrders.filter { item -> item.id != order.id } + order
                        state.copy(
                            activeOrderId = order.id.takeIf { id -> id > 0 } ?: activeOrderId,
                            activeOrderResolved = true,
                            previousOrders = orders,
                            runningTotal = runningTotal ?: state.runningTotal,
                            cart = emptyList(),
                            submitting = false,
                            error = null,
                            lastSentOrder = order,
                        )
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = throwable.message?.takeIf { message -> message.isNotBlank() }
                                ?: "Failed to send order",
                        )
                    }
                },
            )
        }
    }

    private fun buildDetails(): List<OrderDetailRequest> {
        val grouped = LinkedHashMap<String, MutableList<CartItem>>()
        for (item in cart) {
            val key = "${item.productId}|${item.remark}"
            grouped.getOrPut(key) { ArrayList() }.add(item)
        }
        val details = ArrayList<OrderDetailRequest>()
        for (group in grouped.values) {
            val skus = group.map {
                OrderDetailSkuRequest(
                    it.skuId,
                    it.skuName,
                    it.quantity,
                    it.customizationRequests,
                )
            }
            val first = group.first()
            details.add(
                OrderDetailRequest(
                    first.productId,
                    first.productName,
                    first.categoryId,
                    skus,
                    first.remark,
                ),
            )
        }
        return details
    }

    private fun invalidatePendingOrder() {
        idempotencyKey = UUID.randomUUID().toString()
        _state.update { it.copy(cart = cart.map { item -> item.copy() }, error = null, lastSentOrder = null) }
    }
}
