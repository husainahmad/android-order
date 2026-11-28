package com.harmoni.pos.order.ui.common

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.harmoni.pos.order.R
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceAddressDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun showsTitleAndMessage() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                DeviceAddressDialogBody(initialAddress = "", onSave = {})
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.device_address))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.device_address_dialog_message))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.save))
            .assertIsNotEnabled()
    }

    @Test
    fun savesTrimmedAddress() {
        var saved: String? = null
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                DeviceAddressDialogBody(initialAddress = "", onSave = { saved = it })
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.device_address_hint))
            .performTextInput("  TABLET-01  ")
        composeTestRule
            .onNodeWithText(context.getString(R.string.save))
            .assertIsEnabled()
            .performClick()

        assertEquals("TABLET-01", saved)
    }
}
