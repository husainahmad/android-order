package com.harmoni.pos.order.core.strings

import androidx.annotation.StringRes

/**
 * Resolves string resources without tying ViewModels to [android.content.Context].
 * Production uses [AndroidStringResolver]; unit tests provide a fake.
 */
interface StringResolver {
    fun string(@StringRes resId: Int): String

    fun string(@StringRes resId: Int, vararg args: Any): String
}
