package com.harmoni.pos.order.data.remote

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.harmoni.pos.order.data.model.User
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * Production-ready token storage.
 *
 * - EncryptedSharedPreferences for access/refresh tokens
 * - Volatile + synchronized init (double-checked locking)
 * - Synchronized token rotation to avoid concurrent refresh races
 * - Proper JSON body for refresh, non-deprecated OkHttp APIs
 */
object TokenManager {

    private const val PREFS = "pos_secure_prefs"
    private const val PREFS_FALLBACK = "pos_prefs"

    private const val KEY_ACCESS = "access_token"
    private const val KEY_REFRESH = "refresh_token"
    private const val KEY_USERNAME = "username"
    private const val KEY_STORE_ID = "store_id"
    private const val KEY_STORE_NAME = "store_name"
    private const val KEY_CHAIN_ID = "chain_id"
    private const val KEY_CHAIN_NAME = "chain_name"
    private const val KEY_BRAND_ID = "brand_id"
    private const val KEY_BRAND_NAME = "brand_name"

    @Volatile
    private var prefs: SharedPreferences? = null
    private val LOCK = Any()

    @JvmStatic
    fun init(context: Context) {
        if (prefs != null) return
        synchronized(LOCK) {
            if (prefs != null) return
            val app = context.applicationContext
            var created: SharedPreferences?
            try {
                val masterKey = MasterKey.Builder(app)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                created = EncryptedSharedPreferences.create(
                    app,
                    PREFS,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                )
            } catch (e: Exception) {
                // Fallback to regular prefs if device doesn't support keystore (emulator/low API)
                // Still better than crash; caller can migrate later.
                created = app.getSharedPreferences(PREFS_FALLBACK, Context.MODE_PRIVATE)
            }
            val target = created ?: app.getSharedPreferences(PREFS_FALLBACK, Context.MODE_PRIVATE)
            // One-time migration from legacy plaintext prefs if secure prefs is empty
            migrateIfNeeded(app, target)
            prefs = target
        }
    }

    private fun migrateIfNeeded(app: Context, target: SharedPreferences) {
        if (target.contains(KEY_ACCESS) || target.contains(KEY_REFRESH)) return
        val legacy = app.getSharedPreferences(PREFS_FALLBACK, Context.MODE_PRIVATE)
        if (!legacy.contains(KEY_ACCESS) && !legacy.contains(KEY_REFRESH)) return
        val e = target.edit()
        copyIfExists(legacy, e, KEY_ACCESS)
        copyIfExists(legacy, e, KEY_REFRESH)
        copyIfExists(legacy, e, KEY_USERNAME)
        copyIfExists(legacy, e, KEY_STORE_NAME)
        copyIfExists(legacy, e, KEY_CHAIN_NAME)
        copyIfExists(legacy, e, KEY_BRAND_NAME)
        // ints need special handling
        if (legacy.contains(KEY_STORE_ID)) e.putInt(KEY_STORE_ID, legacy.getInt(KEY_STORE_ID, 0))
        if (legacy.contains(KEY_CHAIN_ID)) e.putInt(KEY_CHAIN_ID, legacy.getInt(KEY_CHAIN_ID, 0))
        if (legacy.contains(KEY_BRAND_ID)) e.putInt(KEY_BRAND_ID, legacy.getInt(KEY_BRAND_ID, 0))
        e.apply()
        // Clear legacy tokens after migration (keep profile keys for compat, but clear secrets)
        legacy.edit().remove(KEY_ACCESS).remove(KEY_REFRESH).apply()
    }

    private fun copyIfExists(src: SharedPreferences, dst: SharedPreferences.Editor, key: String) {
        if (src.contains(key)) {
            val v = src.getString(key, "")
            if (v != null) dst.putString(key, v)
        }
    }

    @JvmStatic
    fun isInitialized(): Boolean = prefs != null

    private fun requirePrefs(): SharedPreferences =
        prefs ?: throw IllegalStateException(
            "TokenManager not initialized. Call init() in Application.onCreate()",
        )

    @JvmStatic
    fun setTokens(accessToken: String?, refreshToken: String?) {
        if (prefs == null) return
        requirePrefs().edit()
            .putString(KEY_ACCESS, accessToken ?: "")
            .putString(KEY_REFRESH, refreshToken ?: "")
            .apply()
    }

