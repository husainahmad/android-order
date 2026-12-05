package com.harmoni.pos.order.ui.orders;

import android.content.Context;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.harmoni.pos.order.R;

/** Small, presentation-only store summary used by the sidebar and top selector. */
public final class StoreInfoDialog {

    private StoreInfoDialog() {}

    public static void show(
            Context context,
            String storeName,
            String chainName,
            String brandName) {
        if (context == null) return;
        String store = fallback(storeName, context.getString(R.string.sidebar_brand));
        String chain = chainName == null ? "" : chainName;
        String brand = brandName == null ? "" : brandName;
        StringBuilder message = new StringBuilder(store);
        if (!chain.trim().isEmpty()) message.append('\n').append(chain);
        if (!brand.trim().isEmpty()) message.append('\n').append(brand);
        message.append("\n\n").append(context.getString(R.string.store_switching_unavailable));

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.store_info_title)
                .setMessage(message.toString())
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private static String fallback(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }
}
