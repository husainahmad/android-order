package com.harmoni.pos.order.ui.settings

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.hardware.usb.UsbDevice
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.harmoni.pos.order.LocalizedActivity
import com.harmoni.pos.order.R
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.ui.common.DeviceAddressDialogFragment
import com.harmoni.pos.order.util.LanguageManager
import com.harmoni.pos.order.util.findFragmentActivity

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDialog(
    viewModel: SettingsViewModel,
    onDismiss: () -> Unit,
    onLogout: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var host by remember(state.serverHost) { mutableStateOf(state.serverHost) }
    var port by remember(state.serverPort) { mutableStateOf(state.serverPort) }
    var printerAddress by remember(state.printerAddress) { mutableStateOf(state.printerAddress) }
    var printerPort by remember(state.printerPort) { mutableStateOf(state.printerPort) }
    var bondedDevices by remember { mutableStateOf<List<BluetoothDevice>?>(null) }
    var usbDevices by remember { mutableStateOf<List<UsbDevice>?>(null) }
    var pendingPrint by remember { mutableStateOf(false) }

    LaunchedEffect(activity, lifecycleOwner) {
        val manager = activity?.supportFragmentManager ?: return@LaunchedEffect
        manager.setFragmentResultListener(
            DeviceAddressDialogFragment.REQUEST_KEY,
            lifecycleOwner,
        ) { _, _ -> viewModel.refreshDeviceAddress() }
    }

    fun openBondedDevices() {
        val devices = PrinterManager.getBondedBluetoothDevices()
        if (devices.isEmpty()) {
            viewModel.setPrinterStatus(context.getString(R.string.no_bluetooth_devices))
        } else {
            bondedDevices = devices
        }
    }

    fun performTestPrint() {
        viewModel.savePrinter(state.printerType, printerAddress, printerPort)
        if (state.printerType == PrinterManager.TYPE_BLUETOOTH) {
            val mac = printerAddress.trim().ifEmpty { PrinterManager.getAddress().orEmpty() }
            if (mac.isEmpty()) {
                viewModel.setPrinterStatus(
                    context.getString(R.string.bluetooth_printer_not_selected),
                )
                return
            }
        }
        val text = "KOPI HARMONI\n" +
            "----------------------------\n" +
            "TEST PRINT\n" +
            "Printer: ${state.printerType}\n" +
            "----------------------------\n" +
            "Terima kasih\n"
        viewModel.setPrinterStatus(context.getString(R.string.printing))
        PrinterManager.print(text, object : PrinterManager.PrintCallback {
            override fun onSuccess() {
                viewModel.setPrinterStatus(context.getString(R.string.print_sent))
            }

            override fun onError(message: String?) {
                viewModel.setPrinterStatus(context.getString(R.string.print_failed, message))
            }
        })
    }

    val bluetoothLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissionStatus()
        if (granted) {
            openBondedDevices()
        } else {
            viewModel.setPrinterStatus(context.getString(R.string.bluetooth_permission_denied))
        }
    }

    val printPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissionStatus()
        if (granted && pendingPrint) {
            pendingPrint = false
            performTestPrint()
        } else if (!granted) {
            pendingPrint = false
            viewModel.setPrinterStatus(context.getString(R.string.bluetooth_permission_denied))
        }
    }

    fun selectBluetooth(device: BluetoothDevice) {
        printerAddress = device.address
        viewModel.savePrinter(PrinterManager.TYPE_BLUETOOTH, device.address, printerPort)
        viewModel.setPrinterStatus(
            context.getString(R.string.bluetooth_printer_selected, device.address),
        )
        bondedDevices = null
    }

    fun selectUsb(device: UsbDevice) {
        val description = PrinterManager.usbDeviceDescription(device)
        printerAddress = description
        PrinterManager.saveUsbDevice(description)
        viewModel.savePrinter(PrinterManager.TYPE_USB, description, printerPort)
        usbDevices = null
        val currentActivity = activity
        if (currentActivity != null) {
            PrinterManager.requestUsbPermission(
                currentActivity,
                device,
                { viewModel.setPrinterStatus(context.getString(R.string.usb_printer_granted)) },
                { viewModel.setPrinterStatus(context.getString(R.string.usb_permission_denied)) },
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .padding(start = 20.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.menu_settings),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.close),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AccountSummary(state)
                    SectionCard(stringResource(R.string.device_address)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = state.deviceAddress.ifEmpty {
                                        stringResource(R.string.not_set)
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.device_address_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    activity?.supportFragmentManager?.let { manager ->
                                        DeviceAddressDialogFragment()
                                            .show(manager, "device_address")
                                    }
                                },
                            ) {
                                Text(stringResource(R.string.edit))
                            }
                        }
                    }
                    SectionCard(stringResource(R.string.server)) {
                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it },
                            label = { Text("Host (e.g. 103.150.197.7)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = port,
                            onValueChange = { port = it.filter(Char::isDigit) },
                            label = { Text("Port (default 8080)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(onClick = { viewModel.saveServer(host, port) }) {
                                Text("Save Server")
                            }
                            StatusText(
                                text = state.serverStatus,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                            )
                        }
                    }
                    SectionCard(stringResource(R.string.printer)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrinterTypeChip(
                                label = stringResource(R.string.network),
                                selected = state.printerType == PrinterManager.TYPE_NETWORK,
                                onClick = { viewModel.setPrinterType(PrinterManager.TYPE_NETWORK) },
                            )
                            PrinterTypeChip(
                                label = stringResource(R.string.bluetooth),
                                selected = state.printerType == PrinterManager.TYPE_BLUETOOTH,
                                onClick = {
                                    viewModel.setPrinterType(PrinterManager.TYPE_BLUETOOTH)
                                },
                            )
                            PrinterTypeChip(
                                label = stringResource(R.string.usb),
                                selected = state.printerType == PrinterManager.TYPE_USB,
                                onClick = { viewModel.setPrinterType(PrinterManager.TYPE_USB) },
                            )
                        }
                        OutlinedTextField(
                            value = printerAddress,
                            onValueChange = { printerAddress = it },
                            label = { Text("Address (IP / MAC)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                        OutlinedTextField(
                            value = printerPort,
                            onValueChange = { printerPort = it.filter(Char::isDigit) },
                            label = { Text("Port (network, default 9100)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    viewModel.savePrinter(
                                        state.printerType,
                                        printerAddress,
                                        printerPort,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Save Printer")
                            }
                            OutlinedButton(
                                onClick = {
                                    if (PrinterManager.isBluetoothPermissionRequired() &&
                                        !PrinterManager.isBluetoothPermissionGranted()
                                    ) {
                                        bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                    } else {
                                        openBondedDevices()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.bluetooth_devices))
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val devices = PrinterManager.getUsbPrinterDevices()
                                    if (devices.isEmpty()) {
                                        viewModel.setPrinterStatus(
                                            context.getString(R.string.no_usb_printer),
                                        )
                                    } else {
                                        usbDevices = devices
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("USB Printer")
                            }
                            Button(
                                onClick = {
                                    if (state.printerType == PrinterManager.TYPE_BLUETOOTH &&
                                        PrinterManager.isBluetoothPermissionRequired() &&
                                        !PrinterManager.isBluetoothPermissionGranted()
                                    ) {
                                        pendingPrint = true
                                        printPermissionLauncher.launch(
                                            Manifest.permission.BLUETOOTH_CONNECT,
                                        )
                                    } else {
                                        performTestPrint()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Test Print")
                            }
                        }
                        StatusText(
                            text = state.printerStatus,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(
                            text = state.permissionStatus,
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    SectionCard(stringResource(R.string.app_language)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LanguageChip(
                                label = stringResource(R.string.app_language_system),
                                selected = state.language == LanguageManager.SYSTEM,
                                onClick = {
                                    changeLanguage(
                                        LanguageManager.SYSTEM,
                                        viewModel,
                                        activity,
                                        onDismiss,
                                    )
                                },
                            )
                            LanguageChip(
                                label = stringResource(R.string.app_language_english),
                                selected = state.language == "en",
                                onClick = { changeLanguage("en", viewModel, activity, onDismiss) },
                            )
                            LanguageChip(
                                label = stringResource(R.string.app_language_indonesia),
                                selected = state.language == "in",
                                onClick = { changeLanguage("in", viewModel, activity, onDismiss) },
                            )
                        }
                    }
                    Button(
                        onClick = onLogout,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_logout),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.logout),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }

    bondedDevices?.let { devices ->
        AlertDialog(
            onDismissRequest = { bondedDevices = null },
            title = { Text(stringResource(R.string.select_bluetooth_printer)) },
            text = {
                Column {
                    devices.forEach { device ->
                        TextButton(onClick = { selectBluetooth(device) }) {
                            Text("${device.name ?: "Unknown"}\n${device.address}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { bondedDevices = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    usbDevices?.let { devices ->
        AlertDialog(
            onDismissRequest = { usbDevices = null },
            title = { Text(stringResource(R.string.select_usb_printer)) },
            text = {
                Column {
                    devices.forEach { device ->
                        TextButton(onClick = { selectUsb(device) }) {
                            Text(PrinterManager.usbDeviceDescription(device))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { usbDevices = null }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

private fun changeLanguage(
    code: String,
    viewModel: SettingsViewModel,
    activity: androidx.fragment.app.FragmentActivity?,
    onDismiss: () -> Unit,
) {
    if (viewModel.state.value.language == code) return
    viewModel.setLanguage(code)
    onDismiss()
    (activity as? LocalizedActivity)?.applyLanguageChange()
}

@Composable
private fun AccountSummary(state: SettingsUiState) {
    if (state.username.isBlank() && state.store.isBlank() && state.brand.isBlank()) return
    Column {
        if (state.username.isNotBlank()) {
            Text(
                text = state.username,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (state.store.isNotBlank()) {
            Text(
                text = state.store,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state.brand.isNotBlank()) {
            Text(
                text = state.brand,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrinterTypeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

@Composable
private fun StatusText(text: String, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
