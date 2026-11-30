package com.harmoni.pos.order.ui.orderform

import androidx.lifecycle.ViewModel
import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderDetailRequest
import com.harmoni.pos.order.data.model.OrderDetailSkuRequest
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.data.remote.ApiClient
import com.harmoni.pos.order.data.remote.MenuService
import com.harmoni.pos.order.data.remote.OrderService
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.LinkedHashMap
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

/**
 * Shared, activity-scoped order workspace state: open order tabs, the active cart,
 * checkout fields, submission state and the last confirmed order.
 *
 * The internal [OrderTab] is mutable and exposed to the remaining View-based screens
 * through the [LiveData] bridges at the bottom. Compose consumers should collect the
 * `*Flow` properties, which publish immutable snapshots.
 */
@HiltViewModel
class OrderFormViewModel @Inject constructor() : ViewModel() {

    interface CustomizationCallback {
        @JvmSuppressWildcards
        fun onSuccess(data: List<ProductCustomization>)
        fun onError(message: String?)
    }

    class OrderTab(@JvmField val id: Int, @JvmField val label: String) {
        @JvmField val items: MutableList<CartItem> = ArrayList()
        @JvmField var customer: String = ""
        @JvmField var customerRecord: Customer? = null
        @JvmField var discount: String = "0"
        @JvmField var remark: String = ""
        @JvmField var orderType: Int = 1
        @JvmField var idempotencyKey: String = UUID.randomUUID().toString()

        fun rotateIdempotencyKey() {
            idempotencyKey = UUID.randomUUID().toString()
        }

        fun toState(): OrderTabState = OrderTabState(
            id = id,
            label = label,
            items = items.map { it.copy() },
            customer = customer,
            customerRecord = customerRecord,
            discount = discount,
            remark = remark,
            orderType = orderType,
            idempotencyKey = idempotencyKey,
        )
    }

    /** Immutable snapshot of the active tab for Compose consumers. */
    data class OrderTabState(
        val id: Int,
        val label: String,
        val items: List<CartItem>,
        val customer: String,
        val customerRecord: Customer?,
        val discount: String,
        val remark: String,
        val orderType: Int,
        val idempotencyKey: String,
    )

    private val tabs = LinkedHashMap<Int, OrderTab>()
    private var activeId = -1
    private var sequence = 0
    private var confirmCall: Call<ApiResponse<Order>>? = null
    private val customizationsByProductId = HashMap<Int, List<ProductCustomization>>()

    private val _tabs = MutableStateFlow<List<OrderTab>>(emptyList())
    val tabsFlow: StateFlow<List<OrderTab>> = _tabs.asStateFlow()

    private val _activeTabId = MutableStateFlow(-1)
    val activeTabIdFlow: StateFlow<Int> = _activeTabId.asStateFlow()

    private val _activeTab = MutableStateFlow<OrderTabState?>(null)
    val activeTabFlow: StateFlow<OrderTabState?> = _activeTab.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cartFlow: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _submitting = MutableStateFlow(false)
    val submittingFlow: StateFlow<Boolean> = _submitting.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val errorFlow: StateFlow<String?> = _error.asStateFlow()

    private val _confirmedOrder = MutableStateFlow<Order?>(null)
    val confirmedOrderFlow: StateFlow<Order?> = _confirmedOrder.asStateFlow()

    // Repositories/services will be injected as the remaining screens are migrated.
    private val menuService: MenuService
        get() = ApiClient.menuService()

    private val orderService: OrderService
        get() = ApiClient.orderService()

    // --- Tab lifecycle ---

    fun getActiveTab(): OrderTab? = tabs[activeId]

    fun ensureActiveTab() {
        if (tabs.isEmpty()) {
            createNewTab()
        } else if (tabs[activeId] == null) {
            activeId = tabs.keys.first()
            publishActive()
            publishCart()
        }
    }

    fun createNewTab(): Int {
        sequence++
        val tab = OrderTab(sequence, String.format(Locale.US, "Order#%03d", sequence))
        tabs[tab.id] = tab
        activeId = tab.id
        _error.value = ""
        publishStructure()
        return tab.id
    }

    fun switchTab(id: Int) {
        if (tabs.containsKey(id)) {
            activeId = id
            _error.value = ""
            publishActive()
            publishCart()
        }
    }

    fun removeActiveTab(): Int = removeTab(activeId)

