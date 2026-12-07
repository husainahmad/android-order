package com.harmoni.pos.order.ui.orders

import android.content.Context
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.harmoni.pos.order.R

/** Small, presentation-only store summary used by the sidebar and top selector. */
object StoreInfoDialog {

    @JvmStatic
    fun show(
        context: Context?,
        storeName: String?,
        chainName: String?,
        brandName: String?,
    ) {
        if (context == null) return
        val store = fallback(storeName, context.getString(R.string.sidebar_brand))
        val chain = chainName ?: ""
        val brand = brandName ?: ""
        val message = StringBuilder(store)
        if (chain.trim().isNotEmpty()) message.append('\n').append(chain)
        if (brand.trim().isNotEmpty()) message.append('\n').append(brand)
        message.append("\n\n").append(context.getString(R.string.store_switching_unavailable))

        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.store_info_title)
            .setMessage(message.toString())
            .setPositiveButton(R.string.close, null)
            .show()
    }

    private fun fallback(value: String?, fallback: String): String =
        if (value == null || value.trim().isEmpty()) fallback else value
}
