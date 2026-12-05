package com.harmoni.pos.order.domain.usecase

import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.domain.repository.OrderRepository
import javax.inject.Inject

class CreateOrderUseCase @Inject constructor(
    private val orderRepository: OrderRepository,
    private val buildOrderRequest: BuildOrderRequestUseCase,
) {

    suspend operator fun invoke(
        items: List<CartItem>,
        customerName: String,
        discount: String,
        remark: String,
        orderType: Int,
        linkedCustomer: Customer?,
        idempotencyKey: String,
    ): Result<Order> {
        val request = buildOrderRequest(
            items = items,
            customerName = customerName,
            discount = discount,
            remark = remark,
            orderType = orderType,
            linkedCustomer = linkedCustomer,
        )
        return orderRepository.createOrder(request, idempotencyKey)
    }
}
