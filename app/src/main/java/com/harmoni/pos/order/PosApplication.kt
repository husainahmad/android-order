package com.harmoni.pos.order

import android.app.Application
import android.content.Context
import com.harmoni.pos.order.data.remote.ConfigManager
import com.harmoni.pos.order.data.remote.DeviceAddressManager
import com.harmoni.pos.order.data.remote.DeviceModeManager
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.ui.theme.ThemeController
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PosApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
        ThemeController.init(this)
        ThemeController.applyNightMode()
        TokenManager.init(this)
        ConfigManager.init(this)
        DeviceAddressManager.init(this)
        DeviceModeManager.init(this)
        PrinterManager.init(this)
    }

    companion object {
        // No static instance leak. Use context.getApplicationContext() via DI / AndroidViewModel.
        // Kept only for legacy callers that still use PosApplication.getAppContext() during migration.
        @Volatile
        private var instance: PosApplication? = null

        /**
         * @deprecated Inject Context or pass Application instead. Kept for incremental migration.
         */
        @Deprecated("Inject Context or pass Application instead. Kept for incremental migration.")
        @JvmStatic
        fun getAppContext(): Context {
            val i = instance ?: throw IllegalStateException("PosApplication not created yet")
            return i.applicationContext
        }
    }
}
