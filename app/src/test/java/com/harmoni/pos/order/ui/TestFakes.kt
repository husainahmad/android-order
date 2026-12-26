package com.harmoni.pos.order.ui

import com.harmoni.pos.order.core.printer.ReceiptFormatter
import com.harmoni.pos.order.core.printer.ReceiptPrinter
import com.harmoni.pos.order.core.storage.DeviceStore
import com.harmoni.pos.order.core.storage.TokenStore
import com.harmoni.pos.order.core.strings.StringResolver
import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.CreateCustomerRequest
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.CustomerPage
import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.data.model.BestSellerResponse
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.RecommendationCopyRequest
import com.harmoni.pos.order.data.model.RecommendationCopyResponse
import com.harmoni.pos.order.data.model.RecommendationRequest
import com.harmoni.pos.order.data.model.RecommendationResponse
import com.harmoni.pos.order.data.model.ProductPageResponse
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.model.User
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.domain.repository.CustomerRepository
import com.harmoni.pos.order.domain.repository.MenuRepository
import com.harmoni.pos.order.domain.repository.RecommendationRepository
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository

class FakeTokenStore(
    var storeIdValue: Int = 0,
    var usernameValue: String = "",
    var storeNameValue: String = "",
    var chainNameValue: String = "",
    var brandNameValue: String = "",
) : TokenStore {
    override fun setTokens(accessToken: String?, refreshToken: String?) = Unit
    override fun accessToken(): String = ""
    override fun refreshToken(): String = ""
    override fun refreshAccessToken(): String? = null
    override fun clear() = Unit
    override fun saveUser(user: User) = Unit
    override fun username(): String = usernameValue
    override fun storeId(): Int = storeIdValue
    override fun storeName(): String = storeNameValue
    override fun chainName(): String = chainNameValue
    override fun brandName(): String = brandNameValue
}

class FakeDeviceStore(
    var addressValue: String = "",
    var modeValue: String = "",
) : DeviceStore {
    override fun address(): String = addressValue
    override fun saveAddress(address: String) { addressValue = address }
    override fun clearAddress() { addressValue = "" }
    override fun mode(): String = modeValue
    override fun saveMode(mode: String?) { modeValue = mode.orEmpty() }
    override fun clearMode() { modeValue = "" }
}

class FakeStringResolver : StringResolver {
    override fun string(resId: Int): String = "res:$resId"
    override fun string(resId: Int, vararg args: Any): String = "res:$resId ${args.joinToString(",")}"
}

class FakeMenuRepository : MenuRepository {
    val categories = mutableListOf<Category>()

    override suspend fun categories(forceRefresh: Boolean): Result<List<Category>> =
        Result.success(categories)

    override suspend fun productsPage(
        categoryId: Int,
        beforeId: Int?,
        limit: Int,
    ): Result<ProductPageResponse> = Result.success(ProductPageResponse())

    override suspend fun productCustomizations(
        productId: Int,
    ): Result<List<ProductCustomization>> = Result.success(emptyList())

    override fun cachedCategories(): List<Category>? = null
    override fun prefetch() = Unit
    override fun clearCache() = Unit
    override fun onAuthenticated(username: String) = Unit
}

class FakeCustomerRepository : CustomerRepository {
    override suspend fun search(query: String, page: Int, size: Int): Result<CustomerPage> =
        Result.success(CustomerPage())

    override suspend fun create(request: CreateCustomerRequest): Result<Customer> =
        Result.failure(UnsupportedOperationException())
}

/** Minimal repository for use cases that are not exercised by a given test. */
class StubOrderRepository : OrderRepository {
    override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
        Result.failure(UnsupportedOperationException())

    override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
        Result.failure(UnsupportedOperationException())

    override suspend fun voidOrder(id: Int): Result<Unit> =
        Result.failure(UnsupportedOperationException())

    override suspend fun createOrder(
        request: OrderRequest,
        idempotencyKey: String,
    ): Result<Order> = Result.failure(UnsupportedOperationException())
}

class StubTableRepository : TableRepository {
    override suspend fun loadFloors(storeId: Int): Result<List<DiningFloor>> =
        Result.success(emptyList())

    override suspend fun loadTables(storeId: Int): Result<List<DiningTable>> =
        Result.success(emptyList())

    override suspend fun loadTable(tableId: Int): Result<DiningTable> =
        Result.failure(UnsupportedOperationException())

    override suspend fun updateTableStatus(
        tableId: Int,
        status: String,
        guestCount: Int?,
        reason: String?,
    ): Result<DiningTable> = Result.failure(UnsupportedOperationException())
}

class FakeReceiptPrinter : ReceiptPrinter {
    override val type: String = "network"
    override fun isReady(): Boolean = true
    override fun needsBluetoothPermission(): Boolean = false
    override fun isBluetoothPermissionGranted(): Boolean = true
    override fun print(
        text: String,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit,
    ) = onSuccess()
}

class FakeReceiptFormatter : ReceiptFormatter {
    override fun orderReceipt(order: Order): String = "receipt"
    override fun orderKitchen(order: Order): String = "kitchen"
    override fun orderKitchenTickets(order: Order): List<String> = listOf("kitchen")
    override fun cartKitchen(items: List<CartItem>, customer: String): String = "kitchen"
    override fun tableReceipt(
        table: String?,
        orders: List<Order>,
        subtotal: Double,
        serviceCharge: Double,
        tax: Double,
        total: Double,
        customer: String,
        paymentName: String,
    ): String = "table-receipt"

    override fun settlement(settlement: Settlement): String = "settlement"
}

class FakeRecommendationRepository : RecommendationRepository {
    override suspend fun suggestions(
        request: RecommendationRequest,
    ): Result<RecommendationResponse> = Result.success(RecommendationResponse())

    override suspend fun copy(
        request: RecommendationCopyRequest,
    ): Result<RecommendationCopyResponse> = Result.success(RecommendationCopyResponse())

    override suspend fun bestSellers(limit: Int): Result<BestSellerResponse> =
        Result.success(BestSellerResponse())
}
