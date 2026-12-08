package com.harmoni.pos.order.data.remote

import android.content.Context
import android.content.SharedPreferences

/**
 * Production-ready config manager.
 *
 * - Thread-safe double-checked locking
 * - Input validation + trimming
 * - Single source for base URL with https by default
 * - Notifies ApiClient to reset cached Retrofits on host/port change
 */
object ConfigManager {

    private const val PREFS = "server_prefs"
    private const val KEY_HOST = "host"
    private const val KEY_PORT = "port"
    private const val KEY_USE_HTTPS = "use_https"

    // 10.0.2.2 is the Android emulator's alias for the host machine's loopback.
    // On a physical device this must be changed in Settings to the server's LAN IP.
    private const val DEFAULT_HOST = "192.168.1.7"
    const val DEFAULT_PORT = 8080
    private const val DEFAULT_USE_HTTPS = false // true in production once TLS is ready

    @Volatile
    private var prefs: SharedPreferences? = null
    private val LOCK = Any()

    @JvmStatic
    fun init(context: Context) {
        if (prefs != null) return
        synchronized(LOCK) {
            if (prefs != null) return
            prefs = context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    @JvmStatic
    fun isInitialized(): Boolean = prefs != null

    @JvmStatic
    fun getHost(): String {
        val p = prefs ?: return DEFAULT_HOST
        val v = p.getString(KEY_HOST, DEFAULT_HOST)
        return if (v == null || v.trim().isEmpty()) DEFAULT_HOST else v.trim()
    }

    @JvmStatic
    fun getPort(): Int {
        val p = prefs ?: return DEFAULT_PORT
        val port = p.getInt(KEY_PORT, DEFAULT_PORT)
        return if (port <= 0 || port > 65535) DEFAULT_PORT else port
    }

    @JvmStatic
    fun isUseHttps(): Boolean {
        val p = prefs ?: return DEFAULT_USE_HTTPS
        return p.getBoolean(KEY_USE_HTTPS, DEFAULT_USE_HTTPS)
    }

    /**
     * Save server config with validation.
     *
     * @param host raw host (IP or domain), trimmed, must not be empty
     * @param port 1-65535
     */
    @JvmStatic
    fun save(host: String, port: Int) {
        save(host, port, isUseHttps())
    }

    @JvmStatic
    fun save(host: String, port: Int, useHttps: Boolean) {
        val p = prefs ?: return
        var cleanHost = host.trim()
        if (cleanHost.isEmpty()) cleanHost = DEFAULT_HOST
        // Basic host validation: no scheme, no path, no port suffix
        cleanHost = cleanHost
            .replace(Regex("^https?://"), "")
            .replace(Regex("/.*$"), "")
            .replace(Regex(":\\d+$"), "")
        if (cleanHost.isEmpty()) cleanHost = DEFAULT_HOST
        val cleanPort = if (port <= 0 || port > 65535) DEFAULT_PORT else port

        val changed = cleanHost != getHost() || cleanPort != getPort() || useHttps != isUseHttps()
        p.edit()
            .putString(KEY_HOST, cleanHost)
            .putInt(KEY_PORT, cleanPort)
            .putBoolean(KEY_USE_HTTPS, useHttps)
            .apply()
        if (changed) {
            ApiClient.reset()
        }
    }

    private fun getScheme(): String = if (isUseHttps()) "https" else "http"

    @JvmStatic
    fun getBaseAuth(): String = buildBaseUrl()

    @JvmStatic
    fun getBaseMenu(): String = buildBaseUrl()

    @JvmStatic
    fun getBaseOrder(): String = buildBaseUrl()

    @JvmStatic
    fun getBaseCustomer(): String = buildBaseUrl()

    private fun buildBaseUrl(): String = getScheme() + "://" + getHost() + ":" + getPort() + "/"
}
