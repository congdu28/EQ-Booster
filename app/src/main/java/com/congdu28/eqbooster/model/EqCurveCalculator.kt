package com.congdu28.eqbooster.model

import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt

object EqCurveCalculator {
    private const val SHARE_PREFIX = "EQB1:"
    private const val MAX_SHARE_CODE_LENGTH = 4096
    private const val MAX_DECODED_BYTES = 3072
    private const val MAX_PRESET_NAME_LENGTH = 48

    fun resolveSpeakerProtectionLevel(
        isSpeakerRoute: Boolean,
        limiterEnabled: Boolean,
        speakerType: SpeakerType,
        hasSmartPaHardware: Boolean
    ): SpeakerProtectionLevel {
        if (!isSpeakerRoute || !limiterEnabled) return SpeakerProtectionLevel.NONE
        return when {
            speakerType == SpeakerType.MONO -> SpeakerProtectionLevel.MONO_STRICT
            hasSmartPaHardware -> SpeakerProtectionLevel.STEREO_SMARTPA
            else -> SpeakerProtectionLevel.STEREO_STANDARD
        }
    }

    fun computeEffectiveBands(
        deviceCurve: List<Float>,
        boostOffsets: List<Float>,
        userBands: List<Float>,
        bassStrength: Int,
        trebleStrength: Int = 0,
        brandTuningOffsets: List<Float> = emptyList(),
        brandTuningIntensity: Float = 1.0f,
        protectSpeakerSubSonic: Boolean = false,
        speakerProtectionLevel: SpeakerProtectionLevel = if (protectSpeakerSubSonic) {
            SpeakerProtectionLevel.STEREO_STANDARD
        } else {
            SpeakerProtectionLevel.NONE
        },
        dampDuplicateSignature: Boolean = false,
        softHeadroomGuard: Boolean = false
    ): List<Float> {
        val bassNormalized = (bassStrength.coerceIn(0, 1000)) / 1000f
        val trebleNormalized = (trebleStrength.coerceIn(0, 1000)) / 1000f
        // If user picks a SIGNATURE device profile alongside a Brand Tuning, damp brand layer to avoid 2x boost stacking
        val effectiveBrandIntensity = brandTuningIntensity.coerceIn(0f, 1f) *
            if (dampDuplicateSignature) 0.45f else 1.0f
        val bassShelf = floatArrayOf(
            3.5f * bassNormalized,
            4.5f * bassNormalized,
            3.0f * bassNormalized,
            1.2f * bassNormalized,
            0f, 0f, 0f, 0f, 0f, 0f
        )
        val trebleShelf = floatArrayOf(
            0f, 0f, 0f, 0f, 0f, 0f, 0f,
            2.0f * trebleNormalized,
            3.8f * trebleNormalized,
            4.5f * trebleNormalized
        )

        val rawBands = FloatArray(EQ_BAND_COUNT) { idx ->
            val d = deviceCurve.getOrElse(idx) { 0f }
            val b = boostOffsets.getOrElse(idx) { 0f }
            val bt = brandTuningOffsets.getOrElse(idx) { 0f } * effectiveBrandIntensity
            val u = userBands.getOrElse(idx) { 0f }
            d + b + bt + u + bassShelf[idx] + trebleShelf[idx]
        }

        // Smooth soft-knee ceiling above +11.5 dB prevents stacked presets from flat-clipping at +15 dB
        if (softHeadroomGuard) {
            for (i in 0 until EQ_BAND_COUNT) {
                rawBands[i] = applySoftKneeCeiling(rawBands[i], kneeStartDb = 11.5f, maxDb = 14.5f)
            }
        }

        // Hardware-aware sub-sonic speaker protection with harmonic bass transfer (31Hz -> 62Hz)
        when (speakerProtectionLevel) {
            SpeakerProtectionLevel.NONE -> Unit
            SpeakerProtectionLevel.MONO_STRICT -> {
                rawBands[0] = rawBands[0].coerceAtMost(0.0f)
                rawBands[1] = rawBands[1].coerceAtMost(4.5f)
                rawBands[2] = rawBands[2].coerceAtMost(8.0f)
            }
            SpeakerProtectionLevel.STEREO_STANDARD -> {
                val cap31 = 3.0f
                val trimmed31 = (rawBands[0] - cap31).coerceAtLeast(0f)
                rawBands[0] = rawBands[0].coerceAtMost(cap31)
                rawBands[1] = (rawBands[1] + trimmed31 * 0.25f).coerceAtMost(9.0f)
            }
            SpeakerProtectionLevel.STEREO_SMARTPA -> {
                val cap31 = 4.5f
                val trimmed31 = (rawBands[0] - cap31).coerceAtLeast(0f)
                rawBands[0] = rawBands[0].coerceAtMost(cap31)
                rawBands[1] = (rawBands[1] + trimmed31 * 0.25f).coerceAtMost(10.0f)
            }
        }

        return List(EQ_BAND_COUNT) { idx ->
            rawBands[idx].coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
        }
    }

