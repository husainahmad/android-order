package com.harmoni.pos.order.domain.cart

import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Product
import com.harmoni.pos.order.data.model.SelectedCustomization
import com.harmoni.pos.order.data.model.Sku

/**
 * Shared cart-line mutations used by the quick-order and table-order workspaces.
 * Merging is keyed by product + SKU + customization options + kitchen note so two
 * lines with different instructions never collapse into one.
 */
object CartLines {

    fun add(
        items: MutableList<CartItem>,
        product: Product,
        sku: Sku,
        customizations: List<SelectedCustomization>,
        quantity: Int,
        remark: String?,
    ) {
        val qty = maxOf(1, quantity)
        val note = normalizeRemark(remark)
        val optionIds = ArrayList<Int>()
        customizations.forEach { optionIds.addAll(it.repeatedOptionIds) }
        val key = CartItem.lineKey(product.id, sku.id, optionIds, note)
        val existing = items.firstOrNull { key == it.lineKey }
        if (existing != null) {
            existing.addQuantity(qty)
            return
        }
        items.add(
            CartItem(
                product.id,
                product.name,
                product.categoryId,
                sku.id,
                sku.name,
                sku.price,
                qty,
                customizations,
                note,
            ),
        )
    }

    fun increment(items: MutableList<CartItem>, lineKey: String) {
        items.firstOrNull { lineKey == it.lineKey }?.addQuantity(1)
    }

    fun decrement(items: MutableList<CartItem>, lineKey: String) {
        val item = items.firstOrNull { lineKey == it.lineKey } ?: return
        item.addQuantity(-1)
        if (item.quantity <= 0) items.remove(item)
    }

    fun remove(items: MutableList<CartItem>, lineKey: String) {
        items.removeAll { lineKey == it.lineKey }
    }

    private fun normalizeRemark(value: String?): String? =
        value?.trim()?.ifEmpty { null }
}
