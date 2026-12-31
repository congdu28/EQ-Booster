package com.congdu28.eqbooster.data

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.runtime.Immutable
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.SpeakerType

@Immutable
data class DetectedDeviceInfo(
    val displayName: String,
    val manufacturer: String,
    val model: String,
    val matchedProfile: DeviceProfile,
    val isExactMatch: Boolean
)

object DeviceDetector {
    private val MARKET_NAME_SYSPROPS = listOf(
        "ro.product.marketname",
        "ro.product.odm.marketname",
        "ro.product.vendor.marketname",
        "ro.vendor.oplus.market.name",
        "ro.oppo.market.name",
        "ro.vivo.market.name",
        "ro.product.vivo.market.name",
        "ro.config.marketing_name",
        "ro.product.system.marketname"
    )

    // Sorted longest-prefix-first at lookup time so specific suffixes win over prefixes
    private val MODEL_MARKETING_NAMES: List<Pair<String, String>> = listOf(
        // Xiaomi Flagship 13 / 14 / 15 / 17
        "2512BPNDA" to "Xiaomi 17 Ultra",
        "25098PN5A" to "Xiaomi 17",
        "2509FPN0B" to "Xiaomi 17 Pro",
        "2509AFPN0" to "Xiaomi 17 Pro Max",
        "25010PN30" to "Xiaomi 15 Ultra",
        "24101PNB7" to "Xiaomi 15 Pro",
        "24129PN74" to "Xiaomi 15",
        "24030PN60" to "Xiaomi 14 Ultra",
        "23116PN5B" to "Xiaomi 14 Pro",
        "23127PN0C" to "Xiaomi 14",
        "23127PN0G" to "Xiaomi 14",
        "2407FPN8E" to "Xiaomi 14T Pro",
        "2406APNFA" to "Xiaomi 14T",
        "2304FPN6D" to "Xiaomi 13 Ultra",
        "2210132" to "Xiaomi 13 Pro",
        "2211133" to "Xiaomi 13",
        "23078PND5" to "Xiaomi 13T Pro",
        "2306EPN60" to "Xiaomi 13T",
        "2203121" to "Xiaomi 12S Ultra",
        "2201122" to "Xiaomi 12 Pro",
        "2201123" to "Xiaomi 12",

        // Redmi K / Note & POCO
        "24117RK2CC" to "Redmi K80 Pro",
        "24117RK2CG" to "POCO F7 Ultra",
        "24122RKC7" to "Redmi K80",
        "24102PCE0" to "POCO F7 Pro",
        "23117RK66" to "Redmi K70 Pro",
        "23113RKC6C" to "Redmi K70",
        "23113RKC6G" to "POCO F6 Pro",
        "24069PC21" to "POCO F6",
        "2311DRK48" to "POCO X6 Pro",
        "2412DPC0A" to "POCO X7 Pro",
        "24090RA29" to "Redmi Note 14 Pro+",
        "24094RAD4" to "Redmi Note 14 Pro",
        "24117RN76" to "Redmi Note 14",
        "23090RA98" to "Redmi Note 13 Pro+",
        "2312DRA50" to "Redmi Note 13 Pro",
        "23129RAA4" to "Redmi Note 13",
        "22101316" to "Redmi Note 12 Pro",

        // Samsung Galaxy S / Z / A
        "SM-S938" to "Samsung Galaxy S25 Ultra",
        "SM-S936" to "Samsung Galaxy S25+",
        "SM-S931" to "Samsung Galaxy S25",
        "SM-S928" to "Samsung Galaxy S24 Ultra",
        "SM-S926" to "Samsung Galaxy S24+",
        "SM-S921" to "Samsung Galaxy S24",
        "SM-S721" to "Samsung Galaxy S24 FE",
        "SM-S918" to "Samsung Galaxy S23 Ultra",
        "SM-S916" to "Samsung Galaxy S23+",
        "SM-S911" to "Samsung Galaxy S23",
        "SM-S711" to "Samsung Galaxy S23 FE",
        "SM-S908" to "Samsung Galaxy S22 Ultra",
        "SM-S906" to "Samsung Galaxy S22+",
        "SM-S901" to "Samsung Galaxy S22",
        "SM-F956" to "Samsung Galaxy Z Fold6",
        "SM-F741" to "Samsung Galaxy Z Flip6",
        "SM-F946" to "Samsung Galaxy Z Fold5",
        "SM-F731" to "Samsung Galaxy Z Flip5",
        "SM-A556" to "Samsung Galaxy A55 5G",
        "SM-A546" to "Samsung Galaxy A54 5G",
        "SM-A356" to "Samsung Galaxy A35 5G",
        "SM-A346" to "Samsung Galaxy A34 5G",
        "SM-A256" to "Samsung Galaxy A25 5G",
        "SM-A156" to "Samsung Galaxy A15 5G",
        "SM-A155" to "Samsung Galaxy A15",

        // OPPO / OnePlus
        "PKB110" to "OPPO Find X8 Pro",
        "CPH2651" to "OPPO Find X8 Pro",
        "PKC110" to "OPPO Find X8",
        "CPH2659" to "OPPO Find X8",
        "PHY110" to "OPPO Find X7 Ultra",
        "PHZ110" to "OPPO Find X7",
        "CPH2603" to "OPPO Reno11 F 5G",
        "CPH2625" to "OPPO Reno12 5G",
        "CPH2629" to "OPPO Reno12 Pro 5G",
        "PJZ110" to "OnePlus 13",
        "CPH2653" to "OnePlus 13",
        "CPH2655" to "OnePlus 13",
        "PJD110" to "OnePlus 12",
        "CPH2573" to "OnePlus 12",
        "CPH2581" to "OnePlus 12",
        "CPH2583" to "OnePlus 12",
        "PHB110" to "OnePlus 11",
        "CPH2449" to "OnePlus 11",

        // Vivo / iQOO
        "V2415" to "Vivo X200 Pro",
        "V2405A" to "Vivo X200 Pro",
        "V2366" to "Vivo X100 Ultra",
        "V2324" to "Vivo X100 Pro",
        "V2309" to "Vivo X100 Pro",
        "V2308" to "Vivo X100",

        // HONOR / Sony / ASUS / Nothing / Motorola / Nubia
        "PTP-AN10" to "HONOR Magic7 Pro",
        "PTP-N49" to "HONOR Magic7 Pro",
        "BVL-AN16" to "HONOR Magic6 Pro",
        "BVL-N49" to "HONOR Magic6 Pro",
        "XQ-EC54" to "Sony Xperia 1 VI",
        "XQ-EC72" to "Sony Xperia 1 VI",
        "XQ-DQ54" to "Sony Xperia 1 V",
        "XQ-DQ72" to "Sony Xperia 1 V",
        "AI2501" to "ASUS ROG Phone 9",
        "AI2401" to "ASUS ROG Phone 8",
        "A065" to "Nothing Phone (2)",
        "A142" to "Nothing Phone (2a)",
        "A015" to "CMF Phone 1",
        "NX789J" to "RedMagic 10 Pro",
        "NX769J" to "RedMagic 9 Pro"
    ).sortedByDescending { it.first.length }

