package com.harmoni.pos.order.data.repository

/**
 * A failed REST call.
 *
 * @param code the HTTP status, or `0` when the failure is at the response
 *             contract level (for example an empty body).
 * @param serverMessage the message supplied by the gateway/service, when there
 *                      is one. This is what the UI should show for 4xx errors.
 * @param errorCode the structured business error code from the backend, when
 *                  the response carries one.
 * @param correlationId the request correlation id, when the backend supplies it.
 */
class ApiException(
    val code: Int,
    val serverMessage: String? = null,
    val errorCode: String? = null,
    val correlationId: String? = null,
    val endpoint: String? = null,
) : Exception(serverMessage) {

    val isAuth: Boolean
        get() = code == 401 || code == 403
}
