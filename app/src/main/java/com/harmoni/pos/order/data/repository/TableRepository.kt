package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.DiningFloor
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.remote.TableService
import javax.inject.Inject

interface TableRepository {
    suspend fun loadFloors(storeId: Int): Result<List<DiningFloor>>
    suspend fun loadTables(storeId: Int): Result<List<DiningTable>>
    suspend fun loadTable(tableId: Int): Result<DiningTable>
    suspend fun loadTableOrders(tableId: Int): Result<List<Order>>
}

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

    override suspend fun loadTableOrders(tableId: Int): Result<List<Order>> =
        tableService.tableOrders(tableId)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty table orders response")
            }
}
