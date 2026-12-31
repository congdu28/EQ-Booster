package com.congdu28.eqbooster.model

import androidx.compose.runtime.Immutable

val EQ_BAND_FREQUENCIES_HZ = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
val EQ_BAND_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
val EQ_PRE_CUTOFF_FREQUENCIES_HZ = floatArrayOf(
    45f, 90f, 180f, 360f, 720f, 1450f, 2900f, 5800f, 11500f, 20000f
)

const val EQ_BAND_COUNT = 10
const val MIN_BAND_GAIN_DB = -15f
const val MAX_BAND_GAIN_DB = 15f

enum class EngineMode(val label: String, val description: String) {
    AUTO(
        label = "Tự động (Khuyên dùng)",
        description = "Ưu tiên DynamicsProcessing 10-band có Limiter chống rè trên Android 9+, tự lùi về Legacy nếu máy không hỗ trợ."
    ),
    DYNAMICS_PROCESSING(
        label = "DynamicsProcessing 10-Band",
        description = "Bộ xử lý chuẩn Android 9+: 10 dải tần, nén đa băng (MBC) và Limiter bảo vệ loa."
    ),
    LEGACY(
        label = "Cổ điển (Legacy 5-Band)",
        description = "Dùng Equalizer + BassBoost + LoudnessEnhancer gốc, tương thích tốt với một số ROM đặc thù."
    )
}

enum class SessionMode(val label: String, val description: String) {
    HYBRID(
        label = "Kết hợp thông minh (Hybrid)",
        description = "Tự gắn EQ vào từng app phát nhạc (Spotify, Zing...) đồng thời xử lý Global Mix cho YouTube, TikTok, Game."
    ),
    SESSION_ONLY(
        label = "Theo từng App (Session)",
        description = "Chỉ can thiệp khi trình phát nhạc gửi phiên âm thanh chuẩn. Tương thích cao nhất nếu máy có sẵn Dolby Atmos."
    ),
    GLOBAL_MIX(
        label = "Toàn hệ thống (Global Mix 0)",
        description = "Áp trực tiếp lên ngõ ra tổng của toàn máy (mọi video, game, trình duyệt)."
    )
}

enum class OutputRoute(val label: String) {
    SPEAKER("Loa ngoài"),
    WIRED_HEADSET("Tai nghe dây"),
    BLUETOOTH("Bluetooth"),
    USB_AUDIO("USB / DAC")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Hệ thống"),
    LIGHT("Sáng"),
    DARK("Tối Than"),
    MIDNIGHT_BLUE("Xanh Đêm"),
    ROYAL_PURPLE("Tím Studio"),
    EMERALD_DARK("Lục Bảo"),
    AMBER_GOLD("Hổ Phách"),
    ROSE_LIGHT("Hồng Phấn")
}

enum class SpeakerType(val label: String) {
    STEREO("Loa kép Stereo"),
    MONO("Loa đơn Mono"),
    SIGNATURE("Giả lập chất âm"),
    HEADPHONE("Tai nghe AutoEQ")
}

enum class SpeakerProtectionLevel {
    NONE,
    MONO_STRICT,
    STEREO_STANDARD,
    STEREO_SMARTPA
}

enum class AudioDriverFamily(val displayName: String) {
    QUALCOMM_AQSTIC("Qualcomm Aqstic / Hexagon"),
    MEDIATEK_AURISYS("MediaTek Aurisys / BesLoudness"),
    SAMSUNG_SOUNDALIVE("Samsung SoundAlive / Exynos"),
    XIAOMI_MISOUND("Xiaomi MiSound / Harman"),
    OPLUS_OREALITY("OPLUS OReality / Dirac"),
    VIVO_HIFI("Vivo DeepField / Hi-Fi DAC"),
    HUAWEI_HISTEN("Huawei / HONOR Histen"),
    SONY_AUDIO("Sony DSEE / ClearAudio"),
    ASUS_AUDIOWIZARD("ASUS AudioWizard / Dirac"),
    GOOGLE_AOC("Google Tensor AoC"),
    AOSP_STANDARD("Android AOSP AudioFlinger")
}

enum class ChipsetVendor(val displayName: String, val shortBadge: String) {
    QUALCOMM("Qualcomm Snapdragon (Hexagon DSP)", "Qualcomm"),
    MEDIATEK("MediaTek Dimensity / Helio", "MediaTek"),
    SAMSUNG_EXYNOS("Samsung Exynos", "Exynos"),
    GOOGLE_TENSOR("Google Tensor", "Tensor"),
    KIRIN("HiSilicon Kirin", "Kirin"),
    UNISOC("Unisoc", "Unisoc"),
    OTHER("Android DSP Chuẩn", "Android")
}

