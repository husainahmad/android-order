package com.harmoni.pos.order.ui.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.ui.common.OrderPaymentBadge
import com.harmoni.pos.order.ui.common.OrderStatusBadge
import com.harmoni.pos.order.ui.designsystem.PosErrorBanner
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.TimeUtils
import kotlinx.coroutines.delay

@Composable
fun OrdersRoute(
    viewModel: OrdersViewModel,
    onShowOrderDetail: (Order) -> Unit,
    onShowDailyReport: () -> Unit,
    onShowSalesReport: () -> Unit,
    onShowSettings: () -> Unit,
    onLogout: () -> Unit,
    onPrintSettlement: (Settlement) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.loadOrders()
    }

    LaunchedEffect(state.dialogError) {
        if (!state.dialogError.isNullOrBlank()) {
            delay(4_000)
            viewModel.dismissDialogError()
        }
    }

    state.settlement?.let { settlement ->
        SettlementDialogContent(
            settlement = settlement,
            onDismiss = viewModel::dismissSettlement,
            onPrint = {
                onPrintSettlement(settlement)
                viewModel.dismissSettlement()
            },
        )
    }

    state.dialogError?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDialogError,
            title = { Text(stringResource(R.string.settlement)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissDialogError) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }

    OrdersScreen(
        state = state,
        onFilterChange = viewModel::setFilter,
        onOrderClick = onShowOrderDetail,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onErrorDismiss = viewModel::clearError,
        onDailyReport = onShowDailyReport,
        onSalesReport = onShowSalesReport,
        onSettlement = viewModel::loadSettlement,
        onSettings = onShowSettings,
        onLogout = onLogout,
    )
}

@Composable
fun OrdersScreen(
    state: OrdersUiState,
    onFilterChange: (OrderFilter) -> Unit,
    onOrderClick: (Order) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onErrorDismiss: () -> Unit = {},
    onDailyReport: () -> Unit,
    onSalesReport: () -> Unit,
    onSettlement: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OrdersHeader(
            filter = state.filter,
            onFilterChange = onFilterChange,
        )
        OrdersTable(
            state = state,
            onOrderClick = onOrderClick,
            onLoadMore = onLoadMore,
            onErrorDismiss = onErrorDismiss,
            modifier = Modifier.weight(1f),
        )
        OrdersActions(
            isLoadingSettlement = state.isLoadingSettlement,
            onDailyReport = onDailyReport,
            onSalesReport = onSalesReport,
            onSettlement = onSettlement,
            onRefresh = onRefresh,
            onSettings = onSettings,
            onLogout = onLogout,
        )
    }
}

@Composable
private fun OrdersHeader(
    filter: OrderFilter,
    onFilterChange: (OrderFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, top = 18.dp, end = 24.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.orders),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.orders_subtitle),
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .padding(start = 16.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = filter == OrderFilter.ALL,
                onClick = { onFilterChange(OrderFilter.ALL) },
                label = { Text(stringResource(R.string.filter_all)) },
            )
            FilterChip(
                selected = filter == OrderFilter.PAID,
                onClick = { onFilterChange(OrderFilter.PAID) },
                label = { Text(stringResource(R.string.filter_paid)) },
            )
            FilterChip(
                selected = filter == OrderFilter.CONFIRMED,
                onClick = { onFilterChange(OrderFilter.CONFIRMED) },
                label = { Text(stringResource(R.string.filter_confirmed)) },
            )
            FilterChip(
                selected = filter == OrderFilter.VOID,
                onClick = { onFilterChange(OrderFilter.VOID) },
                label = { Text(stringResource(R.string.filter_void)) },
            )
        }
    }
}

@Composable
private fun OrdersTable(
    state: OrdersUiState,
    onOrderClick: (Order) -> Unit,
    onLoadMore: () -> Unit,
    onErrorDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(listState, state.visibleOrders.size, state.hasMore) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastIndex ->
                if (state.hasMore && lastIndex >= state.visibleOrders.size - 5) {
                    onLoadMore()
                }
            }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            TableHeader()
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (state.visibleOrders.isNotEmpty()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 2.dp),
                    ) {
                        items(state.visibleOrders, key = { it.id }) { order ->
                            OrderRow(order = order, onClick = { onOrderClick(order) })
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            )
                        }
                    }
                }
                if (!state.isLoading && state.visibleOrders.isEmpty()) {
                    EmptyOrders(
                        filtering = state.isFiltering,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (state.isLoading || state.isLoadingMore) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
            PosErrorBanner(message = state.error, onDismiss = onErrorDismiss)
        }
    }
}

