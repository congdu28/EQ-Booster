package com.congdu28.eqbooster.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.Spatializer
import android.media.audiofx.AudioEffect
import android.os.Build
import com.congdu28.eqbooster.model.ChipsetDspProfile
import com.congdu28.eqbooster.model.ChipsetVendor
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.HardwareEffectDescriptor
import com.congdu28.eqbooster.model.OutputHardwareCaps
import com.congdu28.eqbooster.model.OutputRoute
import java.util.Locale

object HardwareAudioInspector {

    private data class StaticHardwareCache(
        val vendor: ChipsetVendor,
        val socName: String,
        val hardwareBoard: String,
        val outputSampleRateHz: Int,
        val framesPerBuffer: Int,
        val latencyMs: Float,
        val offloadSupported: Boolean,
        val spatialAvailable: Boolean,
        val effects: List<HardwareEffectDescriptor>,
        val playbackEffectsCount: Int,
        val micEffectsCount: Int,
        val hasVendorDsp: Boolean,
        val suites: List<String>,
        val driverSummary: String
    )

    @Volatile
    private var staticCache: StaticHardwareCache? = null

    fun defaultPlaceholder(): HardwareAudioInfo {
        val vendor = ChipsetVendor.OTHER
        return HardwareAudioInfo(
            vendor = vendor,
            socName = "Đang quét SoC...",
            hardwareBoard = "",
            outputSampleRateHz = 48000,
            framesPerBuffer = 192,
            audioLatencyMs = 4.0f,
            isOffloadSupported = false,
            isSpatialAudioAvailable = false,
            outputCaps = OutputHardwareCaps(48000, "16-bit", 2, false),
            effects = emptyList(),
            playbackEffectsCount = 0,
            micEffectsCount = 0,
            hasVendorHardwareDsp = false,
            detectedSystemSuites = emptyList(),
            detectedAudioDriverSummary = "Đang kiểm tra DSP...",
            dspProfile = buildChipsetDspProfile(vendor, vendor.displayName, false)
        )
    }

    fun inspect(context: Context, activeRoute: OutputRoute, forceRefresh: Boolean = false): HardwareAudioInfo {
        val audioManager = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val cached = staticCache.takeUnless { forceRefresh } ?: probeStaticHardware(audioManager).also {
            staticCache = it
        }

        val outputCaps = inspectOutputDeviceCaps(audioManager, activeRoute, cached.outputSampleRateHz)
        val dspProfile = buildChipsetDspProfile(
            vendor = cached.vendor,
            socDisplayName = cached.socName,
            isHiResCapable = outputCaps.isHiResCapable
        )

        return HardwareAudioInfo(
            vendor = cached.vendor,
            socName = cached.socName,
            hardwareBoard = cached.hardwareBoard,
            outputSampleRateHz = cached.outputSampleRateHz,
            framesPerBuffer = cached.framesPerBuffer,
            audioLatencyMs = cached.latencyMs,
            isOffloadSupported = cached.offloadSupported,
            isSpatialAudioAvailable = cached.spatialAvailable,
            outputCaps = outputCaps,
            effects = cached.effects,
            playbackEffectsCount = cached.playbackEffectsCount,
            micEffectsCount = cached.micEffectsCount,
            hasVendorHardwareDsp = cached.hasVendorDsp,
            detectedSystemSuites = cached.suites,
            detectedAudioDriverSummary = cached.driverSummary,
            dspProfile = dspProfile
        )
    }