@Immutable
data class AudioBrandTuning(
    val id: String,
    val brandName: String,
    val signatureTitle: String,
    val description: String,
    val bandOffsetsDb: List<Float>,
    val suggestedVirtualizer: Int = 0
)

@Immutable
data class HardwareEffectDescriptor(
    val name: String,
    val implementor: String,
    val connectMode: String,
    val vendorTag: String,
    val isVendorHardware: Boolean,
    val isPotentialConflict: Boolean,
    val isPlaybackEffect: Boolean = true
)

@Immutable
data class ChipsetDspProfile(
    val vendor: ChipsetVendor,
    val socDisplayName: String,
    val preferredFrameDurationMs: Float,
    val favorFrequencyResolution: Boolean,
    val hiResMode: Boolean,
    val tuningSummary: String,
    val driverFamily: AudioDriverFamily = AudioDriverFamily.AOSP_STANDARD,
    val oemOptimizationLabel: String = "",
    val mbcRatioScale: Float = 1.0f,
    val mbcPostGainScale: Float = 1.0f,
    val headroomOffsetDb: Float = 0f,
    val limiterFloorDb: Float = -0.8f,
    val hasSmartPaHardware: Boolean = false,
    val hasBesLoudness: Boolean = false,
    val recommendHybridForOffload: Boolean = false,
    val detectedDrivers: List<String> = emptyList()
)

@Immutable
data class OutputHardwareCaps(
    val maxSampleRateHz: Int,
    val bitDepthLabel: String,
    val channelCount: Int,
    val isHiResCapable: Boolean
)

@Immutable
data class HardwareAudioInfo(
    val vendor: ChipsetVendor,
    val socName: String,
    val hardwareBoard: String,
    val outputSampleRateHz: Int,
    val framesPerBuffer: Int,
    val audioLatencyMs: Float = 0f,
    val isOffloadSupported: Boolean = false,
    val isSpatialAudioAvailable: Boolean = false,
    val outputCaps: OutputHardwareCaps,
    val effects: List<HardwareEffectDescriptor>,
    val playbackEffectsCount: Int = 0,
    val micEffectsCount: Int = 0,
    val hasVendorHardwareDsp: Boolean,
    val detectedSystemSuites: List<String>,
    val detectedAudioDriverSummary: String = "",
    val dspProfile: ChipsetDspProfile
)

@Immutable
data class BoostMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val bandOffsetsDb: List<Float>,
    val suggestedBassStrength: Int = 0,
    val suggestedTrebleStrength: Int = 0,
    val suggestedLoudnessMb: Int = 0,
    val suggestedVirtualizerStrength: Int = 0
)

@Immutable
data class DeviceProfile(
    val id: String,
    val brandId: String,
    val brandName: String,
    val modelName: String,
    val speakerType: SpeakerType,
    val matchKeywords: List<String>,
    val description: String,
    val correctionCurve: List<Float>,
    val recommendedPreAmpDb: Float,
    val recommendedLimiterDb: Float
)

@Immutable
data class CustomPreset(
    val id: String,
    val name: String,
    val settings: EqProfileSettings,
    val createdAtMs: Long
)

@Immutable
data class EqProfileSettings(
    val boostModeId: String = "balanced",
    val deviceProfileId: String = "universal_stereo",
    val audioBrandTuningId: String = "bose",
    val audioBrandTuningIntensity: Float = 1.0f,
    val manualEqEnabled: Boolean = true,
    val preAmpDb: Float = 0f,
    val userBandGainsDb: List<Float> = List(EQ_BAND_COUNT) { 0f },
    val bassBoostStrength: Int = 200,
    val trebleBoostStrength: Int = 150,
    val loudnessBoostMb: Int = 250,
    val virtualizerStrength: Int = 0,
    val limiterEnabled: Boolean = true,
    val limiterThresholdDb: Float = -1.0f,
    val channelBalance: Float = 0f,
    val mbcEnabled: Boolean = true
)

