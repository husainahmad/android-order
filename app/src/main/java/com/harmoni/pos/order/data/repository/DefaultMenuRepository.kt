package com.harmoni.pos.order.data.repository

import android.content.Context
import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.ProductPageResponse
import com.harmoni.pos.order.data.remote.MenuService
import com.harmoni.pos.order.di.ApplicationScope
import com.harmoni.pos.order.domain.repository.MenuRepository
import com.harmoni.pos.order.util.JsonCache
import com.harmoni.pos.order.util.Pagination
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Injects the menu catalogue. Categories are tier-scoped, so the disk cache is only
 * valid for the user that populated it; it is invalidated when a different user signs in.
 */
@Singleton
class DefaultMenuRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val menuService: MenuService,
    @ApplicationScope private val appScope: CoroutineScope,
) : MenuRepository {

    private val categoriesMutex = Mutex()
    private val productPagesMutex = Mutex()

    @Volatile
    private var memoryCategories: List<Category>? = null

    private val memoryProductPages = ConcurrentHashMap<Int, ProductPageResponse>()

    override suspend fun categories(forceRefresh: Boolean): Result<List<Category>> =
        categoriesMutex.withLock {
            if (!forceRefresh) {
                memoryCategories?.let { return@withLock Result.success(it) }
                val disk = withContext(Dispatchers.IO) { JsonCache.readCategories(context) }
                if (disk != null) {
                    memoryCategories = disk
                    return@withLock Result.success(disk)
                }
            }

            val result = menuService.categories().awaitResult()
            val body = result.getOrNull()
                ?: return@withLock Result.failure(
                    result.exceptionOrNull() ?: ApiException(0, "Empty categories response"),
                )
            val data = body.getData()
                ?: return@withLock Result.failure(ApiException(0, "Empty categories response"))
            memoryCategories = data
            withContext(Dispatchers.IO) { JsonCache.writeCategories(context, data) }
            Result.success(data)
        }

    override suspend fun productsPage(
        categoryId: Int,
        beforeId: Int?,
        limit: Int,
    ): Result<ProductPageResponse> = productPagesMutex.withLock {
        val firstPage = beforeId == null
        if (firstPage) {
            memoryProductPages[categoryId]?.let { return@withLock Result.success(it) }
        }

        val result = menuService.productsByCategoryPage(categoryId, limit, beforeId).awaitResult()
        val body = result.getOrNull()
            ?: return@withLock Result.failure(
                result.exceptionOrNull() ?: ApiException(0, "Empty product page response"),
            )
        val page = body.getData()
            ?: return@withLock Result.failure(ApiException(0, "Empty product page response"))

        if (firstPage) {
            memoryProductPages[categoryId] = page
            val products = page.getProducts()
            withContext(Dispatchers.IO) {
                JsonCache.writeProducts(context, categoryId, products)
            }
        }
        Result.success(page)
    }

    override suspend fun productCustomizations(
        productId: Int,
    ): Result<List<ProductCustomization>> {
        val result = menuService.productCustomizations(productId).awaitResult()
        val body = result.getOrNull()
            ?: return Result.failure(
                result.exceptionOrNull() ?: ApiException(0, "Empty customization response"),
            )
        val data = body.getData()
            ?: return Result.failure(ApiException(0, "Empty customization response"))
        return Result.success(data)
    }

    override fun cachedCategories(): List<Category>? = memoryCategories

    override fun prefetch() {
        appScope.launch {
            categories().onSuccess { categories ->
                categories.firstOrNull()?.let { category ->
                    productsPage(category.id, null, Pagination.PAGE_SIZE)
                }
            }
        }
    }

    override fun clearCache() {
        memoryCategories = null
        memoryProductPages.clear()
        appScope.launch { withContext(Dispatchers.IO) { JsonCache.clear(context) } }
    }

    override fun onAuthenticated(username: String) {
        if (username.isBlank()) return
        val prefs = context.getSharedPreferences(MENU_PREFS, Context.MODE_PRIVATE)
        val owner = prefs.getString(KEY_OWNER, null)
        if (!username.equals(owner)) {
            if (owner != null) clearCache()
            prefs.edit().putString(KEY_OWNER, username).apply()
        }
    }

    private companion object {
        const val MENU_PREFS = "menu_cache_prefs"
        const val KEY_OWNER = "owner"
    }
}
