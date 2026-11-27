package com.harmoni.pos.order.data.remote;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public final class DeviceAddressManager {

    private static final String PREFS = "device_prefs";
    private static final String KEY_ADDRESS = "address";

    private static volatile SharedPreferences prefs;
    private static final Object LOCK = new Object();

    private DeviceAddressManager() {}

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
        String value = p.getString(KEY_ADDRESS, "");
        return value == null ? "" : value.trim();
    }

    public static boolean hasAddress() {
        return !get().isEmpty();
    }

    public static void save(@Nullable String address) {
        SharedPreferences p = prefs;
        if (p == null) return;
        String clean = address == null ? "" : address.trim();
        if (clean.isEmpty()) {
            p.edit().remove(KEY_ADDRESS).apply();
        } else {
            p.edit().putString(KEY_ADDRESS, clean).apply();
        }
    }

    public static void clear() {
        SharedPreferences p = prefs;
        if (p != null) p.edit().remove(KEY_ADDRESS).apply();
    }
}
