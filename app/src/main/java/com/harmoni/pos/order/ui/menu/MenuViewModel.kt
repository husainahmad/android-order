package com.harmoni.pos.order.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.repository.ApiErrorMapper
import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.ui.error.AppErrorHandler
import com.harmoni.pos.order.domain.repository.MenuRepository
import com.harmoni.pos.order.util.Pagination
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MenuUiState(
    val categories: List<Category> = emptyList(),
    val products: List<Product> = emptyList(),
    val selectedCategoryId: Int = -1,
    val selectedCategoryName: String = "",
    val loadingCategories: Boolean = false,
    val loadingProducts: Boolean = false,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
)

@HiltViewModel
class MenuViewModel @Inject constructor(
    private val repository: MenuRepository,
    private val appErrorHandler: AppErrorHandler,
) : ViewModel() {

    private val _state = MutableStateFlow(MenuUiState())
    val state: StateFlow<MenuUiState> = _state.asStateFlow()

    private var nextCursor: Int? = null
    private var productsJob: Job? = null

    init {
        repository.cachedCategories()?.let { cached ->
            _state.update { it.copy(categories = cached) }
        }
    }

    fun loadCategories() {
        val current = _state.value
        if (current.loadingCategories) return
        if (current.categories.isNotEmpty() && current.selectedCategoryId >= 0) return
        _state.update { it.copy(loadingCategories = true, error = null) }
        viewModelScope.launch {
            repository.categories().fold(
                onSuccess = { data ->
                    _state.update { it.copy(categories = data, loadingCategories = false) }
                    if (_state.value.selectedCategoryId < 0) {
                        data.firstOrNull()?.let(::selectCategory)
                    }
                },
                onFailure = { throwable ->
                    _state.update {
                        it.copy(
                            loadingCategories = false,
                            error = throwable.toUserMessage("Failed to load categories"),
                        )
                    }
                    appErrorHandler.showSnackbar(ApiErrorMapper.map(throwable))
                },
            )
        }
    }

    fun selectCategory(category: Category) {
        _state.update {
            it.copy(
                selectedCategoryId = category.id,
                selectedCategoryName = category.name,
            )
        }
        loadProducts(reset = true)
    }

    fun clearSelection() {
        _state.update { it.copy(selectedCategoryId = -1, selectedCategoryName = "") }
    }

    fun loadNextPage() {
        val current = _state.value
        if (!current.hasMore || current.loadingMore || current.loadingProducts) return
        loadProducts(reset = false)
    }

    private fun loadProducts(reset: Boolean) {
        val categoryId = _state.value.selectedCategoryId
        if (categoryId < 0) return
        productsJob?.cancel()
        if (reset) {
            nextCursor = null
            _state.update {
                it.copy(
                    products = emptyList(),
                    hasMore = true,
                    loadingProducts = true,
                    loadingMore = false,
                    error = null,
                )
            }
        } else {
            _state.update { it.copy(loadingMore = true, error = null) }
        }
        val before = if (reset) null else nextCursor
        productsJob = viewModelScope.launch {
            repository.productsPage(categoryId, before, Pagination.PAGE_SIZE).fold(
                onSuccess = { page ->
                    if (_state.value.selectedCategoryId != categoryId) return@fold
                    nextCursor = page.getNextCursor()
                    _state.update { current ->
                        current.copy(
                            products = if (reset) {
                                page.getProducts()
                            } else {
                                current.products + page.getProducts()
                            },
                            hasMore = page.hasMore(),
                            loadingProducts = false,
                            loadingMore = false,
                        )
                    }
                },
                onFailure = { throwable ->
                    if (_state.value.selectedCategoryId != categoryId) return@fold
                    _state.update {
                        it.copy(
                            loadingProducts = false,
                            loadingMore = false,
                            error = throwable.toUserMessage("Failed to load products"),
                        )
                    }
                    appErrorHandler.showSnackbar(ApiErrorMapper.map(throwable))
                },
            )
        }
    }
}
