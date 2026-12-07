package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class CustomizationOption {
    @SerializedName("id")
    private var idValue: Int? = null
    @SerializedName("customizationId")
    private var customizationIdValue: Int? = null
    @SerializedName("name")
    private var nameValue: String? = null
    @SerializedName("tierPrices")
    var tierPrices: List<CustomizationOptionTierPrice>? = null
        private set
    @SerializedName("isDeleted")
    private var deletedValue: Boolean? = null
    @SerializedName("trackInventory")
    var trackInventory: Boolean? = null
        private set
    @SerializedName("availableQuantity")
    var availableQuantity: Double? = null
        private set
    @SerializedName("outOfStock")
    var outOfStock: Boolean? = null
        private set
    @SerializedName("orderable")
    var orderable: Boolean? = null
        private set
    @SerializedName("backorderAllowed")
    var backorderAllowed: Boolean? = null
        private set

    val id: Int get() = idValue ?: 0
    val customizationId: Int get() = customizationIdValue ?: 0
    val name: String get() = nameValue ?: ""
    val isDeleted: Boolean get() = deletedValue == true

    fun isOrderable(): Boolean = orderable ?: (outOfStock != true)

    /**
     * Client-side estimate of what this option costs, used only so the cart and the
     * confirm popup can show a total before the line is priced. The operator's price
     * tier lives on the store and is not part of any response this app holds, so the
     * lowest live row is used as a stand-in. The order service re-resolves the real
     * amount from the catalogue; only option ids are ever sent.
     */
    val price: Double
        get() {
            val rows = tierPrices ?: return 0.0
            var min = Double.MAX_VALUE
            var found = false
            for (tp in rows) {
                if (tp == null || tp.isDeleted) continue
                val p = tp.priceValue
                if (p < min) {
                    min = p
                    found = true
                }
            }
            return if (found) min else 0.0
        }
}
