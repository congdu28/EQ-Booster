package com.congdu28.eqbooster.ui.screens

import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.BuildConfig
import com.congdu28.eqbooster.audio.EqQuickSettingsTileService
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.model.ThemeMode
import com.congdu28.eqbooster.ui.components.IosActionButton
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosHairlineDivider
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.IosSegmentedControl
import com.congdu28.eqbooster.ui.components.IosToggleSwitch
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme
import com.congdu28.eqbooster.update.UpdateReleaseInfo
import com.congdu28.eqbooster.update.UpdateState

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
    onChipsetOptChange: (Boolean) -> Unit,
    onRefreshHardware: () -> Unit
) {
    val c = EqTheme.colors
    val context = LocalContext.current
    val tabular = remember { TextStyle(fontFeatureSettings = "tnum") }
    var showEffectsList by remember { mutableStateOf(false) }
    var tileFeedback by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            IosLargeHeader(
                title = "Cài đặt",
                subtitle = "Giao diện, cập nhật và tối ưu DSP phần cứng"
            )
        }

        // Theme Mode (iOS Segmented Control)
        item {
            IosSectionHeader("Giao diện (Theme)")
        }

        item {
            IosGroupedCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Chế độ hiển thị",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    IosSegmentedControl(
                        options = ThemeMode.entries.map { it.label },
                        selectedIndex = ThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                        onSelect = { idx -> onThemeModeChange(ThemeMode.entries[idx]) }
                    )
                }
            }
        }

        // Quick Settings Notification Tile
        item {
            IosSectionHeader("Phím Tắt Thanh Thông Báo")
        }

        item {
            IosGroupedCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bật/Tắt nhanh EQ từ thanh thông báo (Quick Settings)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Thêm nút EQ Booster cạnh Wi-Fi/Bluetooth để bật tắt tức thì ở mọi ứng dụng mà không cần mở app.",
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
        }

        // In-App Update Section
        item {
            IosSectionHeader("Cập Nhật Ứng Dụng")
        }

        item {
            IosGroupedCard(
                highlightBorderColor = if (updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall) {
                    c.accent.copy(alpha = 0.45f)
                } else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "EQ Booster v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            style = tabular
                        )
                        val sub = when (updateState) {
                            is UpdateState.Available -> "Có bản mới v${updateState.info.versionName} sẵn sàng tải"
                            is UpdateState.Downloading -> "Đang tải v${updateState.info.versionName} (${(updateState.progressFraction * 100).toInt()}%)"
                            is UpdateState.ReadyToInstall -> "Đã tải xong v${updateState.info.versionName}"
                            is UpdateState.UpToDate -> "Bạn đang sử dụng phiên bản mới nhất"
                            is UpdateState.Checking -> "Đang kiểm tra trên GitHub Releases..."
                            is UpdateState.Error -> updateState.message
                            UpdateState.Idle -> "Tự động kiểm tra bản phát hành mới từ GitHub"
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
                    }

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

        // Hardware DSP & Chipset Inspector
        item {
            IosSectionHeader("Phần Cứng & Chip DSP")
        }

        item {
            IosGroupedCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Tối ưu DSP theo Chipset", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                            Text(hardwareInfo.dspProfile.tuningSummary, fontSize = 12.sp, color = c.textSecondary)
                        }
                        IosToggleSwitch(
                            checked = settings.chipsetOptimizationEnabled,
                            onCheckedChange = onChipsetOptChange
                        )
                    }

                    IosHairlineDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Chip xử lý (SoC): ${hardwareInfo.socName}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
                        Text(
                            text = "DAC Đầu ra: ${hardwareInfo.outputCaps.maxSampleRateHz} Hz • ${hardwareInfo.outputCaps.bitDepthLabel} • ${hardwareInfo.outputCaps.channelCount} kênh" +
                                if (hardwareInfo.outputCaps.isHiResCapable) " (Hi-Res)" else "",
                            fontSize = 12.sp,
                            style = tabular,
                            color = if (hardwareInfo.outputCaps.isHiResCapable) c.green else c.textSecondary
                        )
                        Text(
                            text = "Module DSP: ${hardwareInfo.effects.size} (${if (hardwareInfo.hasVendorHardwareDsp) "Có bộ tăng tốc hãng/chip" else "AOSP chuẩn"})",
                            fontSize = 12.sp,
                            style = tabular,
                            color = c.textSecondary
                        )
                    }

                    if (hardwareInfo.detectedSystemSuites.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(c.warning.copy(alpha = 0.12f))
                                .border(0.75.dp, c.warning.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Máy có sẵn: ${hardwareInfo.detectedSystemSuites.joinToString(", ")}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.warning
                            )
                            Text(
                                text = "Nếu nghe bị chồng hiệu ứng, hãy tắt EQ trong bộ âm thanh gốc hoặc dùng chế độ \"Theo từng App\".",
                                fontSize = 11.sp,
                                color = c.textSecondary
                            )
                            IosActionButton(
                                label = "Mở Bộ Hiệu Ứng Gốc",
                                isPrimary = false,
                                onClick = {
                                    val launched = runCatching {
                                        context.startActivity(
                                            Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }.isSuccess
                                    if (!launched) {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_SOUND_SETTINGS)
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IosActionButton(
                            label = if (showEffectsList) "Ẩn danh sách DSP" else "Xem DSP phần cứng (${hardwareInfo.effects.size})",
                            isPrimary = false,
                            onClick = { showEffectsList = !showEffectsList }
                        )
                        IosActionButton(
                            label = "Quét lại",
                            isPrimary = false,
                            onClick = onRefreshHardware
                        )
                    }

                    if (showEffectsList) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            hardwareInfo.effects.forEach { eff ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(c.canvasBackground)
                                        .border(0.75.dp, c.separator, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(eff.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                                        Text("${eff.implementor} • ${eff.connectMode}", fontSize = 10.sp, color = c.textSecondary)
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
        }

        // Session Mode
        item {
            IosSectionHeader("Chế Độ Bắt Âm Thanh Mọi App")
        }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
                SessionMode.entries.forEachIndexed { idx, mode ->
                    if (idx > 0) IosHairlineDivider()
                    val selected = settings.sessionMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable(hapticOnClick = true) { onSessionModeChange(mode) }
                            .padding(vertical = 12.dp),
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

        // DSP Engine Mode
        item {
            IosSectionHeader("Bộ Xử Lý Âm Thanh (DSP Engine)")
        }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
                EngineMode.entries.forEachIndexed { idx, mode ->
                    if (idx > 0) IosHairlineDivider()
                    val selected = settings.engineMode == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .iosPressable(hapticOnClick = true) { onEngineModeChange(mode) }
                            .padding(vertical = 12.dp),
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

        // Automation & Background
        item {
            IosSectionHeader("Tự Động Hóa & Chạy Ngầm")
        }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Tự đổi cấu hình theo đầu ra", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                        Text("Lưu riêng cấu hình cho Loa ngoài, Tai nghe dây và Bluetooth.", fontSize = 12.sp, color = c.textSecondary)
                    }
                    IosToggleSwitch(
                        checked = settings.autoSwitchByOutput,
                        onCheckedChange = onAutoSwitchChange
                    )
                }

                IosHairlineDivider()

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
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

                Column(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Giữ chạy ngầm ổn định (Xiaomi / OPPO / Samsung)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Chọn \"Không hạn chế\" trong cài đặt Pin để hệ thống không tắt EQ khi khóa màn hình.",
                        fontSize = 12.sp,
                        color = c.textSecondary
                    )
                    IosActionButton(
                        label = "Mở Cài Đặt Tiết Kiệm Pin",
                        isPrimary = false,
                        onClick = {
                            val opened = runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.isSuccess
                            if (!opened) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }

        // Diagnostics
        item {
            IosSectionHeader("Chẩn Đoán Hệ Thống")
        }

        item {
            IosGroupedCard {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Thiết bị: ${detectedDevice.displayName} • Android SDK ${Build.VERSION.SDK_INT}", fontSize = 12.sp, color = c.textSecondary, style = tabular)
                    Text("Engine đang chạy: ${runtimeState.activeEngineLabel}", fontSize = 12.sp, color = c.textSecondary)
                    Text(
                        text = "Luồng âm thanh: Global=${if (runtimeState.globalSessionAttached) "Có" else "Không"} • App sessions=${runtimeState.attachedSessionsCount}",
                        fontSize = 12.sp,
                        color = c.textSecondary,
                        style = tabular
                    )
                    runtimeState.lastError?.let { err ->
                        Text("Ghi chú kỹ thuật: $err", fontSize = 11.sp, color = c.warning)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
