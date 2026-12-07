package com.harmoni.pos.order.domain.repository

import com.harmoni.pos.order.data.model.BestSellerResponse
import com.harmoni.pos.order.data.model.RecommendationCopyRequest
import com.harmoni.pos.order.data.model.RecommendationCopyResponse
import com.harmoni.pos.order.data.model.RecommendationRequest
import com.harmoni.pos.order.data.model.RecommendationResponse

interface RecommendationRepository {
    suspend fun suggestions(request: RecommendationRequest): Result<RecommendationResponse>
    suspend fun copy(request: RecommendationCopyRequest): Result<RecommendationCopyResponse>
    suspend fun bestSellers(limit: Int): Result<BestSellerResponse>
}
