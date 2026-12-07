package com.harmoni.pos.order.ui.orderform

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.RecommendationSuggestion
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.ui.common.filterProducts
import com.harmoni.pos.order.ui.common.rememberPrintRequest
import com.harmoni.pos.order.ui.common.rememberProductQuantities
import com.harmoni.pos.order.ui.designsystem.PosSegmentedControl
import com.harmoni.pos.order.ui.designsystem.SegmentOption
import com.harmoni.pos.order.ui.menu.MenuViewModel
import com.harmoni.pos.order.ui.payment.PaymentViewModel
import com.harmoni.pos.order.ui.theme.LocalPosExtraColors
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.Pagination
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderFormScreen(
    viewModel: OrderFormViewModel,
    paymentViewModel: PaymentViewModel,
    menuViewModel: MenuViewModel,
    onProductClick: (Product) -> Unit,
    onCustomerClick: () -> Unit,
) {
    val context = LocalContext.current
    val cart by viewModel.cartFlow.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTabFlow.collectAsStateWithLifecycle()
    val submitting by viewModel.submittingFlow.collectAsStateWithLifecycle()
    val formError by viewModel.errorFlow.collectAsStateWithLifecycle()
    val menuState by menuViewModel.state.collectAsStateWithLifecycle()
    val bestSellerIds by viewModel.bestSellerIdsFlow.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestionsFlow.collectAsStateWithLifecycle()

    var query by rememberSaveable { mutableStateOf("") }
    var listMode by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var localError by remember { mutableStateOf<String?>(null) }
    var showConfirm by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var pendingPrint by remember { mutableStateOf(false) }

    LaunchedEffect(menuViewModel) {
        viewModel.ensureActiveTab()
        menuViewModel.loadCategories()
        viewModel.loadBestSellersIfNeeded()
        viewModel.requestRecommendations()
    }

    fun printKitchen() {
        Toast.makeText(context, context.getString(R.string.kitchen_print), Toast.LENGTH_SHORT)
            .show()
        viewModel.printKitchen { success, message ->
            if (success) {
                Toast.makeText(
                    context,
                    context.getString(R.string.kitchen_print) + " sent",
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.print_failed, message.orEmpty()),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    val requestPrint = rememberPrintRequest(
        needsPermission = viewModel::needsKitchenPrintPermission,
        onPrint = {
            if (pendingPrint) printKitchen()
            pendingPrint = false
        },
        onPermissionRequesting = {
            Toast.makeText(
                context,
                context.getString(R.string.bluetooth_permission_requesting),
                Toast.LENGTH_SHORT,
            ).show()
        },
        onPermissionDenied = {
            pendingPrint = false
            Toast.makeText(
                context,
                context.getString(R.string.bluetooth_permission_denied),
                Toast.LENGTH_LONG,
            ).show()
        },
    )

    val filtered = remember(menuState.products, query) {
        filterProducts(menuState.products, query)
    }
    val quantities = rememberProductQuantities(cart)
    val imagesByProduct = remember(menuState.products) {
        menuState.products.mapNotNull { product ->
            product.productImage?.url
                ?.takeIf { it.isNotBlank() }
                ?.let { product.id to it }
        }.toMap()
    }
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    LaunchedEffect(gridState, filtered.size, menuState.hasMore) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastIndex ->
                if (menuState.hasMore && !menuState.loadingMore &&
                    lastIndex >= filtered.size - Pagination.PREFETCH_DISTANCE
                ) {
                    menuViewModel.loadNextPage()
                }
            }
    }

    LaunchedEffect(listState, filtered.size, menuState.hasMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastIndex ->
                if (menuState.hasMore && !menuState.loadingMore &&
                    lastIndex >= filtered.size - Pagination.PREFETCH_DISTANCE
                ) {
                    menuViewModel.loadNextPage()
                }
            }
    }

    val orderType = activeTab?.orderType ?: 1
    val subtotal = activeTab?.subtotal ?: 0.0
    val discount = activeTab?.discountValue ?: 0.0
    val total = activeTab?.total ?: 0.0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val wide = maxWidth >= 600.dp
        Row(Modifier.fillMaxSize()) {
            CategoryRail(
                categories = menuState.categories,
                selectedId = menuState.selectedCategoryId,
                loading = menuState.loadingCategories,
                onSelect = menuViewModel::selectCategory,
                modifier = Modifier
                    .weight(if (wide) 0.16f else 0.22f)
                    .fillMaxHeight(),
            )
            ProductPane(
                query = query,
                onQueryChange = { query = it },
                categoryName = menuState.selectedCategoryName,
                products = filtered,
                quantities = quantities,
                bestSellerIds = bestSellerIds,
                loading = menuState.loadingProducts,
                loadingMore = menuState.loadingMore,
                error = menuState.error,
                gridState = gridState,
                listState = listState,
                listMode = listMode,
                onToggleMode = { listMode = !listMode },
                onSeeAll = {
                    query = ""
                    scope.launch { gridState.scrollToItem(0) }
                },
                onProductClick = onProductClick,
                modifier = Modifier
                    .weight(if (wide) 0.50f else 0.38f)
                    .fillMaxHeight(),
            )
            OrderPane(
                viewModel = viewModel,
                cart = cart,
                activeTab = activeTab,
                submitting = submitting,
                subtotal = subtotal,
                discount = discount,
                total = total,
                images = imagesByProduct,
                suggestions = suggestions,
                onAddSuggestion = viewModel::addSuggestion,
                onDismissSuggestion = viewModel::dismissSuggestion,
                onCustomerClick = onCustomerClick,
                onPreviewClick = { showPreview = true },
                onPrintClick = {
                    if (cart.isEmpty()) {
                        localError = context.getString(R.string.cart_empty)
                    } else {
                        pendingPrint = true
                        requestPrint()
                    }
                },
                onConfirmClick = {
                    if (cart.isEmpty()) {
                        localError = context.getString(R.string.cart_empty)
                    } else {
                        viewModel.setCustomer(activeTab?.customer.orEmpty())
                        viewModel.setDiscount(activeTab?.discount ?: "0")
                        viewModel.setRemark(activeTab?.remark.orEmpty())
                        showConfirm = true
                    }
                },
                modifier = Modifier
                    .weight(if (wide) 0.34f else 0.40f)
                    .fillMaxHeight(),
            )
        }
    }

    if (showPreview) {
        OrderPreviewDialog(
            cart = cart,
            onDismiss = { showPreview = false },
        )
    }

    if (showConfirm) {
        OrderConfirmDialog(
            viewModel = viewModel,
            paymentViewModel = paymentViewModel,
            customer = activeTab?.customer.orEmpty(),
            discount = activeTab?.discount ?: "0",
            remark = activeTab?.remark.orEmpty(),
            orderType = orderType,
            onDismiss = {
                showConfirm = false
                viewModel.resetConfirmedOrder()
            },
            onCompleted = {
                showConfirm = false
                viewModel.removeActiveTab()
            },
        )
    }
}

