package com.congdu28.eqbooster.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.ui.theme.EqTheme
import com.congdu28.eqbooster.update.AppUpdater
import com.congdu28.eqbooster.update.UpdateReleaseInfo
import com.congdu28.eqbooster.update.UpdateState
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun IosLargeHeader(
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val c = EqTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun IosSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
        color = EqTheme.colors.textSecondary,
        modifier = modifier.padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    highlightBorderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = EqTheme.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (c.isDark) 0.dp else 0.5.dp),
        border = BorderStroke(
            width = if (highlightBorderColor != null) 1.dp else 0.5.dp,
            color = highlightBorderColor ?: c.separator.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun IosHairlineDivider(startIndent: Dp = 0.dp) {
    HorizontalDivider(
        modifier = Modifier.padding(start = startIndent),
        thickness = 0.5.dp,
        color = EqTheme.colors.separator.copy(alpha = 0.7f)
    )
}

@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceElevated)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) c.surface else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) c.textPrimary else c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun IosStatusPill(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.13f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun IosBottomTabBar(
    selectedTab: Int,
    hasUpdateBadge: Boolean,
    onSelectTab: (Int) -> Unit
) {
    val c = EqTheme.colors
    val labels = listOf("Boost", "Thiết bị", "EQ Pro", "Cài đặt")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.tabBarBackground)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = c.separator.copy(alpha = 0.7f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { idx, label ->
                val selected = selectedTab == idx
                val tint = if (selected) c.accent else c.textSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectTab(idx) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box {
                        when (idx) {
                            0 -> WaveformTabIcon(tint)
                            1 -> DeviceSpeakerTabIcon(tint)
                            2 -> SlidersTabIcon(tint)
                            else -> GearTabIcon(tint)
                        }
                        if (idx == 3 && hasUpdateBadge) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(c.red)
                            )
                        }
                    }
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveformTabIcon(color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val heights = floatArrayOf(0.38f, 0.72f, 0.96f, 0.62f, 0.42f)
        val strokeW = 2.2.dp.toPx()
        heights.forEachIndexed { idx, frac ->
            val x = (idx + 0.5f) * (w / heights.size)
            val barH = h * frac
            val top = (h - barH) / 2f
            drawLine(
                color = color,
                start = Offset(x, top),
                end = Offset(x, top + barH),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun DeviceSpeakerTabIcon(color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx())
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.24f, h * 0.1f),
            size = Size(w * 0.52f, h * 0.8f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = stroke
        )
        drawCircle(
            color = color,
            radius = w * 0.11f,
            center = Offset(w * 0.5f, h * 0.62f),
            style = stroke
        )
        drawCircle(
            color = color,
            radius = w * 0.045f,
            center = Offset(w * 0.5f, h * 0.30f)
        )
    }
}

@Composable
private fun SlidersTabIcon(color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val strokeW = 1.8.dp.toPx()
        val xs = floatArrayOf(w * 0.22f, w * 0.5f, w * 0.78f)
        val knobs = floatArrayOf(h * 0.32f, h * 0.68f, h * 0.42f)
        xs.forEachIndexed { idx, x ->
            drawLine(color, Offset(x, h * 0.14f), Offset(x, h * 0.86f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawCircle(color, radius = 2.6.dp.toPx(), center = Offset(x, knobs[idx]))
        }
    }
}

@Composable
private fun GearTabIcon(color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = size.minDimension * 0.38f
        val rInner = size.minDimension * 0.16f
        val strokeW = 1.8.dp.toPx()
        drawCircle(color = color, radius = rInner, center = Offset(cx, cy), style = Stroke(width = strokeW))
        drawCircle(color = color, radius = rOuter * 0.75f, center = Offset(cx, cy), style = Stroke(width = strokeW))
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val x1 = cx + (rOuter * 0.75f * cos(angle)).toFloat()
            val y1 = cy + (rOuter * 0.75f * sin(angle)).toFloat()
            val x2 = cx + (rOuter * 1.05f * cos(angle)).toFloat()
            val y2 = cy + (rOuter * 1.05f * sin(angle)).toFloat()
            drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokeW, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun AppUpdateDialog(
    updateState: UpdateState,
    currentVersion: String,
    onStartDownload: (UpdateReleaseInfo) -> Unit,
    onInstallApk: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onRetryCheck: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = EqTheme.colors

    AlertDialog(
        onDismissRequest = {
            if (updateState !is UpdateState.Downloading) onDismiss()
        },
        containerColor = c.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            val titleText = when (updateState) {
                is UpdateState.Available -> "Có bản cập nhật mới v${updateState.info.versionName}"
                is UpdateState.Downloading -> "Đang tải bản cập nhật..."
                is UpdateState.ReadyToInstall -> "Sẵn sàng cài đặt v${updateState.info.versionName}"
                is UpdateState.UpToDate -> "Bạn đang dùng bản mới nhất"
                is UpdateState.Checking -> "Đang kiểm tra cập nhật..."
                is UpdateState.Error -> "Không kiểm tra được cập nhật"
                UpdateState.Idle -> "Cập nhật EQ Booster"
            }
            Text(titleText, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (updateState) {
                    is UpdateState.Checking -> {
                        Text("Đang kết nối GitHub Releases...", fontSize = 13.sp, color = c.textSecondary)
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(999.dp)),
                            color = c.accent,
                            trackColor = c.surfaceElevated
                        )
                    }

                    is UpdateState.UpToDate -> {
                        Text(
                            "EQ Booster v${updateState.currentVersion} là phiên bản mới nhất hiện tại.",
                            fontSize = 13.sp,
                            color = c.textSecondary
                        )
                    }

                    is UpdateState.Available -> {
                        val info = updateState.info
                        Text(
                            "Phiên bản hiện tại: v$currentVersion → Mới: v${info.versionName} (${AppUpdater.formatFileSize(info.apkSizeBytes)})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent
                        )
                        if (info.releaseNotes.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.background)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = info.releaseNotes.take(450),
                                    fontSize = 12.sp,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }

                    is UpdateState.Downloading -> {
                        val pct = (updateState.progressFraction * 100).toInt().coerceIn(0, 100)
                        Text(
                            "Đang tải ${updateState.info.apkFileName} ($pct%)",
                            fontSize = 13.sp,
                            color = c.textPrimary
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(999.dp)),
                            color = c.accent,
                            trackColor = c.surfaceElevated
                        )
                        Text(
                            "${AppUpdater.formatFileSize(updateState.downloadedBytes)} / ${AppUpdater.formatFileSize(updateState.totalBytes)}",
                            fontSize = 11.sp,
                            color = c.textSecondary
                        )
                    }

                    is UpdateState.ReadyToInstall -> {
                        Text(
                            "Đã tải xong ${updateState.info.apkFileName} (${AppUpdater.formatFileSize(updateState.apkFile.length())}).",
                            fontSize = 13.sp,
                            color = c.green,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (updateState.needsInstallPermission) {
                            Text(
                                "Android yêu cầu bật quyền \"Cho phép cài đặt từ nguồn này\" cho EQ Booster ở lần cập nhật trực tiếp đầu tiên.",
                                fontSize = 12.sp,
                                color = c.orange
                            )
                        } else {
                            Text(
                                "Bấm \"Cài đặt ngay\" để cập nhật đè lên phiên bản hiện tại (giữ nguyên mọi preset của bạn).",
                                fontSize = 12.sp,
                                color = c.textSecondary
                            )
                        }
                    }

                    is UpdateState.Error -> {
                        Text(updateState.message, fontSize = 13.sp, color = c.red)
                    }

                    UpdateState.Idle -> {
                        Text("Phiên bản hiện tại: v$currentVersion", fontSize = 13.sp, color = c.textSecondary)
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is UpdateState.Available -> {
                    Button(
                        onClick = { onStartDownload(updateState.info) },
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Tải & Cài Đặt", fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    if (updateState.needsInstallPermission) {
                        Button(
                            onClick = onOpenInstallPermission,
                            colors = ButtonDefaults.buttonColors(containerColor = c.orange, contentColor = c.onAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cấp Quyền Cài APK", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = onInstallApk,
                            colors = ButtonDefaults.buttonColors(containerColor = c.green, contentColor = c.onAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cài Đặt Ngay", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                is UpdateState.Error -> {
                    Button(
                        onClick = onRetryCheck,
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Thử lại")
                    }
                }

                else -> {
                    TextButton(onClick = onDismiss) {
                        Text("Đóng", color = c.accent)
                    }
                }
            }
        },
        dismissButton = {
            if (updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall || updateState is UpdateState.Error) {
                TextButton(onClick = onDismiss) {
                    Text("Để sau", color = c.textSecondary)
                }
            }
        }
    )
}