    fun removeTab(id: Int): Int {
        if (!tabs.containsKey(id)) return -1
        val ids = tabs.keys.toList()
        val index = ids.indexOf(id)
        tabs.remove(id)
        _confirmedOrder.value = null
        _error.value = ""
        if (tabs.isEmpty()) {
            activeId = -1
            publishStructure()
            return -1
        }
        val remaining = tabs.keys.toList()
        activeId = remaining[minOf(index, remaining.size - 1)]
        publishStructure()
        return activeId
    }

    fun resetConfirmedOrder() {
        _confirmedOrder.value = null
    }

    fun clearError() {
        _error.value = null
    }

    // --- Checkout fields ---

    fun setCustomer(value: String) {
        val tab = getActiveTab() ?: return
        if (value == tab.customer) return
        tab.customer = value
        // Typing a name by hand detaches the order from a registered customer: the
        // id would otherwise point at someone the cashier just renamed over.
        val record = tab.customerRecord
        if (record != null) {
            val typed = value.trim()
            val stillNamed = record.nameValue.isNotEmpty() && record.nameValue == typed
            val identifiedByPhone = record.nameValue.isEmpty() && record.phoneValue == typed
            if (!stillNamed && !identifiedByPhone) {
                tab.customerRecord = null
            }
        }
        invalidatePendingOrder(tab)
    }

    /** Binds a registered customer to the order. The name travels with the id. */
    fun selectCustomer(customer: Customer?) {
        val tab = getActiveTab() ?: return
        if (customer == null) return
        tab.customerRecord = customer
        tab.customer = if (customer.nameValue.isEmpty()) customer.phoneValue else customer.nameValue
        invalidatePendingOrder(tab)
    }

    /** Returns the order to a walk-in: no id, no name. */
    fun clearCustomer() {
        val tab = getActiveTab() ?: return
        tab.customerRecord = null
        tab.customer = ""
        invalidatePendingOrder(tab)
    }

    fun getLinkedCustomer(typedName: String?): Customer? {
        val tab = getActiveTab() ?: return null
        val record = tab.customerRecord ?: return null
        val typed = typedName?.trim().orEmpty()
        val stillNamed = record.nameValue.isNotEmpty() && record.nameValue == typed
        val identifiedByPhone = record.nameValue.isEmpty() && record.phoneValue == typed
        return if (stillNamed || identifiedByPhone) record else null
    }

    fun setDiscount(value: String) {
        val tab = getActiveTab() ?: return
        if (value == tab.discount) return
        tab.discount = value
        invalidatePendingOrder(tab)
    }

    fun setRemark(value: String) {
        val tab = getActiveTab() ?: return
        if (value == tab.remark) return
        tab.remark = value
        invalidatePendingOrder(tab)
    }

    fun setOrderType(value: Int) {
        val tab = getActiveTab() ?: return
        if (value == tab.orderType) return
        tab.orderType = value
        invalidatePendingOrder(tab)
    }

    fun getActiveDiscount(): Double {
        val tab = getActiveTab() ?: return 0.0
        return try {
            (if (tab.discount.isEmpty()) "0" else tab.discount).toDouble()
        } catch (_: NumberFormatException) {
            0.0
        }
    }

    // --- Catalogue ---

    /** Resolves and memoises a product's customization groups. */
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
                    val body = response.body()
                    val data = body?.data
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

    // --- Cart ---

    fun addToCart(product: Product, sku: Sku) {
        addToCart(product, sku, emptyList(), 1)
    }

    fun addToCart(product: Product, sku: Sku, customizations: List<SelectedCustomization>) {
        addToCart(product, sku, customizations, 1)
    }

    fun addToCart(
        product: Product,
        sku: Sku,
        customizations: List<SelectedCustomization>,
        quantity: Int,
    ) {
        addToCart(product, sku, customizations, quantity, null)
    }

