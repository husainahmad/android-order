package com.harmoni.pos.order.ui.orders

import android.widget.Toast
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
import com.harmoni.pos.order.ui.common.rememberPrintRequest
import com.harmoni.pos.order.ui.orderdetail.OrderDetailDialog
import com.harmoni.pos.order.ui.reports.DailyReportDialog
import com.harmoni.pos.order.ui.reports.DailyReportViewModel
import com.harmoni.pos.order.ui.reports.SalesReportDialog
import com.harmoni.pos.order.ui.reports.SalesReportViewModel
import com.harmoni.pos.order.ui.settings.SettingsDialog
import com.harmoni.pos.order.ui.settings.SettingsViewModel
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
    var pendingSettlement by remember { mutableStateOf<Settlement?>(null) }

    fun doPrintSettlement(settlement: Settlement) {
        viewModel.printSettlement(settlement) { success, message ->
            if (success) {
                Toast.makeText(
                    context,
                    context.getString(R.string.print_sent),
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
        needsPermission = viewModel::needsPrintPermission,
        onPrint = {
            pendingSettlement?.let { doPrintSettlement(it) }
            pendingSettlement = null
        },
        onPermissionRequesting = {
            Toast.makeText(
                context,
                context.getString(R.string.bluetooth_permission_requesting),
                Toast.LENGTH_SHORT,
            ).show()
        },
        onPermissionDenied = {
            pendingSettlement = null
            Toast.makeText(
                context,
                context.getString(R.string.bluetooth_permission_denied),
                Toast.LENGTH_LONG,
            ).show()
        },
    )

    fun printSettlement(settlement: Settlement) {
        pendingSettlement = settlement
        requestPrint()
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
