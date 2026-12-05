package com.harmoni.pos.order.domain.usecase

import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.domain.repository.MenuRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves and memoises a product's customization groups. Shared across order
 * workspaces so the same product is fetched at most once per app process.
 */
@Singleton
class LoadProductCustomizationsUseCase @Inject constructor(
    private val menuRepository: MenuRepository,
) {

    private val cache = HashMap<Int, List<ProductCustomization>>()

    suspend operator fun invoke(productId: Int): Result<List<ProductCustomization>> {
        cache[productId]?.let { return Result.success(it) }
        return menuRepository.productCustomizations(productId).onSuccess { data ->
            cache[productId] = data
        }
    }
}
