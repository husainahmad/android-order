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
        return buildError(
            kind = ErrorKind.from(api.code),
            safeMessage = safeMessage,
            technical = api.serverMessage,
            status = api.code,
            errorCode = api.errorCode,
            correlationId = api.correlationId,
        )
    }

    /** HTTP status → error kind with its default (and whether the server message is shown). */
    private enum class ErrorKind(
        val defaultMessage: String,
        val usesServerMessage: Boolean,
    ) {
        VALIDATION(
            "The request is invalid. Check the information and try again.",
            true,
        ),
        UNAUTHORIZED(
            "Your session has expired. Please sign in again.",
            true,
        ),
        FORBIDDEN(
            "You do not have permission to perform this action.",
            true,
        ),
        NOT_FOUND(
            "The requested item was not found.",
            true,
        ),
        CONFLICT(
            "This action conflicts with the current state. Refresh and try again.",
            true,
        ),
        BUSINESS(
            "The request could not be completed.",
            true,
        ),
        SERVER(
            "The server could not complete the request. Please try again.",
            false,
        ),
        UNAVAILABLE(
            "The service is temporarily unavailable. Please try again.",
            false,
        );

        companion object {
            fun from(status: Int): ErrorKind? = when (status) {
                400 -> VALIDATION
                401 -> UNAUTHORIZED
                403 -> FORBIDDEN
                404 -> NOT_FOUND
                409 -> CONFLICT
                422 -> BUSINESS
                in 400..499 -> BUSINESS
                500 -> SERVER
                in 502..504 -> UNAVAILABLE
                in 500..599 -> SERVER
                else -> null
            }
        }
    }

    private fun buildError(
        kind: ErrorKind?,
        safeMessage: String?,
        technical: String?,
        status: Int,
        errorCode: String?,
        correlationId: String?,
    ): AppError {
        val httpStatus = if (kind == null) status else status.takeIf { it > 0 }
        val userMessage = if (kind?.usesServerMessage == true) {
            safeMessage ?: kind.defaultMessage
        } else {
            kind?.defaultMessage ?: "Something went wrong. Please try again."
        }
        return when (kind) {
            ErrorKind.VALIDATION -> AppError.ValidationError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            ErrorKind.UNAUTHORIZED -> AppError.UnauthorizedError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            ErrorKind.FORBIDDEN -> AppError.ForbiddenError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            ErrorKind.NOT_FOUND -> AppError.NotFoundError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            ErrorKind.CONFLICT -> AppError.ConflictError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            ErrorKind.BUSINESS -> AppError.BusinessError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            ErrorKind.SERVER -> AppError.ServerError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            ErrorKind.UNAVAILABLE -> AppError.ServiceUnavailableError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
            )
            null -> AppError.UnknownError(
                errorCode = errorCode,
                userMessage = userMessage,
                technicalMessage = technical,
                httpStatus = httpStatus,
                correlationId = correlationId,
                retryable = false,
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
}
