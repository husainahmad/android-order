package com.harmoni.pos.order.ui.payment

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderDetail
import com.harmoni.pos.order.data.model.PaymentMethods
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.ui.designsystem.PosSummaryRow
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.PrintUtils

@Composable
fun PaymentDialog(
    order: Order,
    viewModel: PaymentViewModel,
    onDismiss: () -> Unit,
    onPaid: (Order) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingPaid by remember { mutableStateOf<Order?>(null) }

    LaunchedEffect(order.id) { viewModel.refreshPrinterStatus() }

    fun doPrint(paid: Order) {
        PrinterManager.print(
            PrintUtils.buildReceiptText(paid),
            object : PrinterManager.PrintCallback {
                override fun onSuccess() {
                    Toast.makeText(context, R.string.receipt_sent, Toast.LENGTH_SHORT).show()
                }

                override fun onError(message: String?) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.print_failed, message),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            },
        )
    }

    val printPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val paid = pendingPaid
        pendingPaid = null
        if (granted && paid != null) {
            doPrint(paid)
        }
        if (paid != null) {
            onPaid(paid)
        }
    }

    LaunchedEffect(state.paidOrder) {
        val paid = state.paidOrder ?: return@LaunchedEffect
        viewModel.consumePaidOrder()
        val bluetooth = PrinterManager.TYPE_BLUETOOTH == PrinterManager.getType()
        val needsPermission = bluetooth && PrinterManager.isBluetoothPermissionRequired() &&
            !PrinterManager.isBluetoothPermissionGranted()
        if (needsPermission) {
            pendingPaid = paid
            printPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            doPrint(paid)
            onPaid(paid)
        }
    }

    PaymentDialogShell(
        title = stringResource(R.string.payment_order_title, order.orderNo),
        onDismiss = onDismiss,
        working = state.working,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OrderSummary(
                order = order,
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
            )
            PaymentPanel(
                total = order.grandTotal,
                selectedMethod = state.selectedMethod,
                cashReceived = state.cashReceived,
                printerReady = state.printerReady,
                working = state.working,
                onSelectMethod = viewModel::selectMethod,
                onDigit = viewModel::appendCashDigit,
                onBackspace = viewModel::backspace,
                onQuickAmount = viewModel::setCash,
                onPay = { viewModel.pay(order) },
                onCancel = onDismiss,
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
            )
        }
    }

    state.error?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text(stringResource(R.string.pay)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::clearError) {
                    Text(stringResource(R.string.close))
                }
            },
        )
    }
}

@Composable
fun TablePaymentDialog(
    total: Double,
    selectedMethod: Int,
    cashReceived: Long,
    printerReady: Boolean,
    working: Boolean,
    onSelectMethod: (Int) -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onQuickAmount: (Long) -> Unit,
    onPay: () -> Unit,
    onDismiss: () -> Unit,
) {
    PaymentDialogShell(
        title = stringResource(R.string.table_bill_payment_method),
        onDismiss = onDismiss,
        working = working,
    ) {
        PaymentPanel(
            total = total,
            selectedMethod = selectedMethod,
            cashReceived = cashReceived,
            printerReady = printerReady,
            working = working,
            onSelectMethod = onSelectMethod,
            onDigit = onDigit,
            onBackspace = onBackspace,
            onQuickAmount = onQuickAmount,
            onPay = onPay,
            onCancel = onDismiss,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        )
    }
}

@Composable
private fun PaymentDialogShell(
    title: String,
    onDismiss: () -> Unit,
    working: Boolean,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = { if (!working) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(start = 20.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_receipt),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.review_before_pay),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, enabled = !working) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.close),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                content()
            }
        }
    }
}

