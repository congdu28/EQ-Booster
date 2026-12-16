package com.congdu28.eqbooster

import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.EqProfileSettings
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EqCurveCalculatorTest {
    @Test
    fun computeEffectiveBands_clampsAppliesBassTrebleAndSpeakerProtection() {
        val device = List(EQ_BAND_COUNT) { 2f }
        val boost = listOf(12f, 12f, 0f, 0f, 0f, 0f, 0f, 0f, -15f, 2f)
        val user = listOf(5f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, -8f, 0f)
        val brand = listOf(0f, 0f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)

        val unguarded = EqCurveCalculator.computeEffectiveBands(
            deviceCurve = device,
            boostOffsets = boost,
            userBands = user,
            bassStrength = 1000,
            trebleStrength = 1000,
            brandTuningOffsets = brand,
            brandTuningIntensity = 0.5f,
            protectSpeakerSubSonic = false
        )

        assertEquals(EQ_BAND_COUNT, unguarded.size)
        assertEquals(MAX_BAND_GAIN_DB, unguarded[0], 0.001f)
        assertEquals(MAX_BAND_GAIN_DB, unguarded[1], 0.001f)
        assertEquals(7.0f, unguarded[2], 0.001f) // 2 + 0 + 0 + 3.0 bass + (4.0 * 0.5) brand
        assertEquals(MIN_BAND_GAIN_DB, unguarded[8], 0.001f)
        assertEquals(8.5f, unguarded[9], 0.001f) // 2 + 2 + 4.5 treble

        val speakerGuarded = EqCurveCalculator.computeEffectiveBands(
            deviceCurve = device,
            boostOffsets = boost,
            userBands = user,
            bassStrength = 1000,
            trebleStrength = 1000,
            brandTuningOffsets = brand,
            brandTuningIntensity = 0.5f,
            protectSpeakerSubSonic = true
        )
        assertEquals(3.0f, speakerGuarded[0], 0.001f)
        assertEquals(9.0f, speakerGuarded[1], 0.001f)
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

        // 10.5 - (10 * 0.55) = 5.0 dB max safe cap
        assertTrue(safePreAmp <= 5.05f)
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
    fun shareCode_roundTripsWithBrandTuningAndTrebleAndHandlesLegacyV10() {
        val original = EqProfileSettings(
            boostModeId = "mega_bass",
            deviceProfileId = "samsung_s_series",
            audioBrandTuningId = "harman_kardon",
            audioBrandTuningIntensity = 0.75f,
            manualEqEnabled = false,
            preAmpDb = 2.5f,
            userBandGainsDb = listOf(3f, 2f, 1f, 0f, -1f, 0f, 1.5f, 2f, 2.5f, 1f),
            bassBoostStrength = 600,
            trebleBoostStrength = 350,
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
        assertEquals("harman_kardon", decoded.second.audioBrandTuningId)
        assertEquals(0.75f, decoded.second.audioBrandTuningIntensity, 0.02f)
        assertFalse(decoded.second.manualEqEnabled)
        assertEquals(600, decoded.second.bassBoostStrength)
        assertEquals(350, decoded.second.trebleBoostStrength)
        assertEquals(3.0f, decoded.second.userBandGainsDb[0], 0.05f)

        // Backwards-compatibility with v1.0 share codes (no bt/bi/tr fields)
        val v10Json = """{"n":"Old","m":"balanced","d":"universal_stereo","p":1.0,"b":100,"l":0,"v":0,"lim":true,"lt":-1.0,"bal":0,"g":[0,0,0,0,0,0,0,0,0,0]}"""
        val v10Code = "EQB1:" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(v10Json.toByteArray())
        val decodedLegacy = EqCurveCalculator.decodeShareCode(v10Code)
        assertNotNull(decodedLegacy)
        assertEquals("none", decodedLegacy!!.second.audioBrandTuningId)
        assertEquals(1.0f, decodedLegacy.second.audioBrandTuningIntensity, 0.001f)
        assertEquals(0, decodedLegacy.second.trebleBoostStrength)
        assertTrue(decodedLegacy.second.manualEqEnabled)

        assertNull(EqCurveCalculator.decodeShareCode("INVALID_CODE"))
        assertNull(EqCurveCalculator.decodeShareCode("EQB1:!!!not-base64!!!"))
    }

    @Test
    fun defaultProfiles_useBoseTuningAndLimiterEnabled() {
        val defaultMap = AppSettings.defaultProfilesMap("xiaomi_flagship")
        assertTrue(defaultMap.isNotEmpty())
        defaultMap.values.forEach { profile ->
            assertEquals("bose", profile.audioBrandTuningId)
            assertEquals(1.0f, profile.audioBrandTuningIntensity, 0.001f)
            assertTrue(profile.limiterEnabled)
            assertTrue(profile.manualEqEnabled)
        }
    }

    @Test
    fun shareCode_sanitizesCorruptFloatsNamesAndRejectsOversizedPayloads() {
        val huge = "EQB1:" + "A".repeat(5000)
        assertNull(EqCurveCalculator.decodeShareCode(huge))

        val maliciousJson = """{"n":"EDM\u0007\n   Xe","m":"balanced","d":"universal_stereo","p":NaN,"lt":Infinity,"bal":-Infinity,"g":[1e309,-1e309,2.5,0,0,0,0,0,0,0]}"""
        val code = "EQB1:" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(maliciousJson.toByteArray())
        val decoded = EqCurveCalculator.decodeShareCode(code)
        assertNotNull(decoded)
        assertEquals("EDM Xe", decoded!!.first)
        assertTrue(decoded.second.preAmpDb.isFinite())
        assertTrue(decoded.second.limiterThresholdDb.isFinite())
        assertTrue(decoded.second.channelBalance.isFinite())
        decoded.second.userBandGainsDb.forEach { g ->
            assertTrue(g.isFinite())
        }
        assertEquals(2.5f, decoded.second.userBandGainsDb[2], 0.01f)
    }
}
