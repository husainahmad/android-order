package com.harmoni.pos.order.data.local

import com.harmoni.pos.order.core.storage.TokenStore
import com.harmoni.pos.order.data.model.User
import com.harmoni.pos.order.data.remote.TokenManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SharedPrefsTokenStore @Inject constructor() : TokenStore {

    override fun setTokens(accessToken: String?, refreshToken: String?) {
        TokenManager.setTokens(accessToken, refreshToken)
    }

    override fun accessToken(): String = TokenManager.getAccessToken()

    override fun refreshToken(): String = TokenManager.getRefreshToken()

    override fun refreshAccessToken(): String? = TokenManager.refreshAccessToken()

    override fun clear() = TokenManager.clearTokens()

    override fun saveUser(user: User) = TokenManager.saveUser(user)

    override fun username(): String = TokenManager.getUsername()

    override fun storeId(): Int = TokenManager.getStoreId()

    override fun storeName(): String = TokenManager.getStoreName()

    override fun chainName(): String = TokenManager.getChainName()

    override fun brandName(): String = TokenManager.getBrandName()
}
