package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName
import java.io.Serializable

class DiningTable : Serializable {
    @SerializedName("id")
    var id: Int = 0
        private set
    @SerializedName("name")
    private var nameRaw: String? = null
    @SerializedName("zone")
    private var zoneRaw: String? = null
    @SerializedName("floorId")
    var floorId: Int? = null
        private set
    @SerializedName("floorName")
    private var floorNameRaw: String? = null
    @SerializedName("floor")
    var floor: DiningFloor? = null
        private set
    @SerializedName("capacity")
    var capacity: Int = 0
        private set
    @SerializedName("shape")
    private var shapeRaw: String? = null
    @SerializedName("posX")
    var posX: Int? = null
        private set
    @SerializedName("posY")
    var posY: Int? = null
        private set
    @SerializedName("width")
    var width: Int? = null
        private set
    @SerializedName("height")
    var height: Int? = null
        private set
    @SerializedName("status")
    private var statusRaw: String? = null
    @SerializedName("openedAt")
    private var openedAtRaw: String? = null
    @SerializedName("guestCount")
    var guestCount: Int = 0
        private set
    @SerializedName("runningTotal")
    var runningTotal: Double = 0.0
        private set
    @SerializedName("activeOrderId")
    var activeOrderId: Int? = null
        private set

    val name: String get() = nameRaw ?: ""
    val zone: String get() = zoneRaw ?: ""
    val floorName: String get() = floorNameRaw ?: ""
    val shape: String get() = shapeRaw ?: "SQUARE"
    val status: String get() = statusRaw ?: STATUS_AVAILABLE
    val openedAt: String get() = openedAtRaw ?: ""

    /**
     * Returns a copy of this table with the floor-plan layout replaced.
     * The original instance is left untouched so Compose observes a new state.
     */
    fun withLayout(posX: Int?, posY: Int?, width: Int?, height: Int?): DiningTable {
        val copy = DiningTable()
        copy.id = id
        copy.nameRaw = nameRaw
        copy.zoneRaw = zoneRaw
        copy.floorId = floorId
        copy.floorNameRaw = floorNameRaw
        copy.floor = floor
        copy.capacity = capacity
        copy.shapeRaw = shapeRaw
        copy.posX = posX
        copy.posY = posY
        copy.width = width
        copy.height = height
        copy.statusRaw = statusRaw
        copy.openedAtRaw = openedAtRaw
        copy.guestCount = guestCount
        copy.runningTotal = runningTotal
        copy.activeOrderId = activeOrderId
        return copy
    }

    fun isAvailable(): Boolean = STATUS_AVAILABLE.equals(status, ignoreCase = true)

    fun isOccupied(): Boolean =
        STATUS_OCCUPIED.equals(status, ignoreCase = true) ||
            STATUS_BILL_REQUESTED.equals(status, ignoreCase = true)

    fun isBillRequested(): Boolean =
        STATUS_BILL_REQUESTED.equals(status, ignoreCase = true)

    companion object {
        const val STATUS_AVAILABLE = "AVAILABLE"
        const val STATUS_OCCUPIED = "OCCUPIED"
        const val STATUS_RESERVED = "RESERVED"
        const val STATUS_BILL_REQUESTED = "BILL_REQUESTED"
    }
}
