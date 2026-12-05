package com.harmoni.pos.order.ui.common

import android.Manifest
import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Shared "request Bluetooth permission, then print" flow. Keeps the permission
 * plumbing in one place; callers only supply the readiness check and the action.
 */
@SuppressLint("InlinedApi")
@Composable
fun rememberPrintRequest(
    needsPermission: () -> Boolean,
    onPrint: () -> Unit,
    onPermissionRequesting: () -> Unit = {},
    onPermissionDenied: () -> Unit = {},
): () -> Unit {
    val currentPrint by rememberUpdatedState(onPrint)
    val currentRequesting by rememberUpdatedState(onPermissionRequesting)
    val currentDenied by rememberUpdatedState(onPermissionDenied)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) currentPrint() else currentDenied()
    }

    return remember(needsPermission, launcher) {
        {
            if (needsPermission()) {
                currentRequesting()
                launcher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                currentPrint()
            }
        }
    }
}
