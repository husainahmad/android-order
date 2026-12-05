package com.harmoni.pos.order.domain.error

/**
 * Standardized application error.
 *
 * [userMessage] is safe to show to the operator. [technicalMessage] is for logs
 * only and must never be rendered. [retryable] describes whether a retry can be
 * offered; payment operations must ignore this and verify the transaction
 * status first.
 */
sealed interface AppError {
    val errorCode: String?
    val userMessage: String
    val technicalMessage: String?
    val httpStatus: Int?
    val correlationId: String?
    val retryable: Boolean

    data class ValidationError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 400,
        override val correlationId: String? = null,
        override val retryable: Boolean = false,
    ) : AppError

    data class BusinessError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 422,
        override val correlationId: String? = null,
        override val retryable: Boolean = false,
    ) : AppError

    data class NetworkError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = null,
        override val correlationId: String? = null,
        override val retryable: Boolean = true,
        val timeout: Boolean = false,
    ) : AppError

    data class UnauthorizedError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 401,
        override val correlationId: String? = null,
        override val retryable: Boolean = false,
    ) : AppError

    data class ForbiddenError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 403,
        override val correlationId: String? = null,
        override val retryable: Boolean = false,
    ) : AppError

    data class NotFoundError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 404,
        override val correlationId: String? = null,
        override val retryable: Boolean = false,
    ) : AppError

    data class ConflictError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 409,
        override val correlationId: String? = null,
        override val retryable: Boolean = true,
    ) : AppError

    data class ServerError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 500,
        override val correlationId: String? = null,
        override val retryable: Boolean = true,
    ) : AppError

    data class ServiceUnavailableError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = 503,
        override val correlationId: String? = null,
        override val retryable: Boolean = true,
    ) : AppError

    data class UnknownError(
        override val errorCode: String? = null,
        override val userMessage: String,
        override val technicalMessage: String? = null,
        override val httpStatus: Int? = null,
        override val correlationId: String? = null,
        override val retryable: Boolean = false,
    ) : AppError
}

val AppError.isAuth: Boolean
    get() = this is AppError.UnauthorizedError || this is AppError.ForbiddenError
