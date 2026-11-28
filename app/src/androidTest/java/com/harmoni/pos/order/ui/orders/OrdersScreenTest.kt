package com.harmoni.pos.order.ui.orders

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.Order
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import com.harmoni.pos.order.util.CurrencyUtils
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OrdersScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun emptyAllFilterShowsNoMoreOrders() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                OrdersScreen(
                    state = OrdersUiState(),
                    onFilterChange = {},
                    onOrderClick = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onDailyReport = {},
                    onSalesReport = {},
                    onSettlement = {},
                    onSettings = {},
                    onLogout = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.no_more_orders))
            .assertIsDisplayed()
    }

    @Test
    fun emptyFilteredStateShowsNoMatches() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                OrdersScreen(
                    state = OrdersUiState(filter = OrderFilter.PAID),
                    onFilterChange = {},
                    onOrderClick = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onDailyReport = {},
                    onSalesReport = {},
                    onSettlement = {},
                    onSettings = {},
                    onLogout = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.no_orders_match))
            .assertIsDisplayed()
    }

    @Test
    fun filterChipInvokesCallback() {
        var selected: OrderFilter? = null
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                OrdersScreen(
                    state = OrdersUiState(),
                    onFilterChange = { selected = it },
                    onOrderClick = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onDailyReport = {},
                    onSalesReport = {},
                    onSettlement = {},
                    onSettings = {},
                    onLogout = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.filter_paid))
            .performClick()

        assertEquals(OrderFilter.PAID, selected)
    }

    @Test
    fun orderRowInvokesClick() {
        var clicked: Order? = null
        val order = order(1, "PAID")
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                OrdersScreen(
                    state = OrdersUiState(orders = listOf(order)),
                    onFilterChange = {},
                    onOrderClick = { clicked = it },
                    onRefresh = {},
                    onLoadMore = {},
                    onDailyReport = {},
                    onSalesReport = {},
                    onSettlement = {},
                    onSettings = {},
                    onLogout = {},
                )
            }
        }

        composeTestRule.onNodeWithText(order.getOrderNo()).assertIsDisplayed()
        composeTestRule
            .onNodeWithText(CurrencyUtils.formatRpOrders(order.getGrandTotal()))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(order.getOrderNo()).performClick()

        assertEquals(order.getId(), clicked?.getId())
    }

    private fun order(id: Int, status: String): Order = Gson().fromJson(
        """
        {
          "id": $id,
          "orderNo": "ORD$id",
          "customerName": "",
          "status": "$status",
          "subTotal": 1000.0,
          "discountTotal": 0.0,
          "grandTotal": 1500.0,
          "createdAt": "2026-01-01T00:00:00",
          "storeServiceTypesId": 1
        }
        """.trimIndent(),
        Order::class.java,
    )
}
