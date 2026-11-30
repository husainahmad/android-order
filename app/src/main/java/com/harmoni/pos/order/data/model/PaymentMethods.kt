package com.harmoni.pos.order.data.model

object PaymentMethods {
    const val METHOD_CASH = 1
    const val METHOD_QR = 2
    const val METHOD_CARD = 3

    const val PAYMENT_UNPAID = "UNPAID"
    const val PAYMENT_CASH = "CASH"
    const val PAYMENT_QR = "QR"
    const val PAYMENT_QRIS = "QRIS"
    const val PAYMENT_CARD = "CARD"

    val QUICK_CASH_AMOUNTS = listOf(10_000L, 20_000L, 50_000L, 100_000L)
}