    fun addToCart(
        product: Product,
        sku: Sku,
        customizations: List<SelectedCustomization>,
        quantity: Int,
        remark: String?,
    ) {
        val tab = getActiveTab() ?: return
        val qty = maxOf(1, quantity)
        val note = normalizeRemark(remark)
        val optionIds = ArrayList<Int>()
        customizations.forEach { optionIds.addAll(it.repeatedOptionIds) }
        val key = CartItem.lineKey(product.id, sku.id, optionIds, note)
        val existing = tab.items.firstOrNull { key == it.lineKey }
        if (existing != null) {
            existing.addQuantity(qty)
            invalidatePendingOrder(tab)
            publishCart()
            return
        }
        tab.items.add(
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
        invalidatePendingOrder(tab)
        publishCart()
    }

    /** Trims a kitchen note; whitespace-only input means no note. */
    private fun normalizeRemark(value: String?): String? {
        if (value == null) return null
        return value.trim().ifEmpty { null }
    }

    fun increment(productId: Int, skuId: Int) {
        val tab = getActiveTab() ?: return
        val item = tab.items.firstOrNull {
            it.productId == productId && it.skuId == skuId
        }
        if (item != null) {
            item.addQuantity(1)
            invalidatePendingOrder(tab)
        }
        publishCart()
    }

    fun decrement(productId: Int, skuId: Int) {
        val tab = getActiveTab() ?: return
        val item = tab.items.firstOrNull {
            it.productId == productId && it.skuId == skuId
        }
        if (item != null) {
            item.addQuantity(-1)
            if (item.quantity <= 0) tab.items.remove(item)
        }
        invalidatePendingOrder(tab)
        publishCart()
    }

    fun increment(lineKey: String) {
        val tab = getActiveTab() ?: return
        val item = tab.items.firstOrNull { lineKey == it.lineKey }
        if (item != null) {
            item.addQuantity(1)
            invalidatePendingOrder(tab)
        }
        publishCart()
    }

    fun decrement(lineKey: String) {
        val tab = getActiveTab() ?: return
        val item = tab.items.firstOrNull { lineKey == it.lineKey }
        if (item != null) {
            item.addQuantity(-1)
            if (item.quantity <= 0) tab.items.remove(item)
        }
        invalidatePendingOrder(tab)
        publishCart()
    }

    fun removeLine(lineKey: String) {
        val tab = getActiveTab() ?: return
        tab.items.removeAll { lineKey == it.lineKey }
        invalidatePendingOrder(tab)
        publishCart()
    }

    fun getSubtotal(): Double {
        val tab = getActiveTab() ?: return 0.0
        return tab.items.sumOf { it.lineTotal }
    }

    // --- Confirm ---

    fun confirmOrder(customerName: String, discount: String, remark: String, orderType: Int) {
        if (_submitting.value) return
        val tab = getActiveTab()
        if (tab == null || tab.items.isEmpty()) {
            _error.value = "Cart is empty"
            return
        }
        _submitting.value = true
        val request = buildRequest(tab, customerName, discount, remark, orderType)
        confirmCall?.cancel()
        val call = orderService.confirmOrder(request, tab.idempotencyKey)
        confirmCall = call
        call.enqueue(object : Callback<ApiResponse<Order>> {
            override fun onResponse(
                call: Call<ApiResponse<Order>>,
                response: Response<ApiResponse<Order>>,
            ) {
                if (call.isCanceled) return
                _submitting.value = false
                val data = response.body()?.data
                if (response.isSuccessful && data != null) {
                    _confirmedOrder.value = data
                    _error.value = ""
                } else if (response.code() == 401 || response.code() == 403) {
                    // Session expiry is handled globally via SessionManager.
                } else {
                    _error.value = "Confirm order failed: HTTP ${response.code()}"
                }
            }

            override fun onFailure(call: Call<ApiResponse<Order>>, t: Throwable) {
                if (call.isCanceled) return
                _submitting.value = false
                _error.value = "Network error: ${t.message}"
            }
        })
    }

    override fun onCleared() {
        confirmCall?.cancel()
        super.onCleared()
    }

    private fun buildRequest(
        tab: OrderTab,
        customerName: String,
        discount: String,
        remark: String,
        orderType: Int,
    ): OrderRequest {
        // Group by product AND line note. The order service stores the note on
        // order_details, so two SKUs of the same product with different notes must
        // travel as two groups or one instruction would be lost.
        val grouped = LinkedHashMap<String, MutableList<CartItem>>()
        for (item in tab.items) {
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
        val linked = getLinkedCustomer(customerName)
        val customerId = linked?.id?.toInt() ?: OrderRequest.NO_CUSTOMER_ID
        val customerPhone = linked?.phoneValue ?: ""
        return OrderRequest(
            orderType,
            customerName,
            customerId,
            customerPhone,
            remark,
            details,
            discount,
        )
    }

    /** Any order-affecting edit rotates the idempotency key and drops the stale order. */
    private fun invalidatePendingOrder(tab: OrderTab) {
        tab.rotateIdempotencyKey()
        if (tab.id == activeId) {
            _confirmedOrder.value = null
            publishActive()
        }
    }

    private fun publishStructure() {
        _tabs.value = tabs.values.toList()
        publishActive()
        publishCart()
    }

    private fun publishActive() {
        _activeTabId.value = activeId
        _activeTab.value = tabs[activeId]?.toState()
    }

    private fun publishCart() {
        _cart.value = tabs[activeId]?.items?.map { it.copy() } ?: emptyList()
    }
}
