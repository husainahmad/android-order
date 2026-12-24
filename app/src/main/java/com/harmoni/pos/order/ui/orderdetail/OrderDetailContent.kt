package com.harmoni.pos.order.ui.orderdetail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderCustomizationLine
import com.harmoni.pos.order.data.model.OrderDetailComboSelection
import com.harmoni.pos.order.data.model.OrderDetailSku
import com.harmoni.pos.order.data.model.PaymentMethods
import com.harmoni.pos.order.ui.common.OrderStatusBadge
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.TimeUtils

@Composable
fun OrderDetailRoute(
    viewModel: OrderDetailViewModel,
    order: Order,
    onDismiss: () -> Unit,
    onOrderChanged: () -> Unit,
    onPrintReceipt: () -> Unit,
    onPrintKitchen: () -> Unit,
    onPay: () -> Unit,
    receiptPreview: String,
    kitchenPreview: String,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.voided) {
        if (state.voided) {
            viewModel.consumeVoided()
            onOrderChanged()
            onDismiss()
        }
    }

    OrderDetailScreen(
        order = order,
        isVoiding = state.isVoiding,
        voidError = state.error,
        onDismissVoidError = viewModel::consumeError,
        onClose = onDismiss,
        onPrintReceipt = onPrintReceipt,
        onPrintKitchen = onPrintKitchen,
        onPay = onPay,
        onVoid = { viewModel.voidOrder(order.id) },
        receiptPreview = receiptPreview,
        kitchenPreview = kitchenPreview,
    )
}

