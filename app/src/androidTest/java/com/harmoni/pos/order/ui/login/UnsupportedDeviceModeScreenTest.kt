package com.harmoni.pos.order.ui.login

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.harmoni.pos.order.R
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UnsupportedDeviceModeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun showsTitleAndActions() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                UnsupportedDeviceModeScreen(
                    mode = "CASHIER_POS",
                    onChangeDeviceAddress = {},
                    onBackToSignIn = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.unsupported_mode_title))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.change_device_address))
            .assertIsDisplayed()
    }

    @Test
    fun backToSignInInvokesCallback() {
        var backPressed = false
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                UnsupportedDeviceModeScreen(
                    mode = "CASHIER_POS",
                    onChangeDeviceAddress = {},
                    onBackToSignIn = { backPressed = true },
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.back_to_sign_in))
            .performClick()

        assertTrue(backPressed)
    }
}
