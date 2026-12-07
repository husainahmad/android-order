package com.harmoni.pos.order.data.remote

import android.content.Context
import android.content.SharedPreferences

object DeviceAddressManager {

    private const val PREFS = "device_prefs"
    private const val KEY_ADDRESS = "address"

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
    fun get(): String {
        val p = prefs ?: return ""
        val value = p.getString(KEY_ADDRESS, "")
        return value?.trim() ?: ""
    }

    @JvmStatic
    fun save(address: String?) {
        val p = prefs ?: return
        val clean = address?.trim() ?: ""
        if (clean.isEmpty()) {
            p.edit().remove(KEY_ADDRESS).apply()
        } else {
            p.edit().putString(KEY_ADDRESS, clean).apply()
        }
    }

    @JvmStatic
    fun clear() {
        val p = prefs ?: return
        p.edit().remove(KEY_ADDRESS).apply()
    }
}
