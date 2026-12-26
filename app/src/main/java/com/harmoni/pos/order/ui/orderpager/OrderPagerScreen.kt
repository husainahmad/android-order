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
import androidx.compose.ui.platform.LocalContext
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
import com.harmoni.pos.order.ui.designsystem.PosBottomBar
import com.harmoni.pos.order.ui.designsystem.PosBrandMark
import com.harmoni.pos.order.ui.designsystem.PosUserAvatar
import com.harmoni.pos.order.ui.designsystem.StatusIndicator
import com.harmoni.pos.order.ui.common.openProductDetail
import com.harmoni.pos.order.ui.menu.MenuViewModel
import com.harmoni.pos.order.ui.orderform.OrderFormScreen
import com.harmoni.pos.order.ui.orderform.OrderFormViewModel
import com.harmoni.pos.order.ui.orderform.showCustomerPicker
import com.harmoni.pos.order.ui.orders.OrdersPage
import com.harmoni.pos.order.ui.orders.StoreInfoDialog
import com.harmoni.pos.order.ui.payment.PaymentViewModel
import com.harmoni.pos.order.ui.printer.PrinterStatusViewModel
import com.harmoni.pos.order.ui.session.SessionViewModel
import com.harmoni.pos.order.ui.settings.rememberSettingsLauncher
import com.harmoni.pos.order.ui.theme.ThemeController
import com.harmoni.pos.order.util.findFragmentActivity
import kotlinx.coroutines.launch

@Composable
fun OrderPagerRoute(
    onLogout: () -> Unit,
    viewModel: OrderFormViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val tabs by viewModel.tabsFlow.collectAsStateWithLifecycle()
    val activeId by viewModel.activeTabIdFlow.collectAsStateWithLifecycle()
    val dark by ThemeController.isDark.collectAsState()
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size + 1 }
    val scope = rememberCoroutineScope()
    var tabToClose by remember { mutableStateOf<OrderFormViewModel.OrderTabState?>(null) }
    val openSettings = rememberSettingsLauncher(onLogout)
    val session: SessionViewModel = hiltViewModel()
    val username = remember(session) { session.username }

    val online = rememberNetworkOnline()
    val printerStatus: PrinterStatusViewModel = hiltViewModel()
    val printerReady by printerStatus.ready.collectAsStateWithLifecycle()
    val printerLifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(printerLifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) printerStatus.refresh()
        }
        printerLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { printerLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val storeName = remember(session) { session.storeName }

    val currentTabs by rememberUpdatedState(tabs)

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
                    .clickable {
                        StoreInfoDialog.show(
                            context,
                            session.storeName,
                            session.chainName,
                            session.brandName,
                        )
                    }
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
                    OrderFormPage(
                        tabId = tab.id,
                        viewModel = viewModel,
                    )
                }
            }
        }
        PosBottomBar(
            dashboardSelected = pagerState.currentPage == 0,
            onDashboard = { scope.launch { pagerState.scrollToPage(0) } },
            onSettings = openSettings,
            dark = dark,
            onToggleTheme = { ThemeController.toggle(context) },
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
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val paymentViewModel: PaymentViewModel = hiltViewModel(key = "payment-$tabId")
    val menuViewModel: MenuViewModel = hiltViewModel(key = "menu-$tabId")

    OrderFormScreen(
        viewModel = viewModel,
        paymentViewModel = paymentViewModel,
        menuViewModel = menuViewModel,
        onProductClick = { product ->
            openProductDetail(
                manager = activity?.supportFragmentManager,
                product = product,
                loadCustomizations = viewModel::loadCustomizations,
                onAdd = { p, s, c, combo, q, n -> viewModel.addToCart(p, s, c, combo, q, n) },
            )
        },
        onCustomerClick = {
            showCustomerPicker(
                manager = activity?.supportFragmentManager,
                onSelect = { customer -> viewModel.selectCustomer(customer) },
                onClear = { viewModel.clearCustomer() },
            )
        },
    )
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
    val context = LocalContext.current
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

private fun isOnline(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
