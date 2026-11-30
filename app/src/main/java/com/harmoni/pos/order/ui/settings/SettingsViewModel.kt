package com.harmoni.pos.order.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.remote.ApiClient
import com.harmoni.pos.order.data.remote.ConfigManager
import com.harmoni.pos.order.data.remote.DeviceAddressManager
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.util.LanguageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val username: String = "",
    val store: String = "",
    val brand: String = "",
    val deviceAddress: String = "",
    val serverHost: String = "",
    val serverPort: String = ConfigManager.DEFAULT_PORT.toString(),
    val printerType: String = PrinterManager.TYPE_NETWORK,
    val printerAddress: String = "",
    val printerPort: String = PrinterManager.DEFAULT_NETWORK_PORT.toString(),
    val language: String = LanguageManager.SYSTEM,
    val serverStatus: String = "",
    val printerStatus: String = "",
    val permissionStatus: String = "",
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.update {
            it.copy(
                username = TokenManager.getUsername().orEmpty(),
                store = TokenManager.getStoreName().orEmpty(),
                brand = TokenManager.getBrandName().orEmpty(),
                deviceAddress = DeviceAddressManager.get(),
                serverHost = ConfigManager.getHost(),
                serverPort = ConfigManager.getPort().toString(),
                printerType = PrinterManager.getType(),
                printerAddress = PrinterManager.getAddress().orEmpty(),
                printerPort = PrinterManager.getPort().toString(),
                language = LanguageManager.get(context),
                permissionStatus = permissionStatus(),
            )
        }
    }

    fun refreshDeviceAddress() {
        _state.update { it.copy(deviceAddress = DeviceAddressManager.get()) }
    }

    fun saveServer(host: String, portText: String) {
        val port = portText.toIntOrNull() ?: ConfigManager.DEFAULT_PORT
        ConfigManager.save(host.trim(), port)
        ApiClient.reset()
        _state.update {
            it.copy(
                serverHost = host.trim(),
                serverPort = port.toString(),
                serverStatus = context.getString(
                    R.string.server_saved,
                    ConfigManager.getBaseOrder(),
                ),
            )
        }
    }

    fun savePrinter(type: String, address: String, portText: String) {
        val port = portText.toIntOrNull() ?: PrinterManager.DEFAULT_NETWORK_PORT
        PrinterManager.save(type, address.trim(), port)
        _state.update {
            it.copy(
                printerType = type,
                printerAddress = address.trim(),
                printerPort = port.toString(),
                printerStatus = context.getString(R.string.printer_saved, type),
                permissionStatus = permissionStatus(),
            )
        }
    }

    fun setPrinterType(type: String) {
        _state.update { it.copy(printerType = type) }
    }

    fun setLanguage(code: String) {
        LanguageManager.set(context, code)
        _state.update { it.copy(language = code) }
    }

    fun setPrinterStatus(message: String) {
        _state.update { it.copy(printerStatus = message) }
    }

    fun refreshPermissionStatus() {
        _state.update { it.copy(permissionStatus = permissionStatus()) }
    }

    private fun permissionStatus(): String {
        val api = android.os.Build.VERSION.SDK_INT
        val version = android.os.Build.VERSION.RELEASE
        return if (!PrinterManager.isBluetoothPermissionRequired()) {
            "Android $version (API $api) <12: Nearby devices does NOT exist. " +
                "\"No permission requested\" is NORMAL. Bluetooth (normal) is auto-granted."
        } else {
            val granted = PrinterManager.isBluetoothPermissionGranted()
            "Android $version (API $api) 12+: Nearby devices = " +
                (if (granted) "Granted" else "Not granted") +
                ". If \"No permission requested\" then tap Bluetooth Devices to trigger " +
                "the request, or check Settings → Apps → This app → Permissions → Nearby devices."
        }
    }
}
