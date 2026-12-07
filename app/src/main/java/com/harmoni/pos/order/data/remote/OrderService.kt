package com.harmoni.pos.order.data.remote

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
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface OrderService {

    @GET("api/v1/order/page")
    fun dailyOrdersPage(
        @Query("limit") limit: Int,
        @Query("beforeId") beforeId: Int?,
    ): Call<ApiResponse<OrderPageResponse>>

    @GET("api/v1/order/table/{tableNumber}")
    fun tableOrders(@Path("tableNumber") tableNumber: String): Call<ApiResponse<TableOrdersResponse>>

    @POST("api/v1/order")
    fun confirmOrder(@Body request: OrderRequest): Call<ApiResponse<Order>>

    @POST("api/v1/order")
    fun confirmOrder(
        @Body request: OrderRequest,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): Call<ApiResponse<Order>>

    @POST("api/v1/order/items")
    fun appendOrderItems(@Body request: OrderItemsRequest): Call<ApiResponse<Order>>

    @PUT("api/v1/order")
    fun payOrder(@Body request: PaymentRequest): Call<ApiResponse<Order>>

    @PUT("api/v1/order/table/pay")
    fun payTableOrders(@Body request: TablePaymentRequest): Call<ApiResponse<List<Order>>>

    @POST("api/v1/order/table/discount")
    fun applyTableDiscount(@Body request: TableDiscountRequest): Call<ApiResponse<List<Order>>>

    @POST("api/v1/order/table/merge")
    fun mergeTables(@Body request: TableMergeRequest): Call<ApiResponse<TableMergeGroup>>

    @POST("api/v1/order/table/unmerge")
    fun unmergeTable(@Body request: TableUnmergeRequest): Call<ApiResponse<TableMergeGroup>>

    @GET("api/v1/order/table/merges")
    fun mergeGroups(): Call<ApiResponse<List<TableMergeGroup>>>

    @PUT("api/v1/order/{id}/void")
    fun voidOrder(@Path("id") orderId: Int): Call<ApiResponse<Any>>

    @GET("api/v1/reports/settlement")
    fun settlement(
        @Query("start") start: String,
        @Query("end") end: String,
    ): Call<ApiResponse<Settlement>>

    @GET("api/v1/reports/sales")
    fun salesReport(
        @Query("start") start: String,
        @Query("end") end: String,
    ): Call<ApiResponse<List<SalesReportRow>>>

    @GET("api/v1/reports/daily")
    fun dailyReport(
        @Query("start") start: String,
        @Query("end") end: String,
    ): Call<ApiResponse<List<DailyReportRow>>>

    @GET("api/v1/reports/order-volume")
    fun orderVolume(
        @Query("start") start: String,
        @Query("end") end: String,
    ): Call<ApiResponse<OrderVolume>>
}
