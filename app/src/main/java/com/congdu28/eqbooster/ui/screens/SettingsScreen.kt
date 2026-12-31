package com.congdu28.eqbooster.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.BuildConfig
import com.congdu28.eqbooster.audio.EqQuickSettingsTileService
import com.congdu28.eqbooster.audio.SystemAudioSettingsLauncher
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.model.ThemeMode
import com.congdu28.eqbooster.ui.components.AppBrandLogo
import com.congdu28.eqbooster.ui.components.ChevronDirection
import com.congdu28.eqbooster.ui.components.ChipsetVendorLogo
import com.congdu28.eqbooster.ui.components.IosActionButton
import com.congdu28.eqbooster.ui.components.IosChevronIcon
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosHairlineDivider
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.IosStatusPill
import com.congdu28.eqbooster.ui.components.IosToggleSwitch
import com.congdu28.eqbooster.ui.components.SettingsCategoryIcon
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme
import com.congdu28.eqbooster.ui.theme.resolvePaletteForTheme
import com.congdu28.eqbooster.update.UpdateReleaseInfo
import com.congdu28.eqbooster.update.UpdateState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    runtimeState: ServiceRuntimeState,
    hardwareInfo: HardwareAudioInfo,
    updateState: UpdateState,
    detectedDevice: DetectedDeviceInfo,
    onThemeModeChange: (ThemeMode) -> Unit,
    onCheckUpdates: () -> Unit,
    onStartDownload: (UpdateReleaseInfo) -> Unit,
    onInstallApk: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onSessionModeChange: (SessionMode) -> Unit,
    onEngineModeChange: (EngineMode) -> Unit,
    onAutoSwitchChange: (Boolean) -> Unit,
    onAutoBootChange: (Boolean) -> Unit,
    onSmartIdleChange: (Boolean) -> Unit,
    onRemoveSavedDeviceProfile: (String) -> Unit,
    onChipsetOptChange: (Boolean) -> Unit,
    onRefreshHardware: () -> Unit,
    onResetConflictTip: () -> Unit
) {
    val c = EqTheme.colors
    val context = LocalContext.current
    val tabular = remember { TextStyle(fontFeatureSettings = "tnum") }

    var expandedKey by rememberSaveable { mutableStateOf("hardware") }
    var showEffectsList by remember { mutableStateOf(false) }
    var tileFeedback by remember { mutableStateOf<String?>(null) }
    var audioSettingsHint by remember { mutableStateOf<String?>(null) }
    var backgroundSetupHint by remember { mutableStateOf<String?>(null) }

    fun toggleSection(key: String) {
        expandedKey = if (expandedKey == key) "" else key
    }

    val hasUpdateBadge = updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            IosLargeHeader(
                title = "Cài đặt",
                subtitle = "Chạm vào từng mục để mở rộng tùy chỉnh"
            )
        }

        // App Brand Identity Card
        item {
            IosGroupedCard(
                highlightBorderColor = c.accent.copy(alpha = 0.25f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppBrandLogo(size = 48.dp, cornerRadius = 12.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "EQ Booster",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Tác giả: CD",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            style = tabular,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IosStatusPill(
                        label = if (runtimeState.isServiceRunning) "Đang bật" else "Chờ",
                        tint = if (runtimeState.isServiceRunning) c.green else c.textSecondary
                    )
                }
            }
        }

        // Group 1: Appearance & Quick Controls
        item { IosSectionHeader("Giao Diện & Tiện Ích") }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                IosExpandableRow(
                    title = "Giao diện",
                    summary = settings.themeMode.label,
                    leading = { SettingsCategoryIcon("theme") },
                    expanded = expandedKey == "theme",
                    onToggle = { toggleSection("theme") }
                ) {
                    val systemIsDark = isSystemInDarkTheme()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { mode ->
                                    val selected = settings.themeMode == mode
                                    val swatch = resolvePaletteForTheme(mode, systemIsDark)
                                    val tileBg = if (selected) {
                                        c.accent.copy(alpha = if (c.isDark) 0.18f else 0.11f).compositeOver(c.surfaceElevated)
                                    } else {
                                        c.surfaceElevated
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(tileBg)
                                            .border(
                                                width = if (selected) 1.25.dp else 0.75.dp,
                                                color = if (selected) c.accent else c.separator,
                                                shape = RoundedCornerShape(13.dp)
                                            )
                                            .iosPressable(hapticOnClick = true) { onThemeModeChange(mode) }
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Mini dual-tone swatch preview
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(swatch.background)
                                                .border(0.75.dp, swatch.separator, RoundedCornerShape(7.dp))
                                                .padding(3.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(swatch.surface),
                                                contentAlignment = Alignment.BottomEnd
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(2.dp)
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch.accent)
                                                )
                                            }
                                        }

                                        Text(
                                            text = mode.label,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) c.accent else c.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )

                                        if (selected) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(c.accent)
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                IosHairlineDivider()

                IosExpandableRow(
                    title = "Phím tắt nhanh",
                    summary = "Thanh trạng thái",
                    leading = { SettingsCategoryIcon("qs_tile") },
                    expanded = expandedKey == "qs_tile",
                    onToggle = { toggleSection("qs_tile") }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Thêm nút EQ Booster cạnh Wi-Fi/Bluetooth để bật tắt tức thì ở mọi app.",
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                        IosActionButton(
                            label = "Thêm lên thanh thông báo",
                            isPrimary = true,
                            onClick = {
                                EqQuickSettingsTileService.requestAddTile(context) { msg ->
                                    tileFeedback = msg
                                }
                            }
                        )
                        tileFeedback?.let { msg ->
                            Text(text = msg, fontSize = 12.sp, color = c.accent)
                        }
                    }
                }

                IosHairlineDivider()

                val updateSummary = when (updateState) {
                    is UpdateState.Available -> "Có v${updateState.info.versionName}"
                    is UpdateState.Downloading -> "${(updateState.progressFraction * 100).toInt()}%"
                    is UpdateState.ReadyToInstall -> "Sẵn sàng cài"
                    else -> "v${BuildConfig.VERSION_NAME}"
                }
                IosExpandableRow(
                    title = "Cập nhật ứng dụng",
                    summary = updateSummary,
                    showBadgeDot = hasUpdateBadge,
                    highlightSummary = hasUpdateBadge,
                    leading = { SettingsCategoryIcon("update") },
                    expanded = expandedKey == "update",
                    onToggle = { toggleSection("update") }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val sub = when (updateState) {
                            is UpdateState.Available -> "Có bản mới v${updateState.info.versionName} sẵn sàng tải"
                            is UpdateState.Downloading -> "Đang tải v${updateState.info.versionName} (${(updateState.progressFraction * 100).toInt()}%)"
                            is UpdateState.ReadyToInstall -> "Đã tải xong v${updateState.info.versionName}"
                            is UpdateState.UpToDate -> "Bạn đang dùng bản mới nhất (v${BuildConfig.VERSION_NAME} • Build ${BuildConfig.VERSION_CODE})"
                            is UpdateState.Checking -> "Đang kiểm tra phiên bản mới..."
                            is UpdateState.Error -> updateState.message
                            UpdateState.Idle -> "Phiên bản hiện tại: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                        }
                        Text(
                            text = sub,
                            fontSize = 12.sp,
                            style = tabular,
                            color = when (updateState) {
                                is UpdateState.Available -> c.accent
                                is UpdateState.ReadyToInstall -> c.green
                                is UpdateState.Error -> c.red
                                else -> c.textSecondary
                            }
                        )

                        if (updateState is UpdateState.Downloading) {
                            LinearProgressIndicator(
                                progress = { updateState.progressFraction.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                                color = c.accent,
                                trackColor = c.surfaceElevated
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when (updateState) {
                                is UpdateState.Available -> {
                                    IosActionButton(
                                        label = "Tải & Cài v${updateState.info.versionName}",
                                        isPrimary = true,
                                        onClick = { onStartDownload(updateState.info) }
                                    )
                                    IosActionButton(
                                        label = "Chi tiết",
                                        isPrimary = false,
                                        onClick = onOpenUpdateDialog
                                    )
                                }

                                is UpdateState.ReadyToInstall -> {
                                    IosActionButton(
                                        label = "Cài Đặt Ngay",
                                        isPrimary = true,
                                        onClick = {
                                            if (updateState.needsInstallPermission) onOpenUpdateDialog() else onInstallApk()
                                        }
                                    )
                                }

                                else -> {
                                    IosActionButton(
                                        label = if (updateState is UpdateState.Checking) "Đang kiểm tra..." else "Kiểm tra cập nhật",
                                        isPrimary = false,
                                        enabled = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading,
                                        onClick = onCheckUpdates
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Group 2: Hardware, Chipset, Drivers & Audio DSP Engine
        item { IosSectionHeader("Phần Cứng & Xử Lý Âm Thanh") }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                IosExpandableRow(
                    title = "Chipset & Driver",
                    summary = hardwareInfo.dspProfile.vendor.shortBadge,
                    leading = { ChipsetVendorLogo(vendor = hardwareInfo.vendor) },
                    expanded = expandedKey == "hardware",
                    onToggle = { toggleSection("hardware") }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Tối ưu DSP theo Chipset", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                Text(hardwareInfo.dspProfile.tuningSummary, fontSize = 12.sp, color = c.textSecondary)
                            }
                            IosToggleSwitch(
                                checked = settings.chipsetOptimizationEnabled,
                                onCheckedChange = onChipsetOptChange
                            )
                        }

                        IosHairlineDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val latencyLabel = String.format(Locale.US, "%.1f ms", hardwareInfo.audioLatencyMs)
                            val dsp = hardwareInfo.dspProfile
                            Text("Chip (SoC): ${hardwareInfo.socName}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                            Text("Họ Driver hãng: ${dsp.driverFamily.displayName}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.accent)
                            Text("Driver âm thanh: ${hardwareInfo.detectedAudioDriverSummary}", fontSize = 11.5.sp, color = c.textSecondary)
                            if (dsp.detectedDrivers.isNotEmpty()) {
                                Text(
                                    text = "Phần cứng phát hiện: ${dsp.detectedDrivers.joinToString(" • ")}",
                                    fontSize = 11.sp,
                                    color = c.textSecondary
                                )
                            }
                            Text(
                                text = "DAC: ${hardwareInfo.outputCaps.maxSampleRateHz} Hz • ${hardwareInfo.outputCaps.bitDepthLabel} • ${hardwareInfo.outputCaps.channelCount} kênh • $latencyLabel" +
                                    if (hardwareInfo.outputCaps.isHiResCapable) " (Hi-Res)" else "",
                                fontSize = 11.sp,
                                style = tabular,
                                color = if (hardwareInfo.outputCaps.isHiResCapable) c.green else c.textSecondary
                            )
                            val policyMode = if (dsp.favorFrequencyResolution) "Độ phân giải tần số" else "Ổn định thời gian"
                            val headroomText = if (dsp.headroomOffsetDb < 0f) {
                                String.format(Locale.US, "%.1f dB", dsp.headroomOffsetDb)
                            } else {
                                "0.0 dB"
                            }
                            Text(
                                text = "Chính sách DSP: Khung ${dsp.preferredFrameDurationMs.toInt()}ms • $policyMode • Headroom $headroomText • MBC ${(dsp.mbcRatioScale * 100).toInt()}%" +
                                    if (dsp.hasSmartPaHardware) " • SmartPA" else "",
                                fontSize = 11.sp,
                                style = tabular,
                                color = c.textSecondary
                            )
                            Text(
                                text = "Offload: ${if (hardwareInfo.isOffloadSupported) "Hỗ trợ" else "Không"} • Spatial Audio: ${if (hardwareInfo.isSpatialAudioAvailable) "Có" else "Không"} • ${hardwareInfo.playbackEffectsCount} DSP phát nhạc",
                                fontSize = 11.sp,
                                style = tabular,
                                color = c.textSecondary
                            )
                        }

                        if (hardwareInfo.dspProfile.recommendHybridForOffload && settings.sessionMode == SessionMode.GLOBAL_MIX) {
                            IosHairlineDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Máy hỗ trợ Hardware Audio Offload",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.accent
                                )
                                Text(
                                    text = "Một số ứng dụng như Spotify / Apple Music có thể chạy qua Offload bỏ qua Global Mix. Nếu thấy EQ không ăn trên app nhạc, hãy chuyển sang Hybrid.",
                                    fontSize = 11.sp,
                                    color = c.textSecondary
                                )
                                IosActionButton(
                                    label = "Chuyển sang Hybrid ngay",
                                    isPrimary = false,
                                    onClick = { onSessionModeChange(SessionMode.HYBRID) }
                                )
                            }
                        }

                        IosHairlineDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (hardwareInfo.detectedSystemSuites.isNotEmpty()) {
                                    "Máy bạn đang bật sẵn: ${hardwareInfo.detectedSystemSuites.joinToString(", ")}"
                                } else {
                                    "Mẹo nghe hay hơn: Tắt EQ gốc của máy"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.warning
                            )
                            Text(
                                text = "Để âm thanh trong, chắc và không bị rè do 2 bộ chỉnh âm chạy chồng nhau, hãy tắt tạm EQ gốc trên máy (Dolby Atmos, Xiaomi Sound, SoundAlive...) và tắt EQ trong Spotify / Zing MP3.",
                                fontSize = 11.sp,
                                color = c.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IosActionButton(
                                    label = "Mở EQ gốc",
                                    isPrimary = false,
                                    onClick = {
                                        val res = SystemAudioSettingsLauncher.openSystemAudioEffects(context)
                                        audioSettingsHint = res.guidanceMessage
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                if (settings.eqConflictTipDismissed) {
                                    IosActionButton(
                                        label = "Hiện gợi ý",
                                        isPrimary = false,
                                        onClick = onResetConflictTip,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IosActionButton(
                                label = if (showEffectsList) "Ẩn danh sách DSP" else "Xem DSP (${hardwareInfo.effects.size})",
                                isPrimary = false,
                                onClick = { showEffectsList = !showEffectsList },
                                modifier = Modifier.weight(1f)
                            )
                            IosActionButton(
                                label = "Quét lại",
                                isPrimary = false,
                                onClick = onRefreshHardware,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (showEffectsList) {
                            Column {
                                hardwareInfo.effects.forEachIndexed { idx, eff ->
                                    if (idx > 0) IosHairlineDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                            Text(eff.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                            val role = if (eff.isPlaybackEffect) "Phát nhạc" else "Mic / Cuộc gọi"
                                            Text("${eff.implementor} • $role (${eff.connectMode})", fontSize = 10.sp, color = c.textSecondary)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (eff.isVendorHardware) c.accentSoft else c.surfaceElevated)
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = eff.vendorTag,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (eff.isVendorHardware) c.accent else c.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                IosHairlineDivider()

                val sessionShort = when (settings.sessionMode) {
                    SessionMode.HYBRID -> "Hybrid"
                    SessionMode.SESSION_ONLY -> "Theo App"
                    SessionMode.GLOBAL_MIX -> "Global Mix"
                }
                IosExpandableRow(
                    title = "Chế độ bắt âm thanh",
                    summary = sessionShort,
                    leading = { SettingsCategoryIcon("session") },
                    expanded = expandedKey == "session_mode",
                    onToggle = { toggleSection("session_mode") }
                ) {
                    Column {
                        SessionMode.entries.forEachIndexed { idx, mode ->
                            if (idx > 0) IosHairlineDivider()
                            val selected = settings.sessionMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .iosPressable(hapticOnClick = true) { onSessionModeChange(mode) }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) c.accent else c.textPrimary
                                    )
                                    Text(mode.description, fontSize = 12.sp, color = c.textSecondary)
                                }
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                IosHairlineDivider()

                val engineShort = when (settings.engineMode) {
                    EngineMode.AUTO -> "Tự động"
                    EngineMode.DYNAMICS_PROCESSING -> "10-Band"
                    EngineMode.LEGACY -> "Legacy"
                }
                IosExpandableRow(
                    title = "Bộ xử lý DSP",
                    summary = engineShort,
                    leading = { SettingsCategoryIcon("engine") },
                    expanded = expandedKey == "engine_mode",
                    onToggle = { toggleSection("engine_mode") }
                ) {
                    Column {
                        EngineMode.entries.forEachIndexed { idx, mode ->
                            if (idx > 0) IosHairlineDivider()
                            val selected = settings.engineMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .iosPressable(hapticOnClick = true) { onEngineModeChange(mode) }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) c.accent else c.textPrimary
                                    )
                                    Text(mode.description, fontSize = 12.sp, color = c.textSecondary)
                                }
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Group 3: Automation, Battery & System Diagnostics
        item { IosSectionHeader("Hệ Thống & Chạy Ngầm") }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
                val activeCount = listOf(
                    settings.autoSwitchByOutput,
                    settings.autoStartOnBoot,
                    settings.smartIdleEnabled
                ).count { it }
                IosExpandableRow(
                    title = "Tự động & Chạy ngầm",
                    summary = "$activeCount/3 bật",
                    leading = { SettingsCategoryIcon("automation") },
                    expanded = expandedKey == "automation",
                    onToggle = { toggleSection("automation") }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Tự đổi cấu hình theo đầu ra", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                Text("Lưu riêng cấu hình cho Loa ngoài, Tai nghe dây và từng thiết bị Bluetooth / USB.", fontSize = 12.sp, color = c.textSecondary)
                            }
                            IosToggleSwitch(
                                checked = settings.autoSwitchByOutput,
                                onCheckedChange = onAutoSwitchChange
                            )
                        }

                        IosHairlineDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Tự bật EQ khi khởi động máy", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                Text("Tự động chạy nền sau khi bật nguồn điện thoại.", fontSize = 12.sp, color = c.textSecondary)
                            }
                            IosToggleSwitch(
                                checked = settings.autoStartOnBoot,
                                onCheckedChange = onAutoBootChange
                            )
                        }

                        IosHairlineDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text("Ngủ tiết kiệm pin khi không phát nhạc", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                Text("Tự hạ tải DSP sau 90 giây im lặng, bật lại tức thì khi mở nhạc.", fontSize = 12.sp, color = c.textSecondary)
                            }
                            IosToggleSwitch(
                                checked = settings.smartIdleEnabled,
                                onCheckedChange = onSmartIdleChange
                            )
                        }

                        if (settings.profilesByDeviceKey.isNotEmpty()) {
                            IosHairlineDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Thiết bị Bluetooth / USB đã nhớ (${settings.profilesByDeviceKey.size})",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.textPrimary,
                                    style = tabular
                                )
                                settings.profilesByDeviceKey.entries.forEach { (key, devProfile) ->
                                    val devLabel = settings.deviceKeyLabels[key]?.ifBlank { key } ?: key
                                    val brandLabel = AudioBrandTuningsCatalog.findById(devProfile.audioBrandTuningId).brandName
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(c.surfaceElevated)
                                            .border(0.5.dp, c.separator, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = devLabel,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = c.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Hãng $brandLabel • Pre-Amp ${String.format(Locale.US, "%+.1f", devProfile.preAmpDb)} dB",
                                                fontSize = 11.sp,
                                                color = c.textSecondary,
                                                style = tabular,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(c.red.copy(alpha = 0.14f))
                                                .iosPressable(hapticOnClick = true) { onRemoveSavedDeviceProfile(key) }
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Xóa",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = c.red
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        IosHairlineDivider()

                        Text(
                            text = "Bật Tự khởi chạy (Auto-Start) và chọn \"Không hạn chế\" trong cài đặt Pin để hệ thống (Xiaomi/OPPO/Samsung) không tắt EQ khi khóa màn hình.",
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IosActionButton(
                                label = "Tự khởi chạy",
                                isPrimary = false,
                                onClick = {
                                    val res = SystemAudioSettingsLauncher.openAutoStartSettings(context)
                                    backgroundSetupHint = res.guidanceMessage
                                },
                                modifier = Modifier.weight(1f)
                            )
                            IosActionButton(
                                label = "Tắt hạn chế pin",
                                isPrimary = false,
                                onClick = {
                                    val res = SystemAudioSettingsLauncher.openBatteryOptimizationSettings(context)
                                    backgroundSetupHint = res.guidanceMessage
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        backgroundSetupHint?.let { hint ->
                            Text(
                                text = hint,
                                fontSize = 12.sp,
                                color = c.accent
                            )
                        }
                    }
                }

                IosHairlineDivider()

                IosExpandableRow(
                    title = "Chẩn đoán hệ thống",
                    summary = "SDK ${Build.VERSION.SDK_INT}",
                    leading = { SettingsCategoryIcon("diagnostics") },
                    expanded = expandedKey == "diagnostics",
                    onToggle = { toggleSection("diagnostics") }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        val modelSuffix = if (detectedDevice.model.isNotBlank() &&
                            !detectedDevice.displayName.contains(detectedDevice.model, ignoreCase = true)
                        ) {
                            " (${detectedDevice.model})"
                        } else {
                            ""
                        }
                        Text("Thiết bị: ${detectedDevice.displayName}$modelSuffix • Android SDK ${Build.VERSION.SDK_INT}", fontSize = 12.sp, color = c.textSecondary, style = tabular)
                        Text("Board/Platform: ${hardwareInfo.hardwareBoard.ifBlank { "Không rõ" }}", fontSize = 12.sp, color = c.textSecondary)
                        Text("Engine đang chạy: ${runtimeState.activeEngineLabel}", fontSize = 12.sp, color = c.textSecondary)
                        Text(
                            text = "Luồng âm thanh: Global=${if (runtimeState.globalSessionAttached) "Có" else "Không"} • App sessions=${runtimeState.attachedSessionsCount}",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            style = tabular
                        )
                        Text(
                            text = "Tự phục hồi DSP: ${runtimeState.selfHealCount} lần • Nghỉ pin: ${if (runtimeState.isIdleSuspended) "Đang nghỉ" else "Đang chạy"}",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            style = tabular
                        )
                        runtimeState.lastError?.let { err ->
                            Text("Ghi chú kỹ thuật: $err", fontSize = 11.sp, color = c.warning)
                        }
                    }
                }

                IosHairlineDivider()

                IosExpandableRow(
                    title = "Giới thiệu",
                    summary = "CD • v${BuildConfig.VERSION_NAME}",
                    leading = { SettingsCategoryIcon("about") },
                    expanded = expandedKey == "about",
                    onToggle = { toggleSection("about") }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AppBrandLogo(size = 42.dp, cornerRadius = 11.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "EQ Booster",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = "Phiên bản v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Tác giả: CD",
                                    fontSize = 12.sp,
                                    color = c.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    style = tabular
                                )
                            }
                        }

                        IosHairlineDivider()

                        Text(
                            text = "Tính năng nổi bật",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        val highlights = remember {
                            listOf(
                                "• Xử lý âm thanh toàn hệ thống (Dual-Engine 10-Band + Limiter bảo vệ màng loa chống rè).",
                                "• 14 chất âm hãng loa nổi tiếng (Bose, JBL, Marshall, Harman Kardon, Sony, Focal...) & 10 chế độ Boost nhanh.",
                                "• 39 hồ sơ âm học theo dòng máy & tai nghe AutoEQ, tự nhận diện thiết bị và tự chuyển theo ngõ ra.",
                                "• EQ Pro 10 dải tần chuyên sâu có khóa chống kéo nhầm, cân bằng Trái/Phải và chia sẻ Preset qua mã EQB1.",
                                "• Tối ưu DSP theo Chipset phần cứng, phím tắt thanh thông báo & tự cập nhật APK ngay trong app."
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            highlights.forEach { line ->
                                Text(
                                    text = line,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun IosExpandableRow(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    showBadgeDot: Boolean = false,
    highlightSummary: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = EqTheme.colors

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .iosPressable(scaleDown = 0.985f, hapticOnClick = true, onClick = onToggle)
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leading != null) {
                leading()
            }
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showBadgeDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(c.red)
                )
            }
            Text(
                text = summary,
                fontSize = 12.sp,
                fontWeight = if (highlightSummary) FontWeight.SemiBold else FontWeight.Normal,
                color = if (highlightSummary) c.accent else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier.widthIn(max = 128.dp).padding(end = 2.dp)
            )
            IosChevronIcon(
                expanded = expanded,
                direction = ChevronDirection.RIGHT,
                tint = c.textTertiary,
                size = 14.dp
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                content = content
            )
        }
    }
}
