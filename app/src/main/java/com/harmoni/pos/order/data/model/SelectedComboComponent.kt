package com.harmoni.pos.order.data.model

/**
 * One combo component the cashier picked, stored on the cart line so the cart,
 * summary and kitchen ticket can name it. Only ids and quantities travel to the
 * order service; names and extra charges are resolved from the catalogue.
 */
class SelectedComboComponent(
    val groupId: Int,
    groupName: String?,
    val componentProductId: Int,
    componentProductName: String?,
    val componentSkuId: Int,
    componentSkuName: String?,
    quantity: Int,
    val extraCharge: Double,
) {
    val groupName: String = groupName?.trim() ?: ""
    val componentProductName: String = componentProductName?.trim() ?: ""
    val componentSkuName: String = componentSkuName?.trim() ?: ""
    val quantity: Int = quantity.coerceAtLeast(1)

    /** Display-only estimate of the extra charge for this component on one combo unit. */
    val lineExtra: Double get() = extraCharge * quantity

    val displayName: String
        get() {
            val base = when {
                componentProductName.isEmpty() -> componentSkuName
                componentSkuName.isEmpty() -> componentProductName
                else -> "$componentProductName $componentSkuName"
            }
            return if (quantity > 1) "$base x$quantity" else base
        }

    val groupedDisplayName: String
        get() = if (groupName.isEmpty()) displayName else "$groupName: $displayName"

    val comboKey: String get() = "${groupId}_${componentSkuId}_$quantity"
}

val List<SelectedComboComponent>.comboRequests: List<OrderComboGroupRequest>
    get() = groupBy { it.groupId }
        .toSortedMap()
        .map { (groupId, choices) ->
            OrderComboGroupRequest(
                groupId,
                choices.sortedBy { it.componentSkuId }.map {
                    OrderComboComponentRequest(
                        it.componentProductId,
                        it.componentSkuId,
                        it.quantity.coerceAtLeast(1),
                    )
                },
            )
        }

val List<SelectedComboComponent>.comboKeys: List<String>
    get() = map { it.comboKey }.sorted()

/** Display summary, e.g. "Side: French Fries x1 • Drink: Cola". */
val List<SelectedComboComponent>.displaySummary: String
    get() = groupBy { it.groupId }
        .toSortedMap()
        .map { (_, choices) ->
            val groupName = choices.first().groupName
            val names = choices.sortedBy { it.componentSkuId }
                .joinToString(", ") { it.displayName }
            if (groupName.isEmpty()) names else "$groupName: $names"
        }
        .joinToString(" • ")