    fun matchHeadphoneAutoEqProfile(
        deviceDisplayName: String,
        profiles: List<DeviceProfile>
    ): DeviceProfile? {
        val hay = deviceDisplayName.trim().lowercase()
        if (hay.isEmpty()) return null

        var bestProfile: DeviceProfile? = null
        var bestLen = 0
        for (profile in profiles) {
            if (profile.speakerType != SpeakerType.HEADPHONE) continue
            for (kw in profile.matchKeywords) {
                val cleanKw = kw.trim().lowercase()
                if (cleanKw.isNotEmpty() && hay.contains(cleanKw) && cleanKw.length > bestLen) {
                    bestLen = cleanKw.length
                    bestProfile = profile
                }
            }
        }
        return bestProfile
    }

    fun detectCurrentDevice(profiles: List<DeviceProfile>): DetectedDeviceInfo {
        val marketNameProp = MARKET_NAME_SYSPROPS.firstNotNullOfOrNull { key ->
            readSystemProperty(key).takeIf { it.isNotBlank() }
        }.orEmpty()

        return detectBestProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            profiles = profiles,
            marketNameProp = marketNameProp
        )
    }

    fun detectBestProfile(
        manufacturer: String,
        brand: String,
        model: String,
        device: String,
        profiles: List<DeviceProfile>,
        marketNameProp: String = ""
    ): DetectedDeviceInfo {
        val mfgClean = manufacturer.trim()
        val modelClean = model.trim()
        val displayName = resolveMarketingName(
            manufacturer = mfgClean,
            brand = brand.trim(),
            model = modelClean,
            device = device.trim(),
            marketNameProp = marketNameProp.trim()
        )

        val haystack = "$manufacturer $brand $model $device $displayName".lowercase()
        val brandHint = detectBrandId(haystack)

        var bestProfile: DeviceProfile? = null
        var bestScore = 0

        for (profile in profiles) {
            if (profile.speakerType == SpeakerType.SIGNATURE || profile.speakerType == SpeakerType.HEADPHONE) continue
            // Brand Isolation Gate: prevent cross-brand keyword false positives (e.g. Samsung SM-A346E matching OPPO "a3")
            if (brandHint != null && profile.brandId != brandHint && profile.brandId != "universal") continue

            var score = 0
            if (brandHint != null && profile.brandId == brandHint) {
                score += 20
            }

            var longestKeywordMatch = 0
            for (kw in profile.matchKeywords) {
                if (kw.isNotBlank() && haystack.contains(kw)) {
                    longestKeywordMatch = maxOf(longestKeywordMatch, kw.length)
                }
            }
            if (longestKeywordMatch > 0) {
                score += 50 + longestKeywordMatch
            }

            if (score > bestScore) {
                bestScore = score
                bestProfile = profile
            }
        }

        val isExactMatch = bestScore >= 50
        val resolved = bestProfile
            ?: profiles.firstOrNull { brandHint != null && it.brandId == brandHint }
            ?: profiles.firstOrNull { it.id == "universal_stereo" }
            ?: profiles.first()

        return DetectedDeviceInfo(
            displayName = displayName,
            manufacturer = mfgClean,
            model = modelClean,
            matchedProfile = resolved,
            isExactMatch = isExactMatch
        )
    }

    internal fun resolveMarketingName(
        manufacturer: String,
        brand: String,
        model: String,
        device: String,
        marketNameProp: String
    ): String {
        val modelUpper = model.uppercase()
        val matchedFromDict = MODEL_MARKETING_NAMES.firstOrNull { (prefix, _) ->
            modelUpper == prefix || modelUpper.startsWith(prefix) || modelUpper.contains(prefix)
        }?.second
        if (matchedFromDict != null) {
            return matchedFromDict
        }

        val prettyBrand = formatBrandPrefix(manufacturer, brand)
        if (marketNameProp.isNotBlank() && !marketNameProp.equals(model, ignoreCase = true)) {
            return combineBrandAndModel(prettyBrand, marketNameProp)
        }

        val fallback = combineBrandAndModel(prettyBrand, model)
        return fallback.ifBlank { device.ifBlank { "Android Device" } }
    }

    private fun formatBrandPrefix(manufacturer: String, brand: String): String {
        val candidate = when {
            brand.equals("Redmi", ignoreCase = true) -> "Redmi"
            brand.equals("POCO", ignoreCase = true) -> "POCO"
            brand.equals("iQOO", ignoreCase = true) -> "iQOO"
            manufacturer.isNotBlank() -> manufacturer
            else -> brand
        }.trim()

        return when (candidate.lowercase()) {
            "xiaomi" -> "Xiaomi"
            "samsung" -> "Samsung"
            "oppo" -> "OPPO"
            "vivo" -> "Vivo"
            "realme" -> "Realme"
            "honor" -> "HONOR"
            "huawei" -> "Huawei"
            "oneplus" -> "OnePlus"
            "google" -> "Google"
            "sony" -> "Sony"
            "asus" -> "ASUS"
            "nothing" -> "Nothing"
            "motorola" -> "Motorola"
            "nubia" -> "Nubia"
            "tecno" -> "Tecno"
            "infinix" -> "Infinix"
            "itel" -> "itel"
            else -> candidate.replaceFirstChar { it.uppercase() }
        }
    }

    private fun combineBrandAndModel(brandPrefix: String, modelName: String): String {
        val cleanModel = modelName.trim()
        if (brandPrefix.isBlank()) return cleanModel
        if (cleanModel.isBlank()) return brandPrefix

        val modelLower = cleanModel.lowercase()
        val brandLower = brandPrefix.lowercase()
        val hasBrandAlready = modelLower.startsWith(brandLower) ||
            modelLower.startsWith("redmi") ||
            modelLower.startsWith("poco") ||
            modelLower.startsWith("galaxy") && brandLower == "samsung" && modelLower.startsWith("samsung") ||
            modelLower.startsWith("iqoo") ||
            modelLower.startsWith("pixel") && brandLower == "google" && modelLower.startsWith("google") ||
            modelLower.startsWith("xperia") && brandLower == "sony" && modelLower.startsWith("sony")

        return if (hasBrandAlready) {
            cleanModel
        } else {
            "$brandPrefix $cleanModel"
        }
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String {
        return runCatching {
            val spClass = Class.forName("android.os.SystemProperties")
            val getMethod = spClass.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String).orEmpty().trim()
        }.getOrDefault("")
    }

    private fun detectBrandId(haystack: String): String? {
        return when {
            haystack.contains("samsung") -> "samsung"
            haystack.contains("xiaomi") || haystack.contains("redmi") || haystack.contains("poco") -> "xiaomi"
            haystack.contains("oppo") -> "oppo"
            haystack.contains("vivo") || haystack.contains("iqoo") -> "vivo"
            haystack.contains("realme") -> "realme"
            haystack.contains("honor") || haystack.contains("huawei") -> "honor"
            haystack.contains("sony") || haystack.contains("xperia") -> "sony"
            haystack.contains("nothing") || haystack.contains("cmf") -> "nothing"
            haystack.contains("motorola") || haystack.contains("moto ") -> "motorola"
            haystack.contains("nubia") || haystack.contains("redmagic") -> "nubia"
            haystack.contains("tecno") || haystack.contains("infinix") || haystack.contains("itel") -> "transsion"
            haystack.contains("google") || haystack.contains("pixel") ||
                haystack.contains("oneplus") || haystack.contains("asus") ||
                haystack.contains("rog") -> "google_oneplus"
            else -> null
        }
    }
}
