package com.harmoni.pos.order.data.repository

class ApiException(
    val code: Int,
    message: String,
) : Exception(message)
