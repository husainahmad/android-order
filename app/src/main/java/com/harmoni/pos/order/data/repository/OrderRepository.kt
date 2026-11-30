package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderItemsRequest
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.model.TableDiscountRequest
import com.harmoni.pos.order.data.model.TableOrdersResponse
import com.harmoni.pos.order.data.model.TablePaymentRequest
import com.harmoni.pos.order.data.remote.OrderService
import retrofit2.Call
import javax.inject.Inject

interface OrderRepository {
    suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse>
    suspend fun loadSettlement(start: String, end: String): Result<Settlement>
    suspend fun voidOrder(id: Int): Result<Unit>
    suspend fun loadTableOrders(tableNumber: String): Result<TableOrdersResponse> =
        Result.success(TableOrdersResponse())
    suspend fun loadRunningTotal(tableNumber: String): Result<Double> =
        loadTableOrders(tableNumber).map { it.runningTotal }
    suspend fun createOrder(request: OrderRequest, idempotencyKey: String): Result<Order> =
        Result.failure(UnsupportedOperationException())
    suspend fun appendOrderItems(request: OrderItemsRequest): Result<Order> =
        Result.failure(UnsupportedOperationException())
    suspend fun payTableOrders(request: TablePaymentRequest): Result<List<Order>> =
        Result.failure(UnsupportedOperationException())
    suspend fun applyTableDiscount(request: TableDiscountRequest): Result<List<Order>> =
        Result.failure(UnsupportedOperationException())
}

class DefaultOrderRepository @Inject constructor(
    private val orderService: OrderService,
) : OrderRepository {

    override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
        unwrap(orderService.dailyOrdersPage(limit, beforeId), "Empty orders response")

    override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
        unwrap(orderService.settlement(start, end), "Empty settlement response")

    override suspend fun voidOrder(id: Int): Result<Unit> =
        orderService.voidOrder(id).awaitResult().map { }

    override suspend fun loadTableOrders(tableNumber: String): Result<TableOrdersResponse> =
        unwrap(orderService.tableOrders(tableNumber), "Empty table orders response")

    override suspend fun createOrder(request: OrderRequest, idempotencyKey: String): Result<Order> =
        unwrap(orderService.confirmOrder(request, idempotencyKey), "Empty order response")

    override suspend fun appendOrderItems(request: OrderItemsRequest): Result<Order> =
        unwrap(orderService.appendOrderItems(request), "Empty order response")

    override suspend fun payTableOrders(request: TablePaymentRequest): Result<List<Order>> =
        unwrap(orderService.payTableOrders(request), "Empty payment response")

    override suspend fun applyTableDiscount(request: TableDiscountRequest): Result<List<Order>> =
        unwrap(orderService.applyTableDiscount(request), "Empty discount response")

    private suspend fun <T : Any> unwrap(call: Call<ApiResponse<T>>, emptyMessage: String): Result<T> =
        call.awaitResult().mapCatching { body ->
            body.getData() ?: throw ApiException(0, emptyMessage)
        }
}
