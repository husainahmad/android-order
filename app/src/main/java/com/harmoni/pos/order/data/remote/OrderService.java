package com.harmoni.pos.order.data.remote;

import com.harmoni.pos.order.data.model.ApiResponse;
import com.harmoni.pos.order.data.model.DailyReportRow;
import com.harmoni.pos.order.data.model.Order;
import com.harmoni.pos.order.data.model.OrderItemsRequest;
import com.harmoni.pos.order.data.model.OrderPageResponse;
import com.harmoni.pos.order.data.model.OrderRequest;
import com.harmoni.pos.order.data.model.OrderVolume;
import com.harmoni.pos.order.data.model.PaymentRequest;
import com.harmoni.pos.order.data.model.SalesReportRow;
import com.harmoni.pos.order.data.model.Settlement;
import com.harmoni.pos.order.data.model.TableDiscountRequest;
import com.harmoni.pos.order.data.model.TableMergeGroup;
import com.harmoni.pos.order.data.model.TableMergeRequest;
import com.harmoni.pos.order.data.model.TableOrdersResponse;
import com.harmoni.pos.order.data.model.TablePaymentRequest;
import com.harmoni.pos.order.data.model.TableUnmergeRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface OrderService {

    @GET("api/v1/order/page")
    Call<ApiResponse<OrderPageResponse>> dailyOrdersPage(@Query("limit") int limit,
                                                         @Query("beforeId") Integer beforeId);

    @GET("api/v1/order/table/{tableNumber}")
    Call<ApiResponse<TableOrdersResponse>> tableOrders(@Path("tableNumber") String tableNumber);

    @POST("api/v1/order")
    Call<ApiResponse<Order>> confirmOrder(@Body OrderRequest request);

    @POST("api/v1/order")
    Call<ApiResponse<Order>> confirmOrder(@Body OrderRequest request,
                                          @Header("Idempotency-Key") String idempotencyKey);

    @POST("api/v1/order/items")
    Call<ApiResponse<Order>> appendOrderItems(@Body OrderItemsRequest request);

    @PUT("api/v1/order")
    Call<ApiResponse<Order>> payOrder(@Body PaymentRequest request);

    @PUT("api/v1/order/table/pay")
    Call<ApiResponse<List<Order>>> payTableOrders(@Body TablePaymentRequest request);

    @POST("api/v1/order/table/discount")
    Call<ApiResponse<List<Order>>> applyTableDiscount(@Body TableDiscountRequest request);

    @POST("api/v1/order/table/merge")
    Call<ApiResponse<TableMergeGroup>> mergeTables(@Body TableMergeRequest request);

    @POST("api/v1/order/table/unmerge")
    Call<ApiResponse<TableMergeGroup>> unmergeTable(@Body TableUnmergeRequest request);

    @GET("api/v1/order/table/merges")
    Call<ApiResponse<List<TableMergeGroup>>> mergeGroups();

    @PUT("api/v1/order/{id}/void")
    Call<ApiResponse<Object>> voidOrder(@Path("id") int orderId);

    @GET("api/v1/reports/settlement")
    Call<ApiResponse<Settlement>> settlement(@Query("start") String start, @Query("end") String end);

    @GET("api/v1/reports/sales")
    Call<ApiResponse<List<SalesReportRow>>> salesReport(@Query("start") String start, @Query("end") String end);

    @GET("api/v1/reports/daily")
    Call<ApiResponse<List<DailyReportRow>>> dailyReport(@Query("start") String start, @Query("end") String end);

    @GET("api/v1/reports/order-volume")
    Call<ApiResponse<OrderVolume>> orderVolume(@Query("start") String start, @Query("end") String end);
}
