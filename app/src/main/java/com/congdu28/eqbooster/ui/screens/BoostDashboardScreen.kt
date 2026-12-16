package com.congdu28.eqbooster.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.congdu28.eqbooster.ui.components.AppBrandLogo
import com.congdu28.eqbooster.ui.components.AudioBrandIcon
import com.congdu28.eqbooster.ui.components.AudioSpectrumBadge
import com.congdu28.eqbooster.ui.components.BoostModeIcon
import com.congdu28.eqbooster.ui.components.DeviceBrandIcon
import com.congdu28.eqbooster.ui.components.EqCurveCanvas
import com.congdu28.eqbooster.ui.components.IosActionButton
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosHairlineDivider
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.IosStatusPill
import com.congdu28.eqbooster.ui.components.IosThinSlider
import com.congdu28.eqbooster.ui.components.IosToggleSwitch
import com.congdu28.eqbooster.ui.components.SettingsCategoryIcon
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme
import com.congdu28.eqbooster.update.UpdateReleaseInfo
import com.congdu28.eqbooster.update.UpdateState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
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
    val previewBands = remember(activeDeviceProfile, activeBoostMode, activeBrandTuning, profile, isSpeakerRoute) {
        EqCurveCalculator.computeEffectiveBands(
            deviceCurve = activeDeviceProfile.correctionCurve,
            boostOffsets = activeBoostMode.bandOffsetsDb,
            userBands = if (profile.manualEqEnabled) profile.userBandGainsDb else List(EQ_BAND_COUNT) { 0f },
            bassStrength = profile.bassBoostStrength,
            trebleStrength = profile.trebleBoostStrength,
            brandTuningOffsets = activeBrandTuning.bandOffsetsDb,
            brandTuningIntensity = profile.audioBrandTuningIntensity,
            protectSpeakerSubSonic = isSpeakerRoute && profile.limiterEnabled
        )
    }
    var holdingCompare by remember { mutableStateOf(false) }
    var audioSettingsHint by remember { mutableStateOf<String?>(null) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var resetFeedback by remember { mutableStateOf<String?>(null) }
    val selectedBrandIndex = audioBrandTunings.indexOfFirst { it.id == profile.audioBrandTuningId }
    var showAllBrands by remember(profile.audioBrandTuningId) {
        mutableStateOf(selectedBrandIndex >= 8)
    }
    val selectedModeIndex = boostModes.indexOfFirst { it.id == profile.boostModeId }
    var showAllModes by remember(profile.boostModeId) {
        mutableStateOf(selectedModeIndex >= 6)
    }
    val modeRows = remember(boostModes, showAllModes) {
        (if (showAllModes) boostModes else boostModes.take(6)).chunked(2)
    }
    val brandRows = remember(audioBrandTunings, showAllBrands) {
        (if (showAllBrands) audioBrandTunings else audioBrandTunings.take(8)).chunked(2)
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
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Apple iOS Large Header + App Brand Logo + iOS Toggle Switch
        item(key = "boost_header") {
            IosLargeHeader(
                title = "EQ Booster",
                subtitle = if (holdingCompare) "Đang nghe âm gốc (A/B)" else runtimeState.statusMessage,
                leading = {
                    AppBrandLogo(size = 42.dp, cornerRadius = 11.dp)
                },
                trailing = {
                    IosToggleSwitch(
                        checked = settings.isMasterEnabled,
                        onCheckedChange = onToggleMaster
                    )
                }
            )
        }

        // EQ Conflict Prevention Advisory Card
        if (!settings.eqConflictTipDismissed) {
            item(key = "boost_conflict_tip") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(c.warning.copy(alpha = 0.11f))
                        .border(0.75.dp, c.warning.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsCategoryIcon(kind = "warning")
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Mẹo nghe hay hơn: Tắt EQ gốc của máy",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.warning
                            )
                            Text(
                                text = "Tránh 2 bộ chỉnh âm chạy chồng nhau gây rè hoặc méo tiếng",
                                fontSize = 11.sp,
                                color = c.textSecondary
                            )
                        }
                    }

                    val bodyText = if (hardwareInfo.detectedSystemSuites.isNotEmpty()) {
                        "Máy bạn đang có sẵn ${hardwareInfo.detectedSystemSuites.joinToString(", ")}. Để EQ Booster cho âm thanh trong và chắc nhất, hãy vào Cài đặt âm thanh tắt tạm mục này (và tắt EQ trong Spotify / Zing MP3 nếu đang bật)."
                    } else {
                        "Để âm thanh trong trẻo và không bị rè vỡ, hãy tắt tạm hiệu ứng âm thanh có sẵn của máy (như Dolby Atmos, Xiaomi Sound, SoundAlive...) và tắt EQ trong app nhạc (Spotify, Zing MP3) khi dùng EQ Booster."
                    }
                    Text(
                        text = bodyText,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = c.textSecondary
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IosActionButton(
                            label = "Mở Cài Đặt Âm Thanh",
                            isPrimary = false,
                            onClick = {
                                val res = SystemAudioSettingsLauncher.openSystemAudioEffects(context)
                                audioSettingsHint = res.guidanceMessage
                            }
                        )
                        IosActionButton(
                            label = "Đã hiểu, ẩn đi",
                            isPrimary = true,
                            onClick = onDismissConflictTip
                        )
                    }

                    audioSettingsHint?.let { hint ->
                        Text(
                            text = hint,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = c.accent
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
                        "Có bản cập nhật mới v${updateState.info.versionName} • Chạm để tải & cài ngay" to "Tải & Cài ›"
                    is UpdateState.Downloading ->
                        "Đang tải v${updateState.info.versionName} (${(updateState.progressFraction * 100).toInt()}%)" to "Chi tiết ›"
                    is UpdateState.ReadyToInstall ->
                        "Đã tải xong v${updateState.info.versionName} • Chạm để cài đặt" to "Cài ngay ›"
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
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // Hero Acoustic Card
        item(key = "boost_hero_card") {
            IosGroupedCard(
                highlightBorderColor = if (settings.isMasterEnabled && !holdingCompare) c.accent.copy(alpha = 0.28f) else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IosStatusPill(
                                label = "${runtimeState.activeOutputRoute.label} • ${runtimeState.outputDeviceName}",
                                tint = c.accent
                            )
                            IosStatusPill(
                                label = runtimeState.activeEngineLabel,
                                tint = if (runtimeState.isServiceRunning) c.green else c.textSecondary
                            )
                        }
                        AudioSpectrumBadge(isActive = settings.isMasterEnabled && !holdingCompare)
                    }

                    val dacRateKhz = hardwareInfo.outputCaps.maxSampleRateHz / 1000
                    Text(
                        text = "DSP: ${hardwareInfo.socName} • ${dacRateKhz}kHz / ${hardwareInfo.outputCaps.bitDepthLabel}" +
                            if (hardwareInfo.outputCaps.isHiResCapable) " • Hi-Res" else "",
                        fontSize = 12.sp,
                        color = c.textSecondary,
                        style = tabular,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    EqCurveCanvas(
                        effectiveBandsDb = previewBands,
                        isActive = settings.isMasterEnabled && !holdingCompare
                    )

                    // Active Device Acoustic Profile Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.canvasBackground)
                            .border(0.75.dp, c.separator, RoundedCornerShape(14.dp))
                            .iosPressable(hapticOnClick = true, onClick = onOpenDeviceTab)
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DeviceBrandIcon(
                            profileId = activeDeviceProfile.id,
                            brandId = activeDeviceProfile.brandId,
                            speakerType = activeDeviceProfile.speakerType,
                            selected = false
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeDeviceProfile.brandName} • ${activeDeviceProfile.modelName}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Thiết bị: ${detectedDevice.displayName}",
                                fontSize = 12.sp,
                                color = c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Đổi ›",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                            softWrap = false
                        )
                    }

                    // A/B Compare Tactile Button (Zero Ripple, Haptic)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(compareScale)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (holdingCompare) c.warning.copy(alpha = 0.16f) else c.surfaceElevated)
                            .border(
                                0.75.dp,
                                if (holdingCompare) c.warning.copy(alpha = 0.6f) else c.separator,
                                RoundedCornerShape(14.dp)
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
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (holdingCompare) {
                                "ĐANG NGHE ÂM GỐC (Thả tay để bật Boost)"
                            } else {
                                "Nhấn giữ để nghe Âm Gốc (So sánh A/B)"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (holdingCompare) c.warning else c.textPrimary
                        )
                    }
                }
            }
        }

        // Quick Boost Modes (2-Column Visual Icon Grid)
        item {
            IosSectionHeader(
                title = "Chế Độ Boost Nhanh (${boostModes.size})",
                trailingText = activeBoostMode.title
            )
        }

        item(key = "boost_modes_card") {
            IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                Column(
                    modifier = Modifier.animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    modeRows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { mode ->
                                val selected = mode.id == profile.boostModeId
                                BoostModeTile(
                                    mode = mode,
                                    selected = selected,
                                    onClick = { onSelectBoostMode(mode.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    if (boostModes.size > 6) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.surfaceElevated)
                                .iosPressable(hapticOnClick = true) { showAllModes = !showAllModes }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (showAllModes) "Thu gọn chế độ ▴" else "Xem tất cả ${boostModes.size} chế độ Boost ▾",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.accent
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = activeBoostMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "boostSubtitleAnim"
                    ) { mode ->
                        Text(
                            text = "${mode.title}: ${mode.subtitle}",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        // Famous Audio Brand Tunings (2-Column Visual Brand Icon Grid)
        item {
            IosSectionHeader(
                title = "Tuning Hãng Âm Thanh (${audioBrandTunings.size})",
                trailingText = activeBrandTuning.brandName
            )
        }

        item(key = "boost_brands_card") {
            IosGroupedCard(
                highlightBorderColor = if (activeBrandTuning.id != "none") c.accent.copy(alpha = 0.35f) else null,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(
                    modifier = Modifier.animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    brandRows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { tuning ->
                                val selected = tuning.id == profile.audioBrandTuningId
                                AudioBrandTile(
                                    tuning = tuning,
                                    selected = selected,
                                    onClick = { onSelectBrandTuning(tuning.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    if (audioBrandTunings.size > 8) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.surfaceElevated)
                                .iosPressable(hapticOnClick = true) { showAllBrands = !showAllBrands }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val remaining = audioBrandTunings.size - 8
                            Text(
                                text = if (showAllBrands) "Thu gọn danh sách hãng ▴" else "Xem thêm $remaining hãng âm thanh (Sennheiser, B&O, B&W...) ▾",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = activeBrandTuning,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "brandAnim"
                    ) { tuning ->
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${tuning.brandName} — ${tuning.signatureTitle}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (tuning.id != "none") c.accent else c.textPrimary
                            )
                            Text(
                                text = tuning.description,
                                fontSize = 12.sp,
                                color = c.textSecondary
                            )
                        }
                    }
                    if (activeBrandTuning.id != "none") {
                        IosHairlineDivider()
                        IosThinSliderRow(
                            label = "Độ đậm chất âm",
                            valueText = "${(profile.audioBrandTuningIntensity * 100f).roundToInt()}%",
                            value = profile.audioBrandTuningIntensity,
                            valueRange = 0f..1f,
                            onValueChange = onBrandTuningIntensityChange
                        )
                    }
                }
            }
        }

        // Amplifier & Speaker Protection Grouped Card
        item {
            IosSectionHeader(
                title = "Khuếch Đại & Bảo Vệ Loa",
                trailingText = if (profile.limiterEnabled) "Limiter Bật" else "Limiter Tắt"
            )
        }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
                IosThinSliderRow(
                    label = "Tăng Âm Tổng (Pre-Amp)",
                    valueText = EqCurveCalculator.formatDb(profile.preAmpDb),
                    value = profile.preAmpDb,
                    valueRange = -6f..12f,
                    onValueChange = onPreAmpChange
                )
                IosHairlineDivider()
                IosThinSliderRow(
                    label = "Kích Âm Sạch (Loudness)",
                    valueText = "${(profile.loudnessBoostMb / 10f).roundToInt()}%",
                    value = profile.loudnessBoostMb.toFloat(),
                    valueRange = 0f..1000f,
                    onValueChange = { onLoudnessChange(it.roundToInt()) }
                )
                IosHairlineDivider()
                IosThinSliderRow(
                    label = "Tăng Lực Bass",
                    valueText = "${(profile.bassBoostStrength / 10f).roundToInt()}%",
                    value = profile.bassBoostStrength.toFloat(),
                    valueRange = 0f..1000f,
                    onValueChange = { onBassChange(it.roundToInt()) }
                )
                IosHairlineDivider()
                IosThinSliderRow(
                    label = "Tăng Treble (Độ Sáng)",
                    valueText = "${(profile.trebleBoostStrength / 10f).roundToInt()}%",
                    value = profile.trebleBoostStrength.toFloat(),
                    valueRange = 0f..1000f,
                    onValueChange = { onTrebleChange(it.roundToInt()) }
                )
                IosHairlineDivider()
                IosThinSliderRow(
                    label = "Không Gian Vòm 3D",
                    valueText = "${(profile.virtualizerStrength / 10f).roundToInt()}%",
                    value = profile.virtualizerStrength.toFloat(),
                    valueRange = 0f..1000f,
                    onValueChange = { onVirtualizerChange(it.roundToInt()) }
                )
                IosHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = if (profile.limiterEnabled) "Limiter Bảo Vệ Loa" else "Đã tắt Limiter bảo vệ loa",
                            fontSize = 15.sp,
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

        // Reset All To Defaults Card
        item(key = "boost_reset_defaults") {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Khôi phục về cấu hình chuẩn ban đầu (Hãng Bose • Limiter Bật • Thanh EQ về 0). Các Preset cá nhân bạn đã lưu vẫn được giữ nguyên.",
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
                            .border(0.75.dp, c.red.copy(alpha = 0.38f), RoundedCornerShape(12.dp))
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
private fun AudioBrandTile(
    tuning: AudioBrandTuning,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val tileBg by animateColorAsState(
        targetValue = if (selected) c.accentSoft else c.canvasBackground,
        label = "brandTileBg"
    )
    val tileBorder by animateColorAsState(
        targetValue = if (selected) c.accent else c.separator,
        label = "brandTileBorder"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tileBg)
            .border(
                width = if (selected) 1.dp else 0.75.dp,
                color = tileBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .iosPressable(hapticOnClick = true, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AudioBrandIcon(brandId = tuning.id, selected = selected)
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
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = tuning.brandName,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) c.accent else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tuning.signatureTitle,
                fontSize = 11.sp,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BoostModeTile(
    mode: BoostMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val tileBg by animateColorAsState(
        targetValue = if (selected) c.accentSoft else c.canvasBackground,
        label = "modeTileBg"
    )
    val tileBorder by animateColorAsState(
        targetValue = if (selected) c.accent else c.separator,
        label = "modeTileBorder"
    )
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tileBg)
            .border(
                width = if (selected) 1.dp else 0.75.dp,
                color = tileBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .iosPressable(hapticOnClick = true, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoostModeIcon(modeId = mode.id, selected = selected)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = mode.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) c.accent else c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = mode.subtitle,
                fontSize = 10.sp,
                color = c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IosThinSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val c = EqTheme.colors
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            )
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.accent,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        IosThinSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}
