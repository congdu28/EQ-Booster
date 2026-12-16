package com.congdu28.eqbooster

import com.congdu28.eqbooster.data.DeviceProfileCatalog
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DeviceProfilesJsonTest {
    @Test
    fun deviceProfilesJson_isValidAndComplete() {
        val file = File("src/main/assets/device_profiles.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/device_profiles.json")
        assertTrue("device_profiles.json must exist", file.exists())

        val profiles = DeviceProfileCatalog.parseJson(file.readText())
        assertTrue("Expected at least 35 phone + headphone profiles", profiles.size >= 35)

        val uniqueIds = profiles.map { it.id }.toSet()
        assertEquals("Profile IDs must be unique", profiles.size, uniqueIds.size)

        for (profile in profiles) {
            assertEquals("Profile ${profile.id} must have 10 bands", EQ_BAND_COUNT, profile.correctionCurve.size)
            assertTrue("Profile ${profile.id} must have description", profile.description.isNotBlank())
            for (gain in profile.correctionCurve) {
                assertTrue(gain in MIN_BAND_GAIN_DB..MAX_BAND_GAIN_DB)
            }
        }
    }

    @Test
    fun boostModesAndAudioBrandTunings_haveValidTenBandCurves() {
        assertEquals(10, BoostModesCatalog.all.size)
        for (mode in BoostModesCatalog.all) {
            assertEquals(EQ_BAND_COUNT, mode.bandOffsetsDb.size)
        }

        assertEquals(14, AudioBrandTuningsCatalog.all.size)
        val uniqueBrandIds = AudioBrandTuningsCatalog.all.map { it.id }.toSet()
        assertEquals(AudioBrandTuningsCatalog.all.size, uniqueBrandIds.size)
        for (tuning in AudioBrandTuningsCatalog.all) {
            assertEquals("Brand ${tuning.id} must have 10 bands", EQ_BAND_COUNT, tuning.bandOffsetsDb.size)
        }
    }
}
