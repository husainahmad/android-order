package com.harmoni.pos.order.domain.usecase

import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.Customer
import com.harmoni.pos.order.data.model.OrderRequest
import javax.inject.Inject

class BuildOrderRequestUseCase @Inject constructor(
    private val buildOrderDetails: BuildOrderDetailsUseCase,
) {

    operator fun invoke(
        items: List<CartItem>,
        customerName: String,
        discount: String,
        remark: String,
        orderType: Int,
        linkedCustomer: Customer?,
    ): OrderRequest {
        val customerId = linkedCustomer?.id?.toInt() ?: OrderRequest.NO_CUSTOMER_ID
        val customerPhone = linkedCustomer?.phoneValue ?: ""
        return OrderRequest(
            orderType,
            customerName,
            customerId,
            customerPhone,
            remark,
            buildOrderDetails(items),
            discount,
        )
    }
}
