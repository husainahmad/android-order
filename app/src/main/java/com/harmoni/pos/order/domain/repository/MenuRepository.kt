package com.harmoni.pos.order.domain.repository

import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.ProductPageResponse

interface MenuRepository {
    suspend fun categories(forceRefresh: Boolean = false): Result<List<Category>>
    suspend fun productsPage(
        categoryId: Int,
        beforeId: Int?,
        limit: Int,
    ): Result<ProductPageResponse>

    suspend fun productCustomizations(productId: Int): Result<List<ProductCustomization>>

    fun cachedCategories(): List<Category>?
    fun prefetch()
    fun clearCache()
    fun onAuthenticated(username: String)
}
