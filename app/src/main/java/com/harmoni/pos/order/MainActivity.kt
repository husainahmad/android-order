package com.harmoni.pos.order

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.harmoni.pos.order.print.PrinterManager
import com.harmoni.pos.order.ui.installAppUi
import com.harmoni.pos.order.ui.theme.ThemeController
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : LocalizedActivity() {

    private lateinit var bluetoothPermissionLauncher: ActivityResultLauncher<String>
    private lateinit var bluetoothMultipleLauncher: ActivityResultLauncher<Array<String>>

    private fun initBluetoothLauncher() {
        bluetoothPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            if (granted) {
                Toast.makeText(
                    this,
                    getString(R.string.bluetooth_permission_granted),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                val permanentlyDenied =
                    !shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)
                val msg = if (permanentlyDenied) {
                    "Bluetooth permission was denied permanently.\n\nOn Android 12+ this is \"Nearby devices\".\nEnable in: App info → Permissions → Nearby devices → Allow\n\nIf you don't see \"Nearby devices\", your Android version is <12 – see note below."
                } else {
                    "Bluetooth permission denied.\nOn Android 12+ this is \"Nearby devices\" (BLUETOOTH_CONNECT)."
                }
                val builder = MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.bluetooth_permission_title))
                    .setMessage(
                        msg + "\n\nDevice: Android " + Build.VERSION.RELEASE +
                            " (API " + Build.VERSION.SDK_INT + ")" +
                            "\nRequired: " +
                            (if (PrinterManager.isBluetoothPermissionRequired()) "Yes (12+)" else "No (<12 normal)"),
                    )
                    .setNegativeButton(getString(R.string.cancel), null)
                if (permanentlyDenied) {
                    builder.setPositiveButton(getString(R.string.open_settings)) { _, _ ->
                        openAppSettings()
                    }
                } else {
                    builder.setPositiveButton("Try Again") { _, _ ->
                        bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                    builder.setNeutralButton(getString(R.string.open_settings)) { _, _ ->
                        openAppSettings()
                    }
                }
                builder.show()
                if (!PrinterManager.isBluetoothPermissionRequired()) {
                    Toast.makeText(
                        this,
                        "This Android " + Build.VERSION.RELEASE +
                            " (<12) shows \"No permission requested\" – this is NORMAL. Legacy Bluetooth (normal) is auto-granted, printing should work without Nearby devices.",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
        bluetoothMultipleLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { result ->
            val c = result[Manifest.permission.BLUETOOTH_CONNECT]
            val granted = c == true
            if (granted) {
                Toast.makeText(
                    this,
                    getString(R.string.bluetooth_permission_granted),
                    Toast.LENGTH_SHORT,
                ).show()
            } else {
                val permanentlyDenied =
                    !shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)
                val msg = if (permanentlyDenied) {
                    "Bluetooth permission was denied permanently.\n\nOn Android 12+ this is \"Nearby devices\".\nEnable in: App info → Permissions → Nearby devices → Allow"
                } else {
                    "Bluetooth permission denied."
                }
                MaterialAlertDialogBuilder(this)
                    .setTitle(getString(R.string.bluetooth_permission_title))
                    .setMessage(msg)
                    .setPositiveButton(getString(R.string.open_settings)) { _, _ ->
                        openAppSettings()
                    }
                    .setNegativeButton(getString(R.string.cancel), null)
                    .show()
            }
        }
    }

    private fun openAppSettings() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            intent.data = Uri.fromParts("package", packageName, null)
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initBluetoothLauncher()
        enableEdgeToEdge()
        installAppUi()
        ensureBluetoothPermissionIfNeeded()
    }

    override fun onResume() {
        super.onResume()
        // Re-check when returning from Settings – if user switched to Bluetooth printer
        ensureBluetoothPermissionIfNeeded()
    }

    private fun ensureBluetoothPermissionIfNeeded() {
        if (!PrinterManager.isBluetoothPermissionRequired()) {
            // On Android 8-11 (API 26-30) Nearby devices doesn't exist → "No permission requested" is NORMAL
            return
        }
        if (PrinterManager.isBluetoothPermissionGranted()) return
        val permanentlyDenied =
            !shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)
        val sp = getSharedPreferences("perm_prefs", MODE_PRIVATE)
        val alreadyRequested = sp.getBoolean("bluetooth_requested", false)
        if (permanentlyDenied && alreadyRequested) {
            return
        }
        sp.edit().putBoolean("bluetooth_requested", true).apply()
        // Request both CONNECT and SCAN so the Nearby devices group is created reliably on some OEMs
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                bluetoothMultipleLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN,
                    ),
                )
                return
            } catch (ignored: Exception) {
            }
        }
        bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
    }

    private fun enableEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (controller != null) {
            val dark = ThemeController.isDarkNow()
            controller.isAppearanceLightNavigationBars = !dark
            controller.isAppearanceLightStatusBars = !dark
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            val v: View? = currentFocus
            if (v is EditText) {
                val outRect = Rect()
                v.getGlobalVisibleRect(outRect)
                if (!outRect.contains(event.rawX.toInt(), event.rawY.toInt())) {
                    v.clearFocus()
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.hideSoftInputFromWindow(v.windowToken, 0)
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }
}
