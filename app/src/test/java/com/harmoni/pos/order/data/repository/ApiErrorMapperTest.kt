package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.domain.error.AppError
import java.io.IOException
import java.net.SocketTimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiErrorMapperTest {

    @Test
    fun mapsValidationError() {
        val error = ApiErrorMapper.map(ApiException(400, "Invalid quantity", "QTY_INVALID"))

        assertTrue(error is AppError.ValidationError)
        assertEquals("Invalid quantity", error.userMessage)
        assertEquals("QTY_INVALID", error.errorCode)
        assertEquals(400, error.httpStatus)
        assertFalse(error.retryable)
    }

    @Test
    fun mapsAuthErrorsSeparately() {
        assertTrue(ApiErrorMapper.map(ApiException(401, "expired")) is AppError.UnauthorizedError)
        assertTrue(ApiErrorMapper.map(ApiException(403, "denied")) is AppError.ForbiddenError)
    }

    @Test
    fun mapsNotFoundAndConflict() {
        assertTrue(ApiErrorMapper.map(ApiException(404, "missing")) is AppError.NotFoundError)
        val conflict = ApiErrorMapper.map(ApiException(409, "table already merged"))
        assertTrue(conflict is AppError.ConflictError)
        assertTrue(conflict.retryable)
    }

    @Test
    fun mapsBusinessError() {
        val error = ApiErrorMapper.map(ApiException(422, "Paid orders cannot be merged"))

        assertTrue(error is AppError.BusinessError)
        assertEquals("Paid orders cannot be merged", error.userMessage)
    }

    @Test
    fun serverErrorHidesInternalMessage() {
        val error = ApiErrorMapper.map(ApiException(500, "boom: NullPointerException"))

        assertTrue(error is AppError.ServerError)
        assertTrue(error.retryable)
        assertFalse(error.userMessage.contains("NullPointerException"))
        assertEquals("boom: NullPointerException", error.technicalMessage)
    }

    @Test
    fun serviceUnavailableIsRetryable() {
        val error = ApiErrorMapper.map(ApiException(503, "down"))

        assertTrue(error is AppError.ServiceUnavailableError)
        assertTrue(error.retryable)
    }

    @Test
    fun timeoutMapsToNetworkError() {
        val error = ApiErrorMapper.map(SocketTimeoutException("timeout"))

        assertTrue(error is AppError.NetworkError)
        assertTrue((error as AppError.NetworkError).timeout)
        assertTrue(error.retryable)
    }

    @Test
    fun ioFailureMapsToNetworkError() {
        val error = ApiErrorMapper.map(IOException("offline"))

        assertTrue(error is AppError.NetworkError)
        assertFalse((error as AppError.NetworkError).timeout)
    }

    @Test
    fun unknownExceptionMapsToUnknownError() {
        assertTrue(ApiErrorMapper.map(IllegalStateException("x")) is AppError.UnknownError)
    }

    @Test
    fun unsafeServerMessageIsNotShown() {
        val error = ApiErrorMapper.map(
            ApiException(400, "java.lang.IllegalStateException: bad\n\tat com.example.Foo"),
        )

        assertTrue(error.userMessage.startsWith("The request is invalid"))
        assertFalse(error.userMessage.contains("\tat "))
    }

    @Test
    fun preservesCorrelationId() {
        val error = ApiErrorMapper.map(
            ApiException(409, "conflict", "CONFLICT", "corr-123"),
        )

        assertEquals("corr-123", error.correlationId)
        assertEquals("CONFLICT", error.errorCode)
    }
}
