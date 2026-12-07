package com.harmoni.pos.order.data.model

/**
 * The in-progress answer for every customization group of one product, held by the
 * customization picker. {@code selected} maps a customization id to the option ids
 * chosen in that group, with one entry per unit: three extra shots is {@code [55,55,55]}.
 * Unit sums drive quantities and surcharges; the min/max option budget counts distinct
 * options instead, matching the menu service.
 */
class CustomizationSelection {

    private val selected = HashMap<Int, MutableList<Int>>()

    fun optionIds(customizationId: Int): List<Int> =
        selected[customizationId]?.toList() ?: emptyList()

    fun distinctCount(customizationId: Int): Int =
        optionIds(customizationId).toHashSet().size

    fun count(optionId: Int, customizationId: Int): Int =
        optionIds(customizationId).count { it == optionId }

    fun isSelected(optionId: Int, customizationId: Int): Boolean =
        count(optionId, customizationId) > 0

    /** Adds one unit; a single-choice group replaces whatever it held. */
    fun add(optionId: Int, group: ProductCustomization) {
        val id = group.customizationId
        var ids = optionIds(id)
        if (group.allowsMultiple()) {
            if (ids.toHashSet().size >= group.maxCount) return
            ids = ids.toMutableList().apply { add(optionId) }
        } else {
            ids = mutableListOf(optionId)
        }
        selected[id] = ids.toMutableList()
    }

    fun remove(optionId: Int, group: ProductCustomization) {
        val id = group.customizationId
        val ids = optionIds(id).toMutableList()
        val index = ids.indexOf(optionId)
        if (index < 0) return
        ids.removeAt(index)
        if (ids.isEmpty()) selected.remove(id) else selected[id] = ids
    }

    fun toggle(optionId: Int, group: ProductCustomization) {
        if (isSelected(optionId, group.customizationId)) remove(optionId, group)
        else add(optionId, group)
    }

    /**
     * A tap on an option row. In quantity mode this toggles presence (chosen at quantity
     * one, or cleared entirely); the stepper adjusts the count. Outside quantity mode it
     * is the classic radio/checkbox toggle. A single-choice group stays exclusive.
     */
    fun select(optionId: Int, group: ProductCustomization) {
        if (!group.allowsQuantity()) {
            toggle(optionId, group)
            return
        }
        val id = group.customizationId
        if (isSelected(optionId, id)) {
            val ids = optionIds(id).toMutableList()
            ids.removeAll { it == optionId }
            if (ids.isEmpty()) selected.remove(id) else selected[id] = ids
        } else {
            if (!group.allowsMultiple()) selected[id] = mutableListOf()
            if (distinctCount(id) >= group.maxCount) return
            val ids = optionIds(id).toMutableList()
            ids.add(optionId)
            selected[id] = ids
        }
    }

    fun increment(optionId: Int, group: ProductCustomization) {
        if (!group.allowsQuantity()) return
        val id = group.customizationId
        if (isSelected(optionId, id)) {
            if (count(optionId, id) >= ProductCustomization.MAX_UNITS_PER_OPTION) return
            val ids = optionIds(id).toMutableList()
            ids.add(optionId)
            selected[id] = ids
        } else {
            if (!group.allowsMultiple()) selected[id] = mutableListOf()
            if (distinctCount(id) >= group.maxCount) return
            val ids = optionIds(id).toMutableList()
            ids.add(optionId)
            selected[id] = ids
        }
    }

    fun decrement(optionId: Int, group: ProductCustomization) {
        if (!group.allowsQuantity()) return
        remove(optionId, group)
    }

    fun canIncrement(optionId: Int, group: ProductCustomization): Boolean {
        if (!group.allowsQuantity()) return false
        val id = group.customizationId
        if (isSelected(optionId, id)) {
            return count(optionId, id) < ProductCustomization.MAX_UNITS_PER_OPTION
        }
        if (!group.allowsMultiple() && optionIds(id).isNotEmpty()) return false
        return distinctCount(id) < group.maxCount
    }

    /**
     * Resolves the selection into cart-ready values, one entry per option carrying how
     * many units were chosen. Groups short of their minimum distinct options are dropped
     * so the operator gets warned rather than sending a line the menu service rejects.
     */
    fun resolved(groups: List<ProductCustomization>?): List<SelectedCustomization> {
        val result = ArrayList<SelectedCustomization>()
        if (groups == null) return result
        for (group in groups) {
            val id = group.customizationId
            if (optionIds(id).toHashSet().size < group.minCount) continue
            for (option in group.sortedOptions) {
                val quantity = count(option.id, id)
                if (quantity <= 0) continue
                result.add(
                    SelectedCustomization(
                        id,
                        group.name,
                        option.id,
                        option.name,
                        option.price,
                        quantity,
                    ),
                )
            }
        }
        return result
    }

    /** Groups the operator must still resolve before the line can be added. */
    fun unmetRequirements(groups: List<ProductCustomization>?): List<ProductCustomization> {
        val result = ArrayList<ProductCustomization>()
        if (groups == null) return result
        for (group in groups) {
            if (distinctCount(group.customizationId) < group.minCount) {
                result.add(group)
            }
        }
        return result
    }

    /** Clears every group, used when the picker is reopened for a different line. */
    fun clear() {
        selected.clear()
    }
}
