package com.harmoni.pos.order.ui.orderfromtable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Category
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.ProductPageResponse
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.data.repository.MenuRepository
import com.harmoni.pos.order.ui.designsystem.PosBrandMark
import com.harmoni.pos.order.ui.designsystem.PosSettingsFooter
import com.harmoni.pos.order.ui.designsystem.PosTopTab
import com.harmoni.pos.order.ui.designsystem.PosUserAvatar
import com.harmoni.pos.order.ui.orderform.ProductDetailDialog
import com.harmoni.pos.order.ui.orderform.showCustomerPicker
import com.harmoni.pos.order.ui.settings.rememberSettingsLauncher
import com.harmoni.pos.order.ui.theme.ThemeController
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.Pagination
import com.harmoni.pos.order.util.findFragmentActivity

private val SelectedBlack = Color(0xFF1B1B1B)

@Composable
fun OrderFromTableRoute(
    tableId: Int,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onOrderSent: () -> Unit,
    viewModel: OrderFromTableViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dark by ThemeController.isDark.collectAsState()
    val openSettings = rememberSettingsLauncher(onLogout)
    LaunchedEffect(state.lastSentOrder) {
        if (state.lastSentOrder != null) onOrderSent()
    }
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val username = remember { TokenManager.getUsername().orEmpty() }
    val repository = remember { MenuRepository() }
    val menuState = remember { TableMenuState(repository) }
    var query by rememberSaveable { mutableStateOf("") }
    val gridState = rememberLazyGridState()

    LaunchedEffect(menuState) {
        menuState.loadCategories()
    }
    LaunchedEffect(gridState, menuState.products.size, menuState.hasMore) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastIndex ->
                if (menuState.hasMore && !menuState.loadingMore &&
                    lastIndex >= menuState.products.size - Pagination.PREFETCH_DISTANCE
                ) {
                    menuState.loadNextPage()
                }
            }
    }

    fun showProduct(
        product: Product,
        customizations: List<ProductCustomization>,
    ) {
        val manager = activity?.supportFragmentManager ?: return
        val skus = product.skus.orEmpty()
        if (customizations.isEmpty() && skus.size == 1) {
            viewModel.addToCart(product, skus[0])
            return
        }
        val dialog = ProductDetailDialog()
        dialog.setProduct(product)
        dialog.setCustomizations(customizations)
        dialog.setInitialNote("")
        dialog.setOnSkuListener(
            object : ProductDetailDialog.OnSkuListener {
                override fun onAdd(
                    product: Product,
                    sku: Sku,
                    customizations: List<SelectedCustomization>,
                    quantity: Int,
                    note: String?,
                ) {
                    viewModel.addToCart(product, sku, customizations, quantity, note)
                }
            },
        )
        dialog.show(manager, "product_detail")
    }

    fun openProduct(product: Product) {
        viewModel.loadCustomizations(
            product.id,
            object : OrderFromTableViewModel.CustomizationCallback {
                override fun onSuccess(data: List<ProductCustomization>) {
                    showProduct(product, data)
                }

                override fun onError(message: String?) {
                    showProduct(product, emptyList())
                }
            },
        )
    }

    fun openCustomerPicker() {
        showCustomerPicker(
            manager = activity?.supportFragmentManager,
            onSelect = { customer ->
                viewModel.setCustomer(
                    if (customer.nameValue.isNotEmpty()) customer.nameValue else customer.phoneValue,
                )
            },
            onClear = { viewModel.setCustomer("") },
        )
    }

    fun incrementProduct(productId: Int) {
        state.cart.firstOrNull { it.productId == productId }?.let { item ->
            viewModel.increment(item.lineKey)
        }
    }

    fun decrementProduct(productId: Int) {
        state.cart.firstOrNull { it.productId == productId }?.let { item ->
            viewModel.decrement(item.lineKey)
        }
    }

    val products = menuState.products
    val normalizedQuery = query.trim()
    val filtered = remember(products, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            products
        } else {
            products.filter { product -> product.name.contains(normalizedQuery, true) }
        }
    }
    val quantities = remember(state.cart) {
        state.cart.groupBy { it.productId }.mapValues { entry -> entry.value.sumOf { item -> item.quantity } }
    }
    val newTotal = state.cart.sumOf { it.lineTotal }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PosBrandMark(
                    modifier = Modifier.padding(start = 12.dp, end = 10.dp),
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 4.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PosTopTab(
                        label = stringResource(R.string.back_to_table),
                        selected = false,
                        onClick = onBack,
                    )
                    PosTopTab(
                        label = stringResource(
                            R.string.add_order_table,
                            state.table?.name.orEmpty().ifBlank { "#$tableId" },
                        ),
                        selected = true,
                        onClick = viewModel::load,
                    )
                    PosTopTab(
                        label = state.customer.ifBlank {
                            stringResource(R.string.add_customer_short)
                        },
                        selected = false,
                        onClick = ::openCustomerPicker,
                    )
                    Text(
                        text = tableMeta(
                            state.table?.zone,
                            state.table?.guestCount,
                            state.table?.openedAt,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 10.dp, end = 8.dp),
                        maxLines = 1,
                    )
                }
                TextButton(onClick = onLogout) {
                    Text(stringResource(R.string.logout))
                }
                PosUserAvatar(
                    username = username,
                    modifier = Modifier.padding(start = 4.dp, end = 14.dp),
                )
            }

            state.error?.let { message ->
                Surface(color = MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            state.lastSentOrder?.let {
                Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = stringResource(R.string.order_sent_to_kitchen),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }

            if (state.table == null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            } else {
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    MenuBrowser(
                        query = query,
                        onQueryChange = { query = it },
                        categories = menuState.categories,
                        selectedCategoryId = menuState.selectedCategoryId,
                        onCategorySelect = menuState::selectCategory,
                        products = filtered,
                        quantities = quantities,
                        loading = menuState.loadingProducts || menuState.loadingMore ||
                            menuState.loadingCategories,
                        error = menuState.error,
                        gridState = gridState,
                        onProductClick = ::openProduct,
                        onIncrement = ::incrementProduct,
                        onDecrement = ::decrementProduct,
                        modifier = Modifier
                            .weight(if (wide) 0.64f else 0.58f)
                            .fillMaxHeight(),
                    )
                    TableOrderPane(
                        state = state,
                        newTotal = newTotal,
                        onIncrement = viewModel::increment,
                        onDecrement = viewModel::decrement,
                        onRemove = viewModel::removeLine,
                        onCancelNewItems = {
                            viewModel.clearNewItems()
                            menuState.clearSelection()
                        },
                        onSend = viewModel::sendToKitchen,
                        modifier = Modifier
                            .weight(if (wide) 0.36f else 0.42f)
                            .fillMaxHeight(),
                    )
                }
            }
            PosSettingsFooter(
                onSettings = openSettings,
                dark = dark,
                onToggleTheme = { ThemeController.toggle(context) },
            )
        }
    }
}

