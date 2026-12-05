package com.harmoni.pos.order.ui.orderform

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.core.printer.ReceiptFormatter
import com.harmoni.pos.order.core.printer.ReceiptPrinter
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.ui.common.ProductCustomizationCallback
import com.harmoni.pos.order.ui.common.loadProductCustomizations
import com.harmoni.pos.order.domain.cart.CartLines
import com.harmoni.pos.order.domain.usecase.CalculateCartTotalsUseCase
import com.harmoni.pos.order.domain.usecase.LoadProductCustomizationsUseCase
import com.harmoni.pos.order.domain.usecase.CreateOrderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.LinkedHashMap
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Activity-scoped order workspace state: open order tabs, the active cart,
 * checkout fields, submission state and the last confirmed order.
 *
 * Compose consumers collect the `*Flow` properties, which publish immutable snapshots.
 */
@HiltViewModel
class OrderFormViewModel @Inject constructor(
    private val createOrderUseCase: CreateOrderUseCase,
    private val calculateCartTotals: CalculateCartTotalsUseCase,
    private val loadProductCustomizations: LoadProductCustomizationsUseCase,
    private val printer: ReceiptPrinter,
    private val formatter: ReceiptFormatter,
) : ViewModel() {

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
        val subtotal: Double = 0.0,
        val discountValue: Double = 0.0,
        val total: Double = 0.0,
    )

    private val tabs = LinkedHashMap<Int, OrderTab>()
    private var activeId = -1
    private var sequence = 0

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
        if (record != null && !record.matchesTypedValue(value)) {
            tab.customerRecord = null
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
        return tab.customerRecord?.takeIf { it.matchesTypedValue(typedName) }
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

    fun getActiveDiscount(): Double = getActiveTab()?.discount.toDiscountValue()

    // --- Catalogue ---

    /** Resolves and memoises a product's customization groups. */
    fun loadCustomizations(productId: Int, callback: ProductCustomizationCallback) {
        viewModelScope.loadProductCustomizations(loadProductCustomizations, productId, callback)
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
        CartLines.add(tab.items, product, sku, customizations, quantity, remark)
        invalidatePendingOrder(tab)
        publishCart()
    }

    fun increment(lineKey: String) {
        val tab = getActiveTab() ?: return
        CartLines.increment(tab.items, lineKey)
        invalidatePendingOrder(tab)
        publishCart()
    }

    fun decrement(lineKey: String) {
        val tab = getActiveTab() ?: return
        CartLines.decrement(tab.items, lineKey)
        invalidatePendingOrder(tab)
        publishCart()
    }

    fun removeLine(lineKey: String) {
        val tab = getActiveTab() ?: return
        CartLines.remove(tab.items, lineKey)
        invalidatePendingOrder(tab)
        publishCart()
    }

    fun getSubtotal(): Double {
        val items = getActiveTab()?.items?.toList() ?: return 0.0
        return calculateCartTotals(items, 0.0).subtotal
    }

    // --- Printing ---

    fun buildKitchenText(): String {
        val tab = getActiveTab() ?: return ""
        return formatter.cartKitchen(tab.items.toList(), tab.customer)
    }

    fun needsKitchenPrintPermission(): Boolean = printer.needsBluetoothPermission()

    fun printKitchen(onResult: (Boolean, String?) -> Unit) {
        printer.print(
            text = buildKitchenText(),
            onSuccess = { onResult(true, null) },
            onError = { message -> onResult(false, message) },
        )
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
        viewModelScope.launch {
            val result = createOrderUseCase(
                items = tab.items.toList(),
                customerName = customerName,
                discount = discount,
                remark = remark,
                orderType = orderType,
                linkedCustomer = getLinkedCustomer(customerName),
                idempotencyKey = tab.idempotencyKey,
            )
            result.fold(
                onSuccess = { order ->
                    _confirmedOrder.value = order
                    _error.value = ""
                },
                onFailure = { throwable ->
                    _error.value = throwable.toUserMessage("Confirm order failed") ?: ""
                },
            )
            _submitting.value = false
        }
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
        val tab = tabs[activeId]
        _activeTab.value = if (tab == null) {
            null
        } else {
            val totals = calculateCartTotals(
                tab.items.map { it.copy() },
                tab.discount.toDiscountValue(),
            )
            tab.toState().copy(
                subtotal = totals.subtotal,
                discountValue = totals.discountValue,
                total = totals.total,
            )
        }
    }

    private fun publishCart() {
        _cart.value = tabs[activeId]?.items?.map { it.copy() } ?: emptyList()
    }

}

private fun Customer.matchesTypedValue(value: String?): Boolean {
    val typed = value?.trim().orEmpty()
    val stillNamed = nameValue.isNotEmpty() && nameValue == typed
    val identifiedByPhone = nameValue.isEmpty() && phoneValue == typed
    return stillNamed || identifiedByPhone
}

private fun String?.toDiscountValue(): Double = this?.toDoubleOrNull() ?: 0.0
