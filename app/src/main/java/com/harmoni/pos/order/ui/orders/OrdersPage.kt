package com.harmoni.pos.order.ui.orders

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.ui.orderdetail.OrderDetailDialog
import com.harmoni.pos.order.ui.reports.DailyReportDialog
import com.harmoni.pos.order.ui.reports.DailyReportViewModel
import com.harmoni.pos.order.ui.reports.SalesReportDialog
import com.harmoni.pos.order.ui.reports.SalesReportViewModel
import com.harmoni.pos.order.ui.settings.SettingsDialog
import com.harmoni.pos.order.ui.settings.SettingsViewModel
import com.harmoni.pos.order.util.CurrencyUtils
import com.harmoni.pos.order.util.findFragmentActivity

@Composable
fun OrdersPage(onLogout: () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val viewModel: OrdersViewModel = hiltViewModel()
    val dailyViewModel: DailyReportViewModel = hiltViewModel()
    val salesViewModel: SalesReportViewModel = hiltViewModel()
    val settingsViewModel: SettingsViewModel = hiltViewModel()

    var showDaily by remember { mutableStateOf(false) }
    var showSales by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var pendingSettlement by remember { mutableStateOf<String?>(null) }

    fun doPrintSettlement(text: String) {
        PrinterManager.print(
            text,
            object : PrinterManager.PrintCallback {
                override fun onSuccess() {
                    Toast.makeText(
                        context,
                        context.getString(R.string.print_sent),
                        Toast.LENGTH_SHORT,
                    ).show()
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
        val text = pendingSettlement
        pendingSettlement = null
        if (granted && text != null) {
            doPrintSettlement(text)
        } else if (!granted) {
            Toast.makeText(
                context,
                context.getString(R.string.bluetooth_permission_denied),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun printSettlement(settlement: Settlement) {
        val text = buildString {
            append("== SETTLEMENT REPORT ==")
            append("\nTotal Orders : ").append(settlement.totalOrders)
            append("\nTotal Sales : ").append(CurrencyUtils.formatRp2(settlement.totalSales))
            append("\nTotal Discounts : ")
                .append(CurrencyUtils.formatRp2(settlement.getTotalDiscounts()))
            append("\nTotal Tax : ").append(CurrencyUtils.formatRp2(settlement.totalTax))
            append("\nTotal Net Sales : ")
                .append(CurrencyUtils.formatRp2(settlement.totalNetSales))
            append("\n\nPayment Breakdown:")
            settlement.paymentBreakdown?.forEach { (method, amount) ->
                append("\n").append(method).append(" : ")
                    .append(CurrencyUtils.formatRp2(amount))
            }
        }
        if (PrinterManager.TYPE_BLUETOOTH == PrinterManager.getType() &&
            !PrinterManager.isBluetoothPermissionGranted()
        ) {
            pendingSettlement = text
            printPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            Toast.makeText(
                context,
                context.getString(R.string.bluetooth_permission_requesting),
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            doPrintSettlement(text)
        }
    }

    Box(Modifier.fillMaxSize()) {
        OrdersRoute(
            viewModel = viewModel,
            onShowOrderDetail = { order: Order ->
                val dialog = OrderDetailDialog.newInstance(order)
                dialog.setOnOrderChangedListener { viewModel.refresh() }
                activity?.supportFragmentManager?.let { manager ->
                    dialog.show(manager, "order_detail")
                }
            },
            onShowDailyReport = { showDaily = true },
            onShowSalesReport = { showSales = true },
            onShowSettings = { showSettings = true },
            onLogout = onLogout,
            onPrintSettlement = ::printSettlement,
        )
        if (showDaily) {
            DailyReportDialog(
                onDismiss = { showDaily = false },
                viewModel = dailyViewModel,
            )
        }
        if (showSales) {
            SalesReportDialog(
                onDismiss = { showSales = false },
                viewModel = salesViewModel,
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
    }
}