@Composable
private fun tableMeta(zone: String?, guests: Int?, openedAt: String?): String {
    val parts = ArrayList<String>()
    zone?.takeIf { it.isNotBlank() }?.let { parts.add(it) }
    guests?.takeIf { it > 0 }?.let { parts.add(stringResource(R.string.table_guest_count, it)) }
    openedAt?.takeIf { it.isNotBlank() }?.let {
        parts.add(stringResource(R.string.table_opened_meta, it))
    }
    return parts.joinToString(" · ")
}

@Composable
private fun MenuBrowser(
    query: String,
    onQueryChange: (String) -> Unit,
    categories: List<Category>,
    selectedCategoryId: Int,
    onCategorySelect: (Category) -> Unit,
    products: List<Product>,
    quantities: Map<Int, Int>,
    loading: Boolean,
    error: String?,
    gridState: LazyGridState,
    onProductClick: (Product) -> Unit,
    onIncrement: (Int) -> Unit,
    onDecrement: (Int) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { category ->
                    CategoryPill(
                        label = category.name,
                        selected = category.id == selectedCategoryId,
                        onClick = { onCategorySelect(category) },
                    )
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.menu_search_hint)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = null,
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .width(230.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Box(Modifier.fillMaxSize()) {
            if (loading && products.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    strokeWidth = 2.dp,
                )
            } else if (products.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_products),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(products, key = { it.id }) { product ->
                        ProductTile(
                            product = product,
                            quantity = quantities[product.id] ?: 0,
                            onClick = { onProductClick(product) },
                            onIncrement = { onIncrement(product.id) },
                            onDecrement = { onDecrement(product.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) SelectedBlack else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) SelectedBlack else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
        )
    }
}

@Composable
private fun ProductTile(
    product: Product,
    quantity: Int,
    onClick: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
) {
    val selected = quantity > 0
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = CurrencyUtils.formatRp(product.skus.orEmpty().firstOrNull()?.price ?: 0.0),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) {
                    StepperButton(label = "−", onClick = onDecrement)
                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    StepperButton(label = "+", onClick = onIncrement)
                } else {
                    StepperButton(label = "+", onClick = onIncrement)
                }
            }
        }
    }
}

