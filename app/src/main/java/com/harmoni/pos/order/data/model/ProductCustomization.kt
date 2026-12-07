package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * One customization group assigned to a product, as
 * {@code GET /api/v1/product/{id}/customization} returns it. The selection fields
 * carry the effective values (per-product override already resolved server side).
 */
class ProductCustomization {
    @SerializedName("id")
    private var idValue: Int? = null
    @SerializedName("productId")
    private var productIdValue: Int? = null
    @SerializedName("customizationId")
    private var customizationIdValue: Int? = null
    @SerializedName("name")
    private var nameValue: String? = null
    @SerializedName("description")
    private var descriptionValue: String? = null
    @SerializedName("selectionType")
    private var selectionTypeValue: String? = null
    @SerializedName("brandId")
    var brandId: Int? = null
        private set
    @SerializedName("required")
    private var requiredValue: Boolean? = null
    @SerializedName("allowQuantity")
    private var allowQuantityValue: Boolean? = null
    @SerializedName("minSelection")
    var minSelection: Int? = null
        private set
    @SerializedName("maxSelection")
    var maxSelection: Int? = null
        private set
    @SerializedName("sortOrder")
    var sortOrder: Int? = null
        private set
    @SerializedName("options")
    var options: List<CustomizationOption>? = null
        private set

    val id: Int get() = idValue ?: 0
    val productId: Int get() = productIdValue ?: 0
    val customizationId: Int get() = customizationIdValue ?: 0
    val name: String get() = nameValue ?: ""
    val description: String get() = descriptionValue ?: ""
    val selectionType: String get() = selectionTypeValue ?: ""
    val required: Boolean? get() = requiredValue
    val allowQuantity: Boolean? get() = allowQuantityValue
    val isRequired: Boolean get() = requiredValue == true

    fun allowsMultiple(): Boolean = "MULTIPLE".equals(selectionType, ignoreCase = true)

    fun allowsQuantity(): Boolean = allowQuantityValue == true

    val minCount: Int
        get() = minSelection?.coerceAtLeast(0) ?: if (isRequired) 1 else 0

    val maxCount: Int
        get() {
            val declared = maxSelection
                ?: if (allowsMultiple()) sortedOptions.size else 1
            return if (allowsMultiple()) declared.coerceAtLeast(1) else 1
        }

    val sortedOptions: List<CustomizationOption>
        get() {
            val result = ArrayList<CustomizationOption>()
            for (option in options ?: emptyList()) {
                if (option != null && !option.isDeleted && option.isOrderable()) {
                    result.add(option)
                }
            }
            return result
        }

    companion object {
        /** Same ceiling the menu service enforces per option before pricing a line. */
        const val MAX_UNITS_PER_OPTION = 50
    }
}
