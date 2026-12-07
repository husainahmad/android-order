package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * A linked table merge group: one master table plus its child tables.
 */
class TableMergeGroup {
    @SerializedName("masterTableNumber")
    private var masterTableNumberValue: String? = null
    @SerializedName("memberTableNumbers")
    private var memberTableNumbersValue: List<String>? = null

    val masterTableNumber: String get() = masterTableNumberValue ?: ""
    val memberTableNumbers: List<String> get() = memberTableNumbersValue ?: emptyList()
}