@Composable
fun OrderDetailScreen(
    order: Order,
    isVoiding: Boolean,
    voidError: String?,
    onDismissVoidError: () -> Unit,
    onClose: () -> Unit,
    onPrintReceipt: () -> Unit,
    onPrintKitchen: () -> Unit,
    onPay: () -> Unit,
    onVoid: () -> Unit,
    receiptPreview: String,
    kitchenPreview: String,
    modifier: Modifier = Modifier,
) {
    var preview by remember { mutableStateOf(PreviewTab.Items) }
    var showVoidConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        OrderDetailHeader(order = order, onClose = onClose)
        OrderSummaryCard(order = order)
        PreviewTabs(selected = preview, onSelect = { preview = it })
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 24.dp, top = 12.dp, end = 24.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                when (preview) {
                    PreviewTab.Items -> OrderItemsList(order = order)
                    PreviewTab.Receipt ->
                        TextPreview(text = receiptPreview)
                    PreviewTab.Kitchen ->
                        TextPreview(text = kitchenPreview)
                }
            }
        }
        OrderDetailActions(
            order = order,
            isVoiding = isVoiding,
            onPrintReceipt = onPrintReceipt,
            onPrintKitchen = onPrintKitchen,
            onPay = onPay,
            onVoid = { showVoidConfirm = true },
        )
    }

    if (showVoidConfirm) {
        AlertDialog(
            onDismissRequest = { showVoidConfirm = false },
            title = { Text(stringResource(R.string.void_order)) },
            text = { Text(stringResource(R.string.void_this_order)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showVoidConfirm = false
                        onVoid()
                    },
                ) {
                    Text(stringResource(R.string.void_order))
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoidConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    voidError?.let { message ->
        AlertDialog(
            onDismissRequest = onDismissVoidError,
            title = { Text(stringResource(R.string.void_order)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = onDismissVoidError) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
private fun OrderDetailHeader(
    order: Order,
    onClose: () -> Unit,
) {
    val typeLabel = if (Order.SERVICE_TYPE_TAKEAWAY_NAME.equals(order.serviceTypeName, ignoreCase = true)) {
        stringResource(R.string.takeaway)
    } else {
        stringResource(R.string.dine_in)
    }
    val meta = "${TimeUtils.toJakarta(order.createdAt)} • $typeLabel"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, top = 20.dp, end = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = order.orderNo,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OrderStatusBadge(order = order, modifier = Modifier.padding(start = 12.dp))
        IconButton(onClick = onClose) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.close),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun OrderSummaryCard(order: Order) {
    val customer = order.customerName.trim().ifEmpty { stringResource(R.string.walk_in) }
    val method = order.paymentName
    val payment = if (PaymentMethods.PAYMENT_QR.equals(method, ignoreCase = true)) {
        stringResource(R.string.payment_qris)
    } else {
        method
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                SummaryLabel(stringResource(R.string.customer))
                SummaryValue(customer)
            }
            Column(Modifier.weight(1f)) {
                SummaryLabel(stringResource(R.string.payment))
                SummaryValue(payment)
            }
            Column(horizontalAlignment = Alignment.End) {
                SummaryLabel(stringResource(R.string.total))
                Text(
                    text = CurrencyUtils.formatRp(order.grandTotal),
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun SummaryLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SummaryValue(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(top = 2.dp),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun PreviewTabs(
    selected: PreviewTab,
    onSelect: (PreviewTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, top = 14.dp, end = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PreviewTab.values().forEach { tab ->
            FilterChip(
                selected = selected == tab,
                onClick = { onSelect(tab) },
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                },
            )
        }
    }
}

@Composable
private fun OrderItemsList(order: Order) {
    val rows = remember(order) { detailRows(order) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
    ) {
        items(rows) { row ->
            when (row) {
                is DetailRow.ProductHeader -> ProductHeaderRow(row)
                is DetailRow.SkuLine -> SkuLineRow(row.sku)
                is DetailRow.CustomLine -> CustomLineRow(row.line)
                is DetailRow.ComboLine -> ComboLineRow(row.selection)
            }
        }
    }
}

@Composable
private fun ProductHeaderRow(row: DetailRow.ProductHeader) {
    val text = if (row.note.isEmpty()) row.name else "${row.name}\nNote: ${row.note}"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SkuLineRow(sku: OrderDetailSku) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = sku.skuName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .padding(start = 8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
            Text(
                text = "x${sku.quantity.toInt()}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = CurrencyUtils.formatRp(sku.amount),
            modifier = Modifier
                .width(110.dp)
                .padding(start = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun CustomLineRow(line: OrderCustomizationLine) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.dp, top = 2.dp, end = 16.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = line.groupedDisplayName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (line.amount > 0) {
                "+" + CurrencyUtils.formatRp(line.amount)
            } else {
                ""
            },
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun ComboLineRow(selection: OrderDetailComboSelection) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.dp, top = 2.dp, end = 16.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = selection.groupedDisplayName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (selection.extraChargeValue > 0) {
                "+" + CurrencyUtils.formatRp(selection.extraChargeValue)
            } else {
                ""
            },
            modifier = Modifier.width(110.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun TextPreview(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun OrderDetailActions(
    order: Order,
    isVoiding: Boolean,
    onPrintReceipt: () -> Unit,
    onPrintKitchen: () -> Unit,
    onPay: () -> Unit,
    onVoid: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onPrintReceipt,
            modifier = Modifier
                .height(48.dp)
                .padding(end = 8.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_printer),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.print),
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        OutlinedButton(
            onClick = onPrintKitchen,
            modifier = Modifier
                .height(48.dp)
                .padding(end = 8.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_receipt),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.kitchen_print),
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        if (order.isConfirmed() || order.isPaid()) {
            OutlinedButton(
                onClick = onVoid,
                enabled = !isVoiding,
                modifier = Modifier
                    .height(48.dp)
                    .padding(end = 8.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                if (isVoiding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(R.string.void_order))
                }
            }
        }
        if (order.isConfirmed()) {
            Button(
                onClick = onPay,
                modifier = Modifier.height(48.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_cash),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.pay),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

private enum class PreviewTab(val labelRes: Int) {
    Items(R.string.preview_items),
    Receipt(R.string.preview_receipt),
    Kitchen(R.string.preview_kitchen),
}

private sealed interface DetailRow {
    data class ProductHeader(val name: String, val note: String) : DetailRow
    data class SkuLine(val sku: OrderDetailSku) : DetailRow
    data class CustomLine(val line: OrderCustomizationLine) : DetailRow
    data class ComboLine(val selection: OrderDetailComboSelection) : DetailRow
}

private fun detailRows(order: Order): List<DetailRow> {
    val rows = ArrayList<DetailRow>()
    order.orderDetails?.filterNotNull()?.forEach { detail ->
        rows.add(DetailRow.ProductHeader(detail.productName, detail.remark))
        detail.orderDetailSkus.filterNotNull().forEach { sku ->
            rows.add(DetailRow.SkuLine(sku))
            detail.getCustomizationsForSku(sku).forEach { rows.add(DetailRow.CustomLine(it)) }
            detail.getComboSelectionsForSku(sku)
                .forEach { rows.add(DetailRow.ComboLine(it)) }
        }
        detail.unattachedCustomizations.forEach { rows.add(DetailRow.CustomLine(it)) }
        detail.unattachedComboSelections.forEach { rows.add(DetailRow.ComboLine(it)) }
    }
    return rows
}
