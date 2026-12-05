package com.harmoni.pos.order.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiErrorsTest {

    @Test
    fun clientErrorPrefersServerMessage() {
        val message = ApiErrors.userMessage(
            ApiException(400, "Source table has no open orders"),
            "Merge failed",
            silentAuth = false,
        )

        assertEquals("Source table has no open orders", message)
    }

    @Test
    fun serverErrorUsesActionAndStatus() {
        val message = ApiErrors.userMessage(
            ApiException(500, "boom"),
            "Merge failed",
            silentAuth = false,
        )

        assertEquals("Merge failed: HTTP 500", message)
    }

    @Test
    fun authErrorIsSilentByDefault() {
        assertNull(ApiErrors.userMessage(ApiException(401, "expired"), "Load orders"))
        assertNull(ApiErrors.userMessage(ApiException(403, "forbidden"), "Load orders"))
    }

    @Test
    fun authErrorIsShownWhenAsked() {
        val message = ApiErrors.userMessage(
            ApiException(401, "Wrong username or password"),
            "Login failed",
            silentAuth = false,
        )

        assertEquals("Wrong username or password", message)
    }

    @Test
    fun transportErrorShowsDetail() {
        val message = ApiErrors.userMessage(
            java.io.IOException("offline"),
            "Load orders",
            silentAuth = false,
        )

        assertEquals("Network error: offline", message)
    }

    @Test
    fun emptyResponseFallsBackToActionAndDetail() {
        val message = ApiErrors.userMessage(
            ApiException(0, "Empty table response"),
            "Load table",
            silentAuth = false,
        )

        assertEquals("Load table: Empty table response", message)
    }

    @Test
    fun nullThrowableHasNoMessage() {
        assertNull(ApiErrors.userMessage(null, "Load table"))
    }
}
