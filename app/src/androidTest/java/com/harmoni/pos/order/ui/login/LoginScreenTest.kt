package com.harmoni.pos.order.ui.login

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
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
class LoginScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun errorMessageIsDisplayed() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                LoginScreen(
                    state = LoginUiState(error = "Invalid credentials"),
                    onUsernameChange = {},
                    onPasswordChange = {},
                    onTogglePasswordVisibility = {},
                    onLogin = {},
                    onLogoDoubleTap = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Invalid credentials").assertIsDisplayed()
    }

    @Test
    fun loginButtonIsDisabledWhileLoading() {
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                LoginScreen(
                    state = LoginUiState(isLoading = true),
                    onUsernameChange = {},
                    onPasswordChange = {},
                    onTogglePasswordVisibility = {},
                    onLogin = {},
                    onLogoDoubleTap = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText(context.getString(R.string.login))
            .assertIsNotEnabled()
    }

    @Test
    fun typingUsernameInvokesCallback() {
        var username = ""
        composeTestRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                LoginScreen(
                    state = LoginUiState(),
                    onUsernameChange = { username = it },
                    onPasswordChange = {},
                    onTogglePasswordVisibility = {},
                    onLogin = {},
                    onLogoDoubleTap = {},
                )
            }
        }

        composeTestRule.onAllNodes(hasSetTextAction())[0].performTextInput("cashier")

        assertEquals("cashier", username)
    }
}
