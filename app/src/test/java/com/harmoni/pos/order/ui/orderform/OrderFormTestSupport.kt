package com.harmoni.pos.order.ui.orderform

import com.harmoni.pos.order.domain.usecase.BuildOrderDetailsUseCase
import com.harmoni.pos.order.domain.usecase.BuildOrderRequestUseCase
import com.harmoni.pos.order.domain.usecase.CalculateCartTotalsUseCase
import com.harmoni.pos.order.domain.usecase.CreateOrderUseCase
import com.harmoni.pos.order.domain.usecase.LoadProductCustomizationsUseCase
import com.harmoni.pos.order.ui.FakeMenuRepository
import com.harmoni.pos.order.ui.FakeRecommendationRepository
import com.harmoni.pos.order.ui.FakeReceiptFormatter
import com.harmoni.pos.order.ui.FakeReceiptPrinter
import com.harmoni.pos.order.ui.FakeStringResolver
import com.harmoni.pos.order.ui.StubOrderRepository

fun newOrderFormViewModel(): OrderFormViewModel = OrderFormViewModel(
    createOrderUseCase = CreateOrderUseCase(
        StubOrderRepository(),
        BuildOrderRequestUseCase(BuildOrderDetailsUseCase()),
    ),
    calculateCartTotals = CalculateCartTotalsUseCase(),
    loadProductCustomizations = LoadProductCustomizationsUseCase(FakeMenuRepository()),
    printer = FakeReceiptPrinter(),
    formatter = FakeReceiptFormatter(),
    recommendationRepository = FakeRecommendationRepository(),
    stringResolver = FakeStringResolver(),
)
