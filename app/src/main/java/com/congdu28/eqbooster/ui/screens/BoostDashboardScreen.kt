package com.congdu28.eqbooster.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.congdu28.eqbooster.audio.SystemAudioSettingsLauncher
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.AudioBrandTuning
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.BoostMode
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.OutputRoute
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.model.SpeakerType
import com.congdu28.eqbooster.ui.components.AppBrandLogo
import com.congdu28.eqbooster.ui.components.AudioBrandWordmark
import com.congdu28.eqbooster.ui.components.AudioSpectrumBadge
import com.congdu28.eqbooster.ui.components.BoostModeIcon
import com.congdu28.eqbooster.ui.components.DeviceBrandIcon
import com.congdu28.eqbooster.ui.components.EqCurveCanvas
import com.congdu28.eqbooster.ui.components.IosActionButton
import com.congdu28.eqbooster.ui.components.IosChevronIcon
import com.congdu28.eqbooster.ui.components.IosControlCenterSlider
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosHairlineDivider
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.IosToggleSwitch
import com.congdu28.eqbooster.ui.components.SettingsCategoryIcon
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme
import com.congdu28.eqbooster.update.UpdateReleaseInfo
import com.congdu28.eqbooster.update.UpdateState
import kotlin.math.roundToInt

@Composable
fun BoostDashboardScreen(
    settings: AppSettings,
    runtimeState: ServiceRuntimeState,
    hardwareInfo: HardwareAudioInfo,
    updateState: UpdateState,
    detectedDevice: DetectedDeviceInfo,
    activeDeviceProfile: DeviceProfile,
    boostModes: List<BoostMode>,
    audioBrandTunings: List<AudioBrandTuning>,
    onToggleMaster: (Boolean) -> Unit,
    onBypassChanged: (Boolean) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onStartUpdateDownload: (UpdateReleaseInfo) -> Unit,
    onInstallUpdateApk: () -> Unit,
    onSelectBoostMode: (String) -> Unit,
    onSelectBrandTuning: (String) -> Unit,
    onBrandTuningIntensityChange: (Float) -> Unit,
    onPreAmpChange: (Float) -> Unit,
    onBassChange: (Int) -> Unit,
    onTrebleChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onLimiterToggle: (Boolean) -> Unit,
    onMbcToggle: (Boolean) -> Unit,
    onOpenDeviceTab: () -> Unit,
    onDismissConflictTip: () -> Unit,
    onResetAllDefaults: () -> Unit
) {
    val c = EqTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tabular = remember { TextStyle(fontFeatureSettings = "tnum") }

    val profile = settings.currentProfile()
    val activeBoostMode = BoostModesCatalog.findById(profile.boostModeId)
    val activeBrandTuning = AudioBrandTuningsCatalog.findById(profile.audioBrandTuningId)
    val isSpeakerRoute = runtimeState.activeOutputRoute == OutputRoute.SPEAKER
    val hasSmartPa = settings.chipsetOptimizationEnabled && hardwareInfo.dspProfile.hasSmartPaHardware
    val previewBands = remember(activeDeviceProfile, activeBoostMode, activeBrandTuning, profile, isSpeakerRoute, hasSmartPa) {
        val speakerProtection = EqCurveCalculator.resolveSpeakerProtectionLevel(
            isSpeakerRoute = isSpeakerRoute,
            limiterEnabled = profile.limiterEnabled,
            speakerType = activeDeviceProfile.speakerType,
            hasSmartPaHardware = hasSmartPa
        )
        val duplicateSignature = activeDeviceProfile.speakerType == SpeakerType.SIGNATURE && activeBrandTuning.id != "none"
        EqCurveCalculator.computeEffectiveBands(
            deviceCurve = activeDeviceProfile.correctionCurve,
            boostOffsets = activeBoostMode.bandOffsetsDb,
            userBands = if (profile.manualEqEnabled) profile.userBandGainsDb else List(EQ_BAND_COUNT) { 0f },
            bassStrength = profile.bassBoostStrength,
            trebleStrength = profile.trebleBoostStrength,
            brandTuningOffsets = activeBrandTuning.bandOffsetsDb,
            brandTuningIntensity = profile.audioBrandTuningIntensity,
            speakerProtectionLevel = speakerProtection,
            dampDuplicateSignature = duplicateSignature,
            softHeadroomGuard = profile.limiterEnabled
        )
    }

    var holdingCompare by remember { mutableStateOf(false) }
    var setupHint by remember { mutableStateOf<String?>(null) }
    var brandsExpanded by remember { mutableStateOf(false) }
    var modesExpanded by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var resetFeedback by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isBatteryUnrestricted by remember {
        mutableStateOf(SystemAudioSettingsLauncher.isIgnoringBatteryOptimizations(context))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isBatteryUnrestricted = SystemAudioSettingsLauncher.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val compareScale by animateFloatAsState(
        targetValue = if (holdingCompare) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "compareScale"
    )

    DisposableEffect(Unit) {
        onDispose {
            if (holdingCompare) {
                onBypassChanged(false)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Apple iOS Header + Logo + Master Switch
        item(key = "boost_header") {
            val captureModeSubtitle = when (settings.sessionMode) {
                SessionMode.GLOBAL_MIX -> "Toàn hệ thống (Global Mix)"
                SessionMode.HYBRID -> "Kết hợp thông minh (Hybrid)"
                SessionMode.SESSION_ONLY -> "Theo từng App (Session)"
            }
            val headerSubtitle = when {
                holdingCompare -> "Đang nghe âm gốc (A/B)"
                !settings.isMasterEnabled -> "Đã tạm tắt EQ"
                else -> captureModeSubtitle
            }
            IosLargeHeader(
                title = "EQ Booster",
                subtitle = headerSubtitle,
                leading = {
                    AppBrandLogo(size = 40.dp, cornerRadius = 11.dp)
                },
                trailing = {
                    IosToggleSwitch(
                        checked = settings.isMasterEnabled,
                        onCheckedChange = onToggleMaster
                    )
                }
            )
        }

        // 3-Item Setup Recommendations Card (single layer)
        if (!settings.eqConflictTipDismissed) {
            item(key = "boost_conflict_tip") {
                IosGroupedCard(
                    highlightBorderColor = c.warning.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SettingsCategoryIcon(kind = "warning")
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Đề xuất thiết lập ổn định",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.warning
                                )
                                Text(
                                    text = "Hoàn tất 3 mục sau để EQ chạy mượt và không bị ghi đè",
                                    fontSize = 11.5.sp,
                                    color = c.textSecondary
                                )
                            }
                        }

                        IosHairlineDivider()

                        val eqDesc = if (hardwareInfo.detectedSystemSuites.isNotEmpty()) {
                            "Máy có ${hardwareInfo.detectedSystemSuites.joinToString(", ")}. Tắt EQ gốc & EQ trong Spotify/Zing để tránh chồng hiệu ứng."
                        } else {
                            "Tắt hiệu ứng có sẵn của máy (Dolby Atmos, Xiaomi Sound, SoundAlive) & EQ trong app nhạc."
                        }
                        SetupRecommendationRow(
                            title = "1. Tắt các EQ khác tránh ghi đè",
                            subtitle = eqDesc,
                            actionLabel = "Mở EQ",
                            onAction = {
                                val res = SystemAudioSettingsLauncher.openSystemAudioEffects(context)
                                setupHint = res.guidanceMessage
                            }
                        )

                        IosHairlineDivider()

                        SetupRecommendationRow(
                            title = "2. Bật Tự khởi chạy (Auto-Start)",
                            subtitle = "Giúp EQ Booster tự chạy nền ổn định sau khi khởi động lại máy.",
                            actionLabel = "Tự khởi chạy",
                            onAction = {
                                val res = SystemAudioSettingsLauncher.openAutoStartSettings(context)
                                setupHint = res.guidanceMessage
                            }
                        )

                        IosHairlineDivider()

                        SetupRecommendationRow(
                            title = "3. Tắt hạn chế tiết kiệm pin",
                            subtitle = "Chọn \"Không hạn chế\" để hệ thống không tắt EQ khi khóa màn hình.",
                            actionLabel = if (isBatteryUnrestricted) "Đã tắt ✓" else "Tắt giới hạn",
                            isCompleted = isBatteryUnrestricted,
                            onAction = {
                                val res = SystemAudioSettingsLauncher.openBatteryOptimizationSettings(context)
                                isBatteryUnrestricted = SystemAudioSettingsLauncher.isIgnoringBatteryOptimizations(context)
                                setupHint = res.guidanceMessage
                            }
                        )

                        setupHint?.let { hint ->
                            Text(
                                text = hint,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = c.accent
                            )
                        }

                        IosActionButton(
                            label = "Đã thiết lập xong, ẩn đề xuất",
                            isPrimary = true,
                            onClick = onDismissConflictTip,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // In-App Update Banner (1-tap download & install)
        if (updateState is UpdateState.Available ||
            updateState is UpdateState.Downloading ||
            updateState is UpdateState.ReadyToInstall
        ) {
            item(key = "boost_update_banner") {
                val (bannerText, actionLabel) = when (updateState) {
                    is UpdateState.Available ->
                        "Có bản mới v${updateState.info.versionName} • Chạm để tải & cài" to "Tải & Cài ›"
                    is UpdateState.Downloading ->
                        "Đang tải v${updateState.info.versionName} (${(updateState.progressFraction * 100).toInt()}%)" to "Chi tiết ›"
                    is UpdateState.ReadyToInstall ->
                        "Đã tải xong v${updateState.info.versionName} • Chạm để cài" to "Cài ngay ›"
                    else -> "" to ""
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(c.accentSoft)
                        .border(0.75.dp, c.accent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .iosPressable(hapticOnClick = true) {
                            when (updateState) {
                                is UpdateState.Available -> onStartUpdateDownload(updateState.info)
                                is UpdateState.ReadyToInstall -> {
                                    if (updateState.needsInstallPermission) {
                                        onOpenUpdateDialog()
                                    } else {
                                        onInstallUpdateApk()
                                    }
                                }
                                else -> onOpenUpdateDialog()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bannerText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accent,
                        style = tabular,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = actionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.accent,
                        softWrap = false,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // Single-Layer Hero Card
        item(key = "boost_hero_card") {
            IosGroupedCard(
                highlightBorderColor = if (settings.isMasterEnabled && !holdingCompare) c.accent.copy(alpha = 0.25f) else null,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Compact status pill + live spectrum bars
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(end = 10.dp)
                                .clip(CircleShape)
                                .background(c.surfaceElevated)
                                .border(0.5.dp, c.separator, CircleShape)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            val routeLabel = if (!settings.activeDeviceKey.isNullOrBlank() && runtimeState.outputDeviceName.isNotBlank()) {
                                runtimeState.outputDeviceName
                            } else {
                                runtimeState.activeOutputRoute.label
                            }
                            val statusPillText = if (runtimeState.isIdleSuspended) {
                                "$routeLabel • Đang nghỉ tiết kiệm pin"
                            } else {
                                "$routeLabel • ${runtimeState.activeEngineLabel}"
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            runtimeState.isIdleSuspended -> c.warning
                                            runtimeState.isServiceRunning -> c.green
                                            else -> c.textTertiary
                                        }
                                    )
                            )
                            Text(
                                text = statusPillText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        AudioSpectrumBadge(
                            isActive = settings.isMasterEnabled && !holdingCompare && !runtimeState.isIdleSuspended
                        )
                    }

                    // Direct floating Bezier curve (no inner frame)
                    EqCurveCanvas(
                        effectiveBandsDb = previewBands,
                        isActive = settings.isMasterEnabled && !holdingCompare,
                        showFrame = false
                    )

                    // Bottom row: Device badge + active tuning summary + Hold-to-Compare A/B pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .iosPressable(hapticOnClick = true, onClick = onOpenDeviceTab),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DeviceBrandIcon(
                                profileId = activeDeviceProfile.id,
                                brandId = activeDeviceProfile.brandId,
                                speakerType = activeDeviceProfile.speakerType,
                                selected = true,
                                size = 40.dp,
                                cornerRadius = 11.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = detectedDevice.displayName,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val tuningSubtitle = if (activeBrandTuning.id != "none") {
                                    "${activeBrandTuning.brandName} (${(profile.audioBrandTuningIntensity * 100f).roundToInt()}%) • ${activeBoostMode.title}"
                                } else {
                                    "${activeBrandTuning.brandName} • ${activeBoostMode.title}"
                                }
                                Text(
                                    text = tuningSubtitle,
                                    fontSize = 12.sp,
                                    color = c.textSecondary,
                                    style = tabular,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .scale(compareScale)
                                .clip(CircleShape)
                                .background(
                                    if (holdingCompare) c.warning.copy(alpha = 0.22f) else c.surfaceElevated
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = if (holdingCompare) c.warning else c.separator,
                                    shape = CircleShape
                                )
                                .pointerInput(settings.isMasterEnabled) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        holdingCompare = true
                                        onBypassChanged(true)
                                        try {
                                            waitForUpOrCancellation()
                                        } finally {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            holdingCompare = false
                                            onBypassChanged(false)
                                        }
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (holdingCompare) "Âm gốc" else "Giữ A/B",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (holdingCompare) c.warning else c.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Section 1: Audio Brand Tunings — 2-row expandable grid
        item(key = "boost_brands_header") {
            IosSectionHeader(
                title = "Chất âm hãng loa (${audioBrandTunings.size})",
                trailingText = if (brandsExpanded) "Thu gọn" else "Xem tất cả",
                trailingExpanded = brandsExpanded,
                onTrailingClick = { brandsExpanded = !brandsExpanded }
            )
        }

        item(key = "boost_brands_grid") {
            val visibleBrands = remember(audioBrandTunings, profile.audioBrandTuningId, brandsExpanded) {
                if (brandsExpanded) {
                    audioBrandTunings
                } else {
                    val base = audioBrandTunings.take(4)
                    if (base.any { it.id == profile.audioBrandTuningId }) {
                        base
                    } else {
                        val active = audioBrandTunings.firstOrNull { it.id == profile.audioBrandTuningId }
                        if (active != null) audioBrandTunings.take(3) + active else base
                    }
                }
            }

            Column(
                modifier = Modifier.animateContentSize(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                visibleBrands.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { tuning ->
                            BrandGridCard(
                                tuning = tuning,
                                selected = tuning.id == profile.audioBrandTuningId,
                                onClick = { onSelectBrandTuning(tuning.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (audioBrandTunings.size > 4) {
                    ExpandToggleBar(
                        label = if (brandsExpanded) {
                            "Thu gọn danh sách hãng"
                        } else {
                            "Xem thêm ${audioBrandTunings.size - 4} hãng loa"
                        },
                        expanded = brandsExpanded,
                        onClick = { brandsExpanded = !brandsExpanded }
                    )
                }

                if (activeBrandTuning.id != "none") {
                    IosGroupedCard(contentPadding = PaddingValues(14.dp)) {
                        IosControlCenterSlider(
                            label = "Độ đậm chất âm (${activeBrandTuning.brandName})",
                            valueText = "${(profile.audioBrandTuningIntensity * 100f).roundToInt()}%",
                            value = profile.audioBrandTuningIntensity,
                            onValueChange = onBrandTuningIntensityChange,
                            valueRange = 0f..1f
                        )
                    }
                }
            }
        }

        // Section 2: Quick Boost Modes — 2-row expandable grid
        item(key = "boost_modes_header") {
            IosSectionHeader(
                title = "Chế độ Boost nhanh (${boostModes.size})",
                trailingText = if (modesExpanded) "Thu gọn" else "Xem tất cả",
                trailingExpanded = modesExpanded,
                onTrailingClick = { modesExpanded = !modesExpanded }
            )
        }

        item(key = "boost_modes_grid") {
            val visibleModes = remember(boostModes, profile.boostModeId, modesExpanded) {
                if (modesExpanded) {
                    boostModes
                } else {
                    val base = boostModes.take(4)
                    if (base.any { it.id == profile.boostModeId }) {
                        base
                    } else {
                        val active = boostModes.firstOrNull { it.id == profile.boostModeId }
                        if (active != null) boostModes.take(3) + active else base
                    }
                }
            }

            Column(
                modifier = Modifier.animateContentSize(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                visibleModes.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { mode ->
                            BoostModeGridCard(
                                mode = mode,
                                selected = mode.id == profile.boostModeId,
                                onClick = { onSelectBoostMode(mode.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                if (boostModes.size > 4) {
                    ExpandToggleBar(
                        label = if (modesExpanded) {
                            "Thu gọn chế độ Boost"
                        } else {
                            "Xem thêm ${boostModes.size - 4} chế độ Boost"
                        },
                        expanded = modesExpanded,
                        onClick = { modesExpanded = !modesExpanded }
                    )
                }
            }
        }

        // Amplifier & Speaker Protection (iOS Control Center Pill Sliders)
        item(key = "boost_amp_header") {
            IosSectionHeader(
                title = "Khuếch đại & Bảo vệ loa",
                trailingText = if (profile.limiterEnabled) "Limiter Bật" else "Limiter Tắt",
                trailingColor = if (profile.limiterEnabled) c.green else c.warning
            )
        }

        item(key = "boost_amp_card") {
            IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IosControlCenterSlider(
                        label = "Pre-Amp (Tăng âm tổng)",
                        valueText = EqCurveCalculator.formatDb(profile.preAmpDb),
                        value = profile.preAmpDb,
                        onValueChange = onPreAmpChange,
                        valueRange = -6f..12f
                    )
                    IosControlCenterSlider(
                        label = "Kích âm sạch (Loudness)",
                        valueText = "${(profile.loudnessBoostMb / 10f).roundToInt()}%",
                        value = profile.loudnessBoostMb.toFloat(),
                        onValueChange = { onLoudnessChange(it.roundToInt()) },
                        valueRange = 0f..1000f
                    )
                    IosControlCenterSlider(
                        label = "Tăng lực Bass",
                        valueText = "${(profile.bassBoostStrength / 10f).roundToInt()}%",
                        value = profile.bassBoostStrength.toFloat(),
                        onValueChange = { onBassChange(it.roundToInt()) },
                        valueRange = 0f..1000f
                    )
                    IosControlCenterSlider(
                        label = "Tăng Treble (Độ sáng)",
                        valueText = "${(profile.trebleBoostStrength / 10f).roundToInt()}%",
                        value = profile.trebleBoostStrength.toFloat(),
                        onValueChange = { onTrebleChange(it.roundToInt()) },
                        valueRange = 0f..1000f
                    )
                    IosControlCenterSlider(
                        label = "Không gian vòm 3D",
                        valueText = "${(profile.virtualizerStrength / 10f).roundToInt()}%",
                        value = profile.virtualizerStrength.toFloat(),
                        onValueChange = { onVirtualizerChange(it.roundToInt()) },
                        valueRange = 0f..1000f
                    )

                    IosHairlineDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Nén đa băng MBC 3 vùng",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary
                            )
                            Text(
                                text = "Làm dày âm trầm-trung-cao chuẩn studio, to sạch không đục tiếng",
                                fontSize = 12.sp,
                                color = c.textSecondary
                            )
                        }
                        IosToggleSwitch(
                            checked = profile.mbcEnabled,
                            onCheckedChange = onMbcToggle
                        )
                    }

                    IosHairlineDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = if (profile.limiterEnabled) "Limiter Bảo Vệ Loa" else "Đã tắt Limiter bảo vệ loa",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (profile.limiterEnabled) c.textPrimary else c.warning
                            )
                            Text(
                                text = "Chặn đỉnh âm lượng gây rè & bảo vệ màng loa",
                                fontSize = 12.sp,
                                color = c.textSecondary
                            )
                        }
                        IosToggleSwitch(
                            checked = profile.limiterEnabled,
                            onCheckedChange = onLimiterToggle
                        )
                    }
                }
            }
        }

        // Reset All To Defaults Card
        item(key = "boost_reset_defaults") {
            IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Khôi phục về cấu hình chuẩn ban đầu (Hãng Bose • Limiter Bật • Thanh EQ về 0). Các Preset cá nhân đã lưu vẫn được giữ nguyên.",
                        fontSize = 12.sp,
                        color = c.textSecondary
                    )
                    resetFeedback?.let { msg ->
                        Text(
                            text = msg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.green
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.red.copy(alpha = 0.12f))
                            .border(0.5.dp, c.red.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .iosPressable(hapticOnClick = true) { showResetConfirmDialog = true }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Đặt Lại Tất Cả Về Mặc Định",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.red
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Đặt lại về mặc định?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
            },
            text = {
                Text(
                    text = "Toàn bộ thanh tăng âm, chế độ Boost, hãng loa và 10 dải EQ sẽ trở về cấu hình chuẩn (Hãng Bose, bật Limiter bảo vệ loa, tự nhận thiết bị). Các Preset bạn đã lưu vẫn được giữ lại.",
                    fontSize = 13.sp,
                    color = c.textSecondary
                )
            },
            confirmButton = {
                IosActionButton(
                    label = "Đặt Lại Ngay",
                    isPrimary = true,
                    onClick = {
                        onResetAllDefaults()
                        resetFeedback = "Đã đặt lại tất cả thông số về cấu hình mặc định!"
                        showResetConfirmDialog = false
                    }
                )
            },
            dismissButton = {
                Text(
                    text = "Hủy",
                    fontSize = 14.sp,
                    color = c.textSecondary,
                    modifier = Modifier
                        .iosPressable { showResetConfirmDialog = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        )
    }
}

@Composable
private fun SetupRecommendationRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    isCompleted: Boolean = false,
    onAction: () -> Unit
) {
    val c = EqTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp,
                color = c.textSecondary
            )
        }

        val pillBg = if (isCompleted) c.green.copy(alpha = 0.16f) else c.surfaceElevated
        val pillBorder = if (isCompleted) c.green.copy(alpha = 0.45f) else c.separator
        val pillText = if (isCompleted) c.green else c.accent
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(pillBg)
                .border(0.75.dp, pillBorder, RoundedCornerShape(10.dp))
                .iosPressable(enabled = !isCompleted, hapticOnClick = true, onClick = onAction)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = actionLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = pillText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun BrandGridCard(
    tuning: AudioBrandTuning,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val targetBg = if (selected) {
        c.accent.copy(alpha = if (c.isDark) 0.16f else 0.11f).compositeOver(c.surface)
    } else {
        c.surface
    }
    val bg by animateColorAsState(targetValue = targetBg, label = "brandGridBg")
    val border by animateColorAsState(
        targetValue = if (selected) c.accent else c.separator,
        label = "brandGridBorder"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(
                width = if (selected) 1.25.dp else 0.75.dp,
                color = border,
                shape = RoundedCornerShape(18.dp)
            )
            .iosPressable(hapticOnClick = true, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AudioBrandWordmark(
                brandId = tuning.id,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = tuning.brandName,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = tuning.signatureTitle,
            fontSize = 11.5.sp,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun BoostModeGridCard(
    mode: BoostMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val targetBg = if (selected) {
        c.accent.copy(alpha = if (c.isDark) 0.16f else 0.11f).compositeOver(c.surface)
    } else {
        c.surface
    }
    val bg by animateColorAsState(targetValue = targetBg, label = "modeGridBg")
    val border by animateColorAsState(
        targetValue = if (selected) c.accent else c.separator,
        label = "modeGridBorder"
    )

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(
                width = if (selected) 1.25.dp else 0.75.dp,
                color = border,
                shape = RoundedCornerShape(18.dp)
            )
            .iosPressable(hapticOnClick = true, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        BoostModeIcon(
            modeId = mode.id,
            selected = selected,
            modifier = Modifier.size(36.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = mode.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) c.accent else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mode.subtitle,
                fontSize = 11.sp,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpandToggleBar(
    label: String,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val c = EqTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface)
            .border(0.75.dp, c.separator, RoundedCornerShape(16.dp))
            .iosPressable(hapticOnClick = true, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IosChevronIcon(
                expanded = expanded,
                tint = c.textSecondary,
                size = 14.dp
            )
        }
    }
}