    private fun applySoftKneeCeiling(gainDb: Float, kneeStartDb: Float, maxDb: Float): Float {
        if (gainDb <= kneeStartDb) return gainDb
        val excess = gainDb - kneeStartDb
        val headroom = (maxDb - kneeStartDb).coerceAtLeast(0.5f)
        return kneeStartDb + (excess * headroom) / (excess + headroom)
    }

    fun computeEffectivePreAmpDb(
        userPreAmpDb: Float,
        loudnessMb: Int,
        deviceRecommendedPreAmp: Float,
        effectiveBands: List<Float>,
        limiterEnabled: Boolean,
        driverHeadroomOffsetDb: Float = 0f
    ): Float {
        val loudnessDb = (loudnessMb.coerceIn(0, 1000)) / 100f // up to +10 dB
        // userPreAmpDb already carries profile's recommended Pre-Amp; avoid double-counting deviceRecommendedPreAmp
        @Suppress("UNUSED_VARIABLE")
        val unusedBaseline = deviceRecommendedPreAmp
        val rawGain = userPreAmpDb + (loudnessDb * 0.65f) + driverHeadroomOffsetDb
        if (!limiterEnabled) {
            return rawGain.coerceIn(-12f, 14f)
        }

        val maxBandBoost = max(0f, effectiveBands.maxOrNull() ?: 0f)
        val safeCap = max(1.5f, (10.5f + driverHeadroomOffsetDb) - (maxBandBoost * 0.55f))
        return rawGain.coerceIn(-10f, safeCap)
    }

    fun mapTenBandsToLegacyBands(
        tenBandGainsDb: List<Float>,
        targetBandCenterFreqsHz: IntArray,
        minLevelMb: Short,
        maxLevelMb: Short
    ): List<Short> {
        if (targetBandCenterFreqsHz.isEmpty()) return emptyList()
        return targetBandCenterFreqsHz.map { centerHz ->
            val db = interpolateDbAtFrequency(tenBandGainsDb, centerHz.coerceAtLeast(20))
            val mb = (db * 100f).roundToInt()
            mb.coerceIn(minLevelMb.toInt(), maxLevelMb.toInt()).toShort()
        }
    }

    internal fun interpolateDbAtFrequency(tenBandGainsDb: List<Float>, freqHz: Int): Float {
        val freqs = EQ_BAND_FREQUENCIES_HZ
        if (freqHz <= freqs.first()) return tenBandGainsDb.getOrElse(0) { 0f }
        if (freqHz >= freqs.last()) return tenBandGainsDb.getOrElse(freqs.lastIndex) { 0f }

        val targetLog = ln(freqHz.toDouble())
        for (i in 0 until freqs.lastIndex) {
            val f0 = freqs[i]
            val f1 = freqs[i + 1]
            if (freqHz in f0..f1) {
                val l0 = ln(f0.toDouble())
                val l1 = ln(f1.toDouble())
                val t = ((targetLog - l0) / (l1 - l0)).toFloat().coerceIn(0f, 1f)
                val g0 = tenBandGainsDb.getOrElse(i) { 0f }
                val g1 = tenBandGainsDb.getOrElse(i + 1) { 0f }
                return g0 + (g1 - g0) * t
            }
        }
        return 0f
    }

