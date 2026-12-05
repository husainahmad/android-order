package com.harmoni.pos.order.ui.designsystem

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * The single inline error surface used by POS screens.
 *
 * The screen state holds an already-mapped, user-facing message. The banner
 * hides itself after [durationMillis] and calls [onDismiss] so the ViewModel can
 * clear the message; clearing it also means the same error can be shown again
 * if the action is retried.
 */
@Composable
fun PosErrorBanner(
    message: String?,
    modifier: Modifier = Modifier,
    durationMillis: Long = DEFAULT_ERROR_DURATION_MILLIS,
    onDismiss: () -> Unit = {},
) {
    var visible by remember(message) { mutableStateOf(!message.isNullOrBlank()) }

    LaunchedEffect(message) {
        visible = !message.isNullOrBlank()
        if (visible) {
            delay(durationMillis)
            visible = false
            onDismiss()
        }
    }

    val text = message
    if (!visible || text.isNullOrBlank()) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

const val DEFAULT_ERROR_DURATION_MILLIS: Long = 4_000L
