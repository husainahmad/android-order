package com.harmoni.pos.order.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Product

@Composable
fun rememberProductQuantities(cart: List<CartItem>): Map<Int, Int> =
    remember(cart) {
        cart.groupBy { it.productId }
            .mapValues { (_, items) -> items.sumOf { item -> item.quantity } }
    }

fun filterProducts(products: List<Product>, query: String): List<Product> {
    val needle = query.trim()
    return if (needle.isEmpty()) {
        products
    } else {
        products.filter { product -> product.name.contains(needle, ignoreCase = true) }
    }
}
