package com.harmoni.pos.order.data.remote

import com.harmoni.pos.order.BuildConfig
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    @Volatile
    private var httpClient: OkHttpClient? = null

    @Volatile
    private var authRetrofit: Retrofit? = null

    @Volatile
    private var menuRetrofit: Retrofit? = null

    @Volatile
    private var orderRetrofit: Retrofit? = null

    @Volatile
    private var customerRetrofit: Retrofit? = null

    private val LOCK = Any()

    private fun getHttpClient(): OkHttpClient {
        val existing = httpClient
        if (existing != null) return existing
        synchronized(LOCK) {
            val locked = httpClient
            if (locked != null) return locked

            val logging = HttpLoggingInterceptor()
            // Never log Authorization header in release (PII)
            logging.level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            // Redact Authorization header even in debug logs
            logging.redactHeader("Authorization")

            val builder = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(AuthInterceptor())
                .addInterceptor(SessionExpiredInterceptor())
                .authenticator(TokenAuthenticator())

            // Only add logging in DEBUG to avoid PII leak via logcat in release
            if (BuildConfig.DEBUG) {
                builder.addInterceptor(logging)
            }

            val built = builder.build()
            httpClient = built
            return built
        }
    }

    private fun getAuthRetrofit(): Retrofit {
        val existing = authRetrofit
        if (existing != null) return existing
        synchronized(LOCK) {
            val locked = authRetrofit
            if (locked != null) return locked
            val built = buildRetrofit(ConfigManager.getBaseAuth())
            authRetrofit = built
            return built
        }
    }

    private fun getMenuRetrofit(): Retrofit {
        val existing = menuRetrofit
        if (existing != null) return existing
        synchronized(LOCK) {
            val locked = menuRetrofit
            if (locked != null) return locked
            val built = buildRetrofit(ConfigManager.getBaseMenu())
            menuRetrofit = built
            return built
        }
    }

    private fun getOrderRetrofit(): Retrofit {
        val existing = orderRetrofit
        if (existing != null) return existing
        synchronized(LOCK) {
            val locked = orderRetrofit
            if (locked != null) return locked
            val built = buildRetrofit(ConfigManager.getBaseOrder())
            orderRetrofit = built
            return built
        }
    }

    private fun getCustomerRetrofit(): Retrofit {
        val existing = customerRetrofit
        if (existing != null) return existing
        synchronized(LOCK) {
            val locked = customerRetrofit
            if (locked != null) return locked
            val built = buildRetrofit(ConfigManager.getBaseCustomer())
            customerRetrofit = built
            return built
        }
    }

    /**
     * Clears cached clients after server config change or logout.
     * Also shuts down previous OkHttp resources to avoid leaks.
     */
    @JvmStatic
    fun reset() {
        synchronized(LOCK) {
            httpClient?.let { client ->
                client.dispatcher.executorService.shutdown()
                client.connectionPool.evictAll()
            }
            httpClient = null
            authRetrofit = null
            menuRetrofit = null
            orderRetrofit = null
            customerRetrofit = null
        }
    }

    private fun buildRetrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(getHttpClient())
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @JvmStatic
    fun authService(): AuthService = getAuthRetrofit().create(AuthService::class.java)

    @JvmStatic
    fun menuService(): MenuService = getMenuRetrofit().create(MenuService::class.java)

    @JvmStatic
    fun orderService(): OrderService = getOrderRetrofit().create(OrderService::class.java)

    @JvmStatic
    fun recommendationService(): RecommendationService =
        getOrderRetrofit().create(RecommendationService::class.java)

    @JvmStatic
    fun tableService(): TableService = getOrderRetrofit().create(TableService::class.java)

    @JvmStatic
    fun customerService(): CustomerService = getCustomerRetrofit().create(CustomerService::class.java)

    private class AuthInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val original = chain.request()
            val path = original.url.encodedPath
            // Do not attach token to auth endpoints (login/refresh)
            if (path.startsWith("/api/v1/auth/")) {
                return chain.proceed(original)
            }
            val token = TokenManager.getAccessToken()
            if (token.isNotEmpty()) {
                val authorised = original.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
                return chain.proceed(authorised)
            }
            return chain.proceed(original)
        }
    }

    /**
     * Centralized 403 (and final 401) handler.
     * Fires exactly once per burst via SessionManager throttle.
     * Runs as application interceptor so response.code() is final status after Authenticator retries.
     */
    private class SessionExpiredInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val response = chain.proceed(chain.request())
            val code = response.code
            // 403 = Forbidden (RBAC / revoked token). 401 here means refresh already failed.
            if (code == 403 || code == 401) {
                val path = response.request.url.encodedPath
                // Don't trigger logout for login/refresh itself – let ViewModel show error
                val isAuthEndpoint = path.startsWith("/api/v1/auth/")
                if (!isAuthEndpoint) {
                    // Clear credentials so next launch starts clean; keep UI cache
                    try {
                        TokenManager.clearTokens()
                    } catch (ignored: Exception) {
                    }
                    // Reset cached OkHttp/Retrofit so next request picks up cleared state
                    // Don't call ApiClient.reset() here (deadlock with getHttpClient LOCK) –
                    // just invalidate via lazy recreation on next call; SessionManager will trigger UI.
                    if (code == 403) {
                        SessionManager.notifySessionExpired("Access denied (403)")
                    } else {
                        SessionManager.notifySessionExpired("Session expired (401)")
                    }
                }
            }
            return response
        }
    }

    private class TokenAuthenticator : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            // Avoid infinite loop: only try once (OkHttp will retry up to 3x otherwise)
            if (responseCount(response) >= 2) {
                return null
            }
            // Only handle 401s - do not retry on 403/500 etc.
            if (response.code != 401) {
                return null
            }

            synchronized(TokenManager::class.java) {
                // If request already had a newer token than current storage, don't refresh again
                val currentToken = TokenManager.getAccessToken()
                val requestToken = extractToken(response.request)
                if (currentToken.isNotEmpty() && currentToken != requestToken) {
                    // Another thread already refreshed - retry with current token
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer $currentToken")
                        .build()
                }

                val newToken = TokenManager.refreshAccessToken()
                if (newToken.isNullOrEmpty()) {
                    return null
                }
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $newToken")
                    .build()
            }
        }

        private fun responseCount(response: Response): Int {
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            return count
        }

        private fun extractToken(request: Request): String? {
            val h = request.header("Authorization")
            return if (h != null && h.startsWith("Bearer ")) h.substring(7) else null
        }
    }
}
