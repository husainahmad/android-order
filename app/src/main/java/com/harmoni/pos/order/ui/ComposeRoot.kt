package com.harmoni.pos.order.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.harmoni.pos.order.ui.designsystem.AppErrorHost
import com.harmoni.pos.order.ui.error.AppErrorViewModel
import com.harmoni.pos.order.ui.theme.KopiHarmoniTheme
import com.harmoni.pos.order.ui.theme.ThemeController

fun ComponentActivity.installAppUi() {
    setContent {
        val dark by ThemeController.isDark.collectAsState()
        val errorViewModel: AppErrorViewModel = hiltViewModel()
        KopiHarmoniTheme(darkTheme = dark) {
            AppErrorHost(handler = errorViewModel.handler) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    AppNavHost(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding(),
                    )
                }
            }
        }
    }
}
