package com.harmoni.pos.order.domain.usecase

import com.harmoni.pos.order.data.model.CartItem
import javax.inject.Inject

data class CartTotals(
    val subtotal: Double,
    val discountValue: Double,
    val total: Double,
)

class CalculateCartTotalsUseCase @Inject constructor() {

    operator fun invoke(items: List<CartItem>, discount: Double): CartTotals {
        val subtotal = items.sumOf { it.lineTotal }
        val discountValue = discount.coerceAtLeast(0.0)
        return CartTotals(
            subtotal = subtotal,
            discountValue = discountValue,
            total = (subtotal - discountValue).coerceAtLeast(0.0),
        )
    }
}
