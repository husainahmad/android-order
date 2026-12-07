package com.harmoni.pos.order.data.remote

import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.DeviceConfiguration
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.ProductPageResponse
import com.harmoni.pos.order.data.model.User
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface MenuService {

    @GET("api/v1/category/tier")
    fun categories(): Call<ApiResponse<List<Category>>>

    @GET("api/v1/product/category/{id}/price")
    fun productsByCategory(@Path("id") categoryId: Int): Call<ApiResponse<List<Product>>>

    @GET("api/v1/product/category/{id}/price/page")
    fun productsByCategoryPage(
        @Path("id") categoryId: Int,
        @Query("limit") limit: Int,
        @Query("beforeId") beforeId: Int?,
    ): Call<ApiResponse<ProductPageResponse>>

    @GET("api/v1/product/{id}/customization")
    fun productCustomizations(@Path("id") productId: Int): Call<ApiResponse<List<ProductCustomization>>>

    @GET("api/v1/user/{username}")
    fun getUser(@Path("username") username: String): Call<ApiResponse<User>>

    @GET("api/v1/devices/configuration")
    fun deviceConfiguration(@Query("address") address: String): Call<ApiResponse<DeviceConfiguration>>
}
