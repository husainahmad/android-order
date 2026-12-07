package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class OrderRequest(
    @SerializedName("tableId") val tableId: Int?,
    @SerializedName("tableNumber") val tableNumber: String?,
    @SerializedName("storeServiceTypesId") val storeServiceTypesId: Int,
    @SerializedName("customerName") val customerName: String?,
    @SerializedName("customerId") val customerId: Int,
    @SerializedName("customerPhone") val customerPhone: String,
    @SerializedName("remark") val remark: String?,
    orderDetails: List<OrderDetailRequest>?,
    @SerializedName("discount") val discount: String?,
) {
    @SerializedName("orderDetails")
    val orderDetails: List<OrderDetailRequest> = orderDetails ?: emptyList()

    constructor(
        storeServiceTypesId: Int,
        customerName: String?,
        customerId: Int,
        remark: String?,
        orderDetails: List<OrderDetailRequest>?,
        discount: String?,
    ) : this(
        null,
        null,
        storeServiceTypesId,
        customerName,
        customerId,
        "",
        remark,
        orderDetails,
        discount,
    )

    constructor(
        tableId: Int?,
        storeServiceTypesId: Int,
        customerName: String?,
        customerId: Int,
        remark: String?,
        orderDetails: List<OrderDetailRequest>?,
        discount: String?,
    ) : this(
        tableId,
        null,
        storeServiceTypesId,
        customerName,
        customerId,
        "",
        remark,
        orderDetails,
        discount,
    )

    constructor(
        storeServiceTypesId: Int,
        customerName: String?,
        customerId: Int,
        customerPhone: String?,
        remark: String?,
        orderDetails: List<OrderDetailRequest>?,
        discount: String?,
    ) : this(
        null,
        null,
        storeServiceTypesId,
        customerName,
        customerId,
        customerPhone ?: "",
        remark,
        orderDetails,
        discount,
    )

    constructor(
        tableId: Int?,
        storeServiceTypesId: Int,
        customerName: String?,
        customerId: Int,
        customerPhone: String?,
        remark: String?,
        orderDetails: List<OrderDetailRequest>?,
        discount: String?,
    ) : this(
        tableId,
        null,
        storeServiceTypesId,
        customerName,
        customerId,
        customerPhone ?: "",
        remark,
        orderDetails,
        discount,
    )

    companion object {
        const val SERVICE_TYPE_DINE_IN = 1
        const val NO_CUSTOMER_ID = -1
        const val NO_DISCOUNT = "0"
    }
}
