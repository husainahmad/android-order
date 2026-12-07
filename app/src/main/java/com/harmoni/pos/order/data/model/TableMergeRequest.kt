package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * Request body for merging one table's open bill into a master table.
 */
class TableMergeRequest(
    @SerializedName("sourceTableNumber") val sourceTableNumber: String,
    @SerializedName("targetTableNumber") val targetTableNumber: String,
)
