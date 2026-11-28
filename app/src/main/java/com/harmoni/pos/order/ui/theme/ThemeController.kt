package com.harmoni.pos.order.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Persisted light/dark choice, defaulting to the high-contrast dark POS look. */
object ThemeController {

    private const val PREFS = "theme_prefs"
    private const val KEY_DARK = "dark"

    private val _isDark = MutableStateFlow(true)
    val isDark: StateFlow<Boolean> = _isDark.asStateFlow()

    @Volatile
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = store
        _isDark.value = store.getBoolean(KEY_DARK, true)
    }

    fun isDarkNow(): Boolean = _isDark.value

    fun setDark(context: Context, dark: Boolean) {
        init(context)
        prefs?.edit()?.putBoolean(KEY_DARK, dark)?.apply()
        _isDark.value = dark
        applyNightMode()
    }

    fun toggle(context: Context) {
        setDark(context, !_isDark.value)
    }

    fun applyNightMode() {
        AppCompatDelegate.setDefaultNightMode(
            if (_isDark.value) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO,
        )
    }
}
