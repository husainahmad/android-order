package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.DailyReportRow
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderItemsRequest
import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.data.model.OrderVolume
import com.harmoni.pos.order.data.model.PaymentRequest
import com.harmoni.pos.order.data.model.SalesReportRow
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.model.TableDiscountRequest
import com.harmoni.pos.order.data.model.TableMergeGroup
import com.harmoni.pos.order.data.model.TableMergeRequest
import com.harmoni.pos.order.data.model.TableOrdersResponse
import com.harmoni.pos.order.data.model.TablePaymentRequest
import com.harmoni.pos.order.data.model.TableUnmergeRequest
import com.harmoni.pos.order.data.remote.OrderService
import com.harmoni.pos.order.domain.repository.OrderRepository
import retrofit2.Call
import javax.inject.Inject

class DefaultOrderRepository @Inject constructor(
    private val orderService: OrderService,
) : OrderRepository {

    override suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse> =
        unwrap(orderService.dailyOrdersPage(limit, beforeId), "Empty orders response")

    override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
        unwrap(orderService.settlement(start, end), "Empty settlement response")

    override suspend fun voidOrder(id: Int): Result<Unit> =
        orderService.voidOrder(id).awaitResult().map { }

    override suspend fun payOrder(request: PaymentRequest): Result<Order> =
        unwrap(orderService.payOrder(request), "Empty payment response")

    override suspend fun loadSalesReport(start: String, end: String): Result<List<SalesReportRow>> =
        unwrap(orderService.salesReport(start, end), "Empty sales report response")

    override suspend fun loadDailyReport(start: String, end: String): Result<List<DailyReportRow>> =
        unwrap(orderService.dailyReport(start, end), "Empty daily report response")

    override suspend fun loadOrderVolume(start: String, end: String): Result<OrderVolume> =
        unwrap(orderService.orderVolume(start, end), "Empty order volume response")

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

    override suspend fun mergeTables(
        sourceTableNumber: String,
        targetTableNumber: String,
    ): Result<TableMergeGroup> =
        unwrap(
            orderService.mergeTables(TableMergeRequest(sourceTableNumber, targetTableNumber)),
            "Empty merge response",
        )

    override suspend fun unmergeTable(tableNumber: String): Result<TableMergeGroup> =
        unwrap(
            orderService.unmergeTable(TableUnmergeRequest(tableNumber)),
            "Empty unmerge response",
        )

    override suspend fun loadMergeGroups(): Result<List<TableMergeGroup>> =
        unwrap(orderService.mergeGroups(), "Empty merge groups response")

    private suspend fun <T : Any> unwrap(call: Call<ApiResponse<T>>, emptyMessage: String): Result<T> =
        call.awaitResult().mapCatching { body ->
            body.getData() ?: throw ApiException(0, emptyMessage)
        }
}
