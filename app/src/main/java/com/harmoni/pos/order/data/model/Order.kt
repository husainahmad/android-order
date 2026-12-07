package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class Order : Serializable {
    @SerializedName("id")
    var id: Int = 0
        private set
    @SerializedName("orderNo")
    private var orderNoValue: String? = null
    @SerializedName("customerName")
    private var customerNameValue: String? = null
    @SerializedName("customerPhone")
    private var customerPhoneValue: String? = null
    @SerializedName("remark")
    private var remarkValue: String? = null
    @SerializedName("status")
    private var statusValue: String? = null
    @SerializedName("subTotal")
    var subTotal: Double = 0.0
        private set
    @SerializedName("discountTotal")
    var discountTotal: Double = 0.0
        private set
    @SerializedName("taxTotal")
    var taxTotal: Double = 0.0
        private set
    @SerializedName("serviceChargeTotal")
    var serviceChargeTotal: Double = 0.0
        private set
    @SerializedName("grandTotal")
    var grandTotal: Double = 0.0
        private set
    @SerializedName("tableNumber")
    private var tableNumberValue: String? = null
    @SerializedName("createdAt")
    private var createdAtValue: String? = null
    @SerializedName("orderPayment")
    var orderPayment: OrderPayment? = null
        private set
    @SerializedName("orderDetails")
    var orderDetails: List<OrderDetail>? = null
        private set
    @SerializedName("orderBatches")
    private var orderBatchesValue: List<OrderBatch>? = null
    @SerializedName("storeServiceTypesId")
    var storeServiceTypesId: Int = 0
        private set
    @SerializedName("tableId")
    var tableId: Int? = null
        private set
    @SerializedName("tableName")
    private var tableNameValue: String? = null
    @SerializedName("guestCount")
    var guestCount: Int = 0
        private set

    val orderNo: String get() = orderNoValue ?: ""
    val customerName: String get() = customerNameValue ?: ""
    val customerPhone: String get() = customerPhoneValue ?: ""
    val remark: String get() = remarkValue ?: ""
    val status: String get() = statusValue ?: ""
    val tableNumber: String get() = tableNumberValue ?: ""
    val createdAt: String get() = createdAtValue ?: ""
    val orderBatches: List<OrderBatch> get() = orderBatchesValue ?: emptyList()
    val tableName: String get() = tableNameValue ?: ""

    val serviceTypeName: String
        get() = if (storeServiceTypesId == SERVICE_TYPE_TAKEAWAY_ID) {
            SERVICE_TYPE_TAKEAWAY_NAME
        } else {
            SERVICE_TYPE_DINE_IN_NAME
        }

    fun isConfirmed(): Boolean = OrderStatus.CONFIRMED.equals(status, ignoreCase = true)

    fun isPaid(): Boolean = OrderStatus.PAID.equals(status, ignoreCase = true)

    fun isVoid(): Boolean = OrderStatus.VOID.equals(status, ignoreCase = true)

    fun isOutstanding(): Boolean = !isPaid() && !isVoid()

    val paymentName: String
        get() = when (orderPayment?.paymentId) {
            null -> PaymentMethods.PAYMENT_UNPAID
            PaymentMethods.METHOD_CASH -> PaymentMethods.PAYMENT_CASH
            PaymentMethods.METHOD_QR -> PaymentMethods.PAYMENT_QR
            PaymentMethods.METHOD_CARD -> PaymentMethods.PAYMENT_CARD
            else -> PaymentMethods.PAYMENT_UNPAID
        }

    /** Whether any line in the order carries customization choices. */
    fun hasCustomizations(): Boolean {
        val details = orderDetails ?: return false
        for (detail in details) {
            if (detail != null && detail.hasCustomizations()) return true
        }
        return false
    }

    /**
     * A one-line description of what was ordered, with each product's choices in
     * brackets, e.g. "Kopi (Sugar: Less, Milk: Oat) • Americano".
     */
    val itemsSummary: String
        get() {
            val details = orderDetails ?: return ""
            val sb = StringBuilder()
            for (detail in details) {
                if (detail == null) continue
                val product = detail.productName.trim()
                if (product.isEmpty()) continue
                val choices = detail.groupedCustomizationNames
                val chunk = if (choices.isEmpty()) product else "$product ($choices)"
                if (sb.isNotEmpty()) sb.append(" • ")
                sb.append(chunk)
            }
            return sb.toString()
        }

    companion object {
        const val SERVICE_TYPE_TAKEAWAY_ID = 3
        const val SERVICE_TYPE_TAKEAWAY_NAME = "Takeaway"
        const val SERVICE_TYPE_DINE_IN_NAME = "Dine In"
    }
}
