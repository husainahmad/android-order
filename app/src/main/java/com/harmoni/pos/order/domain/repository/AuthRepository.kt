package com.harmoni.pos.order.domain.repository

import com.harmoni.pos.order.data.model.AuthResponse
import com.harmoni.pos.order.data.model.User

interface AuthRepository {
    suspend fun login(username: String, password: String): Result<AuthResponse>
    suspend fun fetchUser(username: String): Result<User>
    fun logout() {}
}
