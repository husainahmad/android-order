package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

/**
 * One table's floor-plan layout update, sent to the menu service in a batch.
 * Positions and sizes are percentages of the floor-plan canvas.
 */
class TableLayoutRequest(
    @SerializedName("id") val id: Int,
    @SerializedName("posX") val posX: Int?,
    @SerializedName("posY") val posY: Int?,
    @SerializedName("width") val width: Int?,
    @SerializedName("height") val height: Int?,
)
