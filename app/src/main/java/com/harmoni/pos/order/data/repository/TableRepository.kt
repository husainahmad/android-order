package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.TableLayoutRequest
import com.harmoni.pos.order.data.model.TableStatusRequest
import com.harmoni.pos.order.data.remote.TableService
import com.harmoni.pos.order.domain.repository.TableRepository
import javax.inject.Inject

class DefaultTableRepository @Inject constructor(
    private val tableService: TableService,
) : TableRepository {

    override suspend fun loadFloors(storeId: Int): Result<List<DiningFloor>> =
        tableService.floorsByStore(storeId)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty floors response")
            }

    override suspend fun loadTables(storeId: Int): Result<List<DiningTable>> =
        tableService.tablesByStore(storeId)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty tables response")
            }

    override suspend fun loadTable(tableId: Int): Result<DiningTable> =
        tableService.table(tableId)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty table response")
            }

    override suspend fun updateTableStatus(
        tableId: Int,
        status: String,
        guestCount: Int?,
        reason: String?,
    ): Result<DiningTable> =
        tableService.updateTableStatus(
            tableId,
            TableStatusRequest(status, guestCount, reason),
        )
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty table response")
            }

    override suspend fun updateTableLayouts(layouts: List<TableLayoutRequest>): Result<Unit> =
        tableService.updateLayout(layouts)
            .awaitResult()
            .map { }
}
