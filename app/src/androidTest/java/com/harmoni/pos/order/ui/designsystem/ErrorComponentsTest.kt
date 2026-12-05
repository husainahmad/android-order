package com.harmoni.pos.order.ui.designsystem

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.harmoni.pos.order.domain.error.AppError
import com.harmoni.pos.order.ui.error.AppErrorDialogState
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ErrorComponentsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun inlineErrorShowsMessage() {
        composeRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                PosInlineError("Invalid phone number")
            }
        }

        composeRule.onNodeWithText("Invalid phone number").assertIsDisplayed()
    }

    @Test
    fun fullScreenErrorRetriesInDarkTheme() {
        var retried = false
        composeRule.setContent {
            KopiHarmoniTheme(darkTheme = true) {
                PosFullScreenError(
                    title = "Offline",
                    message = "The menu could not be loaded.",
                    retryLabel = "Retry",
                    onRetry = { retried = true },
                )
            }
        }

        composeRule.onNodeWithText("Offline").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()

        assertTrue(retried)
    }

    @Test
    fun dialogShowsTitleAndMessage() {
        composeRule.setContent {
            KopiHarmoniTheme(darkTheme = false) {
                PosErrorDialog(
                    state = AppErrorDialogState(
                        error = AppError.ForbiddenError(userMessage = "No permission"),
                        title = "Access denied",
                        primaryLabel = "Close",
                    ),
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Access denied").assertIsDisplayed()
        composeRule.onNodeWithText("No permission").assertIsDisplayed()
    }

    @Test
    fun snackbarShowsError() {
        composeRule.setContent {
            KopiHarmoniTheme(darkTheme = true) {
                val hostState = remember { SnackbarHostState() }
                LaunchedEffect(Unit) {
                    hostState.showSnackbar("Failed to load products")
                }
                PosErrorSnackbarHost(hostState = hostState)
            }
        }

        composeRule.onNodeWithText("Failed to load products").assertIsDisplayed()
    }
}
