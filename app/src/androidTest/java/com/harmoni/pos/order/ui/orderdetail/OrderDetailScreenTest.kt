package com.harmoni.pos.order.ui.orderdetail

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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OrderDetailScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun confirmedOrderShowsPayAndVoid() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                OrderDetailScreen(
                    order = order(status = "CONFIRMED"),
                    isVoiding = false,
                    voidError = null,
                    onDismissVoidError = {},
                    onClose = {},
                    onPrintReceipt = {},
                    onPrintKitchen = {},
                    onPay = {},
                    onVoid = {},
                    receiptPreview = "receipt",
                    kitchenPreview = "kitchen",
                )
            }
        }

        val order = order(status = "CONFIRMED")
        composeTestRule.onNodeWithText(order.getOrderNo()).assertIsDisplayed()
        composeTestRule
            .onNodeWithText(CurrencyUtils.formatRp(order.getGrandTotal()))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.pay))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.void_order))
            .assertIsDisplayed()
    }

    @Test
    fun paidOrderHidesPayButton() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                OrderDetailScreen(
                    order = order(status = "PAID"),
                    isVoiding = false,
                    voidError = null,
                    onDismissVoidError = {},
                    onClose = {},
                    onPrintReceipt = {},
                    onPrintKitchen = {},
                    onPay = {},
                    onVoid = {},
                    receiptPreview = "receipt",
                    kitchenPreview = "kitchen",
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.pay))
            .assertDoesNotExist()
        composeTestRule
            .onNodeWithText(context.getString(R.string.void_order))
            .assertIsDisplayed()
    }

    @Test
    fun printButtonInvokesCallback() {
        var printed = false
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                OrderDetailScreen(
                    order = order(status = "CONFIRMED"),
                    isVoiding = false,
                    voidError = null,
                    onDismissVoidError = {},
                    onClose = {},
                    onPrintReceipt = { printed = true },
                    onPrintKitchen = {},
                    onPay = {},
                    onVoid = {},
                    receiptPreview = "receipt",
                    kitchenPreview = "kitchen",
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.print))
            .performClick()

        assertTrue(printed)
    }

    private fun order(status: String): Order = Gson().fromJson(
        """
        {
          "id": 1,
          "orderNo": "ORD1",
          "customerName": "Ayu",
          "status": "$status",
          "subTotal": 58000.0,
          "discountTotal": 0.0,
          "grandTotal": 58000.0,
          "createdAt": "2026-01-01T00:00:00",
          "storeServiceTypesId": 1,
          "orderDetails": []
        }
        """.trimIndent(),
        Order::class.java,
    )
}
