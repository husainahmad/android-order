package com.harmoni.pos.order.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun rememberSettingsLauncher(onLogout: () -> Unit): () -> Unit {
    var showSettings by remember { mutableStateOf(false) }
    val viewModel: SettingsViewModel = hiltViewModel()
    if (showSettings) {
        SettingsDialog(
            viewModel = viewModel,
            onDismiss = { showSettings = false },
            onLogout = {
                showSettings = false
                onLogout()
            },
        )
    }
    return { showSettings = true }
}
