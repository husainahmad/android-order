package com.harmoni.pos.order.ui.orderpager

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.ProductCustomization
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.data.repository.MenuRepository
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.ui.designsystem.PosBottomBar
import com.harmoni.pos.order.ui.designsystem.PosBrandMark
import com.harmoni.pos.order.ui.designsystem.PosUserAvatar
import com.harmoni.pos.order.ui.designsystem.StatusIndicator
import com.harmoni.pos.order.ui.orderform.CustomerPickerDialogFragment
import com.harmoni.pos.order.ui.orderform.MenuState
import com.harmoni.pos.order.ui.orderform.OrderFormScreen
import com.harmoni.pos.order.ui.orderform.OrderFormViewModel
import com.harmoni.pos.order.ui.orderform.OrderPreviewDialogFragment
import com.harmoni.pos.order.ui.orderform.ProductDetailDialog
import com.harmoni.pos.order.ui.orders.OrdersPage
import com.harmoni.pos.order.ui.orders.StoreInfoDialog
import com.harmoni.pos.order.ui.payment.PaymentViewModel
import com.harmoni.pos.order.ui.settings.SettingsDialog
import com.harmoni.pos.order.ui.settings.SettingsViewModel
import com.harmoni.pos.order.ui.theme.ThemeController
import com.harmoni.pos.order.util.findFragmentActivity
import kotlinx.coroutines.launch

