package com.harmoni.pos.order.data.repository

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.suspendCancellableCoroutine
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.coroutines.resume

suspend fun <T : Any> Call<T>.awaitResult(): Result<T> =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(object : Callback<T> {
            override fun onResponse(call: Call<T>, response: Response<T>) {
                if (!continuation.isActive) return
                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        continuation.resume(Result.success(body))
                    } else {
                        continuation.resume(Result.failure(response.toApiException()))
                    }
                } else {
                    continuation.resume(Result.failure(response.toApiException()))
                }
            }

            override fun onFailure(call: Call<T>, t: Throwable) {
                if (!continuation.isActive) return
                continuation.resume(Result.failure(t))
            }
        })
    }

private fun Response<*>.toApiException(): ApiException {
    val parsed = parseError()
    return ApiException(
        code = code(),
        serverMessage = parsed.message,
        errorCode = parsed.errorCode,
        correlationId = parsed.correlationId,
        endpoint = raw().request.url.encodedPath,
    )
}

/**
 * Backends in this platform are not all shaped the same: some return the
 * `{data,message,code}` envelope, others a Spring error body with `error`, and
 * newer endpoints may add `errorCode`/`correlationId`. Parse defensively.
 */
private fun Response<*>.parseError(): ParsedError {
    val headerCorrelation = headers()["X-Correlation-Id"]
        ?: headers()["X-Request-Id"]
        ?: headers()["X-Trace-Id"]

    var message: String? = null
    var errorCode: String? = null
    var correlationId: String? = headerCorrelation

    val body = errorBody()?.string()
    if (body != null) {
        try {
            val element = JsonParser.parseString(body)
            if (element.isJsonObject) {
                val obj = element.asJsonObject
                message = obj.firstString("message", "error")
                errorCode = obj.firstString("errorCode", "code")
                correlationId = correlationId
                    ?: obj.firstString("correlationId", "traceId", "requestId")
            } else if (element.isJsonPrimitive) {
                message = element.asString
            }
        } catch (_: Exception) {
            // Fall through to the HTTP status message.
        }
    }

    val safeMessage = message?.trim()?.takeIf { it.isNotEmpty() }
        ?: message().takeIf { it.isNotBlank() }
        ?: "HTTP ${code()}"
    return ParsedError(safeMessage, errorCode, correlationId)
}

private fun JsonObject.firstString(vararg keys: String): String? {
    for (key in keys) {
        val value = get(key) ?: continue
        if (value.isJsonNull || !value.isJsonPrimitive) continue
        val text = value.asString.trim()
        if (text.isNotEmpty() && text != "0") return text
    }
    return null
}

private data class ParsedError(
    val message: String,
    val errorCode: String?,
    val correlationId: String?,
)
