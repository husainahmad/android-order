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
    fun showsTitleMessageAndServerFields() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                DeviceAddressDialogBody(
                    initialAddress = "",
                    initialServerHost = "10.0.2.2",
                    initialServerPort = "8080",
                    onSave = { _, _, _ -> },
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.device_address))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.device_address_dialog_message))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.server))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.server_host))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.server_port, 8080))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(context.getString(R.string.save))
            .assertIsNotEnabled()
    }

    @Test
    fun savesTrimmedAddressAndServer() {
        var savedAddress: String? = null
        var savedHost: String? = null
        var savedPort: String? = null
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                DeviceAddressDialogBody(
                    initialAddress = "",
                    initialServerHost = "",
                    initialServerPort = "8080",
                    onSave = { address, host, port ->
                        savedAddress = address
                        savedHost = host
                        savedPort = port
                    },
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.device_address_hint))
            .performTextInput("  TABLET-01  ")
        composeTestRule
            .onNodeWithText(context.getString(R.string.server_host))
            .performTextInput("  192.168.1.7  ")
        composeTestRule
            .onNodeWithText(context.getString(R.string.save))
            .assertIsEnabled()
            .performClick()

        assertEquals("TABLET-01", savedAddress)
        assertEquals("192.168.1.7", savedHost)
        assertEquals("8080", savedPort)
    }
}