@Composable
private fun CategoryRail(
    categories: List<Category>,
    selectedId: Int,
    loading: Boolean,
    onSelect: (Category) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(8.dp),
    ) {
        Text(
            text = stringResource(R.string.categories),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (categories.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.no_products),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(categories, key = { it.id }) { category ->
                    CategoryRow(
                        category = category,
                        selected = category.id == selectedId,
                        onClick = { onSelect(category) },
                    )
                }
            }
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(8.dp)
                        .size(20.dp),
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(category: Category, selected: Boolean, onClick: () -> Unit) {
    val iconRes = if (category.iconRes != 0) {
        category.iconRes
    } else {
        CategoryIcons.forName(category.name)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = category.name,
                modifier = Modifier.padding(start = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProductPane(
    query: String,
    onQueryChange: (String) -> Unit,
    categoryName: String,
    products: List<Product>,
    quantities: Map<Int, Int>,
    bestSellerIds: Set<Int>,
    loading: Boolean,
    loadingMore: Boolean,
    error: String?,
    gridState: LazyGridState,
    listState: LazyListState,
    listMode: Boolean,
    onToggleMode: () -> Unit,
    onSeeAll: () -> Unit,
    onProductClick: (Product) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.background(MaterialTheme.colorScheme.surface)) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.search_product)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                    )
                },
                singleLine = true,
            )
            Row(
                modifier = Modifier
                    .padding(start = 8.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ViewModeButton(
                    icon = Icons.Outlined.GridView,
                    selected = !listMode,
                    contentDescription = stringResource(R.string.grid_view),
                    onClick = { if (listMode) onToggleMode() },
                )
                ViewModeButton(
                    icon = Icons.Outlined.ViewList,
                    selected = listMode,
                    contentDescription = stringResource(R.string.grid_view),
                    onClick = { if (!listMode) onToggleMode() },
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconRes = if (categoryName.isBlank()) {
                R.drawable.ic_category_default
            } else {
                CategoryIcons.forName(categoryName)
            }
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = categoryName.ifEmpty { stringResource(R.string.all_categories) },
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            TextButton(onClick = onSeeAll) {
                Text(
                    text = stringResource(R.string.see_all),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                loading && products.isEmpty() -> CircularProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp),
                )
                products.isEmpty() -> EmptyProducts(Modifier.align(Alignment.Center))
                listMode -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(products, key = { it.id }) { product ->
                        ProductListRow(
                            product = product,
                            inCart = quantities[product.id] ?: 0,
                            isBestSeller = bestSellerIds.contains(product.id),
                            onClick = { onProductClick(product) },
                        )
                    }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    gridItems(products, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            inCart = quantities[product.id] ?: 0,
                            isBestSeller = bestSellerIds.contains(product.id),
                            onClick = { onProductClick(product) },
                        )
                    }
                }
            }
            if (loadingMore) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(),
                )
            }
        }
        error?.let {
            Text(
                text = it,
                modifier = Modifier.padding(8.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ViewModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .padding(4.dp)
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun EmptyProducts(modifier: Modifier = Modifier) {
    Column(modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            painter = painterResource(R.drawable.ic_empty_products),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = stringResource(R.string.no_products),
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.no_products_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ProductCard(
    product: Product,
    inCart: Int,
    isBestSeller: Boolean,
    onClick: () -> Unit,
) {
    val skus = product.skus.orEmpty()
    val sku = remember(product.id) { defaultSku(product) }
    val imageUrl = product.productImage?.url.orEmpty()
    val outOfStock = product.isOutOfStock

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !outOfStock, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Monogram(product.name, Modifier.align(Alignment.Center))
                if (imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (isBestSeller) {
                    Badge(
                        text = stringResource(R.string.best_seller),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    )
                } else if (product.badge.isNotBlank()) {
                    Badge(
                        text = product.badge,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                    )
                }
                if (inCart > 0) {
                    QtyBadge(
                        quantity = inCart,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    )
                }
                if (outOfStock) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x99000000)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.sold_out),
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Text(
                text = product.name,
                modifier = Modifier.padding(start = 8.dp, top = 6.dp, end = 8.dp),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = CurrencyUtils.formatRp(sku?.price ?: 0.0),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!outOfStock) {
                    AddButton(onClick = onClick)
                }
            }
            if (skus.size > 1) {
                Text(
                    text = skus.joinToString(" / ") { it.name },
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Monogram(name: String, modifier: Modifier = Modifier, sizeDp: Int = 56) {
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercase() }
    }
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = if (sizeDp < 48) {
                MaterialTheme.typography.labelSmall
            } else {
                MaterialTheme.typography.titleMedium
            },
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_add),
                contentDescription = stringResource(R.string.add_to_cart),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ProductListRow(
    product: Product,
    inCart: Int,
    isBestSeller: Boolean,
    onClick: () -> Unit,
) {
    val skus = product.skus.orEmpty()
    val sku = remember(product.id) { defaultSku(product) }
    val imageUrl = product.productImage?.url.orEmpty()
    val outOfStock = product.isOutOfStock
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !outOfStock, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Monogram(product.name, sizeDp = 36)
                if (imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = CurrencyUtils.formatRp(sku?.price ?: 0.0),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (isBestSeller) {
                    Text(
                        text = stringResource(R.string.best_seller),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (skus.size > 1) {
                    Text(
                        text = skus.joinToString(" / ") { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (inCart > 0) {
                Text(
                    text = "×$inCart",
                    modifier = Modifier.padding(end = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!outOfStock) {
                AddButton(onClick = onClick)
            }
        }
    }
}

@Composable
private fun Badge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun QtyBadge(quantity: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = quantity.toString(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun SuggestionsSection(
    suggestions: List<RecommendationSuggestion>,
    onAdd: (RecommendationSuggestion) -> Unit,
    onDismiss: (RecommendationSuggestion) -> Unit,
) {
    if (suggestions.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.suggested_for_order),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        suggestions.take(3).forEach { suggestion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = suggestion.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = suggestion.copy ?: reasonLabel(suggestion.reason),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = CurrencyUtils.formatRp(suggestion.price),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                IconButton(onClick = { onAdd(suggestion) }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = stringResource(R.string.add_to_cart),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = { onDismiss(suggestion) }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.dismiss),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun reasonLabel(reason: String): String = when (reason) {
    "FREQUENTLY_BOUGHT_WITH" -> stringResource(R.string.frequently_bought)
    "CUSTOMER_FAVORITE" -> stringResource(R.string.customer_favorite)
    else -> stringResource(R.string.popular_today)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderPane(
    viewModel: OrderFormViewModel,
    cart: List<CartItem>,
    activeTab: OrderFormViewModel.OrderTabState?,
    submitting: Boolean,
    subtotal: Double,
    discount: Double,
    total: Double,
    images: Map<Int, String>,
    suggestions: List<RecommendationSuggestion>,
    onAddSuggestion: (RecommendationSuggestion) -> Unit,
    onDismissSuggestion: (RecommendationSuggestion) -> Unit,
    onCustomerClick: () -> Unit,
    onPreviewClick: () -> Unit,
    onPrintClick: () -> Unit,
    onConfirmClick: () -> Unit,
    modifier: Modifier,
) {
    val itemCount = cart.sumOf { it.quantity }
    val dineIn = (activeTab?.orderType ?: 1) != 3
    val success = LocalPosExtraColors.current.success
    val onSuccess = LocalPosExtraColors.current.onSuccess
    var detailsExpanded by remember { mutableStateOf(false) }
    val dineInLabel = stringResource(if (dineIn) R.string.dine_in else R.string.takeaway)
    val detailsSummary = buildString {
        if (!activeTab?.customer.isNullOrBlank()) {
            append(activeTab?.customer).append(" · ")
        }
        append(dineInLabel)
    }

    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onPreviewClick)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_receipt),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = stringResource(R.string.order_summary),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (itemCount > 0) {
                Text(
                    text = itemCount.toString(),
                    modifier = Modifier.padding(end = 8.dp),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = success,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(
                            if (dineIn) R.drawable.ic_dine_in else R.drawable.ic_takeaway,
                        ),
                        contentDescription = null,
                        tint = onSuccess,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(
                            if (dineIn) R.string.dine_in else R.string.takeaway,
                        ),
                        modifier = Modifier.padding(start = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = onSuccess,
                    )
                }
            }
        }
        PosSegmentedControl(
            options = listOf(
                SegmentOption(stringResource(R.string.dine_in), R.drawable.ic_dine_in),
                SegmentOption(stringResource(R.string.takeaway), R.drawable.ic_takeaway),
            ),
            selectedIndex = if (dineIn) 0 else 1,
            onSelect = { index -> viewModel.setOrderType(if (index == 0) 1 else 3) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            if (cart.isEmpty()) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_empty_cart),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = stringResource(R.string.cart_empty),
                        modifier = Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.cart_empty_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                CartList(
                    cart = cart,
                    images = images,
                    onIncrement = viewModel::increment,
                    onDecrement = viewModel::decrement,
                    onRemove = viewModel::removeLine,
                )
            }
        }
        SuggestionsSection(
            suggestions = suggestions,
            onAdd = onAddSuggestion,
            onDismiss = onDismissSuggestion,
        )
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { detailsExpanded = !detailsExpanded }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_person),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.customer_details),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = detailsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_down),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(18.dp)
                            .rotate(if (detailsExpanded) 180f else 0f),
                    )
                }
                if (detailsExpanded) {
                    OutlinedTextField(
                        value = activeTab?.customer.orEmpty(),
                        onValueChange = viewModel::setCustomer,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.customer_name)) },
                        trailingIcon = {
                            IconButton(onClick = onCustomerClick) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_search),
                                    contentDescription = stringResource(R.string.customer),
                                )
                            }
                        },
                        singleLine = true,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = activeTab?.discount ?: "0",
                            onValueChange = viewModel::setDiscount,
                            modifier = Modifier.weight(1f),
                            label = { Text(stringResource(R.string.discount)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        )
                        OutlinedTextField(
                            value = activeTab?.remark.orEmpty(),
                            onValueChange = viewModel::setRemark,
                            modifier = Modifier.weight(1.5f),
                            label = { Text(stringResource(R.string.kitchen_note)) },
                            singleLine = true,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(Modifier.padding(10.dp)) {
                        SummaryLine(
                            stringResource(R.string.sub_total),
                            CurrencyUtils.formatRp(subtotal),
                        )
                        SummaryLine(
                            stringResource(R.string.discount),
                            CurrencyUtils.formatRp(discount),
                        )
                        SummaryLine(
                            label = stringResource(R.string.total),
                            value = CurrencyUtils.formatRp(total),
                            emphasized = true,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPrintClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_printer),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.kitchen_print),
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    Button(
                        onClick = onConfirmClick,
                        enabled = cart.isNotEmpty() && !submitting,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp),
                    ) {
                        if (submitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(stringResource(R.string.confirm))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, emphasized: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = if (emphasized) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.bodySmall
            },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (emphasized) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = FontWeight.Bold,
            color = if (emphasized) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun CartList(
    cart: List<CartItem>,
    images: Map<Int, String>,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val groups = remember(cart) { cart.groupBy { it.productId } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.values.forEach { group ->
            item(key = "header-${group.first().productId}") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = group.first().productName,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            items(group, key = { it.lineKey }) { item ->
                CartRow(
                    item = item,
                    imageUrl = images[item.productId],
                    onIncrement = onIncrement,
                    onDecrement = onDecrement,
                    onRemove = onRemove,
                )
            }
        }
    }
}

@Composable
private fun CartRow(
    item: CartItem,
    imageUrl: String?,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Monogram(item.productName, sizeDp = 30)
                if (!imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = item.productName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
            ) {
                Text(
                    text = item.skuName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.customizationSummary.isNotEmpty()) {
                    Text(
                        text = item.customizationSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onDecrement(item.lineKey) },
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_remove),
                            contentDescription = stringResource(R.string.remove),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = item.quantity.toString(),
                        modifier = Modifier.padding(horizontal = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    IconButton(
                        onClick = { onIncrement(item.lineKey) },
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.add),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = CurrencyUtils.formatRp(item.unitPrice) + " × " + item.quantity,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                modifier = Modifier.padding(start = 6.dp),
                horizontalAlignment = Alignment.End,
            ) {
                IconButton(
                    onClick = { onRemove(item.lineKey) },
                    modifier = Modifier.size(28.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.remove),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = CurrencyUtils.formatRp(item.lineTotal),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun defaultSku(product: Product): Sku? {
    val skus = product.skus.orEmpty()
    return skus.firstOrNull { it.name.contains("regular", ignoreCase = true) }
        ?: skus.firstOrNull()
}
