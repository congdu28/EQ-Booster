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

    @Test
    fun resolvesExactMarketingNamesForModelCodesAndSysprops() {
        val profiles = loadCatalog()
        val xiaomi17Ultra = DeviceDetector.detectBestProfile(
            manufacturer = "Xiaomi",
            brand = "Xiaomi",
            model = "2512BPNDAC",
            device = "nezha",
            profiles = profiles
        )
        assertEquals("Xiaomi 17 Ultra", xiaomi17Ultra.displayName)
        assertEquals("xiaomi_flagship", xiaomi17Ultra.matchedProfile.id)
        assertTrue(xiaomi17Ultra.isExactMatch)

        val galaxyS24Ultra = DeviceDetector.detectBestProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-S928B",
            device = "e3q",
            profiles = profiles
        )
        assertEquals("Samsung Galaxy S24 Ultra", galaxyS24Ultra.displayName)
        assertEquals("samsung_s_series", galaxyS24Ultra.matchedProfile.id)

        val futureXiaomi = DeviceDetector.detectBestProfile(
            manufacturer = "Xiaomi",
            brand = "Xiaomi",
            model = "2612BPNXXX",
            device = "future",
            profiles = profiles,
            marketNameProp = "Xiaomi 18 Ultra"
        )
        assertEquals("Xiaomi 18 Ultra", futureXiaomi.displayName)
    }

    @Test
    fun avoidsShortPrefixCollisionsAndDetectsNewOemBrandsAndBluetoothAutoEq() {
        val profiles = loadCatalog()

        // Redmi Note 14 model code starts with "241" — must match redmi_note_series, NOT xiaomi_flagship
        val redmiNote14 = DeviceDetector.detectBestProfile(
            manufacturer = "Xiaomi",
            brand = "Redmi",
            model = "24117RN76G",
            device = "tanzanite",
            profiles = profiles
        )
        assertEquals("redmi_note_series", redmiNote14.matchedProfile.id)

        // OPPO A58 CPH2577 must match oppo_a_series or not falsely match oppo_find_series via "cph2"
        val oppoA58 = DeviceDetector.detectBestProfile(
            manufacturer = "OPPO",
            brand = "OPPO",
            model = "CPH2577",
            device = "OP574DL1",
            profiles = profiles,
            marketNameProp = "OPPO A58"
        )
        assertEquals("oppo_a_series", oppoA58.matchedProfile.id)

        // New brands: Nothing, Motorola, RedMagic, Tecno
        assertEquals(
            "nothing_phone_series",
            DeviceDetector.detectBestProfile("Nothing", "Nothing", "A065", "Pong", profiles).matchedProfile.id
        )
        assertEquals(
            "motorola_edge_g",
            DeviceDetector.detectBestProfile("motorola", "motorola", "XT2401-1", "eqs", profiles).matchedProfile.id
        )
        assertEquals(
            "nubia_redmagic",
            DeviceDetector.detectBestProfile("nubia", "nubia", "NX789J", "NX789J", profiles).matchedProfile.id
        )
        assertEquals(
            "transsion_mono",
            DeviceDetector.detectBestProfile("TECNO", "TECNO", "TECNO Spark 20", "KJ5", profiles).matchedProfile.id
        )

        // Bluetooth / USB AutoEQ automatic matching
        assertEquals(
            "hp_airpods_pro2",
            DeviceDetector.matchHeadphoneAutoEqProfile("AirPods Pro (2nd Gen)", profiles)?.id
        )
        assertEquals(
            "hp_sony_xm5",
            DeviceDetector.matchHeadphoneAutoEqProfile("WH-1000XM5", profiles)?.id
        )
        assertEquals(
            "hp_galaxy_buds_pro",
            DeviceDetector.matchHeadphoneAutoEqProfile("Galaxy Buds2 Pro", profiles)?.id
        )
        assertEquals(
            "hp_chifi_iem",
            DeviceDetector.matchHeadphoneAutoEqProfile("FiiO KA11 USB DAC", profiles)?.id
        )
    }
}
