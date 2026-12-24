package com.harmoni.pos.order.domain.usecase

import com.harmoni.pos.order.data.model.CartItem
import com.harmoni.pos.order.data.model.OrderDetailRequest
import com.harmoni.pos.order.data.model.OrderDetailSkuRequest
import javax.inject.Inject

/**
 * Groups cart lines by product and kitchen note, then maps them to the order-service
 * payload. Two SKUs of the same product with different notes must travel as separate
 * groups or one kitchen instruction would be lost.
 */
class BuildOrderDetailsUseCase @Inject constructor() {

    operator fun invoke(items: List<CartItem>): List<OrderDetailRequest> {
        val grouped = LinkedHashMap<String, MutableList<CartItem>>()
        for (item in items) {
            val key = "${item.productId}|${item.remark}"
            grouped.getOrPut(key) { ArrayList() }.add(item)
        }

        val details = ArrayList<OrderDetailRequest>()
        for (group in grouped.values) {
            val skus = group.map {
                OrderDetailSkuRequest(
                    it.skuId,
                    it.skuName,
                    it.quantity,
                    it.customizationRequests,
                    it.comboRequests,
                )
            }
            val first = group.first()
            details.add(
                OrderDetailRequest(
                    first.productId,
                    first.productName,
                    first.categoryId,
                    skus,
                    first.remark,
                ),
            )
        }
        return details
    }
}