@Composable
fun OrderPagerRoute(
    onLogout: () -> Unit,
    viewModel: OrderFormViewModel = hiltViewModel(),
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tabs by viewModel.tabsFlow.collectAsStateWithLifecycle()
    val activeId by viewModel.activeTabIdFlow.collectAsStateWithLifecycle()
    val dark by ThemeController.isDark.collectAsState()
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size + 1 }
    val scope = rememberCoroutineScope()
    var tabToClose by remember { mutableStateOf<OrderFormViewModel.OrderTab?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val username = remember { TokenManager.getUsername().orEmpty() }

    val online = rememberNetworkOnline()
    val printerReady = rememberPrinterReady()
    val menuRepository = remember { MenuRepository() }
    val menuStates by remember { mutableStateOf<MutableMap<Int, MenuState>>(mutableMapOf()) }
    val storeName = remember {
        TokenManager.getStoreName().takeIf { !it.isNullOrBlank() }
            ?: ""
    }

    val currentTabs by rememberUpdatedState(tabs)

    LaunchedEffect(Unit) {
        // Warm the category cache while the workspace mounts so the first order tab
        // does not have to wait on the network to draw its category rail.
        MenuRepository.prefetchCategories()
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            if (page > 0) {
                currentTabs.getOrNull(page - 1)?.let { viewModel.switchTab(it.id) }
            }
        }
    }

    var lastCount by remember { mutableIntStateOf(tabs.size) }
    LaunchedEffect(tabs.size) {
        if (tabs.size > lastCount) {
            pagerState.scrollToPage(tabs.size)
        } else if (pagerState.currentPage > tabs.size) {
            pagerState.scrollToPage(tabs.size)
        }
        lastCount = tabs.size
    }

    LaunchedEffect(activeId, tabs) {
        if (activeId > 0) {
            val index = tabs.indexOfFirst { it.id == activeId } + 1
            if (index > 0 && index != pagerState.currentPage && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(index)
            }
        } else if (activeId == -1 && pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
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
                PagerTab(
                    label = stringResource(R.string.orders),
                    selected = pagerState.currentPage == 0,
                    iconRes = R.drawable.ic_empty_cart,
                    onClick = { scope.launch { pagerState.scrollToPage(0) } },
                )
                tabs.forEachIndexed { index, tab ->
                    val page = index + 1
                    PagerTab(
                        label = tab.label,
                        selected = pagerState.currentPage == page,
                        closeable = true,
                        onClick = {
                            scope.launch { pagerState.scrollToPage(page) }
                        },
                        onClose = { tabToClose = tab },
                    )
                }
                PagerTab(
                    label = stringResource(R.string.new_order),
                    selected = false,
                    onClick = { viewModel.createNewTab() },
                )
            }
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clickable { StoreInfoDialog.show(context) }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = storeName.ifEmpty { stringResource(R.string.sidebar_brand) },
                    modifier = Modifier.widthIn(max = 140.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = stringResource(R.string.store_info_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(16.dp),
                )
            }
            Row(
                modifier = Modifier.padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatusIndicator(
                    iconRes = R.drawable.ic_network,
                    label = stringResource(
                        if (online) R.string.status_online else R.string.status_offline,
                    ),
                    ok = online,
                )
                StatusIndicator(
                    iconRes = R.drawable.ic_printer,
                    label = stringResource(
                        if (printerReady) R.string.printer_ready else R.string.printer_not_ready,
                    ),
                    ok = printerReady,
                )
            }
            PosUserAvatar(
                username = username,
                modifier = Modifier.padding(start = 10.dp, end = 14.dp),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            beyondViewportPageCount = 0,
            userScrollEnabled = false,
        ) { page ->
            if (page == 0) {
                OrdersPage(onLogout = onLogout)
            } else {
                val tab = tabs.getOrNull(page - 1)
                if (tab != null) {
                    val tabMenuState = menuStates.getOrPut(tab.id) { MenuState(menuRepository) }
                    OrderFormPage(
                        tabId = tab.id,
                        viewModel = viewModel,
                        menuState = tabMenuState,
                    )
                }
            }
        }
        PosBottomBar(
            dashboardSelected = pagerState.currentPage == 0,
            onDashboard = { scope.launch { pagerState.scrollToPage(0) } },
            onSettings = { showSettings = true },
            dark = dark,
            onToggleTheme = { ThemeController.toggle(context) },
        )
    }

    if (showSettings) {
        SettingsDialog(
            viewModel = settingsViewModel,
            onDismiss = { showSettings = false },
            onLogout = {
                showSettings = false
                onLogout()
            },
        )
    }

    tabToClose?.let { tab ->
        AlertDialog(
            onDismissRequest = { tabToClose = null },
            title = { Text(stringResource(R.string.confirm_close)) },
            text = { Text(stringResource(R.string.close_order_prompt, tab.label)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeTab(tab.id)
                        tabToClose = null
                    },
                ) {
                    Text(stringResource(R.string.close))
                }
            },
            dismissButton = {
                TextButton(onClick = { tabToClose = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun OrderFormPage(
    tabId: Int,
    viewModel: OrderFormViewModel,
    menuState: MenuState,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val paymentViewModel: PaymentViewModel = hiltViewModel(key = "payment-$tabId")

    OrderFormScreen(
        viewModel = viewModel,
        paymentViewModel = paymentViewModel,
        menuState = menuState,
        onProductClick = { product ->
            openProduct(viewModel, product, activity?.supportFragmentManager)
        },
        onCustomerClick = {
            activity?.supportFragmentManager?.let { manager ->
                val dialog = CustomerPickerDialogFragment()
                dialog.setOnCustomerListener(
                    object : CustomerPickerDialogFragment.OnCustomerListener {
                        override fun onSelect(customer: Customer) {
                            viewModel.selectCustomer(customer)
                        }

                        override fun onClear() {
                            viewModel.clearCustomer()
                        }
                    },
                )
                dialog.show(manager, "customer_picker")
            }
        },
        onPreviewClick = {
            val tab = viewModel.activeTabFlow.value
            activity?.supportFragmentManager?.let { manager ->
                OrderPreviewDialogFragment.newInstance(
                    tab?.customer.orEmpty(),
                    tab?.discount ?: "0",
                    tab?.remark.orEmpty(),
                    tab?.orderType ?: 1,
                ).show(manager, "order_preview")
            }
        },
    )
}

private fun openProduct(
    viewModel: OrderFormViewModel,
    product: Product,
    manager: androidx.fragment.app.FragmentManager?,
) {
    if (manager == null) return
    viewModel.loadCustomizations(
        product.id,
        object : OrderFormViewModel.CustomizationCallback {
            override fun onSuccess(data: List<ProductCustomization>) {
                showProduct(product, data, viewModel, manager)
            }

            override fun onError(message: String?) {
                showProduct(product, emptyList(), viewModel, manager)
            }
        },
    )
}

private fun showProduct(
    product: Product,
    customizations: List<ProductCustomization>,
    viewModel: OrderFormViewModel,
    manager: androidx.fragment.app.FragmentManager,
) {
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

@Composable
private fun PagerTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    iconRes: Int = 0,
    closeable: Boolean = false,
    onClose: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .height(44.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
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
            modifier = Modifier.padding(start = 14.dp, end = if (closeable) 2.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (iconRes != 0) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
            )
            if (closeable && onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(30.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.close),
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberNetworkOnline(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    var online by remember { mutableStateOf(isOnline(context)) }
    DisposableEffect(context) {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                online = isOnline(context)
            }

            override fun onLost(network: Network) {
                online = isOnline(context)
            }
        }
        try {
            manager?.registerDefaultNetworkCallback(callback)
        } catch (_: RuntimeException) {
            // Older/OEM devices without default callback support.
        }
        onDispose {
            try {
                manager?.unregisterNetworkCallback(callback)
            } catch (_: RuntimeException) {
                // Already unregistered.
            }
        }
    }
    return online
}

@Composable
private fun rememberPrinterReady(): Boolean {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var ready by remember { mutableStateOf(isPrinterReady()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ready = isPrinterReady()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return ready
}

private fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private fun isPrinterReady(): Boolean {
    var ready = PrinterManager.getAddress().orEmpty().isNotBlank()
    if (PrinterManager.TYPE_BLUETOOTH == PrinterManager.getType()) {
        ready = ready && PrinterManager.isBluetoothPermissionGranted()
    }
    return ready
}
