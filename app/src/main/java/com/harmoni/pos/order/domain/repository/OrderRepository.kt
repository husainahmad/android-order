package com.harmoni.pos.order.domain.repository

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
import com.harmoni.pos.order.data.model.TableOrdersResponse
import com.harmoni.pos.order.data.model.TablePaymentRequest

interface OrderRepository {
    suspend fun loadOrdersPage(limit: Int, beforeId: Int?): Result<OrderPageResponse>
    suspend fun loadSettlement(start: String, end: String): Result<Settlement>
    suspend fun voidOrder(id: Int): Result<Unit>
    suspend fun payOrder(request: PaymentRequest): Result<Order> =
        Result.failure(UnsupportedOperationException())
    suspend fun loadSalesReport(start: String, end: String): Result<List<SalesReportRow>> =
        Result.failure(UnsupportedOperationException())
    suspend fun loadDailyReport(start: String, end: String): Result<List<DailyReportRow>> =
        Result.failure(UnsupportedOperationException())
    suspend fun loadOrderVolume(start: String, end: String): Result<OrderVolume> =
        Result.failure(UnsupportedOperationException())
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
    suspend fun mergeTables(sourceTableNumber: String, targetTableNumber: String): Result<TableMergeGroup> =
        Result.failure(UnsupportedOperationException())
    suspend fun unmergeTable(tableNumber: String): Result<TableMergeGroup> =
        Result.failure(UnsupportedOperationException())
    suspend fun loadMergeGroups(): Result<List<TableMergeGroup>> =
        Result.success(emptyList())
}
