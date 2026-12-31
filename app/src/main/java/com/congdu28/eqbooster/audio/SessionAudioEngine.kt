package com.congdu28.eqbooster.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.os.Build
import androidx.annotation.RequiresApi
import com.congdu28.eqbooster.model.ChipsetDspProfile
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.EQ_PRE_CUTOFF_FREQUENCIES_HZ
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.EqCurveCalculator
import kotlin.math.abs
import kotlin.math.roundToInt

interface SessionAudioEngine {
    val engineName: String
    fun apply(
        bandsDb: List<Float>,
        effectivePreAmpDb: Float,
        bassStrength: Int,
        loudnessMb: Int,
        virtualizerStrength: Int,
        limiterEnabled: Boolean,
        limiterThresholdDb: Float,
        channelBalance: Float,
        mbcEnabled: Boolean,
        isSpeakerRoute: Boolean,
        enabled: Boolean
    )

    fun setEnabled(enabled: Boolean)
    fun hasControl(): Boolean
    fun release()
}

object AudioEngineFactory {
    fun create(
        sessionId: Int,
        mode: EngineMode,
        dspProfile: ChipsetDspProfile? = null,
        onControlLost: ((Int) -> Unit)? = null
    ): SessionAudioEngine {
        val preferDynamics = when (mode) {
            EngineMode.AUTO, EngineMode.DYNAMICS_PROCESSING -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
            EngineMode.LEGACY -> false
        }

        if (preferDynamics && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                return DynamicsProcessingEngine(sessionId, dspProfile, onControlLost)
            }
        }
        return LegacyAudioEffectEngine(sessionId, dspProfile, onControlLost)
    }
}

