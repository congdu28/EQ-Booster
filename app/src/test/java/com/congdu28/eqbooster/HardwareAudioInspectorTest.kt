package com.congdu28.eqbooster

import com.congdu28.eqbooster.audio.AudioHalProbe
import com.congdu28.eqbooster.audio.HardwareAudioInspector
import com.congdu28.eqbooster.model.AudioDriverFamily
import com.congdu28.eqbooster.model.ChipsetVendor
import com.congdu28.eqbooster.model.OutputRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareAudioInspectorTest {
    @Test
    fun classifyChipset_identifiesMajorAndroidSoCsWithoutFalsePositives() {
        assertEquals(
            ChipsetVendor.QUALCOMM,
            HardwareAudioInspector.classifyChipset("QTI", "SM8650", "qcom", "pineapple")
        )
        assertEquals(
            ChipsetVendor.MEDIATEK,
            HardwareAudioInspector.classifyChipset("MediaTek", "MT6989", "mt6989", "k6989")
        )
        assertEquals(
            ChipsetVendor.SAMSUNG_EXYNOS,
            HardwareAudioInspector.classifyChipset("Samsung", "s5e9945", "exynos2400", "erd")
        )
        assertEquals(
            ChipsetVendor.GOOGLE_TENSOR,
            HardwareAudioInspector.classifyChipset("Google", "Tensor G3", "zuma", "shiba")
        )
        // Generic emulator or unknown device containing "google" or "universal" without SoC code must not misclassify
        assertEquals(
            ChipsetVendor.OTHER,
            HardwareAudioInspector.classifyChipset("", "", "generic", "emu64")
        )
    }

    @Test
    fun resolveMarketingChipName_mapsSiliconCodesToReadableNames() {
        assertEquals(
            "Snapdragon 8 Gen 3 (SM8650)",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.QUALCOMM, "QTI", "SM8650", "pineapple", "", "qcom", "pineapple"
            )
        )
        assertEquals(
            "MediaTek Dimensity 9300 (MT6989)",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.MEDIATEK, "MediaTek", "MT6989", "mt6989", "", "mt6989", "k6989"
            )
        )
        assertEquals(
            "Samsung Exynos 2400",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.SAMSUNG_EXYNOS, "Samsung", "s5e9945", "s5e9945", "", "exynos2400", "erd"
            )
        )
        assertEquals(
            "Google Tensor G3",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.GOOGLE_TENSOR, "Google", "Tensor G3", "zuma", "", "zuma", "shiba"
            )
        )
    }

    @Test
    fun analyzeEffects_separatesPlaybackDspFromMicPreProcessingAndFlagsDrivers() {
        val effects = HardwareAudioInspector.analyzeEffects(
            listOf(
                Triple("Qualcomm Aqstic Equalizer", "Qualcomm Technologies Inc.", "Insert"),
                Triple("Dolby Atmos", "Dolby Laboratories", "Auxiliary"),
                Triple("OPPO OReality Audio", "OPPO Mobile", "Insert"),
                Triple("Acoustic Echo Canceler", "Qualcomm Technologies Inc.", "Pre Processing"),
                Triple("Dynamics Processing", "The Android Open Source Project", "Insert")
            )
        )

        assertEquals(5, effects.size)
        assertTrue(effects[0].isPlaybackEffect)
        assertTrue(effects[0].isVendorHardware)
        assertFalse(effects[0].isPotentialConflict)
        assertEquals("Qualcomm DSP", effects[0].vendorTag)

        assertTrue(effects[1].isPlaybackEffect)
        assertTrue(effects[1].isPotentialConflict)
        assertEquals("Dolby Atmos", effects[1].vendorTag)

        assertTrue(effects[2].isPlaybackEffect)
        assertTrue(effects[2].isPotentialConflict)
        assertEquals("OPPO OReality", effects[2].vendorTag)

        // Mic pre-processing must not be counted as playback DSP or conflict
        assertFalse(effects[3].isPlaybackEffect)
        assertFalse(effects[3].isPotentialConflict)

        assertTrue(effects[4].isPlaybackEffect)
        assertFalse(effects[4].isVendorHardware)
        assertEquals("AOSP", effects[4].vendorTag)
    }

    @Test
    fun buildChipsetDspProfile_configuresQualcommMediaTekAndHiRes() {
        val qcom = HardwareAudioInspector.buildChipsetDspProfile(
            vendor = ChipsetVendor.QUALCOMM,
            socDisplayName = "Snapdragon 8 Gen 2 (SM8550)",
            isHiResCapable = false
        )
        assertEquals(10f, qcom.preferredFrameDurationMs, 0.01f)
        assertFalse(qcom.hiResMode)

        val mtk = HardwareAudioInspector.buildChipsetDspProfile(
            vendor = ChipsetVendor.MEDIATEK,
            socDisplayName = "MediaTek Dimensity 9200",
            isHiResCapable = false
        )
        assertEquals(15f, mtk.preferredFrameDurationMs, 0.01f)

        val hiRes = HardwareAudioInspector.buildChipsetDspProfile(
            vendor = ChipsetVendor.MEDIATEK,
            socDisplayName = "MediaTek Dimensity 9200",
            isHiResCapable = true
        )
        assertTrue(hiRes.hiResMode)
        assertEquals(10f, hiRes.preferredFrameDurationMs, 0.01f)
    }

    @Test
    fun detectNewSoCsAndDriverPolicies_optimizesForBesLoudnessSamsungSmartPaAndUsbHiRes() {
        // 2025-2026 SoC mapping
        assertEquals(
            "Snapdragon 8 Elite Gen 2 (SM8850)",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.QUALCOMM, "QTI", "SM8850", "canoe", "", "qcom", "canoe"
            )
        )
        assertEquals(
            "MediaTek Dimensity 9500 (MT6993)",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.MEDIATEK, "MediaTek", "MT6993", "mt6993", "", "mt6993", "k6993"
            )
        )
        assertEquals(
            "Google Tensor G4",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.GOOGLE_TENSOR, "Google", "Tensor G4", "zumapro", "", "zumapro", "tokay"
            )
        )
        assertEquals(
            "HiSilicon Kirin 9020",
            HardwareAudioInspector.resolveMarketingChipName(
                ChipsetVendor.KIRIN, "HiSilicon", "kirin9020", "kirin9020", "", "kirin9020", ""
            )
        )

        // MediaTek BesLoudness triggers protective headroom & MBC scaling
        val mtkEffects = HardwareAudioInspector.analyzeEffects(
            listOf(
                Triple("MediaTek BesLoudness", "MediaTek Inc.", "Insert"),
                Triple("Aurisys Audio Engine", "MediaTek Inc.", "Insert")
            )
        )
        val mtkPolicy = HardwareAudioInspector.buildChipsetDspProfile(
            vendor = ChipsetVendor.MEDIATEK,
            socDisplayName = "MediaTek Dimensity 8400 (MT6899)",
            isHiResCapable = false,
            effects = mtkEffects,
            halProbe = AudioHalProbe(manufacturer = "Xiaomi", brand = "Redmi", mtkBesLoudness = true, mtkAurisys = true),
            audioLatencyMs = 18f,
            isOffloadSupported = true,
            activeRoute = OutputRoute.SPEAKER
        )
        assertTrue(mtkPolicy.hasBesLoudness)
        assertEquals(-1.5f, mtkPolicy.headroomOffsetDb, 0.01f)
        assertTrue(mtkPolicy.mbcRatioScale < 0.7f)
        assertFalse(mtkPolicy.favorFrequencyResolution)
        assertEquals(18f, mtkPolicy.preferredFrameDurationMs, 0.01f)
        assertTrue(mtkPolicy.recommendHybridForOffload)

        // Samsung SoundAlive + Cirrus SmartPA
        val samsungEffects = HardwareAudioInspector.analyzeEffects(
            listOf(
                Triple("SoundAlive", "Samsung Electronics", "Insert"),
                Triple("Cirrus CS35L41 SmartPA", "Cirrus Logic", "Insert")
            )
        )
        val samsungPolicy = HardwareAudioInspector.buildChipsetDspProfile(
            vendor = ChipsetVendor.QUALCOMM,
            socDisplayName = "Snapdragon 8 Elite (SM8750)",
            isHiResCapable = false,
            effects = samsungEffects,
            halProbe = AudioHalProbe(manufacturer = "samsung", brand = "samsung", speakerProtEnabled = true, smartPaChipHint = "Cirrus Logic SmartPA"),
            audioLatencyMs = 6f,
            isOffloadSupported = true,
            activeRoute = OutputRoute.SPEAKER
        )
        assertEquals(AudioDriverFamily.SAMSUNG_SOUNDALIVE, samsungPolicy.driverFamily)
        assertTrue(samsungPolicy.hasSmartPaHardware)
        assertEquals(-1.0f, samsungPolicy.headroomOffsetDb, 0.01f)
        assertTrue(samsungPolicy.detectedDrivers.any { it.contains("Cirrus") })

        // USB DAC Hi-Res stays ultra-clean
        val usbPolicy = HardwareAudioInspector.buildChipsetDspProfile(
            vendor = ChipsetVendor.QUALCOMM,
            socDisplayName = "Snapdragon 8 Gen 3 (SM8650)",
            isHiResCapable = true,
            effects = samsungEffects,
            halProbe = AudioHalProbe(manufacturer = "samsung", brand = "samsung"),
            audioLatencyMs = 16f,
            isOffloadSupported = false,
            activeRoute = OutputRoute.USB_AUDIO
        )
        assertEquals(10f, usbPolicy.preferredFrameDurationMs, 0.01f)
        assertEquals(0f, usbPolicy.headroomOffsetDb, 0.01f)
        assertTrue(usbPolicy.mbcRatioScale <= 0.72f)
    }
}
