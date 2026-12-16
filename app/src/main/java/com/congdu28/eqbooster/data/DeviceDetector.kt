package com.congdu28.eqbooster.data

import android.os.Build
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.SpeakerType

data class DetectedDeviceInfo(
    val displayName: String,
    val manufacturer: String,
    val model: String,
    val matchedProfile: DeviceProfile,
    val isExactMatch: Boolean
)

object DeviceDetector {
    fun detectCurrentDevice(profiles: List<DeviceProfile>): DetectedDeviceInfo {
        return detectBestProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            profiles = profiles
        )
    }

    fun detectBestProfile(
        manufacturer: String,
        brand: String,
        model: String,
        device: String,
        profiles: List<DeviceProfile>
    ): DetectedDeviceInfo {
        val mfgClean = manufacturer.trim()
        val modelClean = model.trim()
        val displayName = buildString {
            if (mfgClean.isNotEmpty()) {
                append(mfgClean.replaceFirstChar { it.uppercase() })
                if (!modelClean.lowercase().startsWith(mfgClean.lowercase())) {
                    append(' ')
                }
            }
            if (!modelClean.lowercase().startsWith(mfgClean.lowercase()) || mfgClean.isEmpty()) {
                append(modelClean)
            } else if (modelClean.length > mfgClean.length) {
                append(modelClean.substring(mfgClean.length).trim())
            }
        }.trim().ifEmpty { "Android Device" }

        val haystack = "$manufacturer $brand $model $device".lowercase()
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

    private fun detectBrandId(haystack: String): String? {
        return when {
            haystack.contains("samsung") -> "samsung"
            haystack.contains("xiaomi") || haystack.contains("redmi") || haystack.contains("poco") -> "xiaomi"
            haystack.contains("oppo") -> "oppo"
            haystack.contains("vivo") || haystack.contains("iqoo") -> "vivo"
            haystack.contains("realme") -> "realme"
            haystack.contains("honor") || haystack.contains("huawei") -> "honor"
            haystack.contains("sony") || haystack.contains("xperia") -> "sony"
            haystack.contains("google") || haystack.contains("pixel") ||
                haystack.contains("oneplus") || haystack.contains("asus") ||
                haystack.contains("rog") || haystack.contains("nothing") ||
                haystack.contains("cmf") -> "google_oneplus"
            else -> null
        }
    }
}
