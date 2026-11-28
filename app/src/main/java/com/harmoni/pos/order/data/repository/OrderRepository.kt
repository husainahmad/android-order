package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.remote.OrderService
import javax.inject.Inject

interface OrderRepository {
    suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse>
    suspend fun loadSettlement(start: String, end: String): Result<Settlement>
    suspend fun voidOrder(id: Int): Result<Unit>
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
}
