package com.harmoni.pos.order.domain.usecase

import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.DiningTable
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.data.model.OrderItemsRequest
import com.harmoni.pos.order.data.model.OrderRequest
import com.harmoni.pos.order.domain.repository.OrderRepository
import com.harmoni.pos.order.domain.repository.TableRepository
import javax.inject.Inject

data class TableOrderSubmission(
    val order: Order,
    val updatedTable: DiningTable?,
)

/**
 * Sends new kitchen items for a table: creates the table's first order or appends
 * to the active one, then marks an available/reserved table as occupied.
 */
class SendTableOrderUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val tableRepository: TableRepository,
    private val buildOrderDetails: BuildOrderDetailsUseCase,
) {

    suspend operator fun invoke(
        table: DiningTable,
        customer: String,
        items: List<CartItem>,
        activeOrderId: Int?,
        idempotencyKey: String,
    ): Result<TableOrderSubmission> {
        val details = buildOrderDetails(items)
        val orderResult = if (activeOrderId == null) {
            orderRepository.createOrder(
                OrderRequest(
                    table.id,
                    table.id.toString(),
                    OrderRequest.SERVICE_TYPE_DINE_IN,
                    customer,
                    OrderRequest.NO_CUSTOMER_ID,
                    "",
                    "",
                    details,
                    OrderRequest.NO_DISCOUNT,
                ),
                idempotencyKey,
            )
        } else {
            orderRepository.appendOrderItems(OrderItemsRequest(activeOrderId, details))
        }

        return orderResult.map { order ->
            val status = table.status.uppercase()
            val updatedTable = if (
                status == DiningTable.STATUS_AVAILABLE || status == DiningTable.STATUS_RESERVED
            ) {
                tableRepository.updateTableStatus(
                    table.id,
                    DiningTable.STATUS_OCCUPIED,
                    table.guestCount.takeIf { guests -> guests > 0 },
                ).getOrNull()
            } else {
                null
            }
            TableOrderSubmission(order, updatedTable)
        }
    }
}
