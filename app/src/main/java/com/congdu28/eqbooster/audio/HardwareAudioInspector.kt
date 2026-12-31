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
import com.congdu28.eqbooster.model.AudioDriverFamily
import com.congdu28.eqbooster.model.ChipsetDspProfile
import com.congdu28.eqbooster.model.ChipsetVendor
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.HardwareEffectDescriptor
import com.congdu28.eqbooster.model.OutputHardwareCaps
import com.congdu28.eqbooster.model.OutputRoute
import java.util.Locale

data class AudioHalProbe(
    val manufacturer: String = "",
    val brand: String = "",
    val speakerProtEnabled: Boolean = false,
    val mtkBesLoudness: Boolean = false,
    val mtkAurisys: Boolean = false,
    val vivoHiFiDac: Boolean = false,
    val genericHiFi: Boolean = false,
    val dolbySysprop: Boolean = false,
    val diracSysprop: Boolean = false,
    val miSoundSysprop: Boolean = false,
    val oplusAudioSysprop: Boolean = false,
    val histenSysprop: Boolean = false,
    val asusAudioWizardSysprop: Boolean = false,
    val smartPaChipHint: String = ""
)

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
        val driverSummary: String,
        val halProbe: AudioHalProbe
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
            isHiResCapable = outputCaps.isHiResCapable,
            effects = cached.effects,
            halProbe = cached.halProbe,
            audioLatencyMs = cached.latencyMs,
            isOffloadSupported = cached.offloadSupported,
            activeRoute = activeRoute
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
            hasVendorHardwareDsp = cached.hasVendorDsp || dspProfile.hasSmartPaHardware,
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

        val halProbe = probeAudioHalProperties()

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
        val suites = collectDetectedSuites(playbackEffects, halProbe)

        val driverSummary = buildDriverSummary(
            vendor = vendor,
            playbackEffects = playbackEffects,
            halProbe = halProbe,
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
            driverSummary = driverSummary,
            halProbe = halProbe
        )
    }

    private fun probeAudioHalProperties(): AudioHalProbe {
        fun isTruthy(vararg keys: String): Boolean = keys.any { key ->
            val v = readSystemProperty(key).lowercase(Locale.US)
            v == "1" || v == "true" || v == "yes" || v == "enable" || v == "enabled"
        }

        fun firstNonBlank(vararg keys: String): String = keys.firstNotNullOfOrNull { key ->
            readSystemProperty(key).takeIf { it.isNotBlank() }
        }.orEmpty()

        val smartPaRaw = firstNonBlank(
            "ro.vendor.audio.pa.type",
            "ro.vendor.audio.smartpa.type",
            "vendor.audio.smartpa.type",
            "ro.vendor.audio.speaker.pa",
            "ro.audio.smartpa"
        )

        return AudioHalProbe(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            speakerProtEnabled = isTruthy(
                "vendor.audio.feature.spkr_prot.enable",
                "persist.vendor.audio.spkr_prot.enable",
                "ro.vendor.audio.spk.clean"
            ) || smartPaRaw.isNotBlank(),
            mtkBesLoudness = isTruthy(
                "ro.vendor.mtk_besloudness_support",
                "ro.mtk_besloudness_support",
                "persist.vendor.audio.besloudness"
            ),
            mtkAurisys = isTruthy(
                "ro.vendor.mtk_audio_tuning_tool_ver",
                "ro.vendor.mtk_aurisys_support"
            ) || readSystemProperty("ro.mediatek.platform").isNotBlank(),
            vivoHiFiDac = isTruthy(
                "ro.config.hifi_enhance_support",
                "persist.vivo.audio.hifi.support"
            ),
            genericHiFi = isTruthy(
                "ro.audio.hifi",
                "persist.vendor.audio.hifi",
                "vendor.audio.feature.hifi_audio.enable"
            ),
            dolbySysprop = isTruthy(
                "ro.vendor.audio.dolby.dax.support",
                "ro.vendor.dolby.dax.version",
                "ro.odm.audio.dolby.support",
                "ro.config.hw_dolby"
            ) || readSystemProperty("ro.vendor.dolby.dax.version").isNotBlank(),
            diracSysprop = isTruthy(
                "ro.vendor.audio.dirac.support",
                "ro.vendor.audio.sfx.dirac",
                "ro.oplus.audio.dirac.support"
            ),
            miSoundSysprop = isTruthy(
                "ro.vendor.audio.misound.disable"
            ).not() && (
                isTruthy("ro.vendor.audio.soundfx.type", "ro.vendor.audio.misound.support") ||
                    readSystemProperty("ro.vendor.audio.soundfx.type").contains("mi", ignoreCase = true)
                ),
            oplusAudioSysprop = isTruthy(
                "ro.vendor.oplus.audio.effect.support",
                "ro.oplus.audio.effect.support"
            ) || readSystemProperty("ro.vendor.oplus.audio.effect.type").isNotBlank(),
            histenSysprop = isTruthy(
                "ro.config.hw_histen",
                "ro.config.hw_dts"
            ) || readSystemProperty("ro.config.hw_histen_version").isNotBlank(),
            asusAudioWizardSysprop = isTruthy("ro.asus.audiowizard") ||
                readSystemProperty("ro.vendor.asus.audio.wizard").isNotBlank(),
            smartPaChipHint = normalizeSmartPaHint(smartPaRaw)
        )
    }

    private fun normalizeSmartPaHint(raw: String): String {
        val low = raw.lowercase(Locale.US)
        return when {
            low.isBlank() -> ""
            low.contains("cs35l") || low.contains("cirrus") -> "Cirrus Logic SmartPA"
            low.contains("wsa") -> "Qualcomm WSA SmartPA"
            low.contains("tfa98") || low.contains("nxp") -> "NXP TFA SmartPA"
            low.contains("aw88") || low.contains("awinic") -> "Awinic SmartPA"
            low.contains("tas25") || low.contains("ti") -> "TI TAS SmartPA"
            low.contains("goodix") || low.contains("tfa") -> "SmartPA ($raw)"
            else -> "SmartPA ($raw)"
        }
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
                hay.contains("canoe") || hay.contains("tuna") ||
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
                hay.contains("gs301") || hay.contains("gs401") || hay.contains("gs501") ||
                hay.contains("zuma") || hay.contains("laguna") ||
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
            // Qualcomm Snapdragon (2020–2026)
            hay.contains("sm8850") || hay.contains("canoe") -> "Snapdragon 8 Elite Gen 2 (SM8850)"
            hay.contains("sm8750") || Regex("\\bsun\\b").containsMatchIn(hay) -> "Snapdragon 8 Elite (SM8750)"
            hay.contains("sm8735") || hay.contains("tuna") -> "Snapdragon 8s Gen 4 (SM8735)"
            hay.contains("sm8650") || hay.contains("pineapple") -> "Snapdragon 8 Gen 3 (SM8650)"
            hay.contains("sm8635") || hay.contains("cliffs") -> "Snapdragon 8s Gen 3 (SM8635)"
            hay.contains("sm8550") || hay.contains("kalama") -> "Snapdragon 8 Gen 2 (SM8550)"
            hay.contains("sm8475") || hay.contains("cape") -> "Snapdragon 8+ Gen 1 (SM8475)"
            hay.contains("sm8450") || hay.contains("taro") -> "Snapdragon 8 Gen 1 (SM8450)"
            hay.contains("sm8350") || hay.contains("lahaina") -> "Snapdragon 888 (SM8350)"
            hay.contains("sm8250") || hay.contains("kona") -> "Snapdragon 865 (SM8250)"
            hay.contains("sm7750") -> "Snapdragon 7 Gen 4 (SM7750)"
            hay.contains("sm7675") -> "Snapdragon 7+ Gen 3 (SM7675)"
            hay.contains("sm7635") || hay.contains("volcano") -> "Snapdragon 7s Gen 3 (SM7635)"
            hay.contains("sm7550") || hay.contains("crow") -> "Snapdragon 7 Gen 3 (SM7550)"
            hay.contains("sm7475") -> "Snapdragon 7+ Gen 2 (SM7475)"
            hay.contains("sm7435") || hay.contains("parrot") -> "Snapdragon 7s Gen 2 (SM7435)"
            hay.contains("sm7325") || hay.contains("yupik") -> "Snapdragon 778G (SM7325)"
            hay.contains("sm6475") -> "Snapdragon 6 Gen 3 (SM6475)"
            hay.contains("sm6450") -> "Snapdragon 6 Gen 1 (SM6450)"
            hay.contains("sm6375") || hay.contains("holi") -> "Snapdragon 695 (SM6375)"
            hay.contains("sm6225") || hay.contains("bengal") -> "Snapdragon 680/685 (SM6225)"
            hay.contains("sm4450") -> "Snapdragon 4 Gen 2 (SM4450)"

            // MediaTek Dimensity / Helio (2020–2026)
            hay.contains("mt6993") -> "MediaTek Dimensity 9500 (MT6993)"
            hay.contains("mt6991") -> "MediaTek Dimensity 9400 (MT6991)"
            hay.contains("mt6989") -> "MediaTek Dimensity 9300 (MT6989)"
            hay.contains("mt6985") -> "MediaTek Dimensity 9200 (MT6985)"
            hay.contains("mt6983") -> "MediaTek Dimensity 9000 (MT6983)"
            hay.contains("mt6899") -> "MediaTek Dimensity 8400 (MT6899)"
            hay.contains("mt6897") -> "MediaTek Dimensity 8300 (MT6897)"
            hay.contains("mt6895") -> "MediaTek Dimensity 8100/8200 (MT6895)"
            hay.contains("mt6878") -> "MediaTek Dimensity 7300/7400 (MT6878)"
            hay.contains("mt6886") -> "MediaTek Dimensity 7200 (MT6886)"
            hay.contains("mt6877") -> "MediaTek Dimensity 900/1080/7050"
            hay.contains("mt6789") -> "MediaTek Helio G99 / G100 (MT6789)"
            hay.contains("mt6769") -> "MediaTek Helio G80/G85 (MT6769)"
            hay.contains("mt6768") -> "MediaTek Helio G85/G88 (MT6768)"

            // Samsung Exynos
            hay.contains("s5e9955") || hay.contains("exynos2500") -> "Samsung Exynos 2500"
            hay.contains("s5e9945") || hay.contains("exynos2400") -> "Samsung Exynos 2400"
            hay.contains("s5e8855") || hay.contains("exynos1580") -> "Samsung Exynos 1580"
            hay.contains("s5e8845") || hay.contains("exynos1480") -> "Samsung Exynos 1480"
            hay.contains("s5e8835") || hay.contains("exynos1380") -> "Samsung Exynos 1380"
            hay.contains("s5e8825") || hay.contains("exynos1280") -> "Samsung Exynos 1280"
            hay.contains("s5e9925") || hay.contains("exynos2200") -> "Samsung Exynos 2200"

            // Google Tensor
            hay.contains("laguna") || hay.contains("gs501") -> "Google Tensor G5"
            hay.contains("zumapro") || hay.contains("gs401") -> "Google Tensor G4"
            hay.contains("zuma") || hay.contains("gs301") -> "Google Tensor G3"
            hay.contains("gs201") || hay.contains("cloudripper") -> "Google Tensor G2"
            hay.contains("gs101") || hay.contains("slider") -> "Google Tensor G1"

            // HiSilicon Kirin
            hay.contains("kirin9020") -> "HiSilicon Kirin 9020"
            hay.contains("kirin9010") -> "HiSilicon Kirin 9010"
            hay.contains("kirin9000s") -> "HiSilicon Kirin 9000S"
            hay.contains("kirin9000") -> "HiSilicon Kirin 9000"
            hay.contains("kirin990") -> "HiSilicon Kirin 990"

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
                hay.contains("dolby") || hay.contains("dap") || hay.contains("dax") ->
                    Triple("Dolby Atmos", true, true)
                hay.contains("dirac") ->
                    Triple("Dirac Audio", true, true)
                hay.contains("besloudness") || hay.contains("besaudenh") || hay.contains("bessurround") ->
                    Triple("MediaTek BesLoudness", true, true)
                hay.contains("oreality") || hay.contains("oplus") || hay.contains("heytap") ||
                    hay.contains("realsound") || hay.contains("holo audio") || hay.contains("oppo") ->
                    Triple("OPPO OReality", true, true)
                hay.contains("dts") ->
                    Triple("DTS:X Ultra", true, true)
                hay.contains("soundalive") || hay.contains("secsound") || hay.contains("adaptsound") ->
                    Triple("Samsung SoundAlive", true, true)
                hay.contains("histen") || hay.contains("audiokit") ->
                    Triple("Huawei/HONOR Histen", true, true)
                hay.contains("misound") || hay.contains("xiaomisound") || hay.contains("xiaomi") ->
                    Triple("Mi Sound", true, true)
                hay.contains("deepfield") || hay.contains("superaudio") || hay.contains("vivo") ->
                    Triple("Vivo DeepField", true, true)
                hay.contains("audiowizard") || hay.contains("asus") ->
                    Triple("ASUS AudioWizard", true, true)
                hay.contains("waves") || hay.contains("maxx") ->
                    Triple("Waves MaxxAudio", true, true)
                hay.contains("nxp") || hay.contains("cirrus") || hay.contains("cs35l") ||
                    hay.contains("cs431") || hay.contains("goodix") || hay.contains("tfa") ||
                    hay.contains("awinic") || hay.contains("aw88") || hay.contains("tas25") ||
                    hay.contains("wsa") || hay.contains("sabre") || hay.contains("ak43") ->
                    Triple("SmartPA / DAC", true, false)
                hay.contains("qualcomm") || hay.contains("qti") || hay.contains("qcom") ||
                    hay.contains("aqstic") || hay.contains("audioreach") || hay.contains("hexagon") ->
                    Triple("Qualcomm DSP", true, false)
                hay.contains("aurisys") ->
                    Triple("MediaTek Aurisys", true, false)
                hay.contains("mediatek") || hay.contains("mtk") ->
                    Triple("MediaTek DSP", true, false)
                hay.contains("samsung") || hay.contains("uhq") ->
                    Triple("Samsung Audio", true, false)
                hay.contains("sony") || hay.contains("dsee") || hay.contains("clearaudio") ->
                    Triple("Sony Audio", true, false)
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

    fun collectDetectedSuites(
        playbackEffects: List<HardwareEffectDescriptor>,
        halProbe: AudioHalProbe
    ): List<String> {
        val suites = LinkedHashSet<String>()
        playbackEffects.filter { it.isPotentialConflict }.forEach { suites.add(it.vendorTag) }
        if (halProbe.mtkBesLoudness) suites.add("MediaTek BesLoudness")
        if (halProbe.dolbySysprop) suites.add("Dolby Atmos")
        if (halProbe.diracSysprop) suites.add("Dirac Audio")
        if (halProbe.miSoundSysprop) suites.add("Mi Sound")
        if (halProbe.oplusAudioSysprop) suites.add("OPPO OReality")
        if (halProbe.histenSysprop) suites.add("Huawei/HONOR Histen")
        if (halProbe.asusAudioWizardSysprop) suites.add("ASUS AudioWizard")
        return suites.toList()
    }

    fun buildChipsetDspProfile(
        vendor: ChipsetVendor,
        socDisplayName: String,
        isHiResCapable: Boolean,
        effects: List<HardwareEffectDescriptor> = emptyList(),
        halProbe: AudioHalProbe = AudioHalProbe(),
        audioLatencyMs: Float = 0f,
        isOffloadSupported: Boolean = false,
        activeRoute: OutputRoute = OutputRoute.SPEAKER
    ): ChipsetDspProfile {
        val playbackEffects = effects.filter { it.isPlaybackEffect }
        val suites = collectDetectedSuites(playbackEffects, halProbe)
        val hasSmartPa = halProbe.speakerProtEnabled ||
            halProbe.smartPaChipHint.isNotBlank() ||
            playbackEffects.any { it.vendorTag == "SmartPA / DAC" }
        val hasBesLoudness = halProbe.mtkBesLoudness ||
            playbackEffects.any { it.vendorTag == "MediaTek BesLoudness" }
        val hasDedicatedHiFi = halProbe.vivoHiFiDac || halProbe.genericHiFi
        val driverFamily = resolveAudioDriverFamily(vendor, playbackEffects, halProbe)
        val detectedDrivers = collectDriverBadges(vendor, driverFamily, playbackEffects, halProbe)

        val baseFrameMs = when {
            isHiResCapable -> 10f
            vendor == ChipsetVendor.QUALCOMM -> 10f
            vendor == ChipsetVendor.MEDIATEK -> 15f
            vendor == ChipsetVendor.UNISOC -> 18f
            vendor == ChipsetVendor.SAMSUNG_EXYNOS ||
                vendor == ChipsetVendor.GOOGLE_TENSOR ||
                vendor == ChipsetVendor.KIRIN -> 12f
            else -> 12f
        }

        // Adapt frame duration smoothly to real hardware buffer latency when reported (> 0 ms)
        val adaptedFrameMs = if (audioLatencyMs > 0f) {
            val routePad = if (activeRoute == OutputRoute.BLUETOOTH && !isHiResCapable) 2f else 0f
            val target = baseFrameMs + routePad
            when {
                isHiResCapable && activeRoute == OutputRoute.USB_AUDIO -> 10f
                audioLatencyMs > target -> audioLatencyMs.coerceAtMost(20f)
                else -> target.coerceIn(10f, 20f)
            }
        } else {
            baseFrameMs
        }

        val isUsbHiRes = activeRoute == OutputRoute.USB_AUDIO && isHiResCapable
        val favorFreqResolution = when {
            isUsbHiRes -> true
            vendor == ChipsetVendor.UNISOC -> false
            hasBesLoudness && !isHiResCapable -> false
            else -> true
        }

        val (mbcRatioScale, mbcPostGainScale, headroomOffsetDb, limiterFloorDb, oemPolicyNote) = when {
            isUsbHiRes -> PolicyTuple(
                mbcRatioScale = 0.70f,
                mbcPostGainScale = 0.65f,
                headroomOffsetDb = 0f,
                limiterFloorDb = -0.5f,
                note = "USB DAC Hi-Res: giữ tối đa độ động, nén MBC cực nhẹ"
            )
            hasBesLoudness -> PolicyTuple(
                mbcRatioScale = 0.65f,
                mbcPostGainScale = 0.60f,
                headroomOffsetDb = -1.5f,
                limiterFloorDb = -1.5f,
                note = "Chống chồng nén MediaTek BesLoudness (hạ headroom -1.5 dB, giảm MBC)"
            )
            driverFamily == AudioDriverFamily.SAMSUNG_SOUNDALIVE && suites.isNotEmpty() -> PolicyTuple(
                mbcRatioScale = 0.80f,
                mbcPostGainScale = 0.78f,
                headroomOffsetDb = -1.0f,
                limiterFloorDb = -1.1f,
                note = "Tương thích Samsung SoundAlive/Dolby (bảo vệ headroom -1.0 dB)"
            )
            driverFamily == AudioDriverFamily.XIAOMI_MISOUND && suites.isNotEmpty() -> PolicyTuple(
                mbcRatioScale = 0.82f,
                mbcPostGainScale = 0.80f,
                headroomOffsetDb = -0.8f,
                limiterFloorDb = -1.0f,
                note = "Tối ưu Xiaomi MiSound/Harman (cân bằng headroom -0.8 dB)"
            )
            driverFamily == AudioDriverFamily.OPLUS_OREALITY && suites.isNotEmpty() -> PolicyTuple(
                mbcRatioScale = 0.80f,
                mbcPostGainScale = 0.78f,
                headroomOffsetDb = -1.0f,
                limiterFloorDb = -1.1f,
                note = "Tương thích OPLUS OReality/Dirac (giảm nén chồng -1.0 dB)"
            )
            driverFamily == AudioDriverFamily.VIVO_HIFI && (hasDedicatedHiFi || isHiResCapable) -> PolicyTuple(
                mbcRatioScale = 0.78f,
                mbcPostGainScale = 0.75f,
                headroomOffsetDb = if (suites.isNotEmpty()) -0.6f else 0f,
                limiterFloorDb = -0.7f,
                note = "Chế độ Vivo Hi-Fi DAC: ưu tiên dải động rộng và độ sạch"
            )
            driverFamily == AudioDriverFamily.HUAWEI_HISTEN && suites.isNotEmpty() -> PolicyTuple(
                mbcRatioScale = 0.80f,
                mbcPostGainScale = 0.78f,
                headroomOffsetDb = -1.0f,
                limiterFloorDb = -1.2f,
                note = "Tương thích Huawei/HONOR Histen (chống bơm tiếng -1.0 dB)"
            )
            suites.isNotEmpty() -> PolicyTuple(
                mbcRatioScale = 0.82f,
                mbcPostGainScale = 0.80f,
                headroomOffsetDb = -0.8f,
                limiterFloorDb = -1.1f,
                note = "Chống xung đột ${suites.first()} (bảo vệ headroom -0.8 dB)"
            )
            isHiResCapable -> PolicyTuple(
                mbcRatioScale = 0.78f,
                mbcPostGainScale = 0.75f,
                headroomOffsetDb = 0f,
                limiterFloorDb = -0.6f,
                note = "Hi-Res DAC (${adaptedFrameMs.toInt()}ms, giữ nguyên độ động)"
            )
            vendor == ChipsetVendor.UNISOC -> PolicyTuple(
                mbcRatioScale = 0.80f,
                mbcPostGainScale = 0.80f,
                headroomOffsetDb = -0.8f,
                limiterFloorDb = -1.5f,
                note = "Unisoc Safe Buffer (${adaptedFrameMs.toInt()}ms, ưu tiên ổn định chống rè)"
            )
            else -> PolicyTuple(
                mbcRatioScale = 1.0f,
                mbcPostGainScale = 1.0f,
                headroomOffsetDb = 0f,
                limiterFloorDb = -0.8f,
                note = when (vendor) {
                    ChipsetVendor.QUALCOMM -> "Qualcomm Hexagon (${adaptedFrameMs.toInt()}ms, độ chính xác tần số cao)"
                    ChipsetVendor.MEDIATEK -> "MediaTek Aurisys Stable (${adaptedFrameMs.toInt()}ms, chống giật đa nhiệm)"
                    ChipsetVendor.SAMSUNG_EXYNOS, ChipsetVendor.GOOGLE_TENSOR, ChipsetVendor.KIRIN ->
                        "${vendor.shortBadge} Balanced DSP (${adaptedFrameMs.toInt()}ms)"
                    else -> "Android DSP Chuẩn (${adaptedFrameMs.toInt()}ms)"
                }
            )
        }

        val tuningSummary = when {
            isHiResCapable && suites.isEmpty() ->
                "Hi-Res DAC (${adaptedFrameMs.toInt()}ms, độ phân giải tần số cao, nén nhẹ giữ độ động)"
            else -> "${driverFamily.displayName} • $oemPolicyNote"
        }

        val recommendHybrid = isOffloadSupported && vendor in setOf(
            ChipsetVendor.QUALCOMM,
            ChipsetVendor.MEDIATEK,
            ChipsetVendor.SAMSUNG_EXYNOS,
            ChipsetVendor.GOOGLE_TENSOR
        )

        return ChipsetDspProfile(
            vendor = vendor,
            socDisplayName = socDisplayName,
            preferredFrameDurationMs = adaptedFrameMs,
            favorFrequencyResolution = favorFreqResolution,
            hiResMode = isHiResCapable || hasDedicatedHiFi,
            tuningSummary = tuningSummary,
            driverFamily = driverFamily,
            oemOptimizationLabel = oemPolicyNote,
            mbcRatioScale = mbcRatioScale,
            mbcPostGainScale = mbcPostGainScale,
            headroomOffsetDb = headroomOffsetDb,
            limiterFloorDb = limiterFloorDb,
            hasSmartPaHardware = hasSmartPa,
            hasBesLoudness = hasBesLoudness,
            recommendHybridForOffload = recommendHybrid,
            detectedDrivers = detectedDrivers
        )
    }

    private data class PolicyTuple(
        val mbcRatioScale: Float,
        val mbcPostGainScale: Float,
        val headroomOffsetDb: Float,
        val limiterFloorDb: Float,
        val note: String
    )

    internal fun resolveAudioDriverFamily(
        vendor: ChipsetVendor,
        playbackEffects: List<HardwareEffectDescriptor>,
        halProbe: AudioHalProbe
    ): AudioDriverFamily {
        val oem = "${halProbe.manufacturer} ${halProbe.brand}".lowercase(Locale.US)
        val tags = playbackEffects.map { it.vendorTag }.toSet()

        return when {
            tags.contains("Samsung SoundAlive") || oem.contains("samsung") ->
                AudioDriverFamily.SAMSUNG_SOUNDALIVE
            tags.contains("Mi Sound") || halProbe.miSoundSysprop ||
                oem.contains("xiaomi") || oem.contains("redmi") || oem.contains("poco") ->
                AudioDriverFamily.XIAOMI_MISOUND
            tags.contains("OPPO OReality") || halProbe.oplusAudioSysprop ||
                oem.contains("oppo") || oem.contains("realme") || oem.contains("oneplus") ->
                AudioDriverFamily.OPLUS_OREALITY
            tags.contains("Vivo DeepField") || halProbe.vivoHiFiDac ||
                oem.contains("vivo") || oem.contains("iqoo") ->
                AudioDriverFamily.VIVO_HIFI
            tags.contains("Huawei/HONOR Histen") || halProbe.histenSysprop ||
                oem.contains("huawei") || oem.contains("honor") ->
                AudioDriverFamily.HUAWEI_HISTEN
            tags.contains("Sony Audio") || oem.contains("sony") ->
                AudioDriverFamily.SONY_AUDIO
            tags.contains("ASUS AudioWizard") || halProbe.asusAudioWizardSysprop ||
                oem.contains("asus") ->
                AudioDriverFamily.ASUS_AUDIOWIZARD
            vendor == ChipsetVendor.GOOGLE_TENSOR ->
                AudioDriverFamily.GOOGLE_AOC
            vendor == ChipsetVendor.MEDIATEK || tags.contains("MediaTek Aurisys") ||
                tags.contains("MediaTek BesLoudness") || halProbe.mtkBesLoudness ->
                AudioDriverFamily.MEDIATEK_AURISYS
            vendor == ChipsetVendor.QUALCOMM || tags.contains("Qualcomm DSP") ->
                AudioDriverFamily.QUALCOMM_AQSTIC
            else -> AudioDriverFamily.AOSP_STANDARD
        }
    }

    private fun collectDriverBadges(
        vendor: ChipsetVendor,
        driverFamily: AudioDriverFamily,
        playbackEffects: List<HardwareEffectDescriptor>,
        halProbe: AudioHalProbe
    ): List<String> {
        val badges = LinkedHashSet<String>()
        when (vendor) {
            ChipsetVendor.QUALCOMM -> badges.add("Qualcomm Hexagon / Aqstic")
            ChipsetVendor.MEDIATEK -> badges.add(if (halProbe.mtkAurisys) "MediaTek Aurisys DSP" else "MediaTek Audio DSP")
            ChipsetVendor.SAMSUNG_EXYNOS -> badges.add("Samsung Exynos ABX")
            ChipsetVendor.GOOGLE_TENSOR -> badges.add("Google AoC DSP")
            ChipsetVendor.KIRIN -> badges.add("HiSilicon Hi-Fi DSP")
            ChipsetVendor.UNISOC -> badges.add("Unisoc Audio HAL")
            ChipsetVendor.OTHER -> badges.add("AOSP AudioFlinger")
        }
        if (driverFamily != AudioDriverFamily.AOSP_STANDARD &&
            driverFamily != AudioDriverFamily.QUALCOMM_AQSTIC &&
            driverFamily != AudioDriverFamily.MEDIATEK_AURISYS &&
            driverFamily != AudioDriverFamily.GOOGLE_AOC
        ) {
            badges.add(driverFamily.displayName)
        }
        if (halProbe.smartPaChipHint.isNotBlank()) {
            badges.add(halProbe.smartPaChipHint)
        } else if (halProbe.speakerProtEnabled) {
            badges.add("SmartPA Speaker Protection")
        }
        if (halProbe.vivoHiFiDac) badges.add("Vivo Hi-Fi DAC")
        if (halProbe.mtkBesLoudness) badges.add("BesLoudness")
        playbackEffects
            .filter { it.isVendorHardware }
            .map { it.vendorTag }
            .distinct()
            .take(3)
            .forEach { badges.add(it) }
        return badges.toList()
    }

    private fun buildDriverSummary(
        vendor: ChipsetVendor,
        playbackEffects: List<HardwareEffectDescriptor>,
        halProbe: AudioHalProbe,
        offloadSupported: Boolean,
        spatialAvailable: Boolean
    ): String {
        val tags = playbackEffects.filter { it.isVendorHardware }.map { it.vendorTag }.distinct()
        val parts = ArrayList<String>()
        when (vendor) {
            ChipsetVendor.QUALCOMM -> parts.add("Hexagon / Aqstic")
            ChipsetVendor.MEDIATEK -> parts.add(if (halProbe.mtkAurisys) "MTK Aurisys DSP" else "MTK Audio DSP")
            ChipsetVendor.SAMSUNG_EXYNOS -> parts.add("Exynos ABX DSP")
            ChipsetVendor.GOOGLE_TENSOR -> parts.add("AoC Audio DSP")
            ChipsetVendor.KIRIN -> parts.add("HiSilicon Hi-Fi DSP")
            ChipsetVendor.UNISOC -> parts.add("Unisoc Audio")
            ChipsetVendor.OTHER -> parts.add("AOSP AudioFlinger")
        }
        if (halProbe.smartPaChipHint.isNotBlank()) {
            parts.add(halProbe.smartPaChipHint)
        } else if (halProbe.speakerProtEnabled) {
            parts.add("SmartPA")
        }
        if (tags.isNotEmpty()) parts.add(tags.take(2).joinToString(" + "))
        if (offloadSupported) parts.add("Offload")
        if (spatialAvailable) parts.add("Spatializer")
        return parts.distinct().joinToString(" • ")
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
