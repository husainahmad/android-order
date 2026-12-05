package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.domain.error.AppError
import java.util.logging.Level
import java.util.logging.Logger

/**
 * Technical error log. Never logs tokens, credentials or customer PII; only
 * the diagnostic fields needed to trace a failure.
 */
object AppErrorLogger {
    private val logger: Logger = Logger.getLogger("PosHarmoni.AppError")

    fun log(error: AppError, endpoint: String?, module: String = "network") {
        val level = when (error) {
            is AppError.ServerError,
            is AppError.ServiceUnavailableError,
            is AppError.NetworkError,
            is AppError.UnknownError,
            -> Level.WARNING
            else -> Level.FINE
        }
        if (!logger.isLoggable(level)) return
        val message = buildString {
            append("module=").append(module)
            append(" endpoint=").append(endpoint ?: "-")
            append(" status=").append(error.httpStatus ?: "-")
            append(" code=").append(error.errorCode ?: "-")
            append(" correlation=").append(error.correlationId ?: "-")
            append(" error=").append(error.technicalMessage ?: "-")
        }
        logger.log(level, message)
    }
}
