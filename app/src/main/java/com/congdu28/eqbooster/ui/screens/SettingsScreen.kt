package com.congdu28.eqbooster.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.BuildConfig
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.EngineMode
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.model.SessionMode
import com.congdu28.eqbooster.ui.theme.EqColors

@Composable
fun SettingsScreen(
    settings: AppSettings,
    runtimeState: ServiceRuntimeState,
    detectedDevice: DetectedDeviceInfo,
    onSessionModeChange: (SessionMode) -> Unit,
    onEngineModeChange: (EngineMode) -> Unit,
    onAutoSwitchChange: (Boolean) -> Unit,
    onAutoBootChange: (Boolean) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EqColors.Obsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
