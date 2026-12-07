package com.harmoni.pos.order.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyUtils {

    private val IDR_SYMBOLS = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    private val IDR = DecimalFormat("#,##0", IDR_SYMBOLS)
    private val IDR2 = DecimalFormat("#,##0.00", IDR_SYMBOLS)

    /** The single cashier money format: {@code Rp18.000}, no dot after Rp. */
    @JvmStatic
    fun formatRp(value: Double): String = synchronized(IDR) {
        "Rp" + IDR.format(value)
    }

    /** Orders table format requested by the operations team: Rp. 28,000. */
    @JvmStatic
    fun formatRpOrders(value: Double): String = synchronized(IDR) {
        "Rp. " + IDR.format(value)
    }

    @JvmStatic
    fun formatRp2(value: Double): String = synchronized(IDR2) {
        "Rp" + IDR2.format(value)
    }

    @JvmStatic
    fun formatPlain(value: Double): String = synchronized(IDR) {
        IDR.format(value)
    }
}
