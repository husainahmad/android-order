package com.harmoni.pos.order.core.storage

import com.harmoni.pos.order.data.model.User

interface TokenStore {
    fun setTokens(accessToken: String?, refreshToken: String?)
    fun accessToken(): String
    fun refreshToken(): String
    fun refreshAccessToken(): String?
    fun clear()
    fun saveUser(user: User)
    fun username(): String
    fun storeId(): Int
    fun storeName(): String
    fun chainName(): String
    fun brandName(): String
}
