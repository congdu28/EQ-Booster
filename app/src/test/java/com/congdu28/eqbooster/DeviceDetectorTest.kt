package com.congdu28.eqbooster

import com.congdu28.eqbooster.data.DeviceDetector
import com.congdu28.eqbooster.data.DeviceProfileCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DeviceDetectorTest {
    private fun loadCatalog() = DeviceProfileCatalog.parseJson(
        (File("src/main/assets/device_profiles.json").takeIf { it.exists() }
            ?: File("app/src/main/assets/device_profiles.json")).readText()
    )

    @Test
    fun detectsSamsungGalaxyA() {
        val profiles = loadCatalog()
        val info = DeviceDetector.detectBestProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-A546E",
            device = "a54x",
            profiles = profiles
        )
        assertEquals("samsung_a_series", info.matchedProfile.id)
        assertTrue(info.isExactMatch)
    }

    @Test
    fun detectsRedmiNoteAndPoco() {
        val profiles = loadCatalog()
        val redmi = DeviceDetector.detectBestProfile(
            manufacturer = "Xiaomi",
            brand = "Redmi",
            model = "Redmi Note 13 Pro",
            device = "emerald",
            profiles = profiles
        )
        assertEquals("redmi_note_series", redmi.matchedProfile.id)

        val poco = DeviceDetector.detectBestProfile(
            manufacturer = "Xiaomi",
            brand = "POCO",
            model = "POCO X6 Pro",
            device = "duchamp",
            profiles = profiles
        )
        assertEquals("poco_gaming_series", poco.matchedProfile.id)
    }

    @Test
    fun detectsOppoAndSonyAndFallsBackSafelyForUnknown() {
        val profiles = loadCatalog()
        val oppo = DeviceDetector.detectBestProfile(
            manufacturer = "OPPO",
            brand = "OPPO",
            model = "OPPO Reno11 F 5G",
            device = "cph2603",
            profiles = profiles
        )
        assertEquals("oppo_reno_series", oppo.matchedProfile.id)

        val sony = DeviceDetector.detectBestProfile(
            manufacturer = "Sony",
            brand = "Sony",
            model = "XQ-DQ72",
            device = "pdx234",
            profiles = profiles
        )
        assertEquals("sony_xperia", sony.matchedProfile.id)

        val unknown = DeviceDetector.detectBestProfile(
            manufacturer = "Acme",
            brand = "Acme",
            model = "Phone X",
            device = "acme1",
            profiles = profiles
        )
        assertEquals("universal_stereo", unknown.matchedProfile.id)
    }

    @Test
    fun brandIsolationGate_preventsCrossBrandFalseMatches() {
        val profiles = loadCatalog()
        // SM-A346E contains "a3" which is an OPPO A3 keyword, must still match Samsung A Series
        val samsungA34 = DeviceDetector.detectBestProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-A346E",
            device = "a34x",
            profiles = profiles
        )
        assertEquals("samsung_a_series", samsungA34.matchedProfile.id)

        // Realme Neo model must stay within Realme brand instead of matching iQOO Neo
        val realmeNeo = DeviceDetector.detectBestProfile(
            manufacturer = "realme",
            brand = "realme",
            model = "RMX3370 Neo 3",
            device = "RE54E4L1",
            profiles = profiles
        )
        assertEquals("realme", realmeNeo.matchedProfile.brandId)
    }
}