@RequiresApi(Build.VERSION_CODES.P)
class DynamicsProcessingEngine(
    private val sessionId: Int,
    private val dspProfile: ChipsetDspProfile? = null,
    private val onControlLost: ((Int) -> Unit)? = null
) : SessionAudioEngine {
    private val processor: DynamicsProcessing
    private val channelCount: Int
    private val mbcSupported: Boolean
    private var virtualizer: Virtualizer? = null
    private var virtualizerUnsupported = false
    private var lastVirtualizerStrength = 0

    // Pre-allocated mutable native-wrapper stages reused across slider frames (zero GC churn)
    private val preEqStage = DynamicsProcessing.Eq(true, true, EQ_BAND_COUNT).apply {
        for (i in 0 until EQ_BAND_COUNT) {
            setBand(i, DynamicsProcessing.EqBand(true, EQ_PRE_CUTOFF_FREQUENCIES_HZ[i], 0f))
        }
    }
    private val mbcCutoffs = floatArrayOf(220f, 3200f, 20000f)
    private val mbcStage = DynamicsProcessing.Mbc(true, true, 3).apply {
        for (i in 0 until 3) {
            setBand(i, DynamicsProcessing.MbcBand(false, mbcCutoffs[i], 3f, 75f, 1.0f, 0f, 6f, -90f, 1f, 0f, 0f))
        }
    }
    private val limiterStage = DynamicsProcessing.Limiter(true, true, 0, 1.0f, 80.0f, 20.0f, -1.0f, 0f)

    override val engineName: String = when {
        dspProfile == null -> "Dynamics 10-Band"
        dspProfile.hiResMode -> "Dynamics 10-Band • Hi-Res"
        dspProfile.hasSmartPaHardware -> "Dynamics 10-Band • ${dspProfile.vendor.shortBadge} SmartPA"
        else -> "Dynamics 10-Band • ${dspProfile.vendor.shortBadge}"
    }

    init {
        val (created, channels, hasMbc) = createProcessor(sessionId)
        processor = created
        channelCount = channels
        mbcSupported = hasMbc
        runCatching {
            processor.setControlStatusListener { _, controlGranted ->
                if (!controlGranted) {
                    onControlLost?.invoke(sessionId)
                }
            }
        }
    }

    override fun apply(
        bandsDb: List<Float>,
        effectivePreAmpDb: Float,
        bassStrength: Int,
        loudnessMb: Int,
        virtualizerStrength: Int,
        limiterEnabled: Boolean,
        limiterThresholdDb: Float,
        channelBalance: Float,
        mbcEnabled: Boolean,
        isSpeakerRoute: Boolean,
        enabled: Boolean
    ) {
        if (channelCount >= 2 && abs(channelBalance) > 0.02f) {
            val leftPenalty = if (channelBalance > 0f) channelBalance * 12f else 0f
            val rightPenalty = if (channelBalance < 0f) -channelBalance * 12f else 0f
            val perChannelApplied = runCatching {
                processor.setInputGainbyChannel(0, effectivePreAmpDb - leftPenalty)
                processor.setInputGainbyChannel(1, effectivePreAmpDb - rightPenalty)
            }.isSuccess
            if (!perChannelApplied) {
                runCatching { processor.setInputGainAllChannelsTo(effectivePreAmpDb) }
            }
        } else {
            runCatching { processor.setInputGainAllChannelsTo(effectivePreAmpDb) }
        }

        for (i in 0 until EQ_BAND_COUNT) {
            val band = preEqStage.getBand(i)
            band.gain = bandsDb.getOrElse(i) { 0f }
            preEqStage.setBand(i, band)
        }
        runCatching { processor.setPreEqAllChannelsTo(preEqStage) }

        if (mbcSupported) {
            val intensity = (loudnessMb / 1000f).coerceIn(0f, 1f)
            val hiRes = dspProfile?.hiResMode == true
            val ratioScale = (dspProfile?.mbcRatioScale ?: 1.0f).coerceIn(0.5f, 1.1f)
            val postGainScale = (dspProfile?.mbcPostGainScale ?: 1.0f).coerceIn(0.5f, 1.1f)

            mbcStage.isEnabled = mbcEnabled
            for (i in 0 until 3) {
                val mbcBand = mbcStage.getBand(i)
                mbcBand.isEnabled = mbcEnabled
                if (mbcEnabled) {
                    when (i) {
                        0 -> {
                            mbcBand.attackTime = 15f
                            mbcBand.releaseTime = 120f
                            mbcBand.kneeWidth = 6f
                            val baseRatio = if (hiRes) 1.45f + intensity * 0.35f else 1.75f + intensity * 0.55f
                            mbcBand.ratio = 1.0f + (baseRatio - 1.0f) * ratioScale
                            mbcBand.threshold = -16f - intensity * 5f
                            val basePost = if (isSpeakerRoute && limiterEnabled) {
                                0.3f + intensity * 0.6f
                            } else {
                                0.5f + intensity * 1.1f
                            }
                            mbcBand.postGain = basePost * postGainScale
                        }
                        1 -> {
                            mbcBand.attackTime = 8f
                            mbcBand.releaseTime = 85f
                            mbcBand.kneeWidth = 6f
                            val baseRatio = if (hiRes) 1.35f + intensity * 0.30f else 1.60f + intensity * 0.50f
                            mbcBand.ratio = 1.0f + (baseRatio - 1.0f) * ratioScale
                            mbcBand.threshold = -18f - intensity * 5f
                            mbcBand.postGain = (0.5f + intensity * 1.3f) * postGainScale
                        }
                        else -> {
                            mbcBand.attackTime = 5f
                            mbcBand.releaseTime = 70f
                            mbcBand.kneeWidth = 6f
                            val baseRatio = if (hiRes) 1.45f + intensity * 0.35f else 1.85f + intensity * 0.55f
                            mbcBand.ratio = 1.0f + (baseRatio - 1.0f) * ratioScale
                            mbcBand.threshold = -17f - intensity * 4f
                            mbcBand.postGain = (0.3f + intensity * 1.0f) * postGainScale
                        }
                    }
                } else {
                    mbcBand.ratio = 1.0f
                    mbcBand.postGain = 0f
                }
                mbcStage.setBand(i, mbcBand)
            }
            runCatching { processor.setMbcAllChannelsTo(mbcStage) }
        }

        // Brickwall anti-clipping limiter (respects driver-aware floor on BesLoudness/OEM DSPs)
        limiterStage.isEnabled = limiterEnabled
        val driverLimiterFloor = dspProfile?.limiterFloorDb ?: -0.5f
        val effectiveLimiterDb = if (limiterEnabled) {
            minOf(limiterThresholdDb, driverLimiterFloor).coerceIn(-6f, -0.5f)
        } else {
            limiterThresholdDb.coerceIn(-6f, -0.5f)
        }
        limiterStage.threshold = effectiveLimiterDb
        runCatching { processor.setLimiterAllChannelsTo(limiterStage) }
        runCatching { processor.enabled = enabled }

        val effectiveVirt = if (isSpeakerRoute && limiterEnabled) {
            virtualizerStrength.coerceAtMost(450)
        } else {
            virtualizerStrength
        }
        applyVirtualizer(effectiveVirt, enabled)
    }

    override fun setEnabled(enabled: Boolean) {
        runCatching { processor.enabled = enabled }
        runCatching { virtualizer?.enabled = enabled && lastVirtualizerStrength > 0 }
    }

    override fun hasControl(): Boolean {
        return runCatching { processor.hasControl() }.getOrDefault(false)
    }

    override fun release() {
        runCatching { processor.setControlStatusListener(null) }
        runCatching { processor.enabled = false }
        runCatching { processor.release() }
        releaseVirtualizer()
    }

    private fun applyVirtualizer(strength: Int, enabled: Boolean) {
        lastVirtualizerStrength = strength.coerceIn(0, 1000)
        if (lastVirtualizerStrength <= 0) {
            releaseVirtualizer()
            return
        }
        // Keep handle warm during transient A/B bypass to eliminate audible pop/click
        if (!enabled) {
            runCatching { virtualizer?.enabled = false }
            return
        }
        if (virtualizerUnsupported) return

        runCatching {
            val virt = virtualizer ?: Virtualizer(0, sessionId).also { virtualizer = it }
            if (virt.strengthSupported) {
                virt.setStrength(lastVirtualizerStrength.toShort())
            }
            virt.enabled = true
        }.onFailure {
            virtualizerUnsupported = true
            releaseVirtualizer()
        }
    }

    private fun releaseVirtualizer() {
        runCatching { virtualizer?.enabled = false }
        runCatching { virtualizer?.release() }
        virtualizer = null
    }

    private fun createProcessor(sessionId: Int): Triple<DynamicsProcessing, Int, Boolean> {
        val attempts = listOf(
            2 to true,
            2 to false,
            1 to true,
            1 to false
        )
        var lastError: Throwable? = null
        for ((ch, useMbc) in attempts) {
            try {
                val cfg = buildConfig(channelCount = ch, useMbc = useMbc)
                return Triple(DynamicsProcessing(0, sessionId, cfg), ch, useMbc)
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw (lastError ?: IllegalStateException("Cannot allocate DynamicsProcessing"))
    }

    private fun buildConfig(channelCount: Int, useMbc: Boolean): DynamicsProcessing.Config {
        val variant = if (dspProfile?.favorFrequencyResolution != false) {
            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION
        } else {
            DynamicsProcessing.VARIANT_FAVOR_TIME_RESOLUTION
        }

        val builder = DynamicsProcessing.Config.Builder(
            variant,
            channelCount,
            true,
            EQ_BAND_COUNT,
            useMbc,
            if (useMbc) 3 else 0,
            false,
            0,
            true
        )
        val frameMs = (dspProfile?.preferredFrameDurationMs ?: 10f).coerceIn(5f, 30f)
        runCatching { builder.setPreferredFrameDuration(frameMs) }

        val preEq = DynamicsProcessing.Eq(true, true, EQ_BAND_COUNT)
        for (i in 0 until EQ_BAND_COUNT) {
            preEq.setBand(i, DynamicsProcessing.EqBand(true, EQ_PRE_CUTOFF_FREQUENCIES_HZ[i], 0f))
        }
        builder.setPreEqAllChannelsTo(preEq)
        return builder.build()
    }
}

class LegacyAudioEffectEngine(
    private val sessionId: Int,
    private val dspProfile: ChipsetDspProfile? = null,
    private val onControlLost: ((Int) -> Unit)? = null
) : SessionAudioEngine {
    private val equalizer: Equalizer = Equalizer(0, sessionId)
    private var bassBoost: BassBoost? = runCatching { BassBoost(0, sessionId) }.getOrNull()
    private var loudnessEnhancer: LoudnessEnhancer? =
        runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
    private var virtualizer: Virtualizer? = null
    private var virtualizerUnsupported = false
    private val sessionIdRef = sessionId

    private var lastSafeBass = 0
    private var lastLoudnessGainMb = 0
    private var lastVirtualizerStrength = 0

    private val bandCenterFreqsHz: IntArray
    private val minLevelMb: Short
    private val maxLevelMb: Short

    override val engineName: String

    init {
        try {
            val numBands = equalizer.numberOfBands.toInt().coerceAtLeast(1)
            bandCenterFreqsHz = IntArray(numBands) { idx ->
                (equalizer.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(20)
            }
            val range = equalizer.bandLevelRange
            minLevelMb = range.getOrElse(0) { (-1500).toShort() }
            maxLevelMb = range.getOrElse(1) { 1500.toShort() }
            engineName = "Legacy ${numBands}-Band"
            runCatching {
                equalizer.setControlStatusListener { _, controlGranted ->
                    if (!controlGranted) {
                        onControlLost?.invoke(sessionId)
                    }
                }
            }
        } catch (t: Throwable) {
            release()
            throw t
        }
    }

    override fun apply(
        bandsDb: List<Float>,
        effectivePreAmpDb: Float,
        bassStrength: Int,
        loudnessMb: Int,
        virtualizerStrength: Int,
        limiterEnabled: Boolean,
        limiterThresholdDb: Float,
        channelBalance: Float,
        mbcEnabled: Boolean,
        isSpeakerRoute: Boolean,
        enabled: Boolean
    ) {
        val mapped = EqCurveCalculator.mapTenBandsToLegacyBands(
            tenBandGainsDb = bandsDb,
            targetBandCenterFreqsHz = bandCenterFreqsHz,
            minLevelMb = minLevelMb,
            maxLevelMb = maxLevelMb
        )
        mapped.forEachIndexed { idx, levelMb ->
            runCatching { equalizer.setBandLevel(idx.toShort(), levelMb) }
        }
        runCatching { equalizer.enabled = enabled }

        // Avoid double-bass distortion since bandsDb already carries the low-shelf boost
        val besLoudnessGuard = dspProfile?.hasBesLoudness == true
        val bassScale = if (besLoudnessGuard) 0.25f else 0.4f
        lastSafeBass = (bassStrength * bassScale).roundToInt().coerceIn(0, if (besLoudnessGuard) 350 else 500)
        bassBoost?.let { bb ->
            runCatching {
                if (bb.strengthSupported) {
                    bb.setStrength(lastSafeBass.toShort())
                }
                bb.enabled = enabled && lastSafeBass > 0
            }
        }

        loudnessEnhancer?.let { le ->
            runCatching {
                val maxBoost = bandsDb.maxOrNull()?.coerceAtLeast(0f) ?: 0f
                val baseCapMb = if (besLoudnessGuard) 650 else 850
                val maxSafeMb = if (limiterEnabled) {
                    (baseCapMb - (maxBoost * 35f).roundToInt()).coerceIn(150, baseCapMb)
                } else {
                    1000
                }
                val targetGainMb = (effectivePreAmpDb * 100f).roundToInt().coerceIn(0, maxSafeMb)
                lastLoudnessGainMb = targetGainMb
                le.setTargetGain(targetGainMb)
                le.enabled = enabled && targetGainMb > 0
            }
        }

        val effectiveVirt = if (isSpeakerRoute && limiterEnabled) {
            virtualizerStrength.coerceAtMost(450)
        } else {
            virtualizerStrength
        }
        lastVirtualizerStrength = effectiveVirt.coerceIn(0, 1000)
        if (lastVirtualizerStrength <= 0) {
            releaseVirtualizer()
        } else if (!enabled) {
            runCatching { virtualizer?.enabled = false }
        } else if (!virtualizerUnsupported) {
            runCatching {
                val virt = virtualizer ?: Virtualizer(0, sessionIdRef).also { virtualizer = it }
                if (virt.strengthSupported) {
                    virt.setStrength(lastVirtualizerStrength.toShort())
                }
                virt.enabled = true
            }.onFailure {
                virtualizerUnsupported = true
                releaseVirtualizer()
            }
        }
    }

    override fun setEnabled(enabled: Boolean) {
        runCatching { equalizer.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && lastSafeBass > 0 }
        runCatching { loudnessEnhancer?.enabled = enabled && lastLoudnessGainMb > 0 }
        runCatching { virtualizer?.enabled = enabled && lastVirtualizerStrength > 0 }
    }

    override fun hasControl(): Boolean {
        return runCatching { equalizer.hasControl() }.getOrDefault(false)
    }

    override fun release() {
        runCatching { equalizer.setControlStatusListener(null) }
        runCatching { equalizer.enabled = false; equalizer.release() }
        runCatching { bassBoost?.enabled = false; bassBoost?.release() }
        runCatching { loudnessEnhancer?.enabled = false; loudnessEnhancer?.release() }
        releaseVirtualizer()
        bassBoost = null
        loudnessEnhancer = null
    }

    private fun releaseVirtualizer() {
        runCatching { virtualizer?.enabled = false }
        runCatching { virtualizer?.release() }
        virtualizer = null
    }
}
