package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class DailyReportRow {
    @SerializedName("date")
    private var dateValue: String? = null
    @SerializedName("products")
    var products: List<ProductRow>? = null
        private set

    val date: String get() = dateValue ?: ""

    class ProductRow {
        @SerializedName("productName")
        private var productNameValue: String? = null
        @SerializedName("quantity")
        var quantity: Int = 0
            private set
        @SerializedName("netSales")
        var netSales: Double = 0.0
            private set
        @SerializedName("discount")
        var discount: Double = 0.0
            private set

        val productName: String get() = productNameValue ?: ""
    }
}
