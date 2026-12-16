package com.congdu28.eqbooster.data

import android.content.Context
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import com.congdu28.eqbooster.model.SpeakerType
import org.json.JSONArray
import java.io.InputStream

object DeviceProfileCatalog {
    @Volatile
    private var cachedProfiles: List<DeviceProfile>? = null

    fun load(context: Context): List<DeviceProfile> {
        cachedProfiles?.let { return it }
        return synchronized(this) {
            cachedProfiles?.let { return it }
            val loaded = context.assets.open("device_profiles.json").use { parseStream(it) }
            cachedProfiles = loaded
            loaded
        }
    }

    fun parseStream(inputStream: InputStream): List<DeviceProfile> {
        val text = inputStream.bufferedReader().use { it.readText() }
        return parseJson(text)
    }

    fun parseJson(jsonText: String): List<DeviceProfile> {
        val arr = JSONArray(jsonText)
        val result = ArrayList<DeviceProfile>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val keywordsArr = obj.optJSONArray("matchKeywords") ?: JSONArray()
            val keywords = List(keywordsArr.length()) { idx ->
                keywordsArr.getString(idx).lowercase()
            }
            val curveArr = obj.getJSONArray("correctionCurve")
            val curve = List(EQ_BAND_COUNT) { idx ->
                curveArr.optDouble(idx, 0.0).toFloat()
                    .coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
            }
            val speakerType = runCatching {
                SpeakerType.valueOf(obj.optString("speakerType", "STEREO"))
            }.getOrDefault(SpeakerType.STEREO)

            result.add(
                DeviceProfile(
                    id = obj.getString("id"),
                    brandId = obj.getString("brandId"),
                    brandName = obj.getString("brandName"),
                    modelName = obj.getString("modelName"),
                    speakerType = speakerType,
                    matchKeywords = keywords,
                    description = obj.optString("description", ""),
                    correctionCurve = curve,
                    recommendedPreAmpDb = obj.optDouble("recommendedPreAmpDb", 0.0).toFloat(),
                    recommendedLimiterDb = obj.optDouble("recommendedLimiterDb", -1.0).toFloat()
                )
            )
        }
        return result
    }

    fun findById(profiles: List<DeviceProfile>, id: String): DeviceProfile {
        return profiles.firstOrNull { it.id == id }
            ?: profiles.firstOrNull { it.id == "universal_stereo" }
            ?: profiles.first()
    }
}