@Composable
private fun TableHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderCell(stringResource(R.string.order_no), 1.45f)
        HeaderCell(stringResource(R.string.date_time), 1.2f)
        HeaderCell(stringResource(R.string.customer), 1.15f)
        HeaderCell(stringResource(R.string.type), 0.9f)
        HeaderCell(stringResource(R.string.payment), 0.95f)
        HeaderCell(stringResource(R.string.status), 0.95f)
        HeaderCell(stringResource(R.string.sub_total), 1.0f, end = true)
        HeaderCell(stringResource(R.string.discount), 0.9f, end = true)
        HeaderCell(stringResource(R.string.total), 1.05f, end = true)
    }
}

@Composable
private fun RowScope.HeaderCell(
    text: String,
    weight: Float,
    end: Boolean = false,
) {
    Text(
        text = text,
        modifier = Modifier.weight(weight),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (end) TextAlign.End else TextAlign.Start,
    )
}

@Composable
private fun OrderRow(
    order: Order,
    onClick: () -> Unit,
) {
    val customer = order.getCustomerName().trim().ifEmpty { stringResource(R.string.walk_in) }
    val typeLabel = if (Order.SERVICE_TYPE_TAKEAWAY_NAME.equals(order.getServiceTypeName(), ignoreCase = true)) {
        stringResource(R.string.takeaway)
    } else {
        stringResource(R.string.dine_in)
    }
    val discountColor = if (order.getDiscountTotal() > 0) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CellText(
            text = order.getOrderNo(),
            weight = 1.45f,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        CellText(
            text = TimeUtils.toJakarta(order.getCreatedAt()),
            weight = 1.2f,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CellText(text = customer, weight = 1.15f)
        CellText(
            text = typeLabel,
            weight = 0.9f,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OrderPaymentBadge(order = order, modifier = Modifier.weight(0.95f))
        OrderStatusBadge(order = order, modifier = Modifier.weight(0.95f))
        CellText(
            text = CurrencyUtils.formatRpOrders(order.getSubTotal()),
            weight = 1.0f,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            end = true,
        )
        CellText(
            text = CurrencyUtils.formatRpOrders(order.getDiscountTotal()),
            weight = 0.9f,
            color = discountColor,
            end = true,
        )
        CellText(
            text = CurrencyUtils.formatRpOrders(order.getGrandTotal()),
            weight = 1.05f,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            end = true,
        )
    }
}

@Composable
private fun RowScope.CellText(
    text: String,
    weight: Float,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.bodySmall,
    fontWeight: FontWeight? = null,
    end: Boolean = false,
) {
    Text(
        text = text,
        modifier = Modifier.weight(weight),
        color = color,
        style = style,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = if (end) TextAlign.End else TextAlign.Start,
    )
}

@Composable
private fun EmptyOrders(
    filtering: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_logo_cup),
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                MaterialTheme.colorScheme.outline,
            ),
        )
        Text(
            text = stringResource(
                if (filtering) R.string.no_orders_match else R.string.no_more_orders,
            ),
            modifier = Modifier.padding(top = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!filtering) {
            Text(
                text = stringResource(R.string.no_more_orders_subtitle),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun OrdersActions(
    isLoadingSettlement: Boolean,
    onDailyReport: () -> Unit,
    onSalesReport: () -> Unit,
    onSettlement: () -> Unit,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onLogout: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 8.dp),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainerHighest)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ActionButton(
                iconRes = R.drawable.ic_report_daily,
                label = stringResource(R.string.daily_report),
                modifier = Modifier.weight(1f),
                onClick = onDailyReport,
            )
            ActionButton(
                iconRes = R.drawable.ic_report_sales,
                label = stringResource(R.string.sales_report),
                modifier = Modifier.weight(1f),
                onClick = onSalesReport,
            )
            ActionButton(
                iconRes = R.drawable.ic_settlement,
                label = stringResource(R.string.settlement),
                modifier = Modifier.weight(1f),
                enabled = !isLoadingSettlement,
                onClick = onSettlement,
            )
            ActionButton(
                iconRes = R.drawable.ic_refresh,
                label = stringResource(R.string.refresh),
                modifier = Modifier.weight(1f),
                onClick = onRefresh,
            )
            ActionButton(
                iconRes = R.drawable.ic_settings,
                label = stringResource(R.string.menu_settings),
                modifier = Modifier.weight(1f),
                onClick = onSettings,
            )
            Spacer(
                Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.outline),
            )
            ActionButton(
                iconRes = R.drawable.ic_logout,
                label = stringResource(R.string.logout),
                modifier = Modifier.weight(0.8f),
                tint = MaterialTheme.colorScheme.error,
                onClick = onLogout,
            )
        }
    }
}

@Composable
private fun ActionButton(
    iconRes: Int,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tint),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = tint,
        ),
        contentPadding = PaddingValues(4.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = tint,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}