    fun encodeShareCode(name: String, settings: EqProfileSettings): String {
        val json = JSONObject().apply {
            put("n", name.trim().ifEmpty { "Preset EQ" })
            put("m", settings.boostModeId)
            put("d", settings.deviceProfileId)
            put("bt", settings.audioBrandTuningId)
            put("bi", (settings.audioBrandTuningIntensity * 100f).roundToInt() / 100.0)
            put("meq", settings.manualEqEnabled)
            put("p", (settings.preAmpDb * 10f).roundToInt() / 10.0)
            put("b", settings.bassBoostStrength)
            put("tr", settings.trebleBoostStrength)
            put("l", settings.loudnessBoostMb)
            put("v", settings.virtualizerStrength)
            put("lim", settings.limiterEnabled)
            put("lt", (settings.limiterThresholdDb * 10f).roundToInt() / 10.0)
            put("bal", (settings.channelBalance * 100f).roundToInt() / 100.0)
            val bands = JSONArray()
            for (i in 0 until EQ_BAND_COUNT) {
                val v = settings.userBandGainsDb.getOrElse(i) { 0f }
                bands.put((v * 10f).roundToInt() / 10.0)
            }
            put("g", bands)
        }
        val encoded = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(json.toString().toByteArray(StandardCharsets.UTF_8))
        return "$SHARE_PREFIX$encoded"
    }

    fun decodeShareCode(rawCode: String): Pair<String, EqProfileSettings>? {
        val trimmed = rawCode.trim()
        if (trimmed.length > MAX_SHARE_CODE_LENGTH || !trimmed.startsWith(SHARE_PREFIX)) return null
        val payload = trimmed.removePrefix(SHARE_PREFIX).trim()
        if (payload.isEmpty()) return null

        return try {
            val decodedBytes = Base64.getUrlDecoder().decode(payload)
            if (decodedBytes.isEmpty() || decodedBytes.size > MAX_DECODED_BYTES) return null
            val json = JSONObject(String(decodedBytes, StandardCharsets.UTF_8))
            val name = sanitizePresetName(json.optString("n", "Preset chia sẻ"))
            val bandsJson = json.optJSONArray("g")
            val bands = List(EQ_BAND_COUNT) { idx ->
                val raw = bandsJson?.optDouble(idx, 0.0)?.toFloat() ?: 0f
                raw.finiteOrDefault(0f).coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
            }
            val settings = EqProfileSettings(
                boostModeId = json.optString("m", "custom_pro").ifBlank { "custom_pro" },
                deviceProfileId = json.optString("d", "universal_stereo").ifBlank { "universal_stereo" },
                audioBrandTuningId = json.optString("bt", "none").ifBlank { "none" },
                audioBrandTuningIntensity = json.optDouble("bi", 1.0).toFloat()
                    .finiteOrDefault(1.0f).coerceIn(0f, 1f),
                manualEqEnabled = json.optBoolean("meq", true),
                preAmpDb = json.optDouble("p", 0.0).toFloat()
                    .finiteOrDefault(0f).coerceIn(-6f, 12f),
                userBandGainsDb = bands,
                bassBoostStrength = json.optInt("b", 0).coerceIn(0, 1000),
                trebleBoostStrength = json.optInt("tr", 0).coerceIn(0, 1000),
                loudnessBoostMb = json.optInt("l", 0).coerceIn(0, 1000),
                virtualizerStrength = json.optInt("v", 0).coerceIn(0, 1000),
                limiterEnabled = json.optBoolean("lim", true),
                limiterThresholdDb = json.optDouble("lt", -1.0).toFloat()
                    .finiteOrDefault(-1.0f).coerceIn(-6f, 0f),
                channelBalance = json.optDouble("bal", 0.0).toFloat()
                    .finiteOrDefault(0f).coerceIn(-1f, 1f)
            )
            name to settings
        } catch (_: Throwable) {
            null
        }
    }

    private fun Float.finiteOrDefault(fallback: Float): Float = if (isFinite()) this else fallback

    private fun sanitizePresetName(raw: String): String {
        val cleaned = buildString(raw.length) {
            for (ch in raw) {
                if (!ch.isISOControl()) append(ch)
            }
        }.trim().replace(Regex("\\s+"), " ")
        return cleaned.take(MAX_PRESET_NAME_LENGTH).ifBlank { "Preset chia sẻ" }
    }

    fun formatDb(db: Float): String {
        val rounded = (db * 10f).roundToInt() / 10f
        return when {
            abs(rounded) < 0.05f -> "0.0 dB"
            rounded > 0f -> "+$rounded dB"
            else -> "$rounded dB"
        }
    }
}
