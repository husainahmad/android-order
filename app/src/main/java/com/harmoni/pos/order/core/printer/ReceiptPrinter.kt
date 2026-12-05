package com.harmoni.pos.order.core.printer

/**
 * Abstraction over the physical ticket printer so the presentation layer never
 * touches [com.harmoni.pos.order.print.PrinterManager] directly.
 */
interface ReceiptPrinter {

    val type: String

    fun isReady(): Boolean

    fun needsBluetoothPermission(): Boolean

    fun isBluetoothPermissionGranted(): Boolean

    fun print(
        text: String,
        onSuccess: () -> Unit,
        onError: (String?) -> Unit,
    )
}
