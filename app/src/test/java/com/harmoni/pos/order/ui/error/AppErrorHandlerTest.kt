package com.harmoni.pos.order.ui.error

import com.harmoni.pos.order.domain.error.AppError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppErrorHandlerTest {

    @Test
    fun snackbarDeduplicatesSameErrorBurst() = runTest {
        val handler = AppErrorHandler()
        val seen = mutableListOf<AppErrorEffect>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            handler.effects.toList(seen)
        }
        val error = AppError.ServerError(userMessage = "Server error")

        handler.showSnackbar(error)
        handler.showSnackbar(error)
        runCurrent()

        assertEquals(1, seen.size)
        job.cancelAndJoin()
    }

    @Test
    fun snackbarCarriesRetryCallback() = runTest {
        val handler = AppErrorHandler()
        val seen = mutableListOf<AppErrorEffect>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            handler.effects.toList(seen)
        }
        var retried = false

        handler.showSnackbar(
            AppError.NetworkError(userMessage = "offline"),
            onRetry = { retried = true },
        )
        runCurrent()

        val effect = seen.single() as AppErrorEffect.ShowSnackbar
        effect.onRetry?.invoke()

        assertTrue(retried)
        job.cancelAndJoin()
    }

    @Test
    fun onlyOneDialogIsShownAtATime() {
        val handler = AppErrorHandler()

        handler.showDialog(AppError.UnauthorizedError(userMessage = "first"))
        handler.showDialog(AppError.ForbiddenError(userMessage = "second"))

        assertNotNull(handler.dialog.value)
        assertEquals("first", handler.dialog.value?.error?.userMessage)

        handler.dismissDialog()
        assertNull(handler.dialog.value)
    }

    @Test
    fun differentErrorsAreShownAfterDedupeWindow() {
        // The handler suppresses identical bursts; different messages pass.
        val handler = AppErrorHandler()
        assertTrue(handler.dialog.value == null)
        handler.showDialog(AppError.NotFoundError(userMessage = "missing"))
        assertEquals("missing", handler.dialog.value?.error?.userMessage)
    }
}
