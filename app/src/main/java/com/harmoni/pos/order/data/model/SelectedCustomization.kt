package com.harmoni.pos.order.data.model

/**
 * One customization choice the cashier made, kept on the cart line so the cart,
 * the summary and the confirm popup can all name it. Only {@code optionId} travels
 * to the server; the order service resolves the price and names itself.
 */
class SelectedCustomization(
    val customizationId: Int,
    customizationName: String?,
    val optionId: Int,
    optionName: String?,
    val price: Double,
    quantity: Int,
) {
    val customizationName: String = customizationName ?: ""
    val optionName: String = optionName ?: ""
    var quantity: Int = quantity.coerceAtLeast(1)
        private set

    /** The choice as a ticket should name it; the count only appears above one. */
    val displayName: String get() = if (quantity > 1) "$optionName x$quantity" else optionName

    /** The option repeated once per unit, matching how a group's selections are counted. */
    val repeatedOptionIds: List<Int> get() = List(quantity.coerceAtLeast(1)) { optionId }
}
