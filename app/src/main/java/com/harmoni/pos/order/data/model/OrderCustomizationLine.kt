package com.harmoni.pos.order.data.model

/**
 * A single chosen option flattened out of its group, carrying the group name so a
 * receipt can say "Sugar: Less Sugar". This is what the detail screen and printers render.
 */
class OrderCustomizationLine(
    customizationName: String?,
    optionName: String?,
    val price: Double,
    quantity: Int,
    val amount: Double,
) {
    val customizationName: String = customizationName?.trim() ?: ""
    val optionName: String = optionName?.trim() ?: ""
    val quantity: Int = quantity.coerceAtLeast(1)

    val displayName: String get() = if (quantity > 1) "$optionName x$quantity" else optionName

    /** Full line with its group, e.g. "Sugar: Less Sugar x2". */
    val groupedDisplayName: String
        get() {
            if (customizationName.isEmpty() || optionName.isEmpty()) return displayName
            return "$customizationName: $displayName"
        }
}
