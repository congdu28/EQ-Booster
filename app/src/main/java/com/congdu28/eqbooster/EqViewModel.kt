package com.congdu28.eqbooster

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.congdu28.eqbooster.audio.EqForegroundService
import com.congdu28.eqbooster.audio.EqQuickSettingsTileService
import com.congdu28.eqbooster.audio.HardwareAudioInspector
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.data.DeviceProfileCatalog
import com.congdu28.eqbooster.data.EqRepository
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.AudioBrandTuning
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.BoostMode
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.CustomPreset
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.model.ThemeMode
import com.congdu28.eqbooster.update.AppUpdater
import com.congdu28.eqbooster.update.UpdateReleaseInfo
import com.congdu28.eqbooster.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EqViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = EqRepository.getInstance(appContext)

    val settings: StateFlow<AppSettings> = repository.settings
    val runtimeState: StateFlow<ServiceRuntimeState> = EqForegroundService.runtimeState
    val deviceProfiles: List<DeviceProfile> = repository.deviceProfiles
    val detectedDevice: DetectedDeviceInfo = repository.detectedDevice
    val boostModes: List<BoostMode> = BoostModesCatalog.all
    val audioBrandTunings: List<AudioBrandTuning> = AudioBrandTuningsCatalog.all

    private val _hardwareInfo = MutableStateFlow(
        EqForegroundService.hardwareInfo.value ?: HardwareAudioInspector.defaultPlaceholder()
    )
    val hardwareInfo: StateFlow<HardwareAudioInfo> = _hardwareInfo.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private var hasAutoPromptedVersion: String? = null
    private var isCheckInFlight = false

    init {
        refreshHardwareInfo(forceRefresh = false)
    }

    fun checkForUpdatesOnAppOpen() {
        val current = _updateState.value
        if (current is UpdateState.Downloading || current is UpdateState.ReadyToInstall) {
            return
        }
        if (current is UpdateState.Available && hasAutoPromptedVersion != current.info.versionName) {
            hasAutoPromptedVersion = current.info.versionName
            _showUpdateDialog.value = true
            return
        }
        checkForUpdates(silent = true)
    }

    fun checkForUpdates(silent: Boolean = false) {
        if (_updateState.value is UpdateState.Downloading || isCheckInFlight) {
            if (!silent) _showUpdateDialog.value = true
            return
        }
        isCheckInFlight = true
        viewModelScope.launch {
            try {
                if (!silent) {
                    _updateState.value = UpdateState.Checking
                    _showUpdateDialog.value = true
                }
                val result = AppUpdater.checkForUpdate(BuildConfig.VERSION_NAME, forceRefresh = !silent)
                result.onSuccess { info ->
                    if (info != null && info.isUpdateAvailable) {
                        val ready = _updateState.value as? UpdateState.ReadyToInstall
                        if (ready == null || ready.info.versionName != info.versionName) {
                            _updateState.value = UpdateState.Available(info)
                        }
                        if (silent) {
                            AppUpdater.postUpdateNotification(appContext, info)
                            if (hasAutoPromptedVersion != info.versionName) {
                                hasAutoPromptedVersion = info.versionName
                                _showUpdateDialog.value = true
                            }
                        }
                    } else if (info != null) {
                        if (!silent || _updateState.value is UpdateState.Idle) {
                            _updateState.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                        }
                    } else if (!silent) {
                        _updateState.value = UpdateState.UpToDate(BuildConfig.VERSION_NAME)
                    }
                }.onFailure { err ->
                    if (!silent) {
                        _updateState.value = UpdateState.Error(
                            AppUpdater.sanitizeErrorMessage(
                                err,
                                fallback = "Không thể kiểm tra bản mới. Kiểm tra lại kết nối mạng."
                            )
                        )
                    }
                }
            } finally {
                isCheckInFlight = false
            }
        }
    }

    fun openUpdateDialog() {
        if (_updateState.value is UpdateState.Idle) {
            checkForUpdates(silent = false)
        } else {
            _showUpdateDialog.value = true
        }
    }

    fun dismissUpdateDialog() {
        _showUpdateDialog.value = false
    }

    fun startUpdateDownload(info: UpdateReleaseInfo) {
        if (_updateState.value is UpdateState.Downloading) return
        _showUpdateDialog.value = true
        viewModelScope.launch {
            _updateState.value = UpdateState.Downloading(
                info = info,
                downloadedBytes = 0L,
                totalBytes = info.apkSizeBytes,
                progressFraction = 0f
            )
            val result = AppUpdater.downloadApk(appContext, info) { downloaded, total ->
                val fraction = if (total > 0L) downloaded.toFloat() / total.toFloat() else 0f
                _updateState.value = UpdateState.Downloading(
                    info = info,
                    downloadedBytes = downloaded,
                    totalBytes = total,
                    progressFraction = fraction
                )
            }
            result.onSuccess { apkFile ->
                val needsPermission = !AppUpdater.canRequestPackageInstalls(appContext)
                _updateState.value = UpdateState.ReadyToInstall(
                    info = info,
                    apkFile = apkFile,
                    needsInstallPermission = needsPermission
                )
                if (!needsPermission) {
                    AppUpdater.launchApkInstall(appContext, apkFile)
                }
            }.onFailure { err ->
                _updateState.value = UpdateState.Error(
                    AppUpdater.sanitizeErrorMessage(
                        err,
                        fallback = "Tải xuống bản cập nhật thất bại. Vui lòng thử lại."
                    )
                )
            }
        }
    }

    fun triggerInstallApk() {
        val current = _updateState.value as? UpdateState.ReadyToInstall ?: return
        if (!AppUpdater.canRequestPackageInstalls(appContext)) {
            _updateState.value = current.copy(needsInstallPermission = true)
            openInstallPermissionSettings()
            return
        }
        AppUpdater.launchApkInstall(appContext, current.apkFile)
    }

    fun openInstallPermissionSettings() {
        runCatching {
            appContext.startActivity(AppUpdater.createUnknownSourcesIntent(appContext))
        }
    }

    fun recheckInstallPermission() {
        val current = _updateState.value as? UpdateState.ReadyToInstall ?: return
        val canInstall = AppUpdater.canRequestPackageInstalls(appContext)
        if (current.needsInstallPermission && canInstall) {
            _updateState.value = current.copy(needsInstallPermission = false)
            AppUpdater.launchApkInstall(appContext, current.apkFile)
        }
    }

    fun refreshHardwareInfo(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            val route = repository.settings.value.activeOutputRoute
            val info = withContext(Dispatchers.IO) {
                if (!forceRefresh) {
                    EqForegroundService.hardwareInfo.value
                        ?: HardwareAudioInspector.inspect(appContext, route, forceRefresh = false)
                } else {
                    HardwareAudioInspector.inspect(appContext, route, forceRefresh = true)
                }
            }
            _hardwareInfo.value = info
        }
    }

    fun ensureServiceSynced() {
        refreshHardwareInfo(forceRefresh = false)
        if (repository.settings.value.isMasterEnabled) {
            EqForegroundService.startOrUpdate(appContext)
        }
    }

    fun toggleMaster(enabled: Boolean) {
        repository.setMasterEnabled(enabled)
        if (enabled) {
            EqForegroundService.startOrUpdate(appContext)
        } else {
            EqForegroundService.stopService(appContext)
        }
        EqQuickSettingsTileService.requestSync(appContext)
    }

    fun setBypassed(bypassed: Boolean) {
        EqForegroundService.setBypassed(appContext, bypassed)
    }

    fun selectBoostMode(boostModeId: String) {
        repository.selectBoostMode(boostModeId, applyRecommendedEffects = true)
    }

    fun selectDeviceProfile(profileId: String) {
        repository.selectDeviceProfile(profileId)
    }

    fun applyAutoDetectedDeviceProfile() {
        repository.selectDeviceProfile(detectedDevice.matchedProfile.id)
    }

    fun setAudioBrandTuning(tuningId: String) = repository.setAudioBrandTuning(tuningId)
    fun setAudioBrandTuningIntensity(intensity: Float) = repository.setAudioBrandTuningIntensity(intensity)
    fun setChipsetOptimizationEnabled(enabled: Boolean) = repository.setChipsetOptimizationEnabled(enabled)
    fun setSmartIdleEnabled(enabled: Boolean) = repository.setSmartIdleEnabled(enabled)
    fun removeSavedDeviceProfile(deviceKey: String) = repository.removeSavedDeviceProfile(deviceKey)
    fun setEqConflictTipDismissed(dismissed: Boolean) = repository.setEqConflictTipDismissed(dismissed)
    fun setThemeMode(mode: ThemeMode) = repository.setThemeMode(mode)

    fun setPreAmpDb(db: Float) = repository.setPreAmpDb(db)
    fun setBassBoostStrength(strength: Int) = repository.setBassBoostStrength(strength)
    fun setTrebleBoostStrength(strength: Int) = repository.setTrebleBoostStrength(strength)
    fun setLoudnessBoostMb(mb: Int) = repository.setLoudnessBoostMb(mb)
    fun setVirtualizerStrength(strength: Int) = repository.setVirtualizerStrength(strength)
    fun setLimiterEnabled(enabled: Boolean) = repository.setLimiterEnabled(enabled)
    fun setMbcEnabled(enabled: Boolean) = repository.setMbcEnabled(enabled)
    fun setChannelBalance(balance: Float) = repository.setChannelBalance(balance)
    fun setUserBandGain(index: Int, gainDb: Float) = repository.setUserBandGain(index, gainDb)
    fun setManualEqEnabled(enabled: Boolean) = repository.setManualEqEnabled(enabled)
    fun setUserBands(bandsDb: List<Float>) = repository.setUserBands(bandsDb)
    fun resetUserBandsFlat() = repository.resetUserBandsFlat()

    fun setEngineMode(mode: EngineMode) = repository.setEngineMode(mode)
    fun setSessionMode(mode: SessionMode) = repository.setSessionMode(mode)
    fun setAutoSwitchByOutput(enabled: Boolean) = repository.setAutoSwitchByOutput(enabled)
    fun setAutoStartOnBoot(enabled: Boolean) = repository.setAutoStartOnBoot(enabled)

    fun resetAllToDefaults() {
        repository.resetAllToDefaults()
        EqForegroundService.startOrUpdate(appContext)
        EqQuickSettingsTileService.requestSync(appContext)
    }

    fun saveCurrentAsPreset(name: String) = repository.saveCurrentAsPreset(name)
    fun applyCustomPreset(preset: CustomPreset) = repository.applyCustomPreset(preset)
    fun deleteCustomPreset(presetId: String) = repository.deleteCustomPreset(presetId)

    fun exportCurrentShareCode(name: String): String {
        return EqCurveCalculator.encodeShareCode(name, settings.value.currentProfile())
    }

    fun importShareCode(rawCode: String): Boolean {
        val parsed = EqCurveCalculator.decodeShareCode(rawCode) ?: return false
        repository.importPreset(parsed.first, parsed.second)
        return true
    }

    fun resolveCurrentDeviceProfile(profileId: String): DeviceProfile {
        return DeviceProfileCatalog.findById(deviceProfiles, profileId)
    }
}
