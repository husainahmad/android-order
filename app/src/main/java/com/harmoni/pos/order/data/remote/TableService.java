package com.harmoni.pos.order.data.remote;

import com.harmoni.pos.order.data.model.ApiResponse;
import com.harmoni.pos.order.data.model.DiningFloor;
import com.harmoni.pos.order.data.model.DiningTable;
import com.harmoni.pos.order.data.model.Order;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface TableService {

    @GET("api/v1/floor/store/{storeId}")
    Call<ApiResponse<List<DiningFloor>>> floorsByStore(@Path("storeId") int storeId);

    @GET("api/v1/table/store/{storeId}")
    Call<ApiResponse<List<DiningTable>>> tablesByStore(@Path("storeId") int storeId);

    @GET("api/v1/table/{id}")
    Call<ApiResponse<DiningTable>> table(@Path("id") int tableId);

    @GET("api/v1/table/{id}/orders")
    Call<ApiResponse<List<Order>>> tableOrders(@Path("id") int tableId);
}
