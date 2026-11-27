package com.harmoni.pos.order.data.remote;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

public final class DeviceModeManager {

    private static final String PREFS = "device_prefs";
    private static final String KEY_MODE = "mode";

    private static volatile SharedPreferences prefs;
    private static final Object LOCK = new Object();

    private DeviceModeManager() {}

    public static void init(@NonNull Context context) {
        if (prefs != null) return;
        synchronized (LOCK) {
            if (prefs != null) return;
            prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        }
    }

    @NonNull
    public static String get() {
        SharedPreferences p = prefs;
        if (p == null) return "";
        String value = p.getString(KEY_MODE, "");
        return value == null ? "" : value.trim();
    }

    public static void save(@Nullable String mode) {
        SharedPreferences p = prefs;
        if (p == null) return;
        String clean = mode == null ? "" : mode.trim().toUpperCase(Locale.ROOT);
        if (clean.isEmpty()) {
            p.edit().remove(KEY_MODE).apply();
        } else {
            p.edit().putString(KEY_MODE, clean).apply();
        }
    }

    public static void clear() {
        SharedPreferences p = prefs;
        if (p != null) p.edit().remove(KEY_MODE).apply();
    }
}
