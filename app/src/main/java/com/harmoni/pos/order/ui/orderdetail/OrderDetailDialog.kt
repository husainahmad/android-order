package com.harmoni.pos.order.ui.orderdetail

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.harmoni.pos.order.R
import com.harmoni.pos.order.core.printer.ReceiptFormatter
import com.harmoni.pos.order.core.printer.ReceiptPrinter
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.ui.payment.PaymentDialog
import com.harmoni.pos.order.ui.payment.PaymentViewModel
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class OrderDetailDialog : DialogFragment() {

    @Inject
    lateinit var printer: ReceiptPrinter

    @Inject
    lateinit var formatter: ReceiptFormatter

    private val viewModel: OrderDetailViewModel by viewModels()
    private val paymentViewModel: PaymentViewModel by viewModels()

    private var order: Order? = null
    private var onOrderChanged: (() -> Unit)? = null

    private var pendingPrintText: String? = null
    private var pendingPrintLabel: String? = null
    private var pendingKitchenTexts: List<String>? = null

    private val bluetoothPrintPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val kitchen = pendingKitchenTexts
            val text = pendingPrintText
            val label = pendingPrintLabel
            pendingKitchenTexts = null
            pendingPrintText = null
            pendingPrintLabel = null
            when {
                granted && kitchen != null -> doPrintKitchen(kitchen, 0)
                granted && text != null -> doPrint(label ?: getString(R.string.print), text)
                !granted -> handlePermissionDenied()
            }
        }

    fun setOnOrderChangedListener(listener: () -> Unit) {
        onOrderChanged = listener
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        order = arguments?.let { BundleCompat.getSerializable(it, ARG_ORDER, Order::class.java) }
        if (order == null) dismiss()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        val currentOrder = order
        if (currentOrder != null) {
            val receiptPreview = formatter.orderReceipt(currentOrder)
            val kitchenPreview = formatter.orderKitchen(currentOrder)
            setContent {
                var showPayment by remember { mutableStateOf(false) }
                KopiHarmoniTheme {
                    Box(Modifier.fillMaxSize()) {
                        OrderDetailRoute(
                            viewModel = viewModel,
                            order = currentOrder,
                            onDismiss = { dismiss() },
                            onOrderChanged = { onOrderChanged?.invoke() },
                            onPrintReceipt = {
                                printText(
                                    getString(R.string.print),
                                    formatter.orderReceipt(currentOrder),
                                )
                            },
                            receiptPreview = receiptPreview,
                            kitchenPreview = kitchenPreview,
                            onPrintKitchen = { printKitchen(currentOrder) },
                            onPay = { showPayment = true },
                        )
                        if (showPayment) {
                            PaymentDialog(
                                order = currentOrder,
                                viewModel = paymentViewModel,
                                onDismiss = { showPayment = false },
                                onPaid = {
                                    onOrderChanged?.invoke()
                                    dismiss()
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val window = dialog?.window ?: return
        val metrics = resources.displayMetrics
        val width = minOf(
            (metrics.widthPixels * 0.86f).toInt(),
            (1080 * metrics.density).toInt(),
        )
        val height = minOf(
            (metrics.heightPixels * 0.90f).toInt(),
            (800 * metrics.density).toInt(),
        )
        window.setLayout(width, height)
        window.setBackgroundDrawableResource(R.drawable.bg_confirm_dialog)
    }

    private fun printKitchen(order: Order) {
        val texts = formatter.orderKitchenTickets(order)
        if (texts.isEmpty()) {
            Toast.makeText(
                requireContext(),
                getString(R.string.nothing_to_print),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        if (isBluetoothWithoutPermission()) {
            pendingKitchenTexts = texts
            requestPrintPermission()
            return
        }
        doPrintKitchen(texts, 0)
    }

    private fun doPrintKitchen(texts: List<String>, index: Int) {
        if (index >= texts.size) {
            Toast.makeText(
                requireContext(),
                getString(R.string.kitchen_print) + " sent",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        printer.print(
            text = texts[index],
            onSuccess = { doPrintKitchen(texts, index + 1) },
            onError = { message ->
                Toast.makeText(
                    requireContext(),
                    getString(R.string.print_failed, message.orEmpty()),
                    Toast.LENGTH_LONG,
                ).show()
            },
        )
    }

    private fun printText(label: String, text: String) {
        if (isBluetoothWithoutPermission()) {
            pendingPrintLabel = label
            pendingPrintText = text
            requestPrintPermission()
            return
        }
        doPrint(label, text)
    }

    private fun doPrint(label: String, text: String) {
        Toast.makeText(requireContext(), "$label...", Toast.LENGTH_SHORT).show()
        printer.print(
            text = text,
            onSuccess = {
                Toast.makeText(
                    requireContext(),
                    "$label sent",
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onError = { message ->
                Toast.makeText(
                    requireContext(),
                    "$label failed: ${message.orEmpty()}",
                    Toast.LENGTH_LONG,
                ).show()
            },
        )
    }

    private fun isBluetoothWithoutPermission(): Boolean =
        printer.needsBluetoothPermission()

    private fun requestPrintPermission() {
        bluetoothPrintPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
        Toast.makeText(
            requireContext(),
            getString(R.string.bluetooth_permission_requesting),
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun handlePermissionDenied() {
        val permanentlyDenied = !shouldShowRequestPermissionRationale(
            Manifest.permission.BLUETOOTH_CONNECT,
        )
        if (permanentlyDenied) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.bluetooth_permission_title))
                .setMessage(getString(R.string.bluetooth_permission_permanently_denied))
                .setPositiveButton(getString(R.string.open_settings)) { _, _ ->
                    openAppSettings()
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        } else {
            Toast.makeText(
                requireContext(),
                getString(R.string.bluetooth_permission_denied),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun openAppSettings() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = Uri.fromParts("package", requireContext().packageName, null)
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    companion object {
        private const val ARG_ORDER = "arg_order"

        fun newInstance(order: Order): OrderDetailDialog = OrderDetailDialog().apply {
            arguments = bundleOf(ARG_ORDER to order)
        }
    }
}
