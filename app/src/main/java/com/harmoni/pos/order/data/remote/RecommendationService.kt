package com.harmoni.pos.order.data.remote

import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.BestSellerResponse
import com.harmoni.pos.order.data.model.RecommendationCopyRequest
import com.harmoni.pos.order.data.model.RecommendationCopyResponse
import com.harmoni.pos.order.data.model.RecommendationRequest
import com.harmoni.pos.order.data.model.RecommendationResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/** Checkout recommendations and the sales-derived best-seller ranking. */
interface RecommendationService {

    @POST("api/v1/recommendations")
    fun recommendations(@Body request: RecommendationRequest): Call<ApiResponse<RecommendationResponse>>

    @POST("api/v1/ai/recommendation-copy")
    fun recommendationCopy(@Body request: RecommendationCopyRequest): Call<RecommendationCopyResponse>

    @GET("api/v1/best-sellers")
    fun bestSellers(@Query("limit") limit: Int): Call<ApiResponse<BestSellerResponse>>
}