    private fun probeStaticHardware(audioManager: AudioManager): StaticHardwareCache {
        val socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER.orEmpty()
        } else {
            readSystemProperty("ro.soc.manufacturer")
        }
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty()
        } else {
            readSystemProperty("ro.soc.model")
        }
        val platform = readSystemProperty("ro.board.platform")
        val chipName = listOf(
            readSystemProperty("ro.hardware.chipname"),
            readSystemProperty("ro.mediatek.platform"),
            readSystemProperty("ro.vendor.qti.soc_name"),
            readSystemProperty("ro.vendor.qti.soc_model")
        ).firstOrNull { it.isNotBlank() }.orEmpty()

        val hardware = Build.HARDWARE.orEmpty()
        val board = Build.BOARD.orEmpty()

        val vendor = classifyChipset(
            socManufacturer = socManufacturer,
            socModel = "$socModel $chipName",
            hardware = "$hardware $platform",
            board = board
        )
        val socName = resolveMarketingChipName(
            vendor = vendor,
            socManufacturer = socManufacturer,
            socModel = socModel,
            platform = platform,
            chipName = chipName,
            hardware = hardware,
            board = board
        )

        val outputSampleRateHz = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
            ?.toIntOrNull()?.coerceAtLeast(8000) ?: 48000
        val framesPerBuffer = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
            ?.toIntOrNull()?.coerceAtLeast(32) ?: 192
        val latencyMs = (framesPerBuffer * 1000f) / outputSampleRateHz.toFloat()

        val offloadSupported = checkHardwareOffloadSupport(outputSampleRateHz)
        val spatialAvailable = checkSpatializerSupport(audioManager)

        val rawDescriptors = runCatching { AudioEffect.queryEffects() }.getOrNull().orEmpty()
        val rawTriples = rawDescriptors.map { desc ->
            Triple(
                desc.name.orEmpty().ifBlank { "Effect" },
                desc.implementor.orEmpty().ifBlank { "Unknown" },
                desc.connectMode.orEmpty().ifBlank { "Insert" }
            )
        }
        val effects = analyzeEffects(rawTriples)
        val playbackEffects = effects.filter { it.isPlaybackEffect }
        val micEffects = effects.filterNot { it.isPlaybackEffect }
        val hasVendorDsp = playbackEffects.any { it.isVendorHardware }
        val suites = playbackEffects.filter { it.isPotentialConflict }.map { it.vendorTag }.distinct()

        val driverSummary = buildDriverSummary(
            vendor = vendor,
            playbackEffects = playbackEffects,
            offloadSupported = offloadSupported,
            spatialAvailable = spatialAvailable
        )

        return StaticHardwareCache(
            vendor = vendor,
            socName = socName,
            hardwareBoard = listOf(hardware, platform, board).filter { it.isNotBlank() }.distinct().joinToString(" / "),
            outputSampleRateHz = outputSampleRateHz,
            framesPerBuffer = framesPerBuffer,
            latencyMs = latencyMs,
            offloadSupported = offloadSupported,
            spatialAvailable = spatialAvailable,
            effects = effects,
            playbackEffectsCount = playbackEffects.size,
            micEffectsCount = micEffects.size,
            hasVendorDsp = hasVendorDsp,
            suites = suites,
            driverSummary = driverSummary
        )
    }

    @SuppressLint("PrivateApi")
    private fun readSystemProperty(key: String): String {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val getMethod = clazz.getMethod("get", String::class.java, String::class.java)
            (getMethod.invoke(null, key, "") as? String).orEmpty().trim()
        }.getOrDefault("")
    }

    fun classifyChipset(
        socManufacturer: String,
        socModel: String,
        hardware: String,
        board: String
    ): ChipsetVendor {
        val hay = "$socManufacturer $socModel $hardware $board".lowercase(Locale.US)
        return when {
            hay.contains("qualcomm") || hay.contains("qti") || hay.contains("qcom") ||
                hay.contains("snapdragon") || hay.contains("msm") || hay.contains("sdm") ||
                hay.contains("sm8") || hay.contains("sm7") || hay.contains("sm6") ||
                hay.contains("sm4") || hay.contains("kona") || hay.contains("lahaina") ||
                hay.contains("taro") || hay.contains("kalama") || hay.contains("pineapple") ||
                hay.contains("cape") || hay.contains("cliffs") || hay.contains("volcano") ||
                hay.contains("parrot") || hay.contains("crow") || hay.contains("yupik") ||
                hay.contains("bengal") || hay.contains("blair") || hay.contains("holi") ||
                Regex("\\bsun\\b").containsMatchIn(hay) ->
                ChipsetVendor.QUALCOMM

            hay.contains("mediatek") || hay.contains("mtk") || hay.contains("mt6") ||
                hay.contains("mt8") || hay.contains("dimensity") || hay.contains("helio") ->
                ChipsetVendor.MEDIATEK

            hay.contains("exynos") || hay.contains("s5e") ||
                Regex("universal\\d+").containsMatchIn(hay) ||
                (hay.contains("samsung") && !hay.contains("qualcomm")) ->
                ChipsetVendor.SAMSUNG_EXYNOS

            hay.contains("tensor") || hay.contains("gs101") || hay.contains("gs201") ||
                hay.contains("gs301") || hay.contains("gs401") || hay.contains("zuma") ||
                hay.contains("cloudripper") || hay.contains("slider") ->
                ChipsetVendor.GOOGLE_TENSOR

            hay.contains("kirin") || hay.contains("hisilicon") ->
                ChipsetVendor.KIRIN

            hay.contains("unisoc") || hay.contains("sprd") || hay.contains("ums") ->
                ChipsetVendor.UNISOC

            else -> ChipsetVendor.OTHER
        }
    }

    fun resolveMarketingChipName(
        vendor: ChipsetVendor,
        socManufacturer: String,
        socModel: String,
        platform: String,
        chipName: String,
        hardware: String,
        board: String
    ): String {
        val hay = "$socManufacturer $socModel $platform $chipName $hardware $board".lowercase(Locale.US)
        val knownName = when {
            // Qualcomm Snapdragon
            hay.contains("sm8750") || Regex("\\bsun\\b").containsMatchIn(hay) -> "Snapdragon 8 Elite (SM8750)"
            hay.contains("sm8650") || hay.contains("pineapple") -> "Snapdragon 8 Gen 3 (SM8650)"
            hay.contains("sm8635") || hay.contains("cliffs") -> "Snapdragon 8s Gen 3 (SM8635)"
            hay.contains("sm8550") || hay.contains("kalama") -> "Snapdragon 8 Gen 2 (SM8550)"
            hay.contains("sm8475") || hay.contains("cape") -> "Snapdragon 8+ Gen 1 (SM8475)"
            hay.contains("sm8450") || hay.contains("taro") -> "Snapdragon 8 Gen 1 (SM8450)"
            hay.contains("sm8350") || hay.contains("lahaina") -> "Snapdragon 888 (SM8350)"
            hay.contains("sm8250") || hay.contains("kona") -> "Snapdragon 865 (SM8250)"
            hay.contains("sm7675") -> "Snapdragon 7+ Gen 3 (SM7675)"
            hay.contains("sm7550") || hay.contains("crow") -> "Snapdragon 7 Gen 3 (SM7550)"
            hay.contains("sm7475") -> "Snapdragon 7+ Gen 2 (SM7475)"
            hay.contains("sm7435") || hay.contains("parrot") -> "Snapdragon 7s Gen 2 (SM7435)"
            hay.contains("sm7325") || hay.contains("yupik") -> "Snapdragon 778G (SM7325)"
            hay.contains("sm6450") -> "Snapdragon 6 Gen 1 (SM6450)"
            hay.contains("sm6375") || hay.contains("holi") -> "Snapdragon 695 (SM6375)"
            hay.contains("sm6225") || hay.contains("bengal") -> "Snapdragon 680/685 (SM6225)"

            // MediaTek Dimensity / Helio
            hay.contains("mt6991") -> "MediaTek Dimensity 9400 (MT6991)"
            hay.contains("mt6989") -> "MediaTek Dimensity 9300 (MT6989)"
            hay.contains("mt6985") -> "MediaTek Dimensity 9200 (MT6985)"
            hay.contains("mt6983") -> "MediaTek Dimensity 9000 (MT6983)"
            hay.contains("mt6897") -> "MediaTek Dimensity 8300 (MT6897)"
            hay.contains("mt6895") -> "MediaTek Dimensity 8100/8200 (MT6895)"
            hay.contains("mt6878") -> "MediaTek Dimensity 7300 (MT6878)"
            hay.contains("mt6886") -> "MediaTek Dimensity 7200 (MT6886)"
            hay.contains("mt6877") -> "MediaTek Dimensity 900/1080/7050"
            hay.contains("mt6789") -> "MediaTek Helio G99 (MT6789)"
            hay.contains("mt6769") -> "MediaTek Helio G80/G85 (MT6769)"
            hay.contains("mt6768") -> "MediaTek Helio G85/G88 (MT6768)"

            // Samsung Exynos
            hay.contains("s5e9945") || hay.contains("exynos2400") -> "Samsung Exynos 2400"
            hay.contains("s5e8845") || hay.contains("exynos1480") -> "Samsung Exynos 1480"
            hay.contains("s5e8835") || hay.contains("exynos1380") -> "Samsung Exynos 1380"
            hay.contains("s5e8825") || hay.contains("exynos1280") -> "Samsung Exynos 1280"
            hay.contains("s5e9925") || hay.contains("exynos2200") -> "Samsung Exynos 2200"

            // Google Tensor
            hay.contains("zuma") -> "Google Tensor G3"
            hay.contains("gs201") || hay.contains("cloudripper") -> "Google Tensor G2"
            hay.contains("gs101") || hay.contains("slider") -> "Google Tensor G1"

            else -> null
        }
        if (knownName != null) return knownName

        val rawModel = listOf(socModel, chipName, platform, hardware, board)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        return if (rawModel.isNotBlank()) {
            "${vendor.shortBadge} ($rawModel)"
        } else {
            vendor.displayName
        }
    }

    fun analyzeEffects(
        rawList: List<Triple<String, String, String>>
    ): List<HardwareEffectDescriptor> {
        return rawList.map { (name, implementor, connectMode) ->
            val hay = "$name $implementor".lowercase(Locale.US)
            val isMicPreProc = connectMode.equals("Pre Processing", ignoreCase = true) ||
                hay.contains("acoustic echo") || hay.contains("noise suppressor") ||
                hay.contains("automatic gain")

            val (vendorTag, isVendorHw, isConflict) = when {
                hay.contains("dolby") || hay.contains("dap") ->
                    Triple("Dolby Atmos", true, true)
                hay.contains("dirac") ->
                    Triple("Dirac Audio", true, true)
                hay.contains("oreality") || hay.contains("oppo") ->
                    Triple("OPPO OReality", true, true)
                hay.contains("dts") ->
                    Triple("DTS:X Ultra", true, true)
                hay.contains("soundalive") ->
                    Triple("Samsung SoundAlive", true, true)
                hay.contains("histen") ->
                    Triple("Huawei/HONOR Histen", true, true)
                hay.contains("misound") || hay.contains("xiaomi") ->
                    Triple("Mi Sound", true, true)
                hay.contains("waves") || hay.contains("maxx") ->
                    Triple("Waves MaxxAudio", true, true)
                hay.contains("qualcomm") || hay.contains("qti") || hay.contains("qcom") ||
                    hay.contains("aqstic") || hay.contains("wsa") ->
                    Triple("Qualcomm DSP", true, false)
                hay.contains("mediatek") || hay.contains("mtk") ->
                    Triple("MediaTek DSP", true, false)
                hay.contains("samsung") ->
                    Triple("Samsung Audio", true, false)
                hay.contains("sony") || hay.contains("dsee") ->
                    Triple("Sony Audio", true, false)
                hay.contains("nxp") || hay.contains("cirrus") || hay.contains("goodix") ||
                    hay.contains("tfa") || hay.contains("awinic") ->
                    Triple("SmartPA / DAC", true, false)
                hay.contains("aosp") || hay.contains("android") || hay.contains("google") ->
                    Triple("AOSP", false, false)
                else ->
                    Triple("OEM / System", true, false)
            }
            HardwareEffectDescriptor(
                name = name,
                implementor = implementor,
                connectMode = connectMode,
                vendorTag = vendorTag,
                isVendorHardware = isVendorHw,
                isPotentialConflict = isConflict && !isMicPreProc,
                isPlaybackEffect = !isMicPreProc
            )
        }
    }

    fun buildChipsetDspProfile(
        vendor: ChipsetVendor,
        socDisplayName: String,
        isHiResCapable: Boolean
    ): ChipsetDspProfile {
        if (isHiResCapable) {
            return ChipsetDspProfile(
                vendor = vendor,
                socDisplayName = socDisplayName,
                preferredFrameDurationMs = 10f,
                favorFrequencyResolution = true,
                hiResMode = true,
                tuningSummary = "Hi-Res DAC (10ms, độ phân giải tần số cao, nén nhẹ giữ độ động)"
            )
        }

        return when (vendor) {
            ChipsetVendor.QUALCOMM -> ChipsetDspProfile(
                vendor = vendor,
                socDisplayName = socDisplayName,
                preferredFrameDurationMs = 10f,
                favorFrequencyResolution = true,
                hiResMode = false,
                tuningSummary = "Qualcomm Hexagon Offload (10ms, ưu tiên độ chính xác dải tần)"
            )

            ChipsetVendor.MEDIATEK, ChipsetVendor.UNISOC -> ChipsetDspProfile(
                vendor = vendor,
                socDisplayName = socDisplayName,
                preferredFrameDurationMs = 15f,
                favorFrequencyResolution = true,
                hiResMode = false,
                tuningSummary = "MediaTek Stable Buffer (15ms, chống giật âm khi chạy đa nhiệm)"
            )

            ChipsetVendor.SAMSUNG_EXYNOS, ChipsetVendor.GOOGLE_TENSOR, ChipsetVendor.KIRIN -> ChipsetDspProfile(
                vendor = vendor,
                socDisplayName = socDisplayName,
                preferredFrameDurationMs = 12f,
                favorFrequencyResolution = true,
                hiResMode = false,
                tuningSummary = "${vendor.shortBadge} Balanced DSP (12ms, cân bằng độ trễ & chi tiết)"
            )

            ChipsetVendor.OTHER -> ChipsetDspProfile(
                vendor = vendor,
                socDisplayName = socDisplayName,
                preferredFrameDurationMs = 12f,
                favorFrequencyResolution = true,
                hiResMode = false,
                tuningSummary = "Android DSP Chuẩn (12ms)"
            )
        }
    }

    private fun buildDriverSummary(
        vendor: ChipsetVendor,
        playbackEffects: List<HardwareEffectDescriptor>,
        offloadSupported: Boolean,
        spatialAvailable: Boolean
    ): String {
        val tags = playbackEffects.filter { it.isVendorHardware }.map { it.vendorTag }.distinct()
        val parts = ArrayList<String>()
        when (vendor) {
            ChipsetVendor.QUALCOMM -> parts.add("Hexagon / Aqstic")
            ChipsetVendor.MEDIATEK -> parts.add("MTK Audio DSP")
            ChipsetVendor.SAMSUNG_EXYNOS -> parts.add("Exynos ABX DSP")
            ChipsetVendor.GOOGLE_TENSOR -> parts.add("AoC Audio DSP")
            ChipsetVendor.KIRIN -> parts.add("HiSilicon Hifi DSP")
            ChipsetVendor.UNISOC, ChipsetVendor.OTHER -> parts.add("AOSP AudioFlinger")
        }
        if (tags.isNotEmpty()) parts.add(tags.take(2).joinToString(" + "))
        if (offloadSupported) parts.add("Offload")
        if (spatialAvailable) parts.add("Spatializer")
        return parts.joinToString(" • ")
    }

    private fun checkHardwareOffloadSupport(sampleRateHz: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_MP3)
                .setSampleRate(sampleRateHz.coerceAtLeast(44100))
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .build()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            AudioManager.isOffloadedPlaybackSupported(format, attrs)
        }.getOrDefault(false)
    }

    private fun checkSpatializerSupport(audioManager: AudioManager): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S_V2) return false
        return runCatching {
            val spatializer = audioManager.spatializer
            spatializer.isAvailable &&
                spatializer.immersiveAudioLevel != Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE
        }.getOrDefault(false)
    }

    private fun inspectOutputDeviceCaps(
        audioManager: AudioManager,
        activeRoute: OutputRoute,
        fallbackSampleRateHz: Int
    ): OutputHardwareCaps {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val matched = when (activeRoute) {
            OutputRoute.BLUETOOTH -> devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER
            }
            OutputRoute.USB_AUDIO -> devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_DEVICE
            }
            OutputRoute.WIRED_HEADSET -> devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
            }
            OutputRoute.SPEAKER -> devices.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            }
        } ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }

        if (matched == null) {
            return OutputHardwareCaps(
                maxSampleRateHz = fallbackSampleRateHz,
                bitDepthLabel = "16-bit",
                channelCount = 2,
                isHiResCapable = fallbackSampleRateHz >= 96000
            )
        }

        val maxRate = matched.sampleRates.maxOrNull() ?: fallbackSampleRateHz
        val encodings = matched.encodings.toSet()

        val has32Bit = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            encodings.contains(AudioFormat.ENCODING_PCM_32BIT) ||
                encodings.contains(AudioFormat.ENCODING_PCM_FLOAT)
        } else {
            encodings.contains(AudioFormat.ENCODING_PCM_FLOAT)
        }
        val has24Bit = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            encodings.contains(AudioFormat.ENCODING_PCM_24BIT_PACKED)
        } else {
            false
        }

        val bitDepthLabel = when {
            has32Bit -> "32-bit"
            has24Bit -> "24-bit"
            else -> "16-bit"
        }
        val channels = matched.channelCounts.maxOrNull() ?: 2
        val hiRes = maxRate >= 96000 || (activeRoute == OutputRoute.USB_AUDIO && (has24Bit || has32Bit))

        return OutputHardwareCaps(
            maxSampleRateHz = maxRate,
            bitDepthLabel = bitDepthLabel,
            channelCount = channels,
            isHiResCapable = hiRes
        )
    }
}
