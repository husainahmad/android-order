package com.harmoni.pos.order.ui.tablebill

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.OrderStatus
import com.harmoni.pos.order.data.model.PaymentMethods
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.ui.designsystem.PosBrandMark
import com.harmoni.pos.order.ui.designsystem.PosSettingsFooter
import com.harmoni.pos.order.ui.designsystem.PosSummaryRow
import com.harmoni.pos.order.ui.designsystem.PosTopTab
import com.harmoni.pos.order.ui.designsystem.PosUserAvatar
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.ui.orderform.showCustomerPicker
import com.harmoni.pos.order.ui.payment.PaymentViewModel
import com.harmoni.pos.order.ui.payment.TablePaymentDialog
import com.harmoni.pos.order.ui.settings.rememberSettingsLauncher
import com.harmoni.pos.order.ui.theme.ThemeController
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.PrintUtils
import com.harmoni.pos.order.util.TimeFormat
import com.harmoni.pos.order.util.findFragmentActivity

@Composable
fun TableBillRoute(
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onBillPaid: () -> Unit,
    viewModel: TableBillViewModel = hiltViewModel(),
    paymentViewModel: PaymentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val paymentState by paymentViewModel.state.collectAsStateWithLifecycle()
    val dark by ThemeController.isDark.collectAsState()
    val openSettings = rememberSettingsLauncher(onLogout)
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val username = remember { TokenManager.getUsername().orEmpty() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val skipFirstResume = remember { mutableStateOf(true) }
    var paymentTarget by remember { mutableStateOf<PaymentTarget?>(null) }
    var showSplitDialog by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var discountInput by remember { mutableStateOf("") }
    var pendingPrint by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (skipFirstResume.value) skipFirstResume.value = false else viewModel.load()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.paidEvent) {
        if (state.paidEvent > 0L) onBillPaid()
    }

    LaunchedEffect(Unit) {
        paymentViewModel.refreshPrinterStatus()
    }

    fun doPrint() {
        val paymentName = state.orders.firstOrNull { it.isPaid() }?.getPaymentName()
            ?: PaymentMethods.PAYMENT_UNPAID
        val text = PrintUtils.buildTableReceiptText(
            state.table?.name.orEmpty(),
            state.orders,
            state.bill.subtotal,
            state.bill.serviceCharge,
            state.bill.tax,
            state.bill.total,
            state.customer,
            paymentName,
        )
        PrinterManager.print(text, object : PrinterManager.PrintCallback {
            override fun onSuccess() {
                Toast.makeText(context, R.string.receipt_sent, Toast.LENGTH_SHORT).show()
            }

            override fun onError(message: String?) {
                Toast.makeText(
                    context,
                    context.getString(R.string.print_failed, message.orEmpty()),
                    Toast.LENGTH_LONG,
                ).show()
            }
        })
    }

    val printPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingPrint) doPrint()
        pendingPrint = false
    }

    fun requestPrint() {
        val needsPermission = PrinterManager.TYPE_BLUETOOTH == PrinterManager.getType() &&
            PrinterManager.isBluetoothPermissionRequired() &&
            !PrinterManager.isBluetoothPermissionGranted()
        if (needsPermission) {
            pendingPrint = true
            printPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            doPrint()
        }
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

    TableBillScreen(
        state = state,
        username = username,
        onBack = onBack,
        onLogout = onLogout,
        onReload = viewModel::load,
        onCustomerClick = { openCustomerPicker() },
        onPay = {
            paymentViewModel.selectMethod(PaymentViewModel.METHOD_CASH)
            paymentTarget = PaymentTarget(emptySet())
        },
        onPrint = { requestPrint() },
        onSplit = { showSplitDialog = true },
        onDiscount = {
            discountInput = ""
            showDiscountDialog = true
        },
        onSettings = openSettings,
        dark = dark,
        onToggleTheme = { ThemeController.toggle(context) },
    )

    paymentTarget?.let { target ->
        val payableOrders = state.orders.filter { order ->
            order.isOutstanding() &&
                (target.orderIds.isEmpty() || target.orderIds.contains(order.id))
        }
        val total = payableOrders.sumOf { it.grandTotal }
        TablePaymentDialog(
            total = total,
            selectedMethod = paymentState.selectedMethod,
            cashReceived = paymentState.cashReceived,
            printerReady = paymentState.printerReady,
            working = state.submitting,
            onSelectMethod = paymentViewModel::selectMethod,
            onDigit = paymentViewModel::appendCashDigit,
            onBackspace = paymentViewModel::backspace,
            onQuickAmount = paymentViewModel::setCash,
            onPay = {
                if (
                    paymentState.selectedMethod == PaymentViewModel.METHOD_CASH &&
                    paymentState.cashReceived < total
                ) {
                    viewModel.setError(context.getString(R.string.insufficient_cash))
                } else {
                    viewModel.payOrders(paymentState.selectedMethod, target.orderIds)
                    paymentTarget = null
                }
            },
            onDismiss = { paymentTarget = null },
        )
    }

    if (showSplitDialog) {
        AlertDialog(
            onDismissRequest = { if (!state.submitting) showSplitDialog = false },
            title = { Text(stringResource(R.string.table_bill_split_order_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    state.orders.filter { !it.isPaid() }.forEach { order ->
                        TextButton(
                            onClick = {
                                paymentViewModel.selectMethod(PaymentViewModel.METHOD_CASH)
                                paymentTarget = PaymentTarget(setOf(order.id))
                                showSplitDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    R.string.table_bill_split_order,
                                    order.id,
                                    CurrencyUtils.formatRp(order.grandTotal),
                                ),
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSplitDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showDiscountDialog) {
        AlertDialog(
            onDismissRequest = { if (!state.submitting) showDiscountDialog = false },
            title = { Text(stringResource(R.string.discount)) },
            text = {
                OutlinedTextField(
                    value = discountInput,
                    onValueChange = { discountInput = it },
                    label = { Text(stringResource(R.string.table_bill_discount_amount)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amount = discountInput.replace(",", ".").toDoubleOrNull()
                        if (amount == null || amount <= 0.0) {
                            viewModel.setError(context.getString(R.string.table_bill_invalid_discount))
                        } else {
                            viewModel.applyDiscount(amount)
                            showDiscountDialog = false
                        }
                    },
                    enabled = !state.submitting,
                ) {
                    Text(stringResource(R.string.table_bill_discount_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscountDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

}

@Composable
private fun TableBillScreen(
    state: TableBillUiState,
    username: String,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onReload: () -> Unit,
    onCustomerClick: () -> Unit,
    onPay: () -> Unit,
    onPrint: () -> Unit,
    onSplit: () -> Unit,
    onDiscount: () -> Unit,
    onSettings: () -> Unit,
    dark: Boolean,
    onToggleTheme: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PosBrandMark(modifier = Modifier.padding(start = 12.dp, end = 10.dp))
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
                            R.string.table_bill_title,
                            state.table?.name.orEmpty().ifBlank { "#${state.table?.id ?: 0}" },
                        ),
                        selected = true,
                        onClick = onReload,
                    )
                    PosTopTab(
                        label = state.customer.ifBlank {
                            stringResource(R.string.add_customer_short)
                        },
                        selected = false,
                        onClick = onCustomerClick,
                    )
                    val floor = state.table?.let { table ->
                        table.floorName.ifBlank { table.zone }
                    }.orEmpty()
                    Text(
                        text = stringResource(
                            R.string.table_bill_meta,
                            floor,
                            state.table?.guestCount ?: 0,
                            TimeFormat.formatClock(state.table?.openedAt.orEmpty()),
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

            Column(modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp)) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(modifier = Modifier.fillMaxHeight().weight(1f)) {
                        Text(
                            text = stringResource(R.string.table_bill_orders_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        when {
                            state.loading -> Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }

                            state.batches.isEmpty() -> Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.table_bill_no_orders),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            else -> LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(state.batches, key = { it.key }) { batch ->
                                    BatchCard(batch = batch)
                                }
                            }
                        }
                    }

                    BillSummaryPanel(
                        state = state,
                        modifier = Modifier.fillMaxHeight().width(330.dp),
                        onPay = onPay,
                        onPrint = onPrint,
                        onSplit = onSplit,
                        onDiscount = onDiscount,
                    )
                }
                PosSettingsFooter(
                    onSettings = onSettings,
                    dark = dark,
                    onToggleTheme = onToggleTheme,
                )
            }
        }
    }
}

@Composable
private fun BatchCard(batch: BillBatch) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            R.string.table_bill_round_time,
                            batch.round,
                            batch.time,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.table_bill_order_ref, batch.orderId),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusChip(status = batch.status)
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (batch.items.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_order_details),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                batch.items.forEach { item ->
                    BillItemRow(item = item)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.table_bill_batch_total),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = CurrencyUtils.formatRp(batch.total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun BillItemRow(item: BillItem) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.table_bill_item_unit,
                    formatQuantity(item.quantity),
                    CurrencyUtils.formatRp(item.price),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (item.customizations.isNotBlank()) {
                Text(
                    text = item.customizations,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = CurrencyUtils.formatRp(item.amount),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun StatusChip(status: String) {
    val (label, background, foreground) = when (status.uppercase()) {
        OrderStatus.PENDING -> Triple(
            stringResource(R.string.table_bill_status_pending),
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )

        OrderStatus.CONFIRMED -> Triple(
            stringResource(R.string.filter_confirmed),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )

        OrderStatus.PAID -> Triple(
            stringResource(R.string.filter_paid),
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurface,
        )

        OrderStatus.VOID -> Triple(
            stringResource(R.string.filter_void),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )

        else -> Triple(status, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Surface(color = background, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = label,
            color = foreground,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun BillSummaryPanel(
    state: TableBillUiState,
    modifier: Modifier = Modifier,
    onPay: () -> Unit,
    onPrint: () -> Unit,
    onSplit: () -> Unit,
    onDiscount: () -> Unit,
) {
    val busy = state.loading || state.submitting
    val fullyPaid = state.orders.isNotEmpty() && state.orders.all { it.isPaid() }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Text(
                text = stringResource(R.string.table_bill_summary_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(24.dp))
            PosSummaryRow(
                label = stringResource(R.string.sub_total),
                value = CurrencyUtils.formatRp(state.bill.subtotal),
            )
            Spacer(modifier = Modifier.height(10.dp))
            PosSummaryRow(
                label = stringResource(R.string.table_bill_service_charge),
                value = CurrencyUtils.formatRp(state.bill.serviceCharge),
            )
            Spacer(modifier = Modifier.height(10.dp))
            PosSummaryRow(
                label = stringResource(R.string.tax),
                value = CurrencyUtils.formatRp(state.bill.tax),
            )
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(16.dp))
            PosSummaryRow(
                label = stringResource(R.string.total),
                value = CurrencyUtils.formatRp(state.bill.total),
                emphasized = true,
            )
            Spacer(modifier = Modifier.height(16.dp))
            state.batches.firstOrNull { it.status.equals(OrderStatus.PENDING, ignoreCase = true) }
                ?.let { pending ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.table_bill_unfinished,
                                pending.round,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = onPay,
                enabled = !busy && !fullyPaid,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(
                    text = if (fullyPaid) {
                        stringResource(R.string.filter_paid)
                    } else {
                        stringResource(
                            R.string.table_bill_pay,
                            CurrencyUtils.formatRp(state.bill.total),
                        )
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPrint,
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(stringResource(R.string.table_bill_print))
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSplit,
                enabled = !busy && !fullyPaid,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(stringResource(R.string.table_bill_split))
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onDiscount,
                enabled = !busy && !fullyPaid,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(stringResource(R.string.discount))
            }
        }
    }
}

private data class PaymentTarget(val orderIds: Set<Int>)

private fun formatQuantity(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
