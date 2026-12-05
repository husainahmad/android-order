package com.harmoni.pos.order.domain.repository

import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.TableLayoutRequest

interface TableRepository {
    suspend fun loadFloors(storeId: Int): Result<List<DiningFloor>>
    suspend fun loadTables(storeId: Int): Result<List<DiningTable>>
    suspend fun loadTable(tableId: Int): Result<DiningTable>
    suspend fun updateTableStatus(
        tableId: Int,
        status: String,
        guestCount: Int? = null,
        reason: String? = null,
    ): Result<DiningTable>

    suspend fun updateTableLayouts(layouts: List<TableLayoutRequest>): Result<Unit> =
        Result.failure(UnsupportedOperationException())
}
