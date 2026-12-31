package com.congdu28.eqbooster

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.congdu28.eqbooster.ui.components.AppUpdateDialog
import com.congdu28.eqbooster.ui.components.IosBottomTabBar
import com.congdu28.eqbooster.ui.screens.BoostDashboardScreen
import com.congdu28.eqbooster.ui.screens.DeviceProfilesScreen
import com.congdu28.eqbooster.ui.screens.EqProScreen
import com.congdu28.eqbooster.ui.screens.SettingsScreen
import com.congdu28.eqbooster.ui.theme.EqBoosterTheme
import com.congdu28.eqbooster.ui.theme.EqTheme
import com.congdu28.eqbooster.ui.theme.resolveIsDarkTheme
import com.congdu28.eqbooster.update.AppUpdater
import com.congdu28.eqbooster.update.UpdateState

class MainActivity : ComponentActivity() {
    private val viewModel: EqViewModel by viewModels()

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.ensureServiceSynced()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestNotificationPermissionIfNeeded()
        handleIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            val isDark = resolveIsDarkTheme(settings.themeMode)

            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            EqBoosterTheme(themeMode = settings.themeMode) {
                EqBoosterApp(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.checkForUpdatesOnAppOpen()
    }

    override fun onResume() {
        super.onResume()
        viewModel.recheckInstallPermission()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(AppUpdater.EXTRA_OPEN_UPDATE, false) == true) {
            viewModel.openUpdateDialog()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        viewModel.ensureServiceSynced()
    }
}

@Composable
private fun EqBoosterApp(viewModel: EqViewModel) {
    val settings by viewModel.settings.collectAsState()
    val runtimeState by viewModel.runtimeState.collectAsState()
    val hardwareInfo by viewModel.hardwareInfo.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsState()

    val activeProfile = settings.currentProfile()
    val activeDeviceProfile = viewModel.resolveCurrentDeviceProfile(activeProfile.deviceProfileId)
    val hasUpdateBadge = updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(settings.isMasterEnabled) {
        if (settings.isMasterEnabled) {
            viewModel.ensureServiceSynced()
        }
    }

    Scaffold(
        containerColor = EqTheme.colors.background,
        bottomBar = {
            IosBottomTabBar(
                selectedTab = selectedTab,
                hasUpdateBadge = hasUpdateBadge,
                onSelectTab = { selectedTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> BoostDashboardScreen(
                    settings = settings,
                    runtimeState = runtimeState,
                    hardwareInfo = hardwareInfo,
                    updateState = updateState,
                    detectedDevice = viewModel.detectedDevice,
                    activeDeviceProfile = activeDeviceProfile,
                    boostModes = viewModel.boostModes,
                    audioBrandTunings = viewModel.audioBrandTunings,
                    onToggleMaster = viewModel::toggleMaster,
                    onBypassChanged = viewModel::setBypassed,
                    onOpenUpdateDialog = viewModel::openUpdateDialog,
                    onStartUpdateDownload = viewModel::startUpdateDownload,
                    onInstallUpdateApk = viewModel::triggerInstallApk,
                    onSelectBoostMode = viewModel::selectBoostMode,
                    onSelectBrandTuning = viewModel::setAudioBrandTuning,
                    onBrandTuningIntensityChange = viewModel::setAudioBrandTuningIntensity,
                    onPreAmpChange = viewModel::setPreAmpDb,
                    onBassChange = viewModel::setBassBoostStrength,
                    onTrebleChange = viewModel::setTrebleBoostStrength,
                    onLoudnessChange = viewModel::setLoudnessBoostMb,
                    onVirtualizerChange = viewModel::setVirtualizerStrength,
                    onLimiterToggle = viewModel::setLimiterEnabled,
                    onMbcToggle = viewModel::setMbcEnabled,
                    onOpenDeviceTab = { selectedTab = 1 },
                    onDismissConflictTip = { viewModel.setEqConflictTipDismissed(true) },
                    onResetAllDefaults = viewModel::resetAllToDefaults
                )

                1 -> DeviceProfilesScreen(
                    detectedDevice = viewModel.detectedDevice,
                    profiles = viewModel.deviceProfiles,
                    selectedProfileId = activeProfile.deviceProfileId,
                    onSelectProfile = viewModel::selectDeviceProfile,
                    onApplyDetectedProfile = viewModel::applyAutoDetectedDeviceProfile
                )

                2 -> EqProScreen(
                    settings = settings,
                    activeDeviceProfile = activeDeviceProfile,
                    activeOutputRoute = runtimeState.activeOutputRoute,
                    hasSmartPaHardware = settings.chipsetOptimizationEnabled && hardwareInfo.dspProfile.hasSmartPaHardware,
                    onToggleMaster = viewModel::toggleMaster,
                    onManualEqToggle = viewModel::setManualEqEnabled,
                    onBandChange = viewModel::setUserBandGain,
                    onResetFlat = viewModel::resetUserBandsFlat,
                    onRestoreBands = viewModel::setUserBands,
                    onBalanceChange = viewModel::setChannelBalance,
                    onSavePreset = viewModel::saveCurrentAsPreset,
                    onApplyPreset = viewModel::applyCustomPreset,
                    onDeletePreset = viewModel::deleteCustomPreset,
                    onExportShareCode = viewModel::exportCurrentShareCode,
                    onImportShareCode = viewModel::importShareCode
                )

                3 -> SettingsScreen(
                    settings = settings,
                    runtimeState = runtimeState,
                    hardwareInfo = hardwareInfo,
                    updateState = updateState,
                    detectedDevice = viewModel.detectedDevice,
                    onThemeModeChange = viewModel::setThemeMode,
                    onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                    onStartDownload = viewModel::startUpdateDownload,
                    onInstallApk = viewModel::triggerInstallApk,
                    onOpenUpdateDialog = viewModel::openUpdateDialog,
                    onSessionModeChange = viewModel::setSessionMode,
                    onEngineModeChange = viewModel::setEngineMode,
                    onAutoSwitchChange = viewModel::setAutoSwitchByOutput,
                    onAutoBootChange = viewModel::setAutoStartOnBoot,
                    onSmartIdleChange = viewModel::setSmartIdleEnabled,
                    onRemoveSavedDeviceProfile = viewModel::removeSavedDeviceProfile,
                    onChipsetOptChange = viewModel::setChipsetOptimizationEnabled,
                    onRefreshHardware = { viewModel.refreshHardwareInfo(forceRefresh = true) },
                    onResetConflictTip = { viewModel.setEqConflictTipDismissed(false) }
                )
            }
        }
    }

    if (showUpdateDialog) {
        AppUpdateDialog(
            updateState = updateState,
            currentVersion = BuildConfig.VERSION_NAME,
            onStartDownload = viewModel::startUpdateDownload,
            onInstallApk = viewModel::triggerInstallApk,
            onOpenInstallPermission = viewModel::openInstallPermissionSettings,
            onRetryCheck = { viewModel.checkForUpdates(silent = false) },
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}
