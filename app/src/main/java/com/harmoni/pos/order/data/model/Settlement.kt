package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class Settlement : Serializable {
    @SerializedName("totalOrders")
    var totalOrders: Int = 0
        private set
    @SerializedName("totalSales")
    var totalSales: Double = 0.0
        private set
    @SerializedName("totalDiscounts")
    var totalDiscounts: Double = 0.0
        private set
    @SerializedName("totalTax")
    var totalTax: Double = 0.0
        private set
    @SerializedName("totalNetSales")
    var totalNetSales: Double = 0.0
        private set
    @SerializedName("paymentBreakdown")
    var paymentBreakdown: Map<String, Double>? = null
        private set
}
