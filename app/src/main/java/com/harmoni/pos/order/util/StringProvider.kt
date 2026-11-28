package com.harmoni.pos.order.util

import android.content.Context
import androidx.annotation.StringRes
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

interface StringProvider {
    fun get(@StringRes id: Int, vararg args: Any): String
}

class AndroidStringProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : StringProvider {
    override fun get(@StringRes id: Int, vararg args: Any): String =
        context.getString(id, *args)
}
