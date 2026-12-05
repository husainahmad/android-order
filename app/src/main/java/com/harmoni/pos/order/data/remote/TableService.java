package com.harmoni.pos.order.data.remote;

import com.harmoni.pos.order.data.model.ApiResponse;
import com.harmoni.pos.order.data.model.DiningFloor;
import com.harmoni.pos.order.data.model.DiningTable;
import com.harmoni.pos.order.data.model.TableLayoutRequest;
import com.harmoni.pos.order.data.model.TableStatusRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface TableService {

    @GET("api/v1/floor/store/{storeId}")
    Call<ApiResponse<List<DiningFloor>>> floorsByStore(@Path("storeId") int storeId);

    @GET("api/v1/table/store/{storeId}")
    Call<ApiResponse<List<DiningTable>>> tablesByStore(@Path("storeId") int storeId);

    @GET("api/v1/table/{id}")
    Call<ApiResponse<DiningTable>> table(@Path("id") int tableId);

    @POST("api/v1/table/{id}/status")
    Call<ApiResponse<DiningTable>> updateTableStatus(
            @Path("id") int tableId,
            @Body TableStatusRequest request);

    @PUT("api/v1/table/layout")
    Call<ApiResponse<Integer>> updateLayout(@Body List<TableLayoutRequest> layouts);
}