@Immutable
data class AppSettings(
    val isMasterEnabled: Boolean = true,
    val engineMode: EngineMode = EngineMode.AUTO,
    val sessionMode: SessionMode = SessionMode.GLOBAL_MIX,
    val autoSwitchByOutput: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val chipsetOptimizationEnabled: Boolean = true,
    val smartIdleEnabled: Boolean = true,
    val eqConflictTipDismissed: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val activeOutputRoute: OutputRoute = OutputRoute.SPEAKER,
    val activeDeviceKey: String? = null,
    val activeDeviceDisplayName: String = "",
    val profilesByOutput: Map<OutputRoute, EqProfileSettings> = defaultProfilesMap(),
    val profilesByDeviceKey: Map<String, EqProfileSettings> = emptyMap(),
    val deviceKeyLabels: Map<String, String> = emptyMap(),
    val customPresets: List<CustomPreset> = emptyList()
) {
    fun currentProfile(): EqProfileSettings {
        if (!autoSwitchByOutput) {
            return profilesByOutput[OutputRoute.SPEAKER] ?: EqProfileSettings()
        }
        val key = activeDeviceKey
        if (!key.isNullOrBlank()) {
            profilesByDeviceKey[key]?.let { return it }
        }
        return profilesByOutput[activeOutputRoute] ?: EqProfileSettings()
    }

    fun hasSavedProfileForActiveDevice(): Boolean {
        val key = activeDeviceKey
        return autoSwitchByOutput && !key.isNullOrBlank() && profilesByDeviceKey.containsKey(key)
    }

    companion object {
        fun defaultProfilesMap(defaultDeviceProfileId: String = "universal_stereo"): Map<OutputRoute, EqProfileSettings> {
            return mapOf(
                OutputRoute.SPEAKER to EqProfileSettings(
                    boostModeId = "safe_loud",
                    deviceProfileId = defaultDeviceProfileId,
                    audioBrandTuningId = "bose",
                    audioBrandTuningIntensity = 1.0f,
                    manualEqEnabled = true,
                    preAmpDb = 1.0f,
                    bassBoostStrength = 200,
                    trebleBoostStrength = 100,
                    loudnessBoostMb = 300,
                    virtualizerStrength = 140,
                    limiterEnabled = true,
                    limiterThresholdDb = -1.0f,
                    mbcEnabled = true
                ),
                OutputRoute.WIRED_HEADSET to EqProfileSettings(
                    boostModeId = "balanced",
                    deviceProfileId = "hp_wired_generic",
                    audioBrandTuningId = "bose",
                    audioBrandTuningIntensity = 1.0f,
                    manualEqEnabled = true,
                    preAmpDb = 0f,
                    bassBoostStrength = 150,
                    trebleBoostStrength = 80,
                    loudnessBoostMb = 100,
                    virtualizerStrength = 140,
                    limiterEnabled = true,
                    limiterThresholdDb = -0.8f,
                    mbcEnabled = true
                ),
                OutputRoute.BLUETOOTH to EqProfileSettings(
                    boostModeId = "balanced",
                    deviceProfileId = "hp_bt_generic",
                    audioBrandTuningId = "bose",
                    audioBrandTuningIntensity = 1.0f,
                    manualEqEnabled = true,
                    preAmpDb = 0.5f,
                    bassBoostStrength = 250,
                    trebleBoostStrength = 100,
                    loudnessBoostMb = 150,
                    virtualizerStrength = 140,
                    limiterEnabled = true,
                    limiterThresholdDb = -0.8f,
                    mbcEnabled = true
                ),
                OutputRoute.USB_AUDIO to EqProfileSettings(
                    boostModeId = "balanced",
                    deviceProfileId = "hp_chifi_iem",
                    audioBrandTuningId = "bose",
                    audioBrandTuningIntensity = 1.0f,
                    manualEqEnabled = true,
                    preAmpDb = 0f,
                    bassBoostStrength = 0,
                    trebleBoostStrength = 0,
                    loudnessBoostMb = 0,
                    virtualizerStrength = 0,
                    limiterEnabled = true,
                    limiterThresholdDb = -0.5f,
                    mbcEnabled = false
                )
            )
        }
    }
}

@Immutable
data class ServiceRuntimeState(
    val isServiceRunning: Boolean = false,
    val isMasterEnabled: Boolean = true,
    val isBypassed: Boolean = false,
    val activeEngineLabel: String = "Chưa khởi chạy",
    val attachedSessionsCount: Int = 0,
    val globalSessionAttached: Boolean = false,
    val activeOutputRoute: OutputRoute = OutputRoute.SPEAKER,
    val outputDeviceName: String = "Loa điện thoại",
    val chipsetSummary: String = "",
    val outputFormatLabel: String = "",
    val appliedBandsDb: List<Float> = List(EQ_BAND_COUNT) { 0f },
    val effectivePreAmpDb: Float = 0f,
    val isIdleSuspended: Boolean = false,
    val selfHealCount: Int = 0,
    val statusMessage: String = "Sẵn sàng xử lý âm thanh",
    val lastError: String? = null
)
