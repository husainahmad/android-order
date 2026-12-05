package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.domain.error.AppError
import com.harmoni.pos.order.domain.error.isAuth

/**
 * The single place that turns a failed REST call into text for the operator.
 *
 * Rules:
 * - 401/403 are owned by the session-expiry flow, so they stay silent unless a
 *   caller explicitly wants to show them (e.g. the login screen).
 * - 4xx errors show the server-provided message (validation/business rules such
 *   as "Source table has no open orders").
 * - 5xx and transport failures show a short, action-scoped message instead of
 *   leaking stack traces or raw status text.
 */
object ApiErrors {

    fun appError(throwable: Throwable?): AppError = ApiErrorMapper.map(throwable)

    fun userMessage(
        throwable: Throwable?,
        action: String,
        silentAuth: Boolean = true,
    ): String? {
        if (throwable == null) return null

        val error = ApiErrorMapper.map(throwable)
        if (silentAuth && error.isAuth) return null

        val status = error.httpStatus
        return when {
            status == 0 -> {
                val detail = error.technicalMessage?.takeIf { it.isNotBlank() }
                if (detail == null) "$action: unexpected response" else "$action: $detail"
            }
            error is AppError.NetworkError -> {
                val detail = error.technicalMessage?.takeIf { it.isNotBlank() }
                if (detail == null) "Network error" else "Network error: $detail"
            }
            error.isAuth -> error.userMessage
            status != null && status in 400..499 -> error.userMessage
            else -> "$action: HTTP ${status ?: 0}"
        }
    }
}

fun Throwable?.toUserMessage(
    action: String,
    silentAuth: Boolean = true,
): String? = ApiErrors.userMessage(this, action, silentAuth)
