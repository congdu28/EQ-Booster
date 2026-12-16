package com.congdu28.eqbooster

import com.congdu28.eqbooster.audio.HardwareAudioInspector
import com.congdu28.eqbooster.model.ChipsetVendor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareAudioInspectorTest {
    @Test
    fun classifyChipset_identifiesMajorAndroidSoCs() {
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
        assertEquals(
            ChipsetVendor.OTHER,
            HardwareAudioInspector.classifyChipset("", "", "generic", "emu64")
        )
    }

    @Test
    fun analyzeEffects_flagsVendorDspAndPotentialSuiteConflicts() {
        val effects = HardwareAudioInspector.analyzeEffects(
            listOf(
                Triple("Qualcomm Equalizer", "Qualcomm Technologies Inc.", "Insert"),
                Triple("Dolby Atmos", "Dolby Laboratories", "Auxiliary"),
                Triple("Dynamics Processing", "The Android Open Source Project", "Insert")
            )
        )

        assertEquals(3, effects.size)
        assertTrue(effects[0].isVendorHardware)
        assertFalse(effects[0].isPotentialConflict)
        assertEquals("Qualcomm DSP", effects[0].vendorTag)

        assertTrue(effects[1].isVendorHardware)
        assertTrue(effects[1].isPotentialConflict)
        assertEquals("Dolby Atmos", effects[1].vendorTag)

        assertFalse(effects[2].isVendorHardware)
        assertFalse(effects[2].isPotentialConflict)
        assertEquals("AOSP", effects[2].vendorTag)
    }

    @Test
    fun buildChipsetDspProfile_configuresQualcommMediaTekAndHiRes() {
        val qcom = HardwareAudioInspector.buildChipsetDspProfile(
            vendor = ChipsetVendor.QUALCOMM,
            socDisplayName = "QTI SM8550",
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
