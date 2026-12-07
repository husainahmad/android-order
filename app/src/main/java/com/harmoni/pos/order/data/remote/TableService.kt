package com.harmoni.pos.order.data.remote

import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.TableLayoutRequest
import com.harmoni.pos.order.data.model.TableStatusRequest
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TableService {

    @GET("api/v1/floor/store/{storeId}")
    fun floorsByStore(@Path("storeId") storeId: Int): Call<ApiResponse<List<DiningFloor>>>

    @GET("api/v1/table/store/{storeId}")
    fun tablesByStore(@Path("storeId") storeId: Int): Call<ApiResponse<List<DiningTable>>>

    @GET("api/v1/table/{id}")
    fun table(@Path("id") tableId: Int): Call<ApiResponse<DiningTable>>

    @POST("api/v1/table/{id}/status")
    fun updateTableStatus(
        @Path("id") tableId: Int,
        @Body request: TableStatusRequest,
    ): Call<ApiResponse<DiningTable>>

    @PUT("api/v1/table/layout")
    fun updateLayout(@Body layouts: List<TableLayoutRequest>): Call<ApiResponse<Int>>
}
