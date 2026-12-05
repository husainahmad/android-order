package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.domain.error.AppError
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

/**
 * Maps transport failures to the shared [AppError] model.
 *
 * The backend is not assumed to be uniform: only the safe, short message is
 * copied into [AppError.userMessage]; the raw payload stays in
 * [AppError.technicalMessage] for logging.
 */
object ApiErrorMapper {

    private const val MAX_USER_MESSAGE_LENGTH = 300

    fun map(throwable: Throwable?): AppError {
        val error = when {
            throwable == null -> unknown(userMessage = "Something went wrong. Please try again.")
            throwable is ApiException -> mapHttp(throwable)
            else -> mapTransport(throwable)
        }
        AppErrorLogger.log(error, (throwable as? ApiException)?.endpoint)
        return error
    }

    private fun mapTransport(throwable: Throwable): AppError {
        val detail = throwable.message?.trim()?.takeIf { it.isNotBlank() }
        val timeout = throwable is SocketTimeoutException ||
            throwable is InterruptedIOException
        return if (timeout || throwable is IOException) {
            AppError.NetworkError(
                userMessage = if (timeout) {
                    "The request timed out. Check your connection and try again."
                } else {
                    "Network connection failed. Check your connection and try again."
                },
                technicalMessage = detail,
                timeout = timeout,
                retryable = true,
            )
        } else {
            unknown(userMessage = "Something went wrong. Please try again.", detail = detail)
        }
    }

    private fun mapHttp(api: ApiException): AppError {
        val safeMessage = sanitize(api.serverMessage)
        val technical = api.serverMessage
        val status = api.code
        val common = ErrorFields(
            errorCode = api.errorCode,
            technicalMessage = technical,
            httpStatus = status.takeIf { it > 0 },
            correlationId = api.correlationId,
        )
        return when (status) {
            400 -> AppError.ValidationError(
                errorCode = common.errorCode,
                userMessage = safeMessage
                    ?: "The request is invalid. Check the information and try again.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            401 -> AppError.UnauthorizedError(
                errorCode = common.errorCode,
                userMessage = safeMessage
                    ?: "Your session has expired. Please sign in again.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            403 -> AppError.ForbiddenError(
                errorCode = common.errorCode,
                userMessage = safeMessage
                    ?: "You do not have permission to perform this action.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            404 -> AppError.NotFoundError(
                errorCode = common.errorCode,
                userMessage = safeMessage ?: "The requested item was not found.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            409 -> AppError.ConflictError(
                errorCode = common.errorCode,
                userMessage = safeMessage
                    ?: "This action conflicts with the current state. Refresh and try again.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            422 -> AppError.BusinessError(
                errorCode = common.errorCode,
                userMessage = safeMessage ?: "The request could not be completed.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            500 -> AppError.ServerError(
                errorCode = common.errorCode,
                userMessage = "The server could not complete the request. Please try again.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            502, 503, 504 -> AppError.ServiceUnavailableError(
                errorCode = common.errorCode,
                userMessage = "The service is temporarily unavailable. Please try again.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            in 400..499 -> AppError.BusinessError(
                errorCode = common.errorCode,
                userMessage = safeMessage ?: "The request could not be completed.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            in 500..599 -> AppError.ServerError(
                errorCode = common.errorCode,
                userMessage = "The server could not complete the request. Please try again.",
                technicalMessage = common.technicalMessage,
                httpStatus = status,
                correlationId = common.correlationId,
            )
            else -> unknown(
                userMessage = safeMessage ?: "Something went wrong. Please try again.",
                detail = technical,
                httpStatus = status,
                errorCode = common.errorCode,
                correlationId = common.correlationId,
            )
        }
    }

    private fun unknown(
        userMessage: String,
        detail: String? = null,
        httpStatus: Int? = null,
        errorCode: String? = null,
        correlationId: String? = null,
    ): AppError.UnknownError = AppError.UnknownError(
        errorCode = errorCode,
        userMessage = userMessage,
        technicalMessage = detail,
        httpStatus = httpStatus,
        correlationId = correlationId,
        retryable = false,
    )

    private fun sanitize(message: String?): String? {
        val trimmed = message?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > MAX_USER_MESSAGE_LENGTH) return null
        val lower = trimmed.lowercase()
        if (lower.contains("\tat ") || lower.contains("exception") || lower.contains("stacktrace")) {
            return null
        }
        return trimmed
    }

    private data class ErrorFields(
        val errorCode: String?,
        val technicalMessage: String?,
        val httpStatus: Int?,
        val correlationId: String?,
    )
}
