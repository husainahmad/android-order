package com.harmoni.pos.order.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.harmoni.pos.order.data.model.ApiResponse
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
                        continuation.resume(
                            Result.failure(ApiException(response.code(), parseMessage(response))),
                        )
                    }
                } else {
                    continuation.resume(
                        Result.failure(ApiException(response.code(), parseMessage(response))),
                    )
                }
            }

            override fun onFailure(call: Call<T>, t: Throwable) {
                if (!continuation.isActive) return
                continuation.resume(Result.failure(t))
            }
        })
    }

private fun parseMessage(response: Response<*>): String {
    val errorBody = response.errorBody()
    if (errorBody != null) {
        try {
            val json = errorBody.string()
            val type = object : TypeToken<ApiResponse<Any?>>() {}.type
            val apiError = Gson().fromJson<ApiResponse<Any?>>(json, type)
            val message = apiError?.message
            if (!message.isNullOrEmpty()) return message
        } catch (_: Exception) {
            // Fall through to the HTTP status message.
        }
    }
    return response.message().takeIf { it.isNotBlank() } ?: "HTTP ${response.code()}"
}
