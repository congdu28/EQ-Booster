package com.congdu28.eqbooster.ui.screens

import android.content.Intent
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.BuildConfig
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.ui.theme.EqColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    runtimeState: ServiceRuntimeState,
    hardwareInfo: HardwareAudioInfo,
    detectedDevice: DetectedDeviceInfo,
    onSessionModeChange: (SessionMode) -> Unit,
    onEngineModeChange: (EngineMode) -> Unit,
    onAutoSwitchChange: (Boolean) -> Unit,
    onAutoBootChange: (Boolean) -> Unit,
    onChipsetOptChange: (Boolean) -> Unit,
    onRefreshHardware: () -> Unit
) {
    val context = LocalContext.current
    var showEffectsList by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EqColors.Obsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Chipset & Hardware Audio Inspector Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EqColors.CyanAccent.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Tối Ưu Phần Cứng Theo Chipset",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = EqColors.CyanAccent
                            )
                            Text(
                                text = hardwareInfo.dspProfile.tuningSummary,
                                fontSize = 11.sp,
                                color = EqColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = settings.chipsetOptimizationEnabled,
                            onCheckedChange = onChipsetOptChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EqColors.Obsidian,
                                checkedTrackColor = EqColors.CyanAccent
                            )
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EqColors.Obsidian)
                            .border(1.dp, EqColors.CardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Chip xử lý (SoC): ${hardwareInfo.socName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = EqColors.TextPrimary
                        )
                        Text(
                            text = "DAC Đầu ra: ${hardwareInfo.outputCaps.maxSampleRateHz} Hz • ${hardwareInfo.outputCaps.bitDepthLabel} • ${hardwareInfo.outputCaps.channelCount} kênh" +
                                if (hardwareInfo.outputCaps.isHiResCapable) " (Hỗ trợ Hi-Res)" else "",
                            fontSize = 11.sp,
                            color = if (hardwareInfo.outputCaps.isHiResCapable) EqColors.EmeraldSafe else EqColors.TextSecondary
                        )
                        Text(
                            text = "DSP hệ thống: ${hardwareInfo.effects.size} module (${if (hardwareInfo.hasVendorHardwareDsp) "Có bộ tăng tốc hãng/chip" else "AOSP chuẩn"})",
                            fontSize = 11.sp,
                            color = EqColors.TextSecondary
                        )
                    }

                    if (hardwareInfo.detectedSystemSuites.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(EqColors.AmberWarn.copy(alpha = 0.1f))
                                .border(1.dp, EqColors.AmberWarn.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Phát hiện bộ âm thanh hãng có sẵn: ${hardwareInfo.detectedSystemSuites.joinToString(", ")}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EqColors.AmberWarn
                            )
                            Text(
                                text = "Mẹo: Nếu nghe thấy âm hơi méo hoặc mất hiệu ứng, hãy tắt bớt EQ trong bộ âm thanh gốc của máy hoặc dùng chế độ \"Theo từng App (Session)\".",
                                fontSize = 11.sp,
                                color = EqColors.TextSecondary
                            )
                            OutlinedButton(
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
                                },
                                border = BorderStroke(1.dp, EqColors.AmberWarn),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Mở Bộ Hiệu Ứng Gốc Của Máy", fontSize = 11.sp, color = EqColors.AmberWarn)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showEffectsList = !showEffectsList },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, EqColors.CardBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (showEffectsList) "Ẩn danh sách DSP" else "Xem DSP phần cứng (${hardwareInfo.effects.size})",
                                fontSize = 11.sp,
                                color = EqColors.TextPrimary
                            )
                        }
                        OutlinedButton(
                            onClick = onRefreshHardware,
                            border = BorderStroke(1.dp, EqColors.CyanAccent.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Quét lại", fontSize = 11.sp, color = EqColors.CyanAccent)
                        }
                    }

                    if (showEffectsList) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            hardwareInfo.effects.forEach { eff ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EqColors.Obsidian)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(eff.name, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = EqColors.TextPrimary)
                                        Text("${eff.implementor} • ${eff.connectMode}", fontSize = 10.sp, color = EqColors.TextSecondary)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (eff.isVendorHardware) EqColors.CyanAccent.copy(alpha = 0.16f)
                                                else EqColors.SurfaceDark
                                            )
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = eff.vendorTag,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (eff.isVendorHardware) EqColors.CyanAccent else EqColors.TextSecondary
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
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EqColors.CardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Chế Độ Bắt Âm Thanh Mọi App",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = EqColors.TextPrimary
                    )
                    SessionMode.entries.forEach { mode ->
                        val selected = settings.sessionMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSessionModeChange(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSessionModeChange(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = EqColors.CyanAccent)
                            )
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                Text(
                                    text = mode.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) EqColors.CyanAccent else EqColors.TextPrimary
                                )
                                Text(
                                    text = mode.description,
                                    fontSize = 11.sp,
                                    color = EqColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // DSP Engine Mode
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EqColors.CardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bộ Xử Lý Âm Thanh (DSP Engine)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = EqColors.TextPrimary
                    )
                    EngineMode.entries.forEach { mode ->
                        val selected = settings.engineMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEngineModeChange(mode) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onEngineModeChange(mode) },
                                colors = RadioButtonDefaults.colors(selectedColor = EqColors.CyanAccent)
                            )
                            Column(modifier = Modifier.padding(top = 6.dp)) {
                                Text(
                                    text = mode.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) EqColors.CyanAccent else EqColors.TextPrimary
                                )
                                Text(
                                    text = mode.description,
                                    fontSize = 11.sp,
                                    color = EqColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Automation Switches
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EqColors.CardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Tự đổi cấu hình theo đầu ra", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = EqColors.TextPrimary)
                            Text("Lưu riêng từng bộ EQ cho Loa ngoài, Tai nghe dây và Bluetooth.", fontSize = 11.sp, color = EqColors.TextSecondary)
                        }
                        Switch(
                            checked = settings.autoSwitchByOutput,
                            onCheckedChange = onAutoSwitchChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = EqColors.Obsidian, checkedTrackColor = EqColors.CyanAccent)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Tự bật EQ khi khởi động lại máy", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = EqColors.TextPrimary)
                            Text("Khởi chạy nền tự động sau khi bật nguồn điện thoại.", fontSize = 11.sp, color = EqColors.TextSecondary)
                        }
                        Switch(
                            checked = settings.autoStartOnBoot,
                            onCheckedChange = onAutoBootChange,
                            colors = SwitchDefaults.colors(checkedThumbColor = EqColors.Obsidian, checkedTrackColor = EqColors.CyanAccent)
                        )
                    }
                }
            }
        }

        // Battery Optimization Tip
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EqColors.CardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Giữ Chạy Ngầm Ổn Định (Xiaomi / OPPO / Samsung)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = EqColors.TextPrimary
                    )
                    Text(
                        text = "Nếu đang nghe nhạc trên YouTube/Spotify mà EQ tự ngắt sau vài phút, hãy chọn \"Không hạn chế\" (Unrestricted) trong phần Pin cho EQ Booster.",
                        fontSize = 12.sp,
                        color = EqColors.TextSecondary
                    )
                    Button(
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
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EqColors.SurfaceDark,
                            contentColor = EqColors.CyanAccent
                        ),
                        border = BorderStroke(1.dp, EqColors.CyanAccent.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Mở Cài Đặt Tiết Kiệm Pin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Diagnostics & About
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.SurfaceDark),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EqColors.CardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Thông Tin & Chẩn Đoán", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EqColors.TextPrimary)
                    Text("Phiên bản: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", fontSize = 12.sp, color = EqColors.CyanAccent)
                    Text("Thiết bị: ${detectedDevice.displayName} • Android SDK ${Build.VERSION.SDK_INT}", fontSize = 12.sp, color = EqColors.TextSecondary)
                    Text("Engine đang chạy: ${runtimeState.activeEngineLabel}", fontSize = 12.sp, color = EqColors.TextSecondary)
                    Text(
                        text = "Luồng âm thanh: Global=${if (runtimeState.globalSessionAttached) "Có" else "Không"} • App sessions=${runtimeState.attachedSessionsCount}",
                        fontSize = 12.sp,
                        color = EqColors.TextSecondary
                    )
                    runtimeState.lastError?.let { err ->
                        Text("Ghi chú kỹ thuật: $err", fontSize = 11.sp, color = EqColors.AmberWarn)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
