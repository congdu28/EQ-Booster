package com.congdu28.eqbooster.data

import android.content.Context
import android.content.SharedPreferences
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.CustomPreset
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.EqProfileSettings
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import com.congdu28.eqbooster.model.OutputRoute
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

class EqRepository private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val persistExecutor = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "EqPrefsWriter").apply { isDaemon = true }
    }
    private var pendingPersistFuture: ScheduledFuture<*>? = null
    private var pendingSettingsToWrite: AppSettings? = null

    val deviceProfiles: List<DeviceProfile> = DeviceProfileCatalog.load(appContext)
    val detectedDevice: DetectedDeviceInfo = DeviceDetector.detectCurrentDevice(deviceProfiles)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setMasterEnabled(enabled: Boolean) {
        updateSettings { it.copy(isMasterEnabled = enabled) }
    }

    fun setEngineMode(mode: EngineMode) {
        updateSettings { it.copy(engineMode = mode) }
    }

    fun setSessionMode(mode: SessionMode) {
        updateSettings { it.copy(sessionMode = mode) }
    }

    fun setAutoSwitchByOutput(enabled: Boolean) {
        updateSettings { it.copy(autoSwitchByOutput = enabled) }
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        updateSettings { it.copy(autoStartOnBoot = enabled) }
    }

    fun setChipsetOptimizationEnabled(enabled: Boolean) {
        updateSettings { it.copy(chipsetOptimizationEnabled = enabled) }
    }

    fun setSmartIdleEnabled(enabled: Boolean) {
        updateSettings { it.copy(smartIdleEnabled = enabled) }
    }

    fun setEqConflictTipDismissed(dismissed: Boolean) {
        updateSettings { it.copy(eqConflictTipDismissed = dismissed) }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    fun setAudioBrandTuning(tuningId: String) {
        val tuning = AudioBrandTuningsCatalog.findById(tuningId)
        updateCurrentProfile { current ->
            val spatialPriorityMode = current.boostModeId == "fps_gaming" || current.boostModeId == "cinema_3d"
            val nextVirtualizer = when {
                tuning.id == "none" && !spatialPriorityMode -> 0
                spatialPriorityMode -> maxOf(current.virtualizerStrength, tuning.suggestedVirtualizer)
                else -> tuning.suggestedVirtualizer
            }
            current.copy(
                audioBrandTuningId = tuning.id,
                virtualizerStrength = nextVirtualizer
            )
        }
    }

    fun setAudioBrandTuningIntensity(intensity: Float) {
        updateCurrentProfile(debouncedPersist = true) { current ->
            current.copy(audioBrandTuningIntensity = intensity.coerceIn(0f, 1f))
        }
    }

    fun setActiveOutputRoute(
        route: OutputRoute,
        deviceKey: String? = null,
        deviceDisplayName: String = ""
    ) {
        updateSettings { current ->
            var nextDevices = current.profilesByDeviceKey
            var nextLabels = current.deviceKeyLabels

            // Auto-assign matched AutoEQ headphone/DAC profile on first connection of a named BT/USB device
            if (current.autoSwitchByOutput &&
                !deviceKey.isNullOrBlank() &&
                !current.profilesByDeviceKey.containsKey(deviceKey)
            ) {
                val matchedAutoEq = DeviceDetector.matchHeadphoneAutoEqProfile(
                    deviceDisplayName = deviceDisplayName,
                    profiles = deviceProfiles
                )
                if (matchedAutoEq != null) {
                    val base = current.profilesByOutput[route] ?: EqProfileSettings()
                    val seeded = if (route == OutputRoute.USB_AUDIO) {
                        base.copy(
                            deviceProfileId = matchedAutoEq.id,
                            preAmpDb = matchedAutoEq.recommendedPreAmpDb,
                            limiterThresholdDb = matchedAutoEq.recommendedLimiterDb,
                            bassBoostStrength = 0,
                            trebleBoostStrength = 0,
                            loudnessBoostMb = 0,
                            mbcEnabled = false
                        )
                    } else {
                        base.copy(
                            deviceProfileId = matchedAutoEq.id,
                            preAmpDb = matchedAutoEq.recommendedPreAmpDb,
                            limiterThresholdDb = matchedAutoEq.recommendedLimiterDb
                        )
                    }
                    nextDevices = current.profilesByDeviceKey + (deviceKey to seeded)
                    nextLabels = current.deviceKeyLabels + (deviceKey to deviceDisplayName.ifBlank { deviceKey })
                }
            }

            current.copy(
                activeOutputRoute = route,
                activeDeviceKey = deviceKey,
                activeDeviceDisplayName = deviceDisplayName,
                profilesByDeviceKey = nextDevices,
                deviceKeyLabels = nextLabels
            )
        }
    }

    fun selectBoostMode(boostModeId: String, applyRecommendedEffects: Boolean = true) {
        val mode = BoostModesCatalog.findById(boostModeId)
        updateCurrentProfile { current ->
            if (applyRecommendedEffects && mode.id != "custom_pro") {
                val brandTuning = AudioBrandTuningsCatalog.findById(current.audioBrandTuningId)
                val keepCleanNoVirtualizer = mode.id == "vocal_clear" || mode.id == "night_soft" || mode.id == "safe_loud"
                val resolvedVirtualizer = when {
                    mode.suggestedVirtualizerStrength > 0 -> mode.suggestedVirtualizerStrength
                    keepCleanNoVirtualizer -> 0
                    else -> brandTuning.suggestedVirtualizer
                }
                current.copy(
                    boostModeId = mode.id,
                    bassBoostStrength = mode.suggestedBassStrength,
                    trebleBoostStrength = mode.suggestedTrebleStrength,
                    loudnessBoostMb = mode.suggestedLoudnessMb,
                    virtualizerStrength = resolvedVirtualizer
                )
            } else {
                current.copy(boostModeId = mode.id)
            }
        }
    }

    fun selectDeviceProfile(profileId: String) {
        val profile = DeviceProfileCatalog.findById(deviceProfiles, profileId)
        updateCurrentProfile { current ->
            current.copy(
                deviceProfileId = profile.id,
                preAmpDb = profile.recommendedPreAmpDb,
                limiterThresholdDb = profile.recommendedLimiterDb
            )
        }
    }

    fun setPreAmpDb(preAmpDb: Float) {
        updateCurrentProfile(debouncedPersist = true) { it.copy(preAmpDb = preAmpDb.coerceIn(-6f, 12f)) }
    }

    fun setBassBoostStrength(strength: Int) {
        updateCurrentProfile(debouncedPersist = true) { it.copy(bassBoostStrength = strength.coerceIn(0, 1000)) }
    }

    fun setTrebleBoostStrength(strength: Int) {
        updateCurrentProfile(debouncedPersist = true) { it.copy(trebleBoostStrength = strength.coerceIn(0, 1000)) }
    }

    fun setLoudnessBoostMb(loudnessMb: Int) {
        updateCurrentProfile(debouncedPersist = true) { it.copy(loudnessBoostMb = loudnessMb.coerceIn(0, 1000)) }
    }

    fun setVirtualizerStrength(strength: Int) {
        updateCurrentProfile(debouncedPersist = true) { it.copy(virtualizerStrength = strength.coerceIn(0, 1000)) }
    }

    fun setLimiterEnabled(enabled: Boolean) {
        updateCurrentProfile { it.copy(limiterEnabled = enabled) }
    }

    fun setMbcEnabled(enabled: Boolean) {
        updateCurrentProfile { it.copy(mbcEnabled = enabled) }
    }

    fun setChannelBalance(balance: Float) {
        updateCurrentProfile(debouncedPersist = true) { it.copy(channelBalance = balance.coerceIn(-1f, 1f)) }
    }

    fun setUserBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0 until EQ_BAND_COUNT) return
        updateCurrentProfile(debouncedPersist = true) { current ->
            val updated = current.userBandGainsDb.toMutableList()
            while (updated.size < EQ_BAND_COUNT) updated.add(0f)
            updated[bandIndex] = gainDb.coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
            current.copy(userBandGainsDb = updated)
        }
    }

    fun setManualEqEnabled(enabled: Boolean) {
        updateCurrentProfile { it.copy(manualEqEnabled = enabled) }
    }

    fun setUserBands(bandsDb: List<Float>) {
        updateCurrentProfile { current ->
            val sanitized = List(EQ_BAND_COUNT) { idx ->
                bandsDb.getOrElse(idx) { 0f }.coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
            }
            current.copy(userBandGainsDb = sanitized)
        }
    }

    fun resetUserBandsFlat() {
        updateCurrentProfile { current ->
            current.copy(userBandGainsDb = List(EQ_BAND_COUNT) { 0f })
        }
    }

    fun saveCurrentAsPreset(name: String) {
        val cleanName = name.trim().ifEmpty { "Preset ${System.currentTimeMillis() % 1000}" }
        val currentProfile = _settings.value.currentProfile()
        val preset = CustomPreset(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            settings = currentProfile,
            createdAtMs = System.currentTimeMillis()
        )
        updateSettings { s ->
            s.copy(customPresets = listOf(preset) + s.customPresets)
        }
    }

    fun applyCustomPreset(preset: CustomPreset) {
        updateCurrentProfile { preset.settings }
    }

    fun importPreset(name: String, importedSettings: EqProfileSettings) {
        val preset = CustomPreset(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { "Preset chia sẻ" },
            settings = importedSettings,
            createdAtMs = System.currentTimeMillis()
        )
        updateSettings { s ->
            val key = if (s.autoSwitchByOutput) s.activeDeviceKey else null
            if (!key.isNullOrBlank()) {
                val updatedDevices = s.profilesByDeviceKey.toMutableMap()
                updatedDevices[key] = importedSettings
                val updatedLabels = s.deviceKeyLabels.toMutableMap()
                updatedLabels[key] = s.activeDeviceDisplayName.ifBlank { key }
                s.copy(
                    profilesByDeviceKey = updatedDevices,
                    deviceKeyLabels = updatedLabels,
                    customPresets = listOf(preset) + s.customPresets
                )
            } else {
                val route = if (s.autoSwitchByOutput) s.activeOutputRoute else OutputRoute.SPEAKER
                val updatedMap = s.profilesByOutput.toMutableMap()
                updatedMap[route] = importedSettings
                s.copy(
                    profilesByOutput = updatedMap,
                    customPresets = listOf(preset) + s.customPresets
                )
            }
        }
    }

    fun removeSavedDeviceProfile(deviceKey: String) {
        updateSettings { s ->
            s.copy(
                profilesByDeviceKey = s.profilesByDeviceKey - deviceKey,
                deviceKeyLabels = s.deviceKeyLabels - deviceKey
            )
        }
    }

    fun deleteCustomPreset(presetId: String) {
        updateSettings { s ->
            s.copy(customPresets = s.customPresets.filterNot { it.id == presetId })
        }
    }

    fun resetAllToDefaults() {
        updateSettings(debouncedPersist = false) { current ->
            current.copy(
                isMasterEnabled = true,
                engineMode = EngineMode.AUTO,
                sessionMode = SessionMode.GLOBAL_MIX,
                autoSwitchByOutput = true,
                chipsetOptimizationEnabled = true,
                smartIdleEnabled = true,
                profilesByOutput = AppSettings.defaultProfilesMap(detectedDevice.matchedProfile.id),
                profilesByDeviceKey = emptyMap(),
                deviceKeyLabels = emptyMap()
            )
        }
    }

    private fun updateCurrentProfile(
        debouncedPersist: Boolean = false,
        transform: (EqProfileSettings) -> EqProfileSettings
    ) {
        updateSettings(debouncedPersist = debouncedPersist) { current ->
            val key = if (current.autoSwitchByOutput) current.activeDeviceKey else null
            if (!key.isNullOrBlank()) {
                val existing = current.profilesByDeviceKey[key]
                    ?: current.profilesByOutput[current.activeOutputRoute]
                    ?: EqProfileSettings()
                val updatedDevices = current.profilesByDeviceKey.toMutableMap()
                updatedDevices[key] = transform(existing)
                val updatedLabels = current.deviceKeyLabels.toMutableMap()
                updatedLabels[key] = current.activeDeviceDisplayName.ifBlank { key }
                current.copy(
                    profilesByDeviceKey = updatedDevices,
                    deviceKeyLabels = updatedLabels
                )
            } else {
                val route = if (current.autoSwitchByOutput) current.activeOutputRoute else OutputRoute.SPEAKER
                val existing = current.profilesByOutput[route] ?: EqProfileSettings()
                val updatedMap = current.profilesByOutput.toMutableMap()
                updatedMap[route] = transform(existing)
                current.copy(profilesByOutput = updatedMap)
            }
        }
    }

    private fun updateSettings(
        debouncedPersist: Boolean = false,
        transform: (AppSettings) -> AppSettings
    ) {
        synchronized(this) {
            val next = transform(_settings.value)
            _settings.value = next
            schedulePersistLocked(next, delayMs = if (debouncedPersist) SLIDER_PERSIST_DEBOUNCE_MS else 0L)
        }
    }

    private fun schedulePersistLocked(settings: AppSettings, delayMs: Long) {
        pendingSettingsToWrite = settings
        pendingPersistFuture?.cancel(false)
        pendingPersistFuture = persistExecutor.schedule(
            {
                val snapshotToWrite = synchronized(this) {
                    val s = pendingSettingsToWrite
                    pendingSettingsToWrite = null
                    s
                }
                if (snapshotToWrite != null) {
                    runCatching { persistSettings(snapshotToWrite) }
                }
            },
            delayMs,
            TimeUnit.MILLISECONDS
        )
    }

    private fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS_JSON, null)
        val defaultMap = AppSettings.defaultProfilesMap(detectedDevice.matchedProfile.id)
        if (raw.isNullOrBlank()) {
            return AppSettings(profilesByOutput = defaultMap)
        }
        return try {
            val obj = JSONObject(raw)
            val profilesObj = obj.optJSONObject("profilesByOutput")
            val map = defaultMap.toMutableMap()
            if (profilesObj != null) {
                for (route in OutputRoute.entries) {
                    val pObj = profilesObj.optJSONObject(route.name)
                    if (pObj != null) {
                        map[route] = parseProfile(pObj)
                    }
                }
            }

            val devicesObj = obj.optJSONObject("profilesByDeviceKey")
            val deviceProfilesMap = LinkedHashMap<String, EqProfileSettings>()
            if (devicesObj != null) {
                val keys = devicesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val pObj = devicesObj.optJSONObject(key)
                    if (!key.isNullOrBlank() && pObj != null) {
                        deviceProfilesMap[key] = parseProfile(pObj)
                    }
                }
            }

            val labelsObj = obj.optJSONObject("deviceKeyLabels")
            val labelsMap = LinkedHashMap<String, String>()
            if (labelsObj != null) {
                val keys = labelsObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val label = labelsObj.optString(key, "").trim()
                    if (!key.isNullOrBlank() && label.isNotEmpty()) {
                        labelsMap[key] = label
                    }
                }
            }

            val presetsArr = obj.optJSONArray("customPresets")
            val presets = ArrayList<CustomPreset>()
            if (presetsArr != null) {
                for (i in 0 until presetsArr.length()) {
                    val item = presetsArr.getJSONObject(i)
                    presets.add(
                        CustomPreset(
                            id = item.getString("id"),
                            name = item.getString("name"),
                            settings = parseProfile(item.getJSONObject("settings")),
                            createdAtMs = item.optLong("createdAtMs", 0L)
                        )
                    )
                }
            }

            AppSettings(
                isMasterEnabled = obj.optBoolean("isMasterEnabled", true),
                engineMode = parseEnum(obj.optString("engineMode"), EngineMode.AUTO),
                sessionMode = parseEnum(obj.optString("sessionMode"), SessionMode.GLOBAL_MIX),
                autoSwitchByOutput = obj.optBoolean("autoSwitchByOutput", true),
                autoStartOnBoot = obj.optBoolean("autoStartOnBoot", false),
                chipsetOptimizationEnabled = obj.optBoolean("chipsetOptimizationEnabled", true),
                smartIdleEnabled = obj.optBoolean("smartIdleEnabled", true),
                eqConflictTipDismissed = obj.optBoolean("eqConflictTipDismissed", false),
                themeMode = parseEnum(obj.optString("themeMode"), ThemeMode.SYSTEM),
                activeOutputRoute = parseEnum(obj.optString("activeOutputRoute"), OutputRoute.SPEAKER),
                profilesByOutput = map,
                profilesByDeviceKey = deviceProfilesMap,
                deviceKeyLabels = labelsMap,
                customPresets = presets
            )
        } catch (_: Throwable) {
            AppSettings(profilesByOutput = defaultMap)
        }
    }

    private fun persistSettings(settings: AppSettings) {
        val profilesObj = JSONObject()
        settings.profilesByOutput.forEach { (route, profile) ->
            profilesObj.put(route.name, serializeProfile(profile))
        }

        val devicesObj = JSONObject()
        settings.profilesByDeviceKey.forEach { (key, profile) ->
            devicesObj.put(key, serializeProfile(profile))
        }

        val labelsObj = JSONObject()
        settings.deviceKeyLabels.forEach { (key, label) ->
            labelsObj.put(key, label)
        }

        val presetsArr = JSONArray()
        settings.customPresets.forEach { preset ->
            presetsArr.put(
                JSONObject().apply {
                    put("id", preset.id)
                    put("name", preset.name)
                    put("createdAtMs", preset.createdAtMs)
                    put("settings", serializeProfile(preset.settings))
                }
            )
        }

        val root = JSONObject().apply {
            put("isMasterEnabled", settings.isMasterEnabled)
            put("engineMode", settings.engineMode.name)
            put("sessionMode", settings.sessionMode.name)
            put("autoSwitchByOutput", settings.autoSwitchByOutput)
            put("autoStartOnBoot", settings.autoStartOnBoot)
            put("chipsetOptimizationEnabled", settings.chipsetOptimizationEnabled)
            put("smartIdleEnabled", settings.smartIdleEnabled)
            put("eqConflictTipDismissed", settings.eqConflictTipDismissed)
            put("themeMode", settings.themeMode.name)
            put("activeOutputRoute", settings.activeOutputRoute.name)
            put("profilesByOutput", profilesObj)
            put("profilesByDeviceKey", devicesObj)
            put("deviceKeyLabels", labelsObj)
            put("customPresets", presetsArr)
        }

        prefs.edit().putString(KEY_SETTINGS_JSON, root.toString()).apply()
    }

    private fun serializeProfile(profile: EqProfileSettings): JSONObject {
        val bandsArr = JSONArray()
        for (i in 0 until EQ_BAND_COUNT) {
            bandsArr.put(profile.userBandGainsDb.getOrElse(i) { 0f }.toDouble())
        }
        return JSONObject().apply {
            put("boostModeId", profile.boostModeId)
            put("deviceProfileId", profile.deviceProfileId)
            put("audioBrandTuningId", profile.audioBrandTuningId)
            put("audioBrandTuningIntensity", profile.audioBrandTuningIntensity.toDouble())
            put("manualEqEnabled", profile.manualEqEnabled)
            put("preAmpDb", profile.preAmpDb.toDouble())
            put("userBandGainsDb", bandsArr)
            put("bassBoostStrength", profile.bassBoostStrength)
            put("trebleBoostStrength", profile.trebleBoostStrength)
            put("loudnessBoostMb", profile.loudnessBoostMb)
            put("virtualizerStrength", profile.virtualizerStrength)
            put("limiterEnabled", profile.limiterEnabled)
            put("limiterThresholdDb", profile.limiterThresholdDb.toDouble())
            put("channelBalance", profile.channelBalance.toDouble())
            put("mbcEnabled", profile.mbcEnabled)
        }
    }

    private fun parseProfile(obj: JSONObject): EqProfileSettings {
        val bandsArr = obj.optJSONArray("userBandGainsDb")
        val bands = List(EQ_BAND_COUNT) { idx ->
            val raw = bandsArr?.optDouble(idx, 0.0)?.toFloat() ?: 0f
            raw.finiteOrDefault(0f).coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
        }
        return EqProfileSettings(
            boostModeId = obj.optString("boostModeId", "balanced"),
            deviceProfileId = obj.optString("deviceProfileId", detectedDevice.matchedProfile.id),
            audioBrandTuningId = obj.optString("audioBrandTuningId", "bose"),
            audioBrandTuningIntensity = obj.optDouble("audioBrandTuningIntensity", 1.0).toFloat()
                .finiteOrDefault(1.0f).coerceIn(0f, 1f),
            manualEqEnabled = obj.optBoolean("manualEqEnabled", true),
            preAmpDb = obj.optDouble("preAmpDb", 0.0).toFloat()
                .finiteOrDefault(0f).coerceIn(-6f, 12f),
            userBandGainsDb = bands,
            bassBoostStrength = obj.optInt("bassBoostStrength", 0).coerceIn(0, 1000),
            trebleBoostStrength = obj.optInt("trebleBoostStrength", 150).coerceIn(0, 1000),
            loudnessBoostMb = obj.optInt("loudnessBoostMb", 0).coerceIn(0, 1000),
            virtualizerStrength = obj.optInt("virtualizerStrength", 0).coerceIn(0, 1000),
            limiterEnabled = obj.optBoolean("limiterEnabled", true),
            limiterThresholdDb = obj.optDouble("limiterThresholdDb", -1.0).toFloat()
                .finiteOrDefault(-1.0f).coerceIn(-6f, 0f),
            channelBalance = obj.optDouble("channelBalance", 0.0).toFloat()
                .finiteOrDefault(0f).coerceIn(-1f, 1f),
            mbcEnabled = obj.optBoolean("mbcEnabled", true)
        )
    }

    private fun Float.finiteOrDefault(fallback: Float): Float = if (isFinite()) this else fallback

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }

    companion object {
        private const val PREFS_NAME = "eq_booster_prefs"
        private const val KEY_SETTINGS_JSON = "settings_json_v1"
        private const val SLIDER_PERSIST_DEBOUNCE_MS = 250L

        @Volatile
        private var instance: EqRepository? = null

        fun getInstance(context: Context): EqRepository {
            return instance ?: synchronized(this) {
                instance ?: EqRepository(context).also { instance = it }
            }
        }
    }
}