@Composable
private fun StepperButton(label: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(32.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = SelectedBlack,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun TableOrderPane(
    state: OrderFromTableUiState,
    newTotal: Double,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onRemove: (String) -> Unit,
    onCancelNewItems: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerLow,
                        RoundedCornerShape(12.dp),
                    )
                    .padding(12.dp),
            ) {
            if (state.cart.isEmpty()) {
                Text(
                    text = stringResource(R.string.cart_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(state.cart, key = { it.lineKey }) { item ->
                        NewItemRow(
                            item = item,
                            onIncrement = { onIncrement(item.lineKey) },
                            onDecrement = { onDecrement(item.lineKey) },
                            onRemove = { onRemove(item.lineKey) },
                        )
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            SummaryLine(
                stringResource(R.string.previous_total),
                CurrencyUtils.formatRp(state.runningTotal),
            )
            SummaryLine(
                stringResource(R.string.new_items),
                CurrencyUtils.formatRp(newTotal),
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SummaryLine(
                stringResource(R.string.table_total),
                CurrencyUtils.formatRp(state.runningTotal + newTotal),
                emphasized = true,
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onSend,
                enabled = state.cart.isNotEmpty() && !state.submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                if (state.submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(R.string.send_to_kitchen), fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onCancelNewItems,
                enabled = state.cart.isNotEmpty() && !state.submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(stringResource(R.string.cancel_new_items), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NewItemRow(
    item: CartItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onRemove)
            .padding(vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (item.quantity > 1) {
                    stringResource(R.string.table_item_quantity_format, item.productName, item.quantity)
                } else {
                    item.productName
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = CurrencyUtils.formatRp(item.lineTotal),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        val note = item.remark.ifBlank { item.customizationSummary }
        Text(
            text = stringResource(R.string.table_item_note_format, note.ifBlank { "—" }),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(onClick = onDecrement) { Text("−") }
            Text(
                text = item.quantity.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onIncrement) { Text("+") }
        }
        HorizontalDivider(
            modifier = Modifier.padding(top = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String, emphasized: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = if (emphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (emphasized) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (emphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

class TableMenuState(private val repository: MenuRepository) {
    var categories by mutableStateOf<List<Category>>(emptyList())
    var products by mutableStateOf<List<Product>>(emptyList())
    var selectedCategoryId by mutableStateOf(-1)
    var selectedCategoryName by mutableStateOf("")
    var loadingCategories by mutableStateOf(false)
    var loadingProducts by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var hasMore by mutableStateOf(true)

    private var nextCursor: Int? = null

    init {
        MenuRepository.getCachedCategories()?.let { categories = it }
    }

    fun loadCategories() {
        loadingCategories = true
        error = null
        repository.getCategories(object : MenuRepository.RepositoryCallback<List<Category>> {
            override fun onSuccess(data: List<Category>) {
                categories = data
                loadingCategories = false
                if (selectedCategoryId < 0 && data.isNotEmpty()) {
                    selectCategory(data.first())
                }
            }

            override fun onError(message: String?) {
                loadingCategories = false
                error = message
            }
        })
    }

    fun selectCategory(category: Category) {
        selectedCategoryId = category.id
        selectedCategoryName = category.name
        loadProducts(reset = true)
    }

    fun clearSelection() {
        selectedCategoryId = -1
        selectedCategoryName = ""
    }

    fun loadNextPage() {
        if (!hasMore || loadingMore || loadingProducts) return
        loadProducts(reset = false)
    }

    private fun loadProducts(reset: Boolean) {
        val categoryId = selectedCategoryId
        if (categoryId < 0) return
        if (reset) {
            products = emptyList()
            nextCursor = null
            hasMore = true
            loadingProducts = true
        } else {
            loadingMore = true
        }
        error = null
        repository.getProductsPage(
            categoryId,
            if (reset) null else nextCursor,
            Pagination.PAGE_SIZE,
            object : MenuRepository.RepositoryCallback<ProductPageResponse> {
                override fun onSuccess(page: ProductPageResponse) {
                    if (categoryId != selectedCategoryId) return
                    products = if (reset) page.products else products + page.products
                    nextCursor = page.nextCursor
                    hasMore = page.hasMore()
                    loadingProducts = false
                    loadingMore = false
                }

                override fun onError(message: String?) {
                    if (categoryId != selectedCategoryId) return
                    loadingProducts = false
                    loadingMore = false
                    error = message
                }
            },
        )
    }
}
