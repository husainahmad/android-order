package com.harmoni.pos.order.ui.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.harmoni.pos.order.R
import com.harmoni.pos.order.ui.error.AppErrorDialogState
import com.harmoni.pos.order.ui.error.AppErrorEffect
import com.harmoni.pos.order.ui.error.AppErrorHandler
import kotlinx.coroutines.flow.collect

/** Field-level validation message, announced to accessibility services. */
@Composable
fun PosInlineError(
    message: String?,
    modifier: Modifier = Modifier,
) {
    if (message.isNullOrBlank()) return
    Text(
        text = message,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

/** Shown when a screen cannot function at all. */
@Composable
fun PosFullScreenError(
    title: String,
    message: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp),
        )
        Text(
            text = title,
            modifier = Modifier.padding(top = 16.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = message,
            modifier = Modifier.padding(top = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.padding(top = 20.dp),
        ) {
            Text(retryLabel)
        }
    }
}

/** Single global error dialog. */
@Composable
fun PosErrorDialog(
    state: AppErrorDialogState,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (state.dismissible) onDismiss() },
        title = state.title?.let { title -> { Text(title) } },
        text = { Text(state.error.userMessage) },
        confirmButton = {
            val label = state.primaryLabel
            if (label != null) {
                TextButton(
                    onClick = {
                        onDismiss()
                        state.onPrimary?.invoke()
                    },
                ) {
                    Text(label)
                }
            }
        },
        dismissButton = {
            val label = state.secondaryLabel
            if (label != null) {
                TextButton(
                    onClick = {
                        onDismiss()
                        state.onSecondary?.invoke()
                    },
                ) {
                    Text(label)
                }
            }
        },
    )
}

@Composable
fun PosErrorSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            actionContentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

/**
 * Wraps the app content and presents global snackbars and the single error
 * dialog. Collecting effects here keeps presentation lifecycle-aware and
 * avoids duplicate/stale notifications.
 */
@Composable
fun AppErrorHost(
    handler: AppErrorHandler,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val dialog by handler.dialog.collectAsStateWithLifecycle()
    val retryLabel = stringResource(R.string.action_retry)
    val closeLabel = stringResource(R.string.close)
    val defaultTitle = stringResource(R.string.error_title)
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(handler, lifecycleOwner, retryLabel) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            handler.effects.collect { effect ->
                when (effect) {
                    is AppErrorEffect.ShowSnackbar -> {
                        val result = snackbarHostState.showSnackbar(
                            message = effect.error.userMessage,
                            actionLabel = if (effect.onRetry != null && effect.error.retryable) {
                                retryLabel
                            } else {
                                null
                            },
                            duration = SnackbarDuration.Short,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            effect.onRetry?.invoke()
                        }
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        content()
        PosErrorSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        )
        dialog?.let { state ->
            PosErrorDialog(
                state = state.copy(
                    title = state.title ?: defaultTitle,
                    primaryLabel = state.primaryLabel ?: closeLabel,
                ),
                onDismiss = handler::dismissDialog,
            )
        }
    }
}
