package com.congdu28.eqbooster

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.congdu28.eqbooster.ui.screens.BoostDashboardScreen
import com.congdu28.eqbooster.ui.screens.DeviceProfilesScreen
import com.congdu28.eqbooster.ui.screens.EqProScreen
import com.congdu28.eqbooster.ui.screens.SettingsScreen
import com.congdu28.eqbooster.ui.theme.EqBoosterTheme
import com.congdu28.eqbooster.ui.theme.EqColors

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

        setContent {
            EqBoosterTheme {
                EqBoosterApp(viewModel = viewModel)
            }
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
    val activeProfile = settings.currentProfile()
    val activeDeviceProfile = viewModel.resolveCurrentDeviceProfile(activeProfile.deviceProfileId)

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(settings.isMasterEnabled) {
        if (settings.isMasterEnabled) {
            viewModel.ensureServiceSynced()
        }
    }

    Scaffold(
        containerColor = EqColors.Obsidian,
        bottomBar = {
            NavigationBar(
                containerColor = EqColors.SurfaceDark,
                tonalElevation = 0.dp
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EqColors.CyanAccent,
                    selectedTextColor = EqColors.CyanAccent,
                    unselectedIconColor = EqColors.TextSecondary,
                    unselectedTextColor = EqColors.TextSecondary,
                    indicatorColor = EqColors.CyanDim.copy(alpha = 0.55f)
                )

                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = "Boost") },
                    label = { Text("Boost", fontSize = 11.sp) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Menu, contentDescription = "Theo Máy") },
                    label = { Text("Theo Máy", fontSize = 11.sp) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        EqualizerTabIcon(
                            color = if (selectedTab == 2) EqColors.CyanAccent else EqColors.TextSecondary
                        )
                    },
                    label = { Text("EQ Pro", fontSize = 11.sp) },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = "Cài Đặt") },
                    label = { Text("Cài Đặt", fontSize = 11.sp) },
                    colors = itemColors
                )
            }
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
                    detectedDevice = viewModel.detectedDevice,
                    activeDeviceProfile = activeDeviceProfile,
                    boostModes = viewModel.boostModes,
                    audioBrandTunings = viewModel.audioBrandTunings,
                    onToggleMaster = viewModel::toggleMaster,
                    onBypassChanged = viewModel::setBypassed,
                    onSelectBoostMode = viewModel::selectBoostMode,
                    onSelectBrandTuning = viewModel::setAudioBrandTuning,
                    onBrandTuningIntensityChange = viewModel::setAudioBrandTuningIntensity,
                    onPreAmpChange = viewModel::setPreAmpDb,
                    onBassChange = viewModel::setBassBoostStrength,
                    onLoudnessChange = viewModel::setLoudnessBoostMb,
                    onVirtualizerChange = viewModel::setVirtualizerStrength,
                    onLimiterToggle = viewModel::setLimiterEnabled,
                    onOpenDeviceTab = { selectedTab = 1 }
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
                    onBandChange = viewModel::setUserBandGain,
                    onResetFlat = viewModel::resetUserBandsFlat,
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
                    detectedDevice = viewModel.detectedDevice,
                    onSessionModeChange = viewModel::setSessionMode,
                    onEngineModeChange = viewModel::setEngineMode,
                    onAutoSwitchChange = viewModel::setAutoSwitchByOutput,
                    onAutoBootChange = viewModel::setAutoStartOnBoot,
                    onChipsetOptChange = viewModel::setChipsetOptimizationEnabled,
                    onRefreshHardware = viewModel::refreshHardwareInfo
                )
            }
        }
    }
}

@Composable
private fun EqualizerTabIcon(color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val barW = w / 5.5f
        val heights = floatArrayOf(0.45f, 0.85f, 0.62f, 0.95f)
        heights.forEachIndexed { idx, frac ->
            val x = idx * (barW * 1.4f) + barW * 0.3f
            val barH = h * frac
            drawRoundRect(
                color = color,
                topLeft = Offset(x, h - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }
}
