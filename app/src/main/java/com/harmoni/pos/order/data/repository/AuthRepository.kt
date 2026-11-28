package com.harmoni.pos.order.data.repository

import com.harmoni.pos.order.data.model.AuthResponse
import com.harmoni.pos.order.data.model.User
import com.harmoni.pos.order.data.remote.AuthService
import com.harmoni.pos.order.data.remote.LoginRequest
import com.harmoni.pos.order.data.remote.MenuService
import com.harmoni.pos.order.data.remote.SessionManager
import com.harmoni.pos.order.data.remote.TokenManager
import javax.inject.Inject

interface AuthRepository {
    suspend fun login(username: String, password: String): Result<AuthResponse>
    suspend fun fetchUser(username: String): Result<User>
}

class DefaultAuthRepository @Inject constructor(
    private val authService: AuthService,
    private val menuService: MenuService,
) : AuthRepository {

    override suspend fun login(username: String, password: String): Result<AuthResponse> =
        authService.login(LoginRequest(username, password))
            .awaitResult()
            .onSuccess { auth ->
                TokenManager.setTokens(auth.getAccessToken(), auth.getRefreshToken())
                SessionManager.resetThrottle()
            }

    override suspend fun fetchUser(username: String): Result<User> =
        menuService.getUser(username)
            .awaitResult()
            .mapCatching { body ->
                body.getData() ?: throw ApiException(0, "Empty user response")
            }
            .onSuccess { user -> TokenManager.saveUser(user) }
}
