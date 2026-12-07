package com.harmoni.pos.order.data.model

class OrderVolume {
    var totalOrders: Int = 0
        private set
    var peakTimeOrders: Int = 0
        private set
    var nonPeakTimeOrders: Int = 0
        private set
}
