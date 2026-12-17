package com.congdu28.eqbooster.audio

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import com.congdu28.eqbooster.model.OutputRoute

data class OutputRouteSnapshot(
    val route: OutputRoute,
    val deviceName: String,
    val deviceKey: String? = null
)

class OutputRouteMonitor(
    context: Context,
    private val onRouteChanged: (OutputRouteSnapshot) -> Unit
) {
    private val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var registered = false
    private var lastDispatchedSnapshot: OutputRouteSnapshot? = null

    private val pendingRouteRunnable = Runnable {
        if (!registered) return@Runnable
        dispatchIfChanged(detectCurrentOutput())
    }

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            scheduleDebouncedCheck()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            scheduleDebouncedCheck()
        }
    }

    fun start() {
        if (!registered) {
            runCatching {
                audioManager.registerAudioDeviceCallback(callback, handler)
            }
            registered = true
        }
        handler.removeCallbacks(pendingRouteRunnable)
        dispatchIfChanged(detectCurrentOutput())
    }

    fun stop() {
        registered = false
        handler.removeCallbacksAndMessages(null)
        lastDispatchedSnapshot = null
        runCatching { audioManager.unregisterAudioDeviceCallback(callback) }
    }

    private fun scheduleDebouncedCheck() {
        handler.removeCallbacks(pendingRouteRunnable)
        handler.postDelayed(pendingRouteRunnable, ROUTE_DEBOUNCE_MS)
    }

    private fun dispatchIfChanged(snapshot: OutputRouteSnapshot) {
        if (snapshot != lastDispatchedSnapshot) {
            lastDispatchedSnapshot = snapshot
            onRouteChanged(snapshot)
        }
    }

    fun detectCurrentOutput(): OutputRouteSnapshot {
        val outputs = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrNull().orEmpty()

        val bluetoothDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                it.type == AudioDeviceInfo.TYPE_HEARING_AID
        }
        if (bluetoothDevice != null) {
            val rawName = bluetoothDevice.productName?.toString()?.trim().orEmpty()
            val displayName = rawName.ifEmpty { "Thiết bị Bluetooth" }
            return OutputRouteSnapshot(
                route = OutputRoute.BLUETOOTH,
                deviceName = displayName,
                deviceKey = buildExternalDeviceKey(OutputRoute.BLUETOOTH, rawName)
            )
        }

        val usbDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        }
        if (usbDevice != null) {
            val rawName = usbDevice.productName?.toString()?.trim().orEmpty()
            val displayName = rawName.ifEmpty { "USB DAC / Tai nghe Type-C" }
            return OutputRouteSnapshot(
                route = OutputRoute.USB_AUDIO,
                deviceName = displayName,
                deviceKey = buildExternalDeviceKey(OutputRoute.USB_AUDIO, rawName)
            )
        }

        val wiredDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_LINE_ANALOG
        }
        if (wiredDevice != null) {
            return OutputRouteSnapshot(OutputRoute.WIRED_HEADSET, "Tai nghe dây 3.5mm", deviceKey = null)
        }

        return OutputRouteSnapshot(OutputRoute.SPEAKER, "Loa điện thoại", deviceKey = null)
    }

    companion object {
        private const val ROUTE_DEBOUNCE_MS = 180L
        private val GENERIC_DEVICE_NAMES = setOf(
            "thiết bị bluetooth",
            "usb dac / tai nghe type-c",
            "usb audio",
            "bluetooth",
            "usb headset"
        )

        fun buildExternalDeviceKey(route: OutputRoute, rawProductName: String?): String? {
            val prefix = when (route) {
                OutputRoute.BLUETOOTH -> "bt"
                OutputRoute.USB_AUDIO -> "usb"
                OutputRoute.SPEAKER, OutputRoute.WIRED_HEADSET -> return null
            }
            val cleaned = rawProductName?.trim().orEmpty()
            if (cleaned.isEmpty()) return null
            if (cleaned.lowercase() in GENERIC_DEVICE_NAMES) return null

            val slugBuilder = StringBuilder(cleaned.length)
            var lastWasUnderscore = false
            for (ch in cleaned.lowercase()) {
                if (ch.isLetterOrDigit()) {
                    slugBuilder.append(ch)
                    lastWasUnderscore = false
                } else if (!lastWasUnderscore && slugBuilder.isNotEmpty()) {
                    slugBuilder.append('_')
                    lastWasUnderscore = true
                }
                if (slugBuilder.length >= 48) break
            }
            val slug = slugBuilder.toString().trim('_')
            if (slug.isEmpty()) return null
            return "$prefix:$slug"
        }
    }
}
