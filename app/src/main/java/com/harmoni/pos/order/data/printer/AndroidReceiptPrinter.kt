package com.harmoni.pos.order.data.printer

import com.harmoni.pos.order.core.printer.ReceiptPrinter
import com.harmoni.pos.order.print.PrinterManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidReceiptPrinter @Inject constructor() : ReceiptPrinter {

    override val type: String
        get() = PrinterManager.getType()

    override fun isReady(): Boolean {
        var ready = PrinterManager.getAddress().orEmpty().isNotBlank()
        if (PrinterManager.TYPE_BLUETOOTH == PrinterManager.getType()) {
            ready = ready && PrinterManager.isBluetoothPermissionGranted()
        }
        return ready
    }

    override fun needsBluetoothPermission(): Boolean =
        PrinterManager.TYPE_BLUETOOTH == PrinterManager.getType() &&
            PrinterManager.isBluetoothPermissionRequired() &&
            !PrinterManager.isBluetoothPermissionGranted()

    override fun isBluetoothPermissionGranted(): Boolean =
        PrinterManager.isBluetoothPermissionGranted()

    override fun print(
        text: String,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit,
    ) {
        PrinterManager.print(
            text,
            object : PrinterManager.PrintCallback {
                override fun onSuccess() {
                    onSuccess()
                }

                override fun onError(message: String) {
                    onError(message)
                }
            },
        )
    }
}
