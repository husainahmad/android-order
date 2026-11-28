package com.harmoni.pos.order.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Extra semantic colors Material 3 does not expose directly. */
data class PosExtraColors(
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
)

val LocalPosExtraColors = staticCompositionLocalOf {
    PosExtraColors(
        success = Color(0xFF3DBE6B),
        onSuccess = Color(0xFF06210F),
        warning = Color(0xFFFFC24D),
    )
}

@Composable
fun KopiHarmoniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val extraColors = if (darkTheme) {
        PosExtraColors(
            success = Color(0xFF3DBE6B),
            onSuccess = Color(0xFF06210F),
            warning = Color(0xFFFFC24D),
        )
    } else {
        PosExtraColors(
            success = Color(0xFF2E8B57),
            onSuccess = Color(0xFFFFFFFF),
            warning = Color(0xFFA86A00),
        )
    }
    CompositionLocalProvider(LocalPosExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = KopiHarmoniTypography,
            shapes = KopiHarmoniShapes,
            content = content,
        )
    }
}
