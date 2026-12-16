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

    fun computeEffectiveBands(
        deviceCurve: List<Float>,
        boostOffsets: List<Float>,
        userBands: List<Float>,
        bassStrength: Int,
        trebleStrength: Int = 0,
        brandTuningOffsets: List<Float> = emptyList(),
        brandTuningIntensity: Float = 1.0f,
        protectSpeakerSubSonic: Boolean = false
    ): List<Float> {
        val bassNormalized = (bassStrength.coerceIn(0, 1000)) / 1000f
        val trebleNormalized = (trebleStrength.coerceIn(0, 1000)) / 1000f
        val intensity = brandTuningIntensity.coerceIn(0f, 1f)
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

        return List(EQ_BAND_COUNT) { idx ->
            val d = deviceCurve.getOrElse(idx) { 0f }
            val b = boostOffsets.getOrElse(idx) { 0f }
            val bt = brandTuningOffsets.getOrElse(idx) { 0f } * intensity
            val u = userBands.getOrElse(idx) { 0f }
            val raw = d + b + bt + u + bassShelf[idx] + trebleShelf[idx]
            val capped = if (protectSpeakerSubSonic) {
                when (idx) {
                    0 -> raw.coerceAtMost(3.0f) // Protect physical phone speaker from 31Hz sub-sonic rattle
                    1 -> raw.coerceAtMost(9.0f)
                    else -> raw
                }
            } else {
                raw
            }
            capped.coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
        }
    }

    fun computeEffectivePreAmpDb(
        userPreAmpDb: Float,
        loudnessMb: Int,
        deviceRecommendedPreAmp: Float,
        effectiveBands: List<Float>,
        limiterEnabled: Boolean
    ): Float {
        val loudnessDb = (loudnessMb.coerceIn(0, 1000)) / 100f // up to +10 dB
        val rawGain = userPreAmpDb + (deviceRecommendedPreAmp * 0.5f) + (loudnessDb * 0.65f)
        if (!limiterEnabled) {
            return rawGain.coerceIn(-12f, 14f)
        }

        val maxBandBoost = max(0f, effectiveBands.maxOrNull() ?: 0f)
        val safeCap = max(2.0f, 10.5f - (maxBandBoost * 0.55f))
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
        if (!trimmed.startsWith(SHARE_PREFIX)) return null
        val payload = trimmed.removePrefix(SHARE_PREFIX).trim()
        if (payload.isEmpty()) return null

        return try {
            val decodedBytes = Base64.getUrlDecoder().decode(payload)
            val json = JSONObject(String(decodedBytes, StandardCharsets.UTF_8))
            val name = json.optString("n", "Preset chia sẻ").ifBlank { "Preset chia sẻ" }
            val bandsJson = json.optJSONArray("g")
            val bands = List(EQ_BAND_COUNT) { idx ->
                val raw = bandsJson?.optDouble(idx, 0.0)?.toFloat() ?: 0f
                raw.coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
            }
            val settings = EqProfileSettings(
                boostModeId = json.optString("m", "custom_pro"),
                deviceProfileId = json.optString("d", "universal_stereo"),
                audioBrandTuningId = json.optString("bt", "none"),
                audioBrandTuningIntensity = json.optDouble("bi", 1.0).toFloat().coerceIn(0f, 1f),
                manualEqEnabled = json.optBoolean("meq", true),
                preAmpDb = json.optDouble("p", 0.0).toFloat().coerceIn(-6f, 12f),
                userBandGainsDb = bands,
                bassBoostStrength = json.optInt("b", 0).coerceIn(0, 1000),
                trebleBoostStrength = json.optInt("tr", 0).coerceIn(0, 1000),
                loudnessBoostMb = json.optInt("l", 0).coerceIn(0, 1000),
                virtualizerStrength = json.optInt("v", 0).coerceIn(0, 1000),
                limiterEnabled = json.optBoolean("lim", true),
                limiterThresholdDb = json.optDouble("lt", -1.0).toFloat().coerceIn(-6f, 0f),
                channelBalance = json.optDouble("bal", 0.0).toFloat().coerceIn(-1f, 1f)
            )
            name to settings
        } catch (_: Throwable) {
            null
        }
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
