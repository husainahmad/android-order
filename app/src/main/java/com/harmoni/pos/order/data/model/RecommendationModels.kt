package com.harmoni.pos.order.data.model

/** One cart line sent to the recommendation engine. */
data class RecommendationItemRequest(
    val productId: Int,
    val categoryId: Int?,
    val skuId: Int,
    val quantity: Int,
)

data class RecommendationRequest(
    val customerId: Long?,
    val orderType: String?,
    val language: String,
    val limit: Int,
    val items: List<RecommendationItemRequest>,
)

data class RecommendationResponse(
    val suggestions: List<RecommendationSuggestion> = emptyList(),
)

/** A display-only suggestion; checkout reprices it through the normal cart path. */
data class RecommendationSuggestion(
    val productId: Int,
    val skuId: Int,
    val categoryId: Int?,
    val name: String,
    val skuName: String?,
    val imageUrl: String?,
    val price: Double,
    val reason: String,
    val score: Double,
    val requiresCustomization: Boolean,
    val copy: String? = null,
)

data class RecommendationCopyRequest(
    val language: String,
    val cartNames: List<String>,
    val maxCharacters: Int,
    val candidates: List<Candidate>,
) {
    data class Candidate(
        val productId: Int,
        val name: String,
        val reason: String,
    )
}

data class RecommendationCopyResponse(
    val copies: List<Copy> = emptyList(),
) {
    data class Copy(
        val productId: Int,
        val copy: String,
    )
}

data class BestSellerResponse(
    val window: String? = null,
    val computedAt: String? = null,
    val products: List<BestSellerProduct> = emptyList(),
)

data class BestSellerProduct(
    val productId: Int,
    val units: Int,
    val revenue: Double? = null,
)
