package com.harmoni.pos.order.data.model

import com.google.gson.annotations.SerializedName

class AuthResponse {
    @SerializedName("accessToken")
    private var accessTokenValue: String? = null
    @SerializedName("refreshToken")
    private var refreshTokenValue: String? = null

    val accessToken: String get() = accessTokenValue ?: ""
    val refreshToken: String get() = refreshTokenValue ?: ""
}