@Composable
private fun OrderSummary(order: Order, modifier: Modifier) {
    val details = remember(order.id) { order.orderDetails.orEmpty().filterNotNull() }
    val itemCount = details.sumOf { detail ->
        val skus = detail.orderDetailSkus
        if (skus.isNullOrEmpty()) 1 else skus.sumOf { it.quantity.toInt() }
    }
    val serviceType = if (Order.SERVICE_TYPE_TAKEAWAY_NAME.equals(order.serviceTypeName, ignoreCase = true)) {
        stringResource(R.string.takeaway)
    } else {
        stringResource(R.string.dine_in)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                text = stringResource(
                    R.string.payment_type_count,
                    serviceType,
                    stringResource(R.string.item_count, itemCount),
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(details) { detail -> PaymentLineRow(detail) }
                if (details.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.no_products),
                            modifier = Modifier.padding(vertical = 12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(Modifier.height(8.dp))
            PosSummaryRow(stringResource(R.string.sub_total), CurrencyUtils.formatRp(order.subTotal))
            PosSummaryRow(
                stringResource(R.string.discount),
                CurrencyUtils.formatRp(0.0),
            )
            PosSummaryRow(
                label = stringResource(R.string.total_to_pay),
                value = CurrencyUtils.formatRp(order.grandTotal),
                emphasized = true,
            )
        }
    }
}

@Composable
private fun PaymentLineRow(detail: OrderDetail) {
    val skus = detail.orderDetailSkus
    var quantity = skus.orEmpty().sumOf { it.quantity.toInt() }
    if (quantity <= 0) quantity = 1
    val meta = buildString {
        skus?.firstOrNull()?.skuName?.let { append(it) }
        val customizations = detail.groupedCustomizationNames.orEmpty()
        if (customizations.isNotEmpty()) {
            if (isNotEmpty()) append(" · ")
            append(customizations)
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = detail.productName,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.qty_format, quantity),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = meta,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
            )
            Text(
                text = CurrencyUtils.formatRp(detail.amount),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentPanel(
    total: Double,
    selectedMethod: Int,
    cashReceived: Long,
    printerReady: Boolean,
    working: Boolean,
    onSelectMethod: (Int) -> Unit,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onQuickAmount: (Long) -> Unit,
    onPay: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                text = stringResource(R.string.payment_method),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedMethod == PaymentMethods.METHOD_CASH,
                    onClick = { onSelectMethod(PaymentMethods.METHOD_CASH) },
                    label = { Text(stringResource(R.string.cash)) },
                )
                FilterChip(
                    selected = selectedMethod == PaymentMethods.METHOD_QR,
                    onClick = { onSelectMethod(PaymentMethods.METHOD_QR) },
                    label = { Text(stringResource(R.string.payment_qris)) },
                )
                FilterChip(
                    selected = selectedMethod == PaymentMethods.METHOD_CARD,
                    onClick = { onSelectMethod(PaymentMethods.METHOD_CARD) },
                    label = { Text(stringResource(R.string.payment_card)) },
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    if (printerReady) {
                        R.string.printer_ready_receipt
                    } else {
                        R.string.printer_not_ready_receipt
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (printerReady) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
            )

            if (selectedMethod == PaymentMethods.METHOD_CASH) {
                Spacer(Modifier.height(12.dp))
                CashPanel(
                    grandTotal = total,
                    cashReceived = cashReceived,
                    onDigit = onDigit,
                    onBackspace = onBackspace,
                    onQuickAmount = onQuickAmount,
                )
            }

            Spacer(Modifier.weight(1f))
            Button(
                onClick = onPay,
                enabled = !working,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (working) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.payment_processing))
                } else {
                    Text(stringResource(R.string.pay_amount, CurrencyUtils.formatRp(total)))
                }
            }
            OutlinedButton(
                onClick = onCancel,
                enabled = !working,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.cancel))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CashPanel(
    grandTotal: Double,
    cashReceived: Long,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onQuickAmount: (Long) -> Unit,
) {
    Column {
        Text(
            text = stringResource(R.string.cash_received),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = CurrencyUtils.formatRp(cashReceived.toDouble()),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row {
            Text(
                text = stringResource(R.string.change),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = CurrencyUtils.formatRp(
                    (cashReceived - grandTotal).coerceAtLeast(0.0),
                ),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PaymentMethods.QUICK_CASH_AMOUNTS.forEach { amount ->
                OutlinedButton(
                    onClick = { onQuickAmount(amount) },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Text(CurrencyUtils.formatRp(amount.toDouble()))
                }
            }
            OutlinedButton(
                onClick = { onQuickAmount(grandTotal.toLong()) },
                contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
                Text(stringResource(R.string.exact))
            }
        }
        Spacer(Modifier.height(8.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "000", "0", "⌫")
        keys.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { key ->
                    OutlinedButton(
                        onClick = {
                            if (key == "⌫") onBackspace() else onDigit(key)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(key)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
