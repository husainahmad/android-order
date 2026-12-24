package com.harmoni.pos.order.data.model

/**
 * In-progress combo answers for one product, keyed by group id and component SKU
 * id, holding how many units of that component one combo unit carries. Counts
 * distinct selected items against min/max, matching the menu service. A group
 * short of its minimum is dropped from [resolved] so the operator is warned
 * before sending a line the order service would reject.
 */
class ComboSelection {

    private val selected = HashMap<Int, MutableMap<Int, Int>>()

    fun quantity(item: ProductComboGroupItem, group: ProductComboGroup): Int =
        selected[group.id]?.get(item.componentSkuId) ?: 0

    fun isSelected(item: ProductComboGroupItem, group: ProductComboGroup): Boolean =
        quantity(item, group) > 0

    /** How many distinct components are chosen in a group. */
    fun distinctCount(group: ProductComboGroup): Int =
        selected[group.id]?.values?.count { it > 0 } ?: 0

    fun canAdd(item: ProductComboGroupItem, group: ProductComboGroup): Boolean {
        if (isSelected(item, group)) return true
        if (group.allowsMultiple) return distinctCount(group) < group.maxCount
        return true
    }

    fun canIncrement(item: ProductComboGroupItem, group: ProductComboGroup): Boolean =
        isSelected(item, group) && quantity(item, group) < item.maxQuantity

    fun toggle(item: ProductComboGroupItem, group: ProductComboGroup) {
        if (isSelected(item, group)) {
            val picks = selected[group.id] ?: return
            picks.remove(item.componentSkuId)
            if (picks.isEmpty()) selected.remove(group.id)
            return
        }
        if (!group.allowsMultiple) {
            selected[group.id] = hashMapOf(item.componentSkuId to item.defaultQuantity)
            return
        }
        if (distinctCount(group) >= group.maxCount) return
        selected.getOrPut(group.id) { HashMap() }[item.componentSkuId] = item.defaultQuantity
    }

    fun increment(item: ProductComboGroupItem, group: ProductComboGroup) {
        if (!isSelected(item, group)) {
            toggle(item, group)
            return
        }
        val current = quantity(item, group)
        if (current >= item.maxQuantity) return
        selected[group.id]?.set(item.componentSkuId, current + 1)
    }

    fun decrement(item: ProductComboGroupItem, group: ProductComboGroup) {
        val current = quantity(item, group)
        if (current <= 0) return
        val picks = selected[group.id] ?: return
        if (current > item.minQuantity) {
            picks[item.componentSkuId] = current - 1
        } else {
            picks.remove(item.componentSkuId)
            if (picks.isEmpty()) selected.remove(group.id)
        }
    }

    fun resolved(groups: List<ProductComboGroup>?): List<SelectedComboComponent> {
        val result = ArrayList<SelectedComboComponent>()
        if (groups == null) return result
        for (group in groups) {
            val picks = selected[group.id] ?: continue
            if (picks.values.count { it > 0 } < group.minCount) continue
            for (item in group.sortedItems) {
                val qty = picks[item.componentSkuId] ?: 0
                if (qty <= 0) continue
                result.add(
                    SelectedComboComponent(
                        group.id,
                        group.name,
                        item.componentProductId,
                        item.componentProductName,
                        item.componentSkuId,
                        item.componentSkuName,
                        qty,
                        item.extraCharge,
                    ),
                )
            }
        }
        return result
    }

    /** Groups the operator must still resolve before the line can be added. */
    fun unmetRequirements(groups: List<ProductComboGroup>?): List<ProductComboGroup> {
        val result = ArrayList<ProductComboGroup>()
        if (groups == null) return result
        for (group in groups) {
            if (distinctCount(group) < group.minCount) result.add(group)
        }
        return result
    }

    fun clear() {
        selected.clear()
    }
}
