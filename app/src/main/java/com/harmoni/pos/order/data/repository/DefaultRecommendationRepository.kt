package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.ApiResponse
import com.harmoni.pos.order.data.model.BestSellerResponse
import com.harmoni.pos.order.data.model.RecommendationCopyRequest
import com.harmoni.pos.order.data.model.RecommendationCopyResponse
import com.harmoni.pos.order.data.model.RecommendationRequest
import com.harmoni.pos.order.data.model.RecommendationResponse
import com.harmoni.pos.order.data.remote.RecommendationService
import com.harmoni.pos.order.domain.repository.RecommendationRepository
import javax.inject.Inject
import retrofit2.Call

class DefaultRecommendationRepository @Inject constructor(
    private val service: RecommendationService,
) : RecommendationRepository {

    override suspend fun suggestions(
        request: RecommendationRequest,
    ): Result<RecommendationResponse> =
        unwrap(service.recommendations(request), "Empty recommendation response")

    override suspend fun copy(
        request: RecommendationCopyRequest,
    ): Result<RecommendationCopyResponse> =
        service.recommendationCopy(request).awaitResult()

    override suspend fun bestSellers(limit: Int): Result<BestSellerResponse> =
        unwrap(service.bestSellers(limit), "Empty best-seller response")

    private suspend fun <T : Any> unwrap(
        call: Call<ApiResponse<T>>,
        emptyMessage: String,
    ): Result<T> = call.awaitResult().mapCatching { body ->
        body.data ?: throw ApiException(0, emptyMessage)
    }
}
