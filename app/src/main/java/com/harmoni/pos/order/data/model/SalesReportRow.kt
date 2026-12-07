package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class SalesReportRow {
    @SerializedName("categoryName")
    private var categoryNameValue: String? = null
    @SerializedName("productName")
    private var productNameValue: String? = null
    var quantity: Int = 0
        private set
    var grossSales: Double = 0.0
        private set
    var discount: Double = 0.0
        private set
    var netSales: Double = 0.0
        private set

    val categoryName: String get() = categoryNameValue ?: ""
    val productName: String get() = productNameValue ?: ""
}
