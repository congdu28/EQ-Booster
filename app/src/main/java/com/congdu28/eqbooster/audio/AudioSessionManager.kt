package com.congdu28.eqbooster.audio

import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.AudioBrandTuning
import com.congdu28.eqbooster.model.BoostMode
import com.congdu28.eqbooster.model.ChipsetDspProfile
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.EqProfileSettings
import com.congdu28.eqbooster.model.OutputRoute
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.model.SpeakerType

data class SessionApplySnapshot(
    val activeEngineLabel: String,
    val attachedSessionsCount: Int,
    val globalSessionAttached: Boolean,
    val appliedBandsDb: List<Float>,
    val effectivePreAmpDb: Float,
    val isIdleSuspended: Boolean = false,
    val selfHealCount: Int = 0,
    val statusMessage: String,
    val lastError: String?
)

class AudioSessionManager(
    private val onControlLost: ((Int) -> Unit)? = null
) {
    private val engines = LinkedHashMap<Int, SessionAudioEngine>()
    private val activeAppSessions = LinkedHashSet<Int>()

    private var lastSettings: AppSettings = AppSettings()
    private var lastProfile: EqProfileSettings = EqProfileSettings()
    private var lastDeviceProfile: DeviceProfile? = null
    private var lastBoostMode: BoostMode? = null
    private var lastBrandTuning: AudioBrandTuning? = null
    private var lastDspProfile: ChipsetDspProfile? = null
    private var lastOutputRoute: OutputRoute = OutputRoute.SPEAKER
    private var isBypassed: Boolean = false
    private var isIdleSuspended: Boolean = false
    private var selfHealCount: Int = 0
    private var lastErrorMessage: String? = null

    @Synchronized
    fun onSessionOpened(sessionId: Int): SessionApplySnapshot {
        if (sessionId > 0) {
            activeAppSessions.add(sessionId)
            if (isIdleSuspended) {
                isIdleSuspended = false
                ensureRequiredSessionsLocked()
            } else if (lastSettings.isMasterEnabled &&
                lastSettings.sessionMode != SessionMode.GLOBAL_MIX &&
                !engines.containsKey(sessionId)
            ) {
                runCatching {
                    engines[sessionId] = AudioEngineFactory.create(
                        sessionId = sessionId,
                        mode = lastSettings.engineMode,
                        dspProfile = activeDspProfileLocked(),
                        onControlLost = onControlLost
                    )
                }.onFailure { err ->
                    lastErrorMessage = "Session $sessionId: ${err.message ?: err.javaClass.simpleName}"
                }
            }
        }
        return applyCurrentStateLocked()
    }

    @Synchronized
    fun onSessionClosed(sessionId: Int): SessionApplySnapshot {
        activeAppSessions.remove(sessionId)
        engines.remove(sessionId)?.release()
        return applyCurrentStateLocked()
    }

    @Synchronized
    fun applyConfiguration(
        settings: AppSettings,
        profile: EqProfileSettings,
        deviceProfile: DeviceProfile,
        boostMode: BoostMode,
        brandTuning: AudioBrandTuning,
        dspProfile: ChipsetDspProfile?,
        activeRoute: OutputRoute,
        bypassed: Boolean
    ): SessionApplySnapshot {
        val engineModeChanged = settings.engineMode != lastSettings.engineMode
        val sessionModeChanged = settings.sessionMode != lastSettings.sessionMode
        val chipsetOptChanged = settings.chipsetOptimizationEnabled != lastSettings.chipsetOptimizationEnabled
        val dspChanged = dspProfile?.hiResMode != lastDspProfile?.hiResMode ||
            dspProfile?.preferredFrameDurationMs != lastDspProfile?.preferredFrameDurationMs ||
            dspProfile?.favorFrequencyResolution != lastDspProfile?.favorFrequencyResolution ||
            dspProfile?.driverFamily != lastDspProfile?.driverFamily ||
            dspProfile?.hasSmartPaHardware != lastDspProfile?.hasSmartPaHardware

        lastSettings = settings
        lastProfile = profile
        lastDeviceProfile = deviceProfile
        lastBoostMode = boostMode
        lastBrandTuning = brandTuning
        lastDspProfile = dspProfile
        lastOutputRoute = activeRoute
        isBypassed = bypassed
        isIdleSuspended = false

        if (engineModeChanged || sessionModeChanged || chipsetOptChanged || dspChanged) {
            rebuildEnginesLocked()
        } else {
            ensureRequiredSessionsLocked()
        }

        return applyCurrentStateLocked()
    }

    @Synchronized
    fun setIdleSuspended(idle: Boolean): SessionApplySnapshot {
        if (idle) {
            isIdleSuspended = true
            releaseEnginesOnlyLocked()
            val effectiveBands = computeCurrentEffectiveBandsLocked()
            val effectivePreAmp = computeCurrentEffectivePreAmpLocked(effectiveBands)
            return buildSnapshotLocked(
                activeEngineLabel = "Nghỉ tiết kiệm pin",
                effectiveBands = effectiveBands,
                effectivePreAmp = effectivePreAmp
            )
        }
        if (isIdleSuspended) {
            isIdleSuspended = false
        }
        ensureRequiredSessionsLocked()
        return applyCurrentStateLocked()
    }

    @Synchronized
    fun healIfControlLost(): SessionApplySnapshot? {
        if (!lastSettings.isMasterEnabled || isIdleSuspended) return null

        val wantGlobal = lastSettings.sessionMode == SessionMode.GLOBAL_MIX ||
            lastSettings.sessionMode == SessionMode.HYBRID
        val missingGlobal = wantGlobal && !engines.containsKey(0)
        val lostControl = engines.values.any { engine -> !engine.hasControl() }
        if (!missingGlobal && !lostControl && engines.isNotEmpty()) {
            return null
        }

        selfHealCount++
        rebuildEnginesLocked()
        return applyCurrentStateLocked()
    }

    @Synchronized
    fun setBypassed(bypassed: Boolean): SessionApplySnapshot {
        isBypassed = bypassed
        val masterEnabled = lastSettings.isMasterEnabled && !bypassed
        val hasAppSessions = engines.keys.any { it > 0 }
        engines.forEach { (sid, engine) ->
            val enabledForSession = if (sid == 0 && lastSettings.sessionMode == SessionMode.HYBRID && hasAppSessions) {
                false
            } else {
                masterEnabled
            }
            engine.setEnabled(enabledForSession)
        }
        return buildSnapshotLocked(
            activeEngineLabel = engines.values.lastOrNull()?.engineName ?: "Chưa gắn luồng âm",
            effectiveBands = computeCurrentEffectiveBandsLocked(),
            effectivePreAmp = computeCurrentEffectivePreAmpLocked(computeCurrentEffectiveBandsLocked())
        )
    }

    @Synchronized
    fun releaseAll() {
        isIdleSuspended = false
        releaseEnginesOnlyLocked()
        activeAppSessions.clear()
    }

    private fun releaseEnginesOnlyLocked() {
        engines.values.forEach { runCatching { it.release() } }
        engines.clear()
    }

    private fun activeDspProfileLocked(): ChipsetDspProfile? {
        return if (lastSettings.chipsetOptimizationEnabled) lastDspProfile else null
    }

    private fun rebuildEnginesLocked() {
        releaseEnginesOnlyLocked()
        ensureRequiredSessionsLocked()
    }

    private fun ensureRequiredSessionsLocked() {
        lastErrorMessage = null
        if (!lastSettings.isMasterEnabled) {
            releaseEnginesOnlyLocked()
            return
        }
        val wantGlobal = lastSettings.sessionMode == SessionMode.GLOBAL_MIX ||
            lastSettings.sessionMode == SessionMode.HYBRID
        val wantAppSessions = lastSettings.sessionMode != SessionMode.GLOBAL_MIX
        val dsp = activeDspProfileLocked()

        if (wantGlobal && !engines.containsKey(0)) {
            runCatching {
                engines[0] = AudioEngineFactory.create(0, lastSettings.engineMode, dsp, onControlLost)
            }.onFailure { err ->
                lastErrorMessage = "Global Mix (session 0) không khả dụng trên ROM này: ${err.message ?: err.javaClass.simpleName}"
            }
        } else if (!wantGlobal) {
            engines.remove(0)?.release()
        }

        if (wantAppSessions) {
            for (sid in activeAppSessions) {
                if (!engines.containsKey(sid)) {
                    runCatching {
                        engines[sid] = AudioEngineFactory.create(sid, lastSettings.engineMode, dsp, onControlLost)
                    }.onFailure { err ->
                        lastErrorMessage = "Không thể gắn session $sid: ${err.message ?: err.javaClass.simpleName}"
                    }
                }
            }
        } else {
            val toRemove = engines.keys.filter { it > 0 }
            toRemove.forEach { sid -> engines.remove(sid)?.release() }
        }
    }

    private fun computeCurrentEffectiveBandsLocked(): List<Float> {
        val deviceProfile = lastDeviceProfile
        val deviceCurve = deviceProfile?.correctionCurve ?: List(EQ_BAND_COUNT) { 0f }
        val boostOffsets = lastBoostMode?.bandOffsetsDb ?: List(EQ_BAND_COUNT) { 0f }
        val brandOffsets = lastBrandTuning?.bandOffsetsDb ?: List(EQ_BAND_COUNT) { 0f }
        val isSpeakerRoute = lastOutputRoute == OutputRoute.SPEAKER
        val activeDsp = activeDspProfileLocked()
        val effectiveUserBands = if (lastProfile.manualEqEnabled) {
            lastProfile.userBandGainsDb
        } else {
            List(EQ_BAND_COUNT) { 0f }
        }
        val speakerProtection = EqCurveCalculator.resolveSpeakerProtectionLevel(
            isSpeakerRoute = isSpeakerRoute,
            limiterEnabled = lastProfile.limiterEnabled,
            speakerType = deviceProfile?.speakerType ?: SpeakerType.STEREO,
            hasSmartPaHardware = activeDsp?.hasSmartPaHardware == true
        )
        val duplicateSignature = deviceProfile?.speakerType == SpeakerType.SIGNATURE &&
            lastBrandTuning != null && lastBrandTuning?.id != "none"

        return EqCurveCalculator.computeEffectiveBands(
            deviceCurve = deviceCurve,
            boostOffsets = boostOffsets,
            userBands = effectiveUserBands,
            bassStrength = lastProfile.bassBoostStrength,
            trebleStrength = lastProfile.trebleBoostStrength,
            brandTuningOffsets = brandOffsets,
            brandTuningIntensity = lastProfile.audioBrandTuningIntensity,
            speakerProtectionLevel = speakerProtection,
            dampDuplicateSignature = duplicateSignature,
            softHeadroomGuard = lastProfile.limiterEnabled
        )
    }

    private fun computeCurrentEffectivePreAmpLocked(effectiveBands: List<Float>): Float {
        val recommendedPreAmp = lastDeviceProfile?.recommendedPreAmpDb ?: 0f
        val driverHeadroomOffset = activeDspProfileLocked()?.headroomOffsetDb ?: 0f
        return EqCurveCalculator.computeEffectivePreAmpDb(
            userPreAmpDb = lastProfile.preAmpDb,
            loudnessMb = lastProfile.loudnessBoostMb,
            deviceRecommendedPreAmp = recommendedPreAmp,
            effectiveBands = effectiveBands,
            limiterEnabled = lastProfile.limiterEnabled,
            driverHeadroomOffsetDb = driverHeadroomOffset
        )
    }

    private fun applyCurrentStateLocked(): SessionApplySnapshot {
        val isSpeakerRoute = lastOutputRoute == OutputRoute.SPEAKER
        val effectiveBands = computeCurrentEffectiveBandsLocked()
        val effectivePreAmp = computeCurrentEffectivePreAmpLocked(effectiveBands)

        if (!lastSettings.isMasterEnabled) {
            releaseEnginesOnlyLocked()
            return buildSnapshotLocked(
                activeEngineLabel = "Đang tạm nghỉ",
                effectiveBands = effectiveBands,
                effectivePreAmp = effectivePreAmp
            )
        }

        val masterEnabled = !isBypassed
        val hasAppSessions = engines.keys.any { it > 0 }
        var engineLabel = "Chưa gắn luồng âm"

        val iterator = engines.entries.iterator()
        while (iterator.hasNext()) {
            val (sid, engine) = iterator.next()
            // Avoid double-EQ distortion in HYBRID mode by yielding Global Mix (0) while app sessions are active
            val enabledForSession = if (sid == 0 && lastSettings.sessionMode == SessionMode.HYBRID && hasAppSessions) {
                false
            } else {
                masterEnabled
            }
            val result = runCatching {
                engine.apply(
                    bandsDb = effectiveBands,
                    effectivePreAmpDb = effectivePreAmp,
                    bassStrength = lastProfile.bassBoostStrength,
                    loudnessMb = lastProfile.loudnessBoostMb,
                    virtualizerStrength = lastProfile.virtualizerStrength,
                    limiterEnabled = lastProfile.limiterEnabled,
                    limiterThresholdDb = lastProfile.limiterThresholdDb,
                    channelBalance = lastProfile.channelBalance,
                    mbcEnabled = lastProfile.mbcEnabled,
                    isSpeakerRoute = isSpeakerRoute,
                    enabled = enabledForSession
                )
                engineLabel = engine.engineName
            }
            if (result.isFailure) {
                val err = result.exceptionOrNull()
                lastErrorMessage = "Lỗi áp DSP (session $sid): ${err?.message ?: err?.javaClass?.simpleName}"
                runCatching { engine.release() }
                iterator.remove()
            }
        }

        return buildSnapshotLocked(
            activeEngineLabel = engineLabel,
            effectiveBands = effectiveBands,
            effectivePreAmp = effectivePreAmp
        )
    }

    private fun buildSnapshotLocked(
        activeEngineLabel: String,
        effectiveBands: List<Float>,
        effectivePreAmp: Float
    ): SessionApplySnapshot {
        val globalAttached = engines.containsKey(0)
        val appSessionCount = engines.keys.count { it > 0 }

        val status = when {
            isBypassed -> "Đang nghe âm gốc (A/B Compare)"
            !lastSettings.isMasterEnabled -> "EQ đang tắt"
            isIdleSuspended -> "Đang chờ nhạc (tự bật khi phát)"
            engines.isEmpty() && lastSettings.sessionMode == SessionMode.SESSION_ONLY ->
                "Đang chờ app phát nhạc (Spotify, Zing, YouTube Music...)"
            engines.isEmpty() ->
                "Không khởi tạo được DSP trên phiên này (thử đổi chế độ trong Cài Đặt)"
            globalAttached && appSessionCount > 0 ->
                "Đang xử lý $appSessionCount app phát nhạc (Tránh trùng Global)"
            globalAttached ->
                "Đang xử lý Toàn hệ thống (Global Mix)"
            else ->
                "Đang xử lý $appSessionCount app phát nhạc"
        }

        return SessionApplySnapshot(
            activeEngineLabel = activeEngineLabel,
            attachedSessionsCount = appSessionCount,
            globalSessionAttached = globalAttached,
            appliedBandsDb = effectiveBands,
            effectivePreAmpDb = effectivePreAmp,
            isIdleSuspended = isIdleSuspended,
            selfHealCount = selfHealCount,
            statusMessage = status,
            lastError = lastErrorMessage
        )
    }
}
