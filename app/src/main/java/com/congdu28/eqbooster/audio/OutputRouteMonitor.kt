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
    val deviceName: String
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
            val name = bluetoothDevice.productName?.toString()?.trim().orEmpty()
                .ifEmpty { "Thiết bị Bluetooth" }
            return OutputRouteSnapshot(OutputRoute.BLUETOOTH, name)
        }

        val usbDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
        }
        if (usbDevice != null) {
            val name = usbDevice.productName?.toString()?.trim().orEmpty()
                .ifEmpty { "USB DAC / Tai nghe Type-C" }
            return OutputRouteSnapshot(OutputRoute.USB_AUDIO, name)
        }

        val wiredDevice = outputs.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_LINE_ANALOG
        }
        if (wiredDevice != null) {
            return OutputRouteSnapshot(OutputRoute.WIRED_HEADSET, "Tai nghe dây 3.5mm")
        }

        return OutputRouteSnapshot(OutputRoute.SPEAKER, "Loa điện thoại")
    }

    companion object {
        private const val ROUTE_DEBOUNCE_MS = 180L
    }
}
