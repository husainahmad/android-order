package com.harmoni.pos.order.util

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.harmoni.pos.order.R

/**
 * Gives a dialog a clear edge without a heavy shadow: a flat surface with a
 * 1dp outline, surrounded by a dimmed window behind it.
 */
object DialogFrame {

    @JvmStatic
    fun wrap(context: Context?, content: View?): View? {
        if (context == null || content == null) return content
        if (content.parent is MaterialCardView) return content

        val density = context.resources.displayMetrics.density
        val outer = maxOf(1, Math.round(2 * density))
        val stroke = maxOf(1, Math.round(1 * density))

        val frame = FrameLayout(context)
        frame.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        frame.setPadding(outer, outer, outer, outer)

        val card = MaterialCardView(context)
        card.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )
        card.radius = 20 * density
        card.cardElevation = 0f
        card.strokeWidth = stroke
        card.strokeColor = ContextCompat.getColor(context, R.color.md_outline)
        card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_surface))
        card.setUseCompatPadding(false)
        card.setPreventCornerOverlap(true)
        card.setClipToOutline(true)
        card.setContentPadding(stroke, stroke, stroke, stroke)

        if (content.parent is ViewGroup) {
            (content.parent as ViewGroup).removeView(content)
        }
        card.addView(
            content,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        frame.addView(card)
        return frame
    }

    /** Dims the page behind the dialog so the surface reads as a separate layer. */
    @JvmStatic
    fun dimBehind(window: Window?, amount: Float) {
        if (window == null) return
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(amount)
    }
}
