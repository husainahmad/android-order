package com.harmoni.pos.order.ui.orderdetail

import com.harmoni.pos.order.data.model.OrderPageResponse
import com.harmoni.pos.order.data.model.Settlement
import com.harmoni.pos.order.data.repository.ApiException
import com.harmoni.pos.order.data.repository.OrderRepository
import com.harmoni.pos.order.ui.login.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrderDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun voidSuccessMarksVoided() = runTest {
        val viewModel = OrderDetailViewModel(
            FakeOrderRepository(voidResult = Result.success(Unit)),
        )

        viewModel.voidOrder(1)
        advanceUntilIdle()

        assertTrue(viewModel.state.value.voided)
        assertFalse(viewModel.state.value.isVoiding)
        assertNull(viewModel.state.value.error)

        viewModel.consumeVoided()
        assertFalse(viewModel.state.value.voided)
    }

    @Test
    fun voidHttpFailureSetsError() = runTest {
        val viewModel = OrderDetailViewModel(
            FakeOrderRepository(voidResult = Result.failure(ApiException(500, "boom"))),
        )

        viewModel.voidOrder(1)
        advanceUntilIdle()

        assertEquals("Void failed: HTTP 500", viewModel.state.value.error)
        assertFalse(viewModel.state.value.voided)
        assertFalse(viewModel.state.value.isVoiding)
    }

    @Test
    fun voidNetworkFailureSetsError() = runTest {
        val viewModel = OrderDetailViewModel(
            FakeOrderRepository(voidResult = Result.failure(IllegalStateException("offline"))),
        )

        viewModel.voidOrder(1)
        advanceUntilIdle()

        assertEquals("Network error: offline", viewModel.state.value.error)
    }

    private class FakeOrderRepository(
        private val voidResult: Result<Unit>,
    ) : OrderRepository {

        override suspend fun loadOrdersPage(
            limit: Int,
            beforeId: Int?,
        ): Result<OrderPageResponse> = Result.failure(ApiException(0, "unused"))

        override suspend fun loadSettlement(start: String, end: String): Result<Settlement> =
            Result.failure(ApiException(0, "unused"))

        override suspend fun voidOrder(id: Int): Result<Unit> = voidResult
    }
}
