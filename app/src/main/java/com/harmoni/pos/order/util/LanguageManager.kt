package com.harmoni.pos.order.util

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The app's UI language.
 *
 * The device locale is not a reliable answer for a shop till: the tablet is often left
 * in English while the staff read Indonesian. This stores an explicit choice (or
 * "system") and pins the resources to it, so every screen, dialog and toast uses the
 * same language as the setting.
 *
 * Applying the locale through a per-activity [android.content.ContextWrapper]
 * affects resource lookup only; it does not change the device or any other app.
 */
object LanguageManager {

    /** Follow the device language. */
    const val SYSTEM = "system"

    private const val PREFS = "language_prefs"
    private const val KEY = "app_language"

    private val CODES = arrayOf("en", "in")

    @JvmStatic
    fun get(context: Context?): String {
        if (context == null) return SYSTEM
        val prefs: SharedPreferences =
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val code = prefs.getString(KEY, SYSTEM) ?: return SYSTEM
        if (SYSTEM == code || isSupported(code)) return code
        return SYSTEM
    }

    @JvmStatic
    fun set(context: Context?, code: String?) {
        if (context == null) return
        var resolved = code
        if (resolved == null || (SYSTEM != resolved && !isSupported(resolved))) resolved = SYSTEM
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, resolved).apply()
    }

    @JvmStatic
    fun isSupported(code: String?): Boolean {
        if (code == null) return false
        // Android's resource qualifier for Indonesian is "in"; ISO 639-1 says "id".
        // Both are accepted so a device reporting either still matches.
        if (code == "id") return true
        for (supported in CODES) {
            if (supported == code) return true
        }
        return false
    }

    /** Normalises "id" to the "in" resource qualifier Android uses. */
    private fun normalise(code: String): String = if (code == "id") "in" else code

    /** The language codes offered by the settings screen, in display order. */
    @JvmStatic
    fun availableCodes(): Array<String> = CODES.clone()

    /** The concrete locale to use, resolving "system" to the device locale. */
    @JvmStatic
    fun resolveLocale(context: Context?): Locale {
        val code = if (context == null) SYSTEM else get(context)
        if (code == SYSTEM) {
            val device = Locale.getDefault()
            return if (isSupported(device.language)) {
                Locale(normalise(device.language))
            } else {
                Locale("en")
            }
        }
        return Locale(normalise(code))
    }

    /** A context whose resources are pinned to the chosen language. */
    @JvmStatic
    fun wrap(base: Context?): Context? {
        if (base == null) return null
        val locale = resolveLocale(base)
        val config = Configuration(base.resources.configuration)
        Locale.setDefault(locale)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(locale))
        }
        return base.createConfigurationContext(config)
    }
}
