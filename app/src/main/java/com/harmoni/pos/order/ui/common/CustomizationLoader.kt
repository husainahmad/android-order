package com.harmoni.pos.order.ui.common

import com.harmoni.pos.order.data.repository.toUserMessage
import com.harmoni.pos.order.domain.usecase.LoadProductCustomizationsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun CoroutineScope.loadProductCustomizations(
    useCase: LoadProductCustomizationsUseCase,
    productId: Int,
    callback: ProductCustomizationCallback,
) {
    launch {
        useCase(productId).fold(
            onSuccess = { data -> callback.onSuccess(data) },
            onFailure = { throwable ->
                callback.onError(
                    throwable.toUserMessage("Failed to load customizations", silentAuth = false),
                )
            },
        )
    }
}
