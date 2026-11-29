package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderItemsRequest
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.remote.OrderService
import javax.inject.Inject

interface OrderRepository {
    suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse>
    suspend fun loadSettlement(start: String, end: String): Result<Settlement>
    suspend fun voidOrder(id: Int): Result<Unit>
    suspend fun createOrder(request: OrderRequest, idempotencyKey: String): Result<Order> =
        Result.failure(UnsupportedOperationException())
    suspend fun appendOrderItems(request: OrderItemsRequest): Result<Order> =
        Result.failure(UnsupportedOperationException())
}

class DefaultOrderRepository @Inject constructor(
    private val orderService: OrderService,
) : OrderRepository {

    override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
        orderService.dailyOrdersPage(limit, beforeId)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty orders response")
            }

    override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
        orderService.settlement(start, end)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty settlement response")
            }

    override suspend fun voidOrder(id: Int): Result<Unit> =
        orderService.voidOrder(id)
            .awaitResult()
            .map { }

    override suspend fun createOrder(request: OrderRequest, idempotencyKey: String): Result<Order> =
        orderService.confirmOrder(request, idempotencyKey)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty order response")
            }

    override suspend fun appendOrderItems(request: OrderItemsRequest): Result<Order> =
        orderService.appendOrderItems(request)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty order response")
            }
}
