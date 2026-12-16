package com.congdu28.eqbooster.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.os.Build
import com.congdu28.eqbooster.model.ChipsetDspProfile
import com.congdu28.eqbooster.model.ChipsetVendor
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.HardwareEffectDescriptor
import com.congdu28.eqbooster.model.OutputHardwareCaps
import com.congdu28.eqbooster.model.OutputRoute

object HardwareAudioInspector {

    fun inspect(context: Context, activeRoute: OutputRoute): HardwareAudioInfo {
        val socManufacturer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MANUFACTURER.orEmpty()
        } else {
            ""
        }
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty()
        } else {
            ""
        }
        val hardware = Build.HARDWARE.orEmpty()
        val board = Build.BOARD.orEmpty()

        val vendor = classifyChipset(socManufacturer, socModel, hardware, board)
        val socName = buildString {
            if (socManufacturer.isNotBlank()) append(socManufacturer.trim())
            if (socModel.isNotBlank()) {
                if (isNotEmpty()) append(' ')
                append(socModel.trim())
            }
        }.ifEmpty {
            val hw = listOf(hardware, board).filter { it.isNotBlank() }.distinct().joinToString(" / ")
            "${vendor.shortBadge} ($hw)".ifBlank { vendor.displayName }
        }

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val outputSampleRateHz = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)
            ?.toIntOrNull() ?: 48000
        val framesPerBuffer = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)
            ?.toIntOrNull() ?: 192

        val outputCaps = inspectOutputDeviceCaps(audioManager, activeRoute, outputSampleRateHz)

        val rawDescriptors = runCatching { AudioEffect.queryEffects() }.getOrNull().orEmpty()
        val rawTriples = rawDescriptors.map { desc ->
            Triple(
                desc.name.orEmpty().ifBlank { "Effect" },
                desc.implementor.orEmpty().ifBlank { "Unknown" },
                desc.connectMode.orEmpty().ifBlank { "Insert" }
            )
        }
        val effects = analyzeEffects(rawTriples)
        val hasVendorDsp = effects.any { it.isVendorHardware }
        val suites = effects.filter { it.isPotentialConflict }.map { it.vendorTag }.distinct()

        val dspProfile = buildChipsetDspProfile(
            vendor = vendor,
            socDisplayName = socName,
            isHiResCapable = outputCaps.isHiResCapable
        )

        return HardwareAudioInfo(
            vendor = vendor,
            socName = socName,
            hardwareBoard = "$hardware / $board".trim(' ', '/'),
            outputSampleRateHz = outputSampleRateHz,
            framesPerBuffer = framesPerBuffer,
            outputCaps = outputCaps,
            effects = effects,
            hasVendorHardwareDsp = hasVendorDsp,
            detectedSystemSuites = suites,
            dspProfile = dspProfile
        )
    }

    fun classifyChipset(
        socManufacturer: String,
        socModel: String,
        hardware: String,
        board: String
    ): ChipsetVendor {
        val hay = "$socManufacturer $socModel $hardware $board".lowercase()
        return when {
            hay.contains("qualcomm") || hay.contains("qcom") || hay.contains("snapdragon") ||
                hay.contains("msm") || hay.contains("sdm") || hay.contains("sm8") ||
                hay.contains("sm7") || hay.contains("sm6") || hay.contains("sm4") ||
                hay.contains("kona") || hay.contains("lahaina") || hay.contains("taro") ||
                hay.contains("kalama") || hay.contains("pineapple") ||
                Regex("\\bsun\\b").containsMatchIn(hay) ->
                ChipsetVendor.QUALCOMM

            hay.contains("mediatek") || hay.contains("mt6") || hay.contains("mt8") ||
                hay.contains("dimensity") || hay.contains("helio") ->
                ChipsetVendor.MEDIATEK

            hay.contains("exynos") || hay.contains("s5e") || hay.contains("universal") ||
                (hay.contains("samsung") && !hay.contains("qualcomm")) ->
                ChipsetVendor.SAMSUNG_EXYNOS

            hay.contains("tensor") || hay.contains("google") || hay.contains("gs1") ||
                hay.contains("gs2") || hay.contains("zuma") ->
                ChipsetVendor.GOOGLE_TENSOR

            hay.contains("kirin") || hay.contains("hisilicon") ->
                ChipsetVendor.KIRIN

            hay.contains("unisoc") || hay.contains("sprd") || hay.contains("ums") ->
                ChipsetVendor.UNISOC

            else -> ChipsetVendor.OTHER
        }
    }

    fun analyzeEffects(
        rawList: List<Triple<String, String, String>>
    ): List<HardwareEffectDescriptor> {
        return rawList.map { (name, implementor, connectMode) ->
            val hay = "$name $implementor".lowercase()
            val (vendorTag, isVendorHw, isConflict) = when {
                hay.contains("dolby") || hay.contains("dap") ->
                    Triple("Dolby Atmos", true, true)
                hay.contains("dirac") ->
                    Triple("Dirac Audio", true, true)
                hay.contains("soundalive") ->
                    Triple("Samsung SoundAlive", true, true)
                hay.contains("histen") ->
                    Triple("Huawei/HONOR Histen", true, true)
                hay.contains("misound") || hay.contains("xiaomi") ->
                    Triple("Mi Sound", true, true)
                hay.contains("qualcomm") || hay.contains("qti") || hay.contains("qcom") ->
                    Triple("Qualcomm DSP", true, false)
                hay.contains("mediatek") || hay.contains("mtk") ->
                    Triple("MediaTek DSP", true, false)
                hay.contains("samsung") ->
                    Triple("Samsung Audio", true, false)
                hay.contains("sony") || hay.contains("dsee") ->
                    Triple("Sony Audio", true, false)
                hay.contains("nxp") || hay.contains("cirrus") || hay.contains("goodix") ->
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
                isPotentialConflict = isConflict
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
