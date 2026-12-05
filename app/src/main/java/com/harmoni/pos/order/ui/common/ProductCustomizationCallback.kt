package com.harmoni.pos.order.ui.common

import com.harmoni.pos.order.data.model.ProductCustomization

interface ProductCustomizationCallback {
    @JvmSuppressWildcards
    fun onSuccess(data: List<ProductCustomization>)
    fun onError(message: String?)
}
