package com.harmoni.pos.order.print

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbEndpoint
import android.hardware.usb.UsbInterface
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

object PrinterManager {

    interface PrintCallback {
        fun onSuccess()
        fun onError(message: String)
    }

    const val TYPE_NETWORK = "network"
    const val TYPE_BLUETOOTH = "bluetooth"
    const val TYPE_USB = "usb"

    private const val PREFS = "printer_prefs"
    private const val KEY_TYPE = "type"
    private const val KEY_ADDRESS = "address"
    private const val KEY_PORT = "port"
    private const val KEY_USB_DEVICE = "usb_device"

    private const val ACTION_USB_PERMISSION = "com.harmoni.pos.order.USB_PERMISSION"
    private const val SPP_UUID = "00001101-0000-1000-8000-00805F9B34FB"
    const val DEFAULT_NETWORK_PORT = 9100

    private val EXECUTOR: ExecutorService = Executors.newSingleThreadExecutor()
    private val MAIN = Handler(Looper.getMainLooper())

    private var context: Context? = null
    private var prefs: SharedPreferences? = null

    @JvmStatic
    fun init(appContext: Context) {
        if (context == null) {
            val app = appContext.applicationContext
            context = app
            prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    @JvmStatic
    fun getType(): String =
        prefs?.getString(KEY_TYPE, TYPE_NETWORK) ?: TYPE_NETWORK

    @JvmStatic
    fun getAddress(): String =
        prefs?.getString(KEY_ADDRESS, "") ?: ""

    @JvmStatic
    fun getPort(): Int =
        prefs?.getInt(KEY_PORT, DEFAULT_NETWORK_PORT) ?: DEFAULT_NETWORK_PORT

    @JvmStatic
    fun save(type: String, address: String, port: Int) {
        val p = prefs ?: return
        p.edit()
            .putString(KEY_TYPE, type)
            .putString(KEY_ADDRESS, address)
            .putInt(KEY_PORT, port)
            .apply()
    }

    // ------------------------------------------------------------------
    // Printing
    // ------------------------------------------------------------------

    @JvmStatic
    fun print(text: String?, callback: PrintCallback?) {
        EXECUTOR.execute {
            try {
                val data = buildBytes(text)
                send(data)
                MAIN.post {
                    callback?.onSuccess()
                }
            } catch (e: Exception) {
                MAIN.post {
                    callback?.onError(e.message ?: "")
                }
            }
        }
    }

    private fun send(data: ByteArray) {
        when (getType()) {
            TYPE_BLUETOOTH -> sendBluetooth(data)
            TYPE_USB -> sendUsb(data)
            else -> sendNetwork(data)
        }
    }

    private fun sendNetwork(data: ByteArray) {
        val address = getAddress()
        if (address.trim().isEmpty()) {
            throw Exception("Network printer address not set")
        }
        Socket().use { socket ->
            socket.connect(InetSocketAddress(address.trim(), getPort()), 5000)
            val out: OutputStream = socket.getOutputStream()
            out.write(data)
            out.flush()
        }
    }

    @JvmStatic
    fun isBluetoothPermissionRequired(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    @JvmStatic
    fun isBluetoothPermissionGranted(): Boolean {
        if (!isBluetoothPermissionRequired()) return true
        val ctx = context ?: return false
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun sendBluetooth(data: ByteArray) {
        if (!isBluetoothPermissionGranted()) {
            throw Exception(
                "Bluetooth permission not granted – please grant BLUETOOTH_CONNECT in App Settings > Permissions",
            )
        }
        val mac = getAddress()
        if (mac.trim().isEmpty()) {
            throw Exception(
                "Bluetooth printer not selected – open Settings → Bluetooth Devices and select a paired printer (MAC like 00:11:22:AA:BB:CC)",
            )
        }
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: throw Exception("Bluetooth not supported on this device")
        if (!adapter.isEnabled) {
            throw Exception("Bluetooth is OFF – please enable Bluetooth in Android Settings → Bluetooth")
        }
        val device = adapter.getRemoteDevice(mac.trim())
        val holder = openSocket(device)
        try {
            holder.socket.outputStream.write(data)
            holder.socket.outputStream.flush()
        } finally {
            holder.close()
        }
    }

    private class BluetoothSocketHolder(val socket: BluetoothSocket) : AutoCloseable {
        override fun close() {
            try {
                socket.close()
            } catch (ignored: Exception) {
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun openSocket(device: BluetoothDevice): BluetoothSocketHolder {
        val socket = device.createRfcommSocketToServiceRecord(UUID.fromString(SPP_UUID))
        socket.connect()
        return BluetoothSocketHolder(socket)
    }

    private fun sendUsb(data: ByteArray) {
        val usbManager = context?.getSystemService(Context.USB_SERVICE) as? UsbManager
            ?: throw Exception("USB not supported")
        val device = getConfiguredUsbDevice() ?: throw Exception("USB printer not found")
        if (!usbManager.hasPermission(device)) {
            throw Exception("USB permission not granted")
        }
        val connection = usbManager.openDevice(device) ?: throw Exception("Cannot open USB device")
        try {
            val printerInterface = findPrinterInterface(device)
            if (printerInterface == null || !connection.claimInterface(printerInterface, true)) {
                throw Exception("Cannot claim USB printer interface")
            }
            val outEndpoint = findBulkOut(printerInterface)
                ?: throw Exception("No USB output endpoint found")
            var written = 0
            while (written < data.size) {
                val n = connection.bulkTransfer(
                    outEndpoint,
                    data,
                    written,
                    data.size - written,
                    10000,
                )
                if (n < 0) {
                    throw Exception("USB write failed")
                }
                written += n
            }
            connection.releaseInterface(printerInterface)
        } finally {
            connection.close()
        }
    }

    // ------------------------------------------------------------------
    // USB helpers
    // ------------------------------------------------------------------

    @JvmStatic
    fun getUsbPrinterDevices(): List<UsbDevice> {
        val result = ArrayList<UsbDevice>()
        val usbManager = context?.getSystemService(Context.USB_SERVICE) as? UsbManager
            ?: return result
        val devices = usbManager.deviceList
        for (device in devices.values) {
            if (findPrinterInterface(device) != null) {
                result.add(device)
            }
        }
        return result
    }

    @JvmStatic
    fun usbDeviceDescription(device: UsbDevice): String = device.deviceName

    @JvmStatic
    fun requestUsbPermission(
        activity: Activity,
        device: UsbDevice?,
        onGranted: Runnable?,
        onDenied: Runnable?,
    ) {
        val usbManager = context?.getSystemService(Context.USB_SERVICE) as? UsbManager
        val ctx = context
        if (usbManager == null || device == null || ctx == null) {
            onDenied?.run()
            return
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                val granted =
                    intent?.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false) ?: false
                activity.unregisterReceiver(this)
                if (granted) onGranted?.run() else onDenied?.run()
            }
        }
        val filter = IntentFilter(ACTION_USB_PERMISSION)
        ContextCompat.registerReceiver(
            activity,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val permissionIntent = Intent(ACTION_USB_PERMISSION)
            .setPackage(ctx.packageName)
        val pendingIntent = PendingIntent.getBroadcast(
            ctx,
            0,
            permissionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        usbManager.requestPermission(device, pendingIntent)
    }

    @JvmStatic
    fun saveUsbDevice(deviceName: String) {
        val p = prefs ?: return
        p.edit().putString(KEY_USB_DEVICE, deviceName).apply()
    }

    private fun getConfiguredUsbDevice(): UsbDevice? {
        val deviceName = prefs?.getString(KEY_USB_DEVICE, "") ?: ""
        if (deviceName.isEmpty()) return null
        val usbManager = context?.getSystemService(Context.USB_SERVICE) as? UsbManager ?: return null
        return usbManager.deviceList[deviceName]
    }

    private fun findPrinterInterface(device: UsbDevice): UsbInterface? {
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            if (iface.interfaceClass == UsbConstants.USB_CLASS_PRINTER) {
                return iface
            }
        }
        return null
    }

    private fun findBulkOut(iface: UsbInterface): UsbEndpoint? {
        for (i in 0 until iface.endpointCount) {
            val endpoint = iface.getEndpoint(i)
            if (endpoint.type == UsbConstants.USB_ENDPOINT_XFER_BULK &&
                endpoint.direction == UsbConstants.USB_DIR_OUT
            ) {
                return endpoint
            }
        }
        return null
    }

    // ------------------------------------------------------------------
    // Bluetooth helpers
    // ------------------------------------------------------------------

    @SuppressLint("MissingPermission")
    @JvmStatic
    fun getBondedBluetoothDevices(): List<BluetoothDevice> {
        val result = ArrayList<BluetoothDevice>()
        if (!isBluetoothPermissionGranted()) {
            return result
        }
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: return result
        val bonded = adapter.bondedDevices
        if (bonded != null) {
            result.addAll(bonded)
        }
        return result
    }

    // ------------------------------------------------------------------
    // ESC/POS bytes
    // ------------------------------------------------------------------

    @JvmStatic
    fun buildBytes(text: String?): ByteArray {
        val init = byteArrayOf(0x1B, 0x40)
        val textBytes = text?.toByteArray() ?: ByteArray(0)
        val feed = byteArrayOf(0x1B, 0x64, 0x04)
        val cut = byteArrayOf(0x1D, 0x56, 0x42)
        val result = ByteArray(init.size + textBytes.size + feed.size + cut.size)
        System.arraycopy(init, 0, result, 0, init.size)
        System.arraycopy(textBytes, 0, result, init.size, textBytes.size)
        val offset = init.size + textBytes.size
        System.arraycopy(feed, 0, result, offset, feed.size)
        System.arraycopy(cut, 0, result, offset + feed.size, cut.size)
        return result
    }
}