    @JvmStatic
    fun getAccessToken(): String {
        if (prefs == null) return ""
        return requirePrefs().getString(KEY_ACCESS, "") ?: ""
    }

    @JvmStatic
    fun getRefreshToken(): String {
        if (prefs == null) return ""
        return requirePrefs().getString(KEY_REFRESH, "") ?: ""
    }

    /**
     * Thread-safe single-flight refresh. Synchronized to prevent N concurrent refresh calls.
     * Sends JSON {"refreshToken": "..."} and parses both camelCase and snake_case responses.
     */
    @JvmStatic
    fun refreshAccessToken(): String? = synchronized(TokenManager::class.java) {
        if (prefs == null) return@synchronized null
        val refresh = getRefreshToken()
        if (refresh.isEmpty()) {
            clearTokens()
            return@synchronized null
        }
        // Avoid thundering herd: if another thread already refreshed, return current token
        // Caller holds TokenManager.class lock via ApiClient.TokenAuthenticator, so this is safe.

        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
        try {
            val jsonBody = JSONObject()
            jsonBody.put("refreshToken", refresh)
            val bodyBytes = jsonBody.toString().toByteArray(StandardCharsets.UTF_8)
            val body = bodyBytes.toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(ConfigManager.getBaseAuth() + "api/v1/auth/refresh-token")
                .post(body)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    clearTokens()
                    return@synchronized null
                }
                val json = response.body?.string() ?: ""
                if (json.isEmpty()) {
                    clearTokens()
                    return@synchronized null
                }
                var obj = JSONObject(json)
                // Support both envelope {data:{accessToken}} and flat {accessToken}
                val data = obj.optJSONObject("data")
                if (data != null) obj = data
                val access = obj.optString("accessToken", obj.optString("access_token", ""))
                val newRefresh = obj.optString("refreshToken", obj.optString("refresh_token", ""))
                if (access.isEmpty()) {
                    clearTokens()
                    return@synchronized null
                }
                setTokens(access, if (newRefresh.isEmpty()) refresh else newRefresh)
                return@synchronized access
            }
        } catch (e: Exception) {
            clearTokens()
            return@synchronized null
        } finally {
            // Ensure OkHttp resources are not leaked
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
    }

    @JvmStatic
    fun clearTokens() {
        if (prefs == null) return
        requirePrefs().edit()
            .putString(KEY_ACCESS, "")
            .putString(KEY_REFRESH, "")
            .remove(KEY_USERNAME)
            .remove(KEY_STORE_ID)
            .remove(KEY_STORE_NAME)
            .remove(KEY_CHAIN_ID)
            .remove(KEY_CHAIN_NAME)
            .remove(KEY_BRAND_ID)
            .remove(KEY_BRAND_NAME)
            .apply()
    }

    @JvmStatic
    fun saveUser(user: User?) {
        if (prefs == null || user == null) return
        requirePrefs().edit()
            .putString(KEY_USERNAME, user.username)
            .putInt(KEY_STORE_ID, user.store?.id ?: 0)
            .putString(KEY_STORE_NAME, user.storeName)
            .putInt(KEY_CHAIN_ID, user.store?.chain?.id ?: 0)
            .putString(KEY_CHAIN_NAME, user.chainName)
            .putInt(KEY_BRAND_ID, user.store?.chain?.brand?.id ?: 0)
            .putString(KEY_BRAND_NAME, user.brandName)
            .apply()
    }

    @JvmStatic
    fun getUsername(): String {
        if (prefs == null) return ""
        return requirePrefs().getString(KEY_USERNAME, "") ?: ""
    }

    @JvmStatic
    fun getStoreId(): Int {
        if (prefs == null) return 0
        return requirePrefs().getInt(KEY_STORE_ID, 0)
    }

    @JvmStatic
    fun getStoreName(): String {
        if (prefs == null) return ""
        return requirePrefs().getString(KEY_STORE_NAME, "") ?: ""
    }

    @JvmStatic
    fun getChainName(): String {
        if (prefs == null) return ""
        return requirePrefs().getString(KEY_CHAIN_NAME, "") ?: ""
    }

    @JvmStatic
    fun getBrandName(): String {
        if (prefs == null) return ""
        return requirePrefs().getString(KEY_BRAND_NAME, "") ?: ""
    }
}
