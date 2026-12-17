package com.congdu28.eqbooster

import com.congdu28.eqbooster.audio.OutputRouteMonitor
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.EqProfileSettings
import com.congdu28.eqbooster.model.OutputRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutputRouteAndProfileTest {
    @Test
    fun buildExternalDeviceKey_normalizesBluetoothAndUsbNames_andIgnoresGeneric() {
        assertEquals(
            "bt:airpods_pro_2nd_gen",
            OutputRouteMonitor.buildExternalDeviceKey(OutputRoute.BLUETOOTH, "AirPods Pro (2nd Gen)")
        )
        assertEquals(
            "usb:fiio_ka11_usb_audio",
            OutputRouteMonitor.buildExternalDeviceKey(OutputRoute.USB_AUDIO, "FiiO KA11 USB Audio")
        )
        assertNull(OutputRouteMonitor.buildExternalDeviceKey(OutputRoute.SPEAKER, "Xiaomi Speaker"))
        assertNull(OutputRouteMonitor.buildExternalDeviceKey(OutputRoute.WIRED_HEADSET, "Headset"))
        assertNull(OutputRouteMonitor.buildExternalDeviceKey(OutputRoute.BLUETOOTH, "Thiết bị Bluetooth"))
        assertNull(OutputRouteMonitor.buildExternalDeviceKey(OutputRoute.BLUETOOTH, "   "))
    }

    @Test
    fun appSettings_resolvesPerDeviceProfiles_withSafeFallbacksAndDefaults() {
        val btFallback = EqProfileSettings(audioBrandTuningId = "bose", preAmpDb = 0.5f)
        val airpodsProfile = EqProfileSettings(audioBrandTuningId = "harman_kardon", preAmpDb = 2.0f, mbcEnabled = false)
        val speakerProfile = EqProfileSettings(audioBrandTuningId = "jbl", preAmpDb = 1.5f)

        val settings = AppSettings(
            autoSwitchByOutput = true,
            activeOutputRoute = OutputRoute.BLUETOOTH,
            activeDeviceKey = "bt:airpods_pro",
            profilesByOutput = mapOf(
                OutputRoute.SPEAKER to speakerProfile,
                OutputRoute.BLUETOOTH to btFallback
            ),
            profilesByDeviceKey = mapOf(
                "bt:airpods_pro" to airpodsProfile
            )
        )

        assertTrue(EqProfileSettings().mbcEnabled)
        assertTrue(AppSettings().smartIdleEnabled)
        assertTrue(settings.hasSavedProfileForActiveDevice())
        assertEquals("harman_kardon", settings.currentProfile().audioBrandTuningId)
        assertEquals(2.0f, settings.currentProfile().preAmpDb, 0.001f)
        assertFalse(settings.currentProfile().mbcEnabled)

        val otherBt = settings.copy(activeDeviceKey = "bt:jbl_flip_6")
        assertFalse(otherBt.hasSavedProfileForActiveDevice())
        assertEquals("bose", otherBt.currentProfile().audioBrandTuningId)

        val manualUnified = settings.copy(autoSwitchByOutput = false)
        assertFalse(manualUnified.hasSavedProfileForActiveDevice())
        assertEquals("jbl", manualUnified.currentProfile().audioBrandTuningId)
    }
}
