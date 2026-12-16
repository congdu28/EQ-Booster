package com.congdu28.eqbooster

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.congdu28.eqbooster.audio.EqForegroundService
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.data.DeviceProfileCatalog
import com.congdu28.eqbooster.data.EqRepository
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.BoostMode
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.CustomPreset
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.model.SessionMode
import kotlinx.coroutines.flow.StateFlow

class EqViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = EqRepository.getInstance(appContext)

    val settings: StateFlow<AppSettings> = repository.settings
    val runtimeState: StateFlow<ServiceRuntimeState> = EqForegroundService.runtimeState
    val deviceProfiles: List<DeviceProfile> = repository.deviceProfiles
    val detectedDevice: DetectedDeviceInfo = repository.detectedDevice
    val boostModes: List<BoostMode> = BoostModesCatalog.all

    fun ensureServiceSynced() {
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

    fun setPreAmpDb(db: Float) = repository.setPreAmpDb(db)
    fun setBassBoostStrength(strength: Int) = repository.setBassBoostStrength(strength)
    fun setLoudnessBoostMb(mb: Int) = repository.setLoudnessBoostMb(mb)
    fun setVirtualizerStrength(strength: Int) = repository.setVirtualizerStrength(strength)
    fun setLimiterEnabled(enabled: Boolean) = repository.setLimiterEnabled(enabled)
    fun setChannelBalance(balance: Float) = repository.setChannelBalance(balance)
    fun setUserBandGain(index: Int, gainDb: Float) = repository.setUserBandGain(index, gainDb)
    fun resetUserBandsFlat() = repository.resetUserBandsFlat()

    fun setEngineMode(mode: EngineMode) = repository.setEngineMode(mode)
    fun setSessionMode(mode: SessionMode) = repository.setSessionMode(mode)
    fun setAutoSwitchByOutput(enabled: Boolean) = repository.setAutoSwitchByOutput(enabled)
    fun setAutoStartOnBoot(enabled: Boolean) = repository.setAutoStartOnBoot(enabled)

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
