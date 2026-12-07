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
    val tableOccupiedContainer: Color,
    val onTableOccupied: Color,
    val tableReservedContainer: Color,
    val onTableReserved: Color,
    val tableReservedBorder: Color,
    val tableBillRequestedContainer: Color,
    val onTableBillRequested: Color,
    val tableSelectedContainer: Color,
    val onTableSelected: Color,
)

private val DarkExtraColors = PosExtraColors(
    success = Color(0xFF3DBE6B),
    onSuccess = Color(0xFF06210F),
    warning = Color(0xFFFFC24D),
    tableOccupiedContainer = Color(0xFF1B5C47),
    onTableOccupied = Color(0xFFD4F3E6),
    tableReservedContainer = Color(0xFF4A3A1E),
    onTableReserved = Color(0xFFFFE0A6),
    tableReservedBorder = Color(0xFFC9A34A),
    tableBillRequestedContainer = Color(0xFFEDE6DE),
    onTableBillRequested = Color(0xFF1C1715),
    tableSelectedContainer = Color(0xFFEDE6DE),
    onTableSelected = Color(0xFF1C1715),
)

private val LightExtraColors = PosExtraColors(
    success = Color(0xFF2E8B57),
    onSuccess = Color(0xFFFFFFFF),
    warning = Color(0xFFA86A00),
    tableOccupiedContainer = Color(0xFF0B6B4F),
    onTableOccupied = Color(0xFFFFFFFF),
    tableReservedContainer = Color(0xFFFFF2C8),
    onTableReserved = Color(0xFF6E530F),
    tableReservedBorder = Color(0xFF8A6A18),
    tableBillRequestedContainer = Color(0xFF1B1B1B),
    onTableBillRequested = Color(0xFFFFFFFF),
    tableSelectedContainer = Color(0xFF1B1B1B),
    onTableSelected = Color(0xFFFFFFFF),
)

val LocalPosExtraColors = staticCompositionLocalOf { DarkExtraColors }

@Composable
fun KopiHarmoniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    CompositionLocalProvider(LocalPosExtraColors provides extraColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = KopiHarmoniTypography,
            shapes = KopiHarmoniShapes,
            content = content,
        )
    }
}
