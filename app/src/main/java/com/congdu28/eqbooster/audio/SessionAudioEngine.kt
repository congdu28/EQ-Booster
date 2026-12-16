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
        isSpeakerRoute: Boolean,
        enabled: Boolean
    )

    fun setEnabled(enabled: Boolean)
    fun release()
}

object AudioEngineFactory {
    fun create(
        sessionId: Int,
        mode: EngineMode,
        dspProfile: ChipsetDspProfile? = null
    ): SessionAudioEngine {
        val preferDynamics = when (mode) {
            EngineMode.AUTO, EngineMode.DYNAMICS_PROCESSING -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
            EngineMode.LEGACY -> false
        }

        if (preferDynamics && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                return DynamicsProcessingEngine(sessionId, dspProfile)
            }
        }
        return LegacyAudioEffectEngine(sessionId)
    }
}

@RequiresApi(Build.VERSION_CODES.P)
class DynamicsProcessingEngine(
    private val sessionId: Int,
    private val dspProfile: ChipsetDspProfile? = null
) : SessionAudioEngine {
    private val processor: DynamicsProcessing
    private val channelCount: Int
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
        else -> "Dynamics 10-Band • ${dspProfile.vendor.shortBadge}"
    }

    init {
        val (created, channels) = createProcessor(sessionId)
        processor = created
        channelCount = channels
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

        val hiRes = dspProfile?.hiResMode == true
        val mbcActive = loudnessMb > 50 || bassStrength > 350
        val mbcRatio = when {
            !mbcActive -> 1.0f
            hiRes -> 1.3f + (loudnessMb / 1000f) * 0.45f
            else -> 1.55f + (loudnessMb / 1000f) * 0.75f
        }
        val mbcThreshold = if (mbcActive) -20f - (loudnessMb / 1000f) * 6f else 0f
        val mbcPostGain = if (mbcActive) {
            (loudnessMb / 1000f) * (if (hiRes) 1.2f else 1.8f)
        } else 0f

        mbcStage.isEnabled = mbcActive
        for (i in 0 until 3) {
            val mbcBand = mbcStage.getBand(i)
            mbcBand.isEnabled = mbcActive
            mbcBand.ratio = mbcRatio
            mbcBand.threshold = mbcThreshold
            mbcBand.postGain = mbcPostGain
            mbcStage.setBand(i, mbcBand)
        }
        runCatching { processor.setMbcAllChannelsTo(mbcStage) }

        // Brickwall anti-clipping limiter
        limiterStage.isEnabled = limiterEnabled
        limiterStage.threshold = limiterThresholdDb.coerceIn(-6f, -0.5f)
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

    override fun release() {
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

    private fun createProcessor(sessionId: Int): Pair<DynamicsProcessing, Int> {
        return try {
            val cfg2 = buildConfig(channelCount = 2)
            DynamicsProcessing(0, sessionId, cfg2) to 2
        } catch (_: Throwable) {
            val cfg1 = buildConfig(channelCount = 1)
            DynamicsProcessing(0, sessionId, cfg1) to 1
        }
    }

    private fun buildConfig(channelCount: Int): DynamicsProcessing.Config {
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
            true,
            3,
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

class LegacyAudioEffectEngine(sessionId: Int) : SessionAudioEngine {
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
        lastSafeBass = (bassStrength * 0.4f).roundToInt().coerceIn(0, 500)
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
                val maxSafeMb = if (limiterEnabled) {
                    (850 - (maxBoost * 35f).roundToInt()).coerceIn(200, 850)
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

    override fun release() {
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
