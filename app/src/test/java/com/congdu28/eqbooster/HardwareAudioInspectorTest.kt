package com.congdu28.eqbooster

import com.congdu28.eqbooster.audio.HardwareAudioInspector
import com.congdu28.eqbooster.model.ChipsetVendor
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
}
