package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class OrderBatch : Serializable {
    @SerializedName("id")
    var id: Int? = null
        private set
    @SerializedName("orderId")
    var orderId: Int? = null
        private set
    @SerializedName("batchNumber")
    private var batchNumberValue: Int? = null
    @SerializedName("status")
    private var statusValue: String? = null
    @SerializedName("createdAt")
    private var createdAtValue: String? = null
    @SerializedName("confirmedAt")
    private var confirmedAtValue: String? = null

    val batchNumber: Int get() = batchNumberValue ?: 1
    val status: String get() = statusValue ?: ""
    val createdAt: String get() = createdAtValue ?: ""
    val confirmedAt: String get() = confirmedAtValue ?: ""
}
