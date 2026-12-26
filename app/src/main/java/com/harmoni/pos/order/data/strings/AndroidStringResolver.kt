package com.harmoni.pos.order.data.strings

import android.content.Context
import androidx.annotation.StringRes
import com.harmoni.pos.order.core.strings.StringResolver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AndroidStringResolver @Inject constructor(
    @ApplicationContext private val context: Context,
) : StringResolver {

    override fun string(@StringRes resId: Int): String = context.getString(resId)

    override fun string(@StringRes resId: Int, vararg args: Any): String =
        context.getString(resId, *args)
}
