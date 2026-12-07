package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * Request body for detaching a table from its merge master (or dissolving the
 * group when the master is given).
 */
class TableUnmergeRequest(
    @SerializedName("tableNumber") val tableNumber: String,
)
