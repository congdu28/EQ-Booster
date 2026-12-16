package com.congdu28.eqbooster

import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.EqProfileSettings
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EqCurveCalculatorTest {
    @Test
    fun computeEffectiveBands_clampsAndAppliesBassShelf() {
        val device = List(EQ_BAND_COUNT) { 2f }
        val boost = listOf(12f, 12f, 0f, 0f, 0f, 0f, 0f, 0f, -15f, -15f)
        val user = listOf(5f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, -5f, 0f)

        val result = EqCurveCalculator.computeEffectiveBands(
            deviceCurve = device,
            boostOffsets = boost,
            userBands = user,
            bassStrength = 1000
        )

        assertEquals(EQ_BAND_COUNT, result.size)
        assertEquals(MAX_BAND_GAIN_DB, result[0], 0.001f)
        assertEquals(MAX_BAND_GAIN_DB, result[1], 0.001f)
        assertEquals(5.0f, result[2], 0.001f) // 2 + 0 + 0 + 3.0 bass shelf
        assertEquals(MIN_BAND_GAIN_DB, result[8], 0.001f)
    }

    @Test
    fun computeEffectivePreAmp_appliesHeadroomCapWhenLimiterEnabled() {
        val bands = List(EQ_BAND_COUNT) { 10f }
        val safePreAmp = EqCurveCalculator.computeEffectivePreAmpDb(
            userPreAmpDb = 12f,
            loudnessMb = 1000,
            deviceRecommendedPreAmp = 4f,
            effectiveBands = bands,
            limiterEnabled = true
        )
        val rawPreAmp = EqCurveCalculator.computeEffectivePreAmpDb(
            userPreAmpDb = 12f,
            loudnessMb = 1000,
            deviceRecommendedPreAmp = 4f,
            effectiveBands = bands,
            limiterEnabled = false
        )

        assertTrue(safePreAmp <= 9.05f)
        assertTrue(rawPreAmp > safePreAmp)
    }

    @Test
    fun mapTenBandsToLegacyBands_interpolatesAndClamps() {
        val tenBands = listOf(6f, 6f, 4f, 2f, 0f, 0f, 2f, 4f, 6f, 6f)
        val legacyFreqs = intArrayOf(60, 230, 910, 3600, 14000)

        val mapped = EqCurveCalculator.mapTenBandsToLegacyBands(
            tenBandGainsDb = tenBands,
            targetBandCenterFreqsHz = legacyFreqs,
            minLevelMb = (-1500).toShort(),
            maxLevelMb = 1500.toShort()
        )

        assertEquals(5, mapped.size)
        assertTrue(mapped[0] >= 550)
        assertEquals(0, mapped[2].toInt())
        assertTrue(mapped[4] >= 550)
    }

    @Test
    fun shareCode_roundTripsCleanlyAndRejectsInvalidInput() {
        val original = EqProfileSettings(
            boostModeId = "mega_bass",
            deviceProfileId = "samsung_s_series",
            preAmpDb = 2.5f,
            userBandGainsDb = listOf(3f, 2f, 1f, 0f, -1f, 0f, 1.5f, 2f, 2.5f, 1f),
            bassBoostStrength = 600,
            loudnessBoostMb = 400,
            virtualizerStrength = 250,
            limiterEnabled = true,
            limiterThresholdDb = -1.2f,
            channelBalance = -0.15f
        )

        val code = EqCurveCalculator.encodeShareCode("EDM Xe Hơi", original)
        assertTrue(code.startsWith("EQB1:"))

        val decoded = EqCurveCalculator.decodeShareCode(code)
        assertNotNull(decoded)
        assertEquals("EDM Xe Hơi", decoded!!.first)
        assertEquals("mega_bass", decoded.second.boostModeId)
        assertEquals("samsung_s_series", decoded.second.deviceProfileId)
        assertEquals(600, decoded.second.bassBoostStrength)
        assertEquals(3.0f, decoded.second.userBandGainsDb[0], 0.05f)

        assertNull(EqCurveCalculator.decodeShareCode("INVALID_CODE"))
        assertNull(EqCurveCalculator.decodeShareCode("EQB1:!!!not-base64!!!"))
    }
}
