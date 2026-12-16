package com.congdu28.eqbooster.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.CustomPreset
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.EQ_BAND_LABELS
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import com.congdu28.eqbooster.ui.components.EqCurveCanvas
import com.congdu28.eqbooster.ui.components.IosActionButton
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.IosThinSlider
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqProScreen(
    settings: AppSettings,
    activeDeviceProfile: DeviceProfile,
    onBandChange: (Int, Float) -> Unit,
    onResetFlat: () -> Unit,
    onBalanceChange: (Float) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (CustomPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onExportShareCode: (String) -> String,
    onImportShareCode: (String) -> Boolean
) {
    val c = EqTheme.colors
    val tabular = remember { TextStyle(fontFeatureSettings = "tnum") }

    val profile = settings.currentProfile()
    val activeBoostMode = BoostModesCatalog.findById(profile.boostModeId)
    val activeBrandTuning = AudioBrandTuningsCatalog.findById(profile.audioBrandTuningId)
    val effectiveBands = remember(activeDeviceProfile, activeBoostMode, activeBrandTuning, profile) {
        EqCurveCalculator.computeEffectiveBands(
            deviceCurve = activeDeviceProfile.correctionCurve,
            boostOffsets = activeBoostMode.bandOffsetsDb,
            userBands = profile.userBandGainsDb,
            bassStrength = profile.bassBoostStrength,
            trebleStrength = profile.trebleBoostStrength,
            brandTuningOffsets = activeBrandTuning.bandOffsetsDb,
            brandTuningIntensity = profile.audioBrandTuningIntensity
        )
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            IosLargeHeader(
                title = "EQ Pro",
                subtitle = if (activeBrandTuning.id != "none") {
                    "Đang cộng hưởng hãng ${activeBrandTuning.brandName} (${(profile.audioBrandTuningIntensity * 100f).roundToInt()}%)"
                } else {
                    "Nét liền: Tổng hợp • Nét đứt: Tay kéo của bạn"
                }
            )
        }

        item {
            IosGroupedCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    EqCurveCanvas(
                        effectiveBandsDb = effectiveBands,
                        userBandsDb = profile.userBandGainsDb,
                        isActive = settings.isMasterEnabled
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IosActionButton(
                            label = "Về 0 dB",
                            isPrimary = false,
                            onClick = onResetFlat
                        )
                        IosActionButton(
                            label = "Lưu",
                            isPrimary = false,
                            onClick = { showSaveDialog = true }
                        )
                        IosActionButton(
                            label = "Chia sẻ",
                            isPrimary = true,
                            onClick = { showShareDialog = true }
                        )
                    }

                    feedbackMessage?.let { msg ->
                        Text(text = msg, fontSize = 12.sp, color = c.green, fontWeight = FontWeight.SemiBold)
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        val fitsAll = maxWidth >= 310.dp
                        if (fitsAll) {
                            val itemW = maxWidth / EQ_BAND_COUNT
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                for (idx in 0 until EQ_BAND_COUNT) {
                                    val gain = profile.userBandGainsDb.getOrElse(idx) { 0f }
                                    VerticalEqBandFader(
                                        freqLabel = EQ_BAND_LABELS[idx],
                                        gainDb = gain,
                                        faderWidth = itemW,
                                        onGainChange = { nextGain -> onBandChange(idx, nextGain) }
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (idx in 0 until EQ_BAND_COUNT) {
                                    val gain = profile.userBandGainsDb.getOrElse(idx) { 0f }
                                    VerticalEqBandFader(
                                        freqLabel = EQ_BAND_LABELS[idx],
                                        gainDb = gain,
                                        faderWidth = 34.dp,
                                        onGainChange = { nextGain -> onBandChange(idx, nextGain) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // L/R Balance Card
        item {
            val balPct = (profile.channelBalance * 100f).roundToInt()
            val balSummary = when {
                balPct < -2 -> "L ${-balPct}%"
                balPct > 2 -> "R $balPct%"
                else -> "Cân giữa"
            }
            IosSectionHeader("Cân Bằng Âm Thanh", trailingText = balSummary)
        }

        item {
            IosGroupedCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Loa Trái / Phải",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        val balPct = (profile.channelBalance * 100f).roundToInt()
                        val balText = when {
                            balPct < -2 -> "Trái ${-balPct}%"
                            balPct > 2 -> "Phải $balPct%"
                            else -> "Giữa (0%)"
                        }
                        Text(
                            text = balText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                            style = tabular,
                            modifier = Modifier.iosPressable(hapticOnClick = true) { onBalanceChange(0f) }
                        )
                    }
                    IosThinSlider(
                        value = profile.channelBalance.coerceIn(-1f, 1f),
                        onValueChange = onBalanceChange,
                        valueRange = -1f..1f
                    )
                }
            }
        }

        // Saved Custom Presets
        item {
            IosSectionHeader(
                title = "Preset Đã Lưu",
                trailingText = "${settings.customPresets.size} preset"
            )
        }

        if (settings.customPresets.isEmpty()) {
            item {
                IosGroupedCard {
                    Text(
                        text = "Chưa có preset cá nhân. Kéo 10 thanh EQ theo ý thích rồi bấm \"Lưu Preset\" hoặc nhập mã EQB1 từ bạn bè.",
                        fontSize = 13.sp,
                        color = c.textSecondary
                    )
                }
            }
        } else {
            items(settings.customPresets, key = { it.id }) { preset ->
                IosGroupedCard(
                    modifier = Modifier.iosPressable(hapticOnClick = true) {
                        onApplyPreset(preset)
                        feedbackMessage = "Đã áp dụng preset \"${preset.name}\""
                    },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.name,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pre-amp ${EqCurveCalculator.formatDb(preset.settings.preAmpDb)} • Bass ${(preset.settings.bassBoostStrength / 10f).roundToInt()}%",
                                fontSize = 12.sp,
                                color = c.textSecondary,
                                style = tabular
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .iosPressable(hapticOnClick = true) { onDeletePreset(preset.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Xóa",
                                tint = c.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Lưu Preset Mới", color = c.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    placeholder = { Text("Ví dụ: Nghe nhạc EDM xe hơi") },
                    singleLine = true
                )
            },
            confirmButton = {
                IosActionButton(
                    label = "Lưu",
                    isPrimary = true,
                    onClick = {
                        onSavePreset(presetName)
                        feedbackMessage = "Đã lưu preset mới!"
                        showSaveDialog = false
                    }
                )
            },
            dismissButton = {
                Text(
                    text = "Hủy",
                    fontSize = 14.sp,
                    color = c.textSecondary,
                    modifier = Modifier
                        .iosPressable { showSaveDialog = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        )
    }

    if (showShareDialog) {
        val clipboard = LocalClipboardManager.current
        var shareName by remember { mutableStateOf("Preset của tôi") }
        var importCode by remember { mutableStateOf("") }
        var importError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Chia Sẻ / Nhập Mã Preset", color = c.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("1. Xuất mã gửi qua Zalo/Messenger:", fontSize = 12.sp, color = c.accent, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = shareName,
                        onValueChange = { shareName = it },
                        label = { Text("Tên preset") },
                        singleLine = true
                    )
                    IosActionButton(
                        label = "Sao Chép Mã Preset",
                        isPrimary = true,
                        onClick = {
                            val code = onExportShareCode(shareName)
                            clipboard.setText(AnnotatedString(code))
                            feedbackMessage = "Đã sao chép mã Preset vào Clipboard!"
                            showShareDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("2. Hoặc dán mã EQB1:... nhận từ bạn bè:", fontSize = 12.sp, color = c.textSecondary, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = importCode,
                        onValueChange = {
                            importCode = it
                            importError = null
                        },
                        placeholder = { Text("EQB1:...") },
                        maxLines = 3
                    )
                    importError?.let {
                        Text(it, fontSize = 11.sp, color = c.red)
                    }
                }
            },
            confirmButton = {
                IosActionButton(
                    label = "Nhập Mã",
                    isPrimary = true,
                    onClick = {
                        if (onImportShareCode(importCode)) {
                            feedbackMessage = "Đã nhập & áp dụng preset từ mã chia sẻ!"
                            showShareDialog = false
                        } else {
                            importError = "Mã preset không hợp lệ. Hãy kiểm tra lại chuỗi EQB1:..."
                        }
                    }
                )
            },
            dismissButton = {
                Text(
                    text = "Đóng",
                    fontSize = 14.sp,
                    color = c.textSecondary,
                    modifier = Modifier
                        .iosPressable { showShareDialog = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        )
    }
}

@Composable
private fun VerticalEqBandFader(
    freqLabel: String,
    gainDb: Float,
    faderWidth: Dp = 36.dp,
    onGainChange: (Float) -> Unit
) {
    val c = EqTheme.colors
    val haptic = LocalHapticFeedback.current
    val tabular = remember { TextStyle(fontFeatureSettings = "tnum") }

    val roundedDb = (gainDb * 2f).roundToInt() / 2f
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var currentGain by remember(gainDb) { mutableFloatStateOf(gainDb) }
    var isDragging by remember { mutableStateOf(false) }

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.15f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "faderThumbScale"
    )

    Column(
        modifier = Modifier.width(faderWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val displayGain = if (abs(roundedDb) < 0.05f) "0" else {
            val whole = roundedDb.toInt()
            if (roundedDb > 0f) "+$whole" else "$whole"
        }
        Text(
            text = displayGain,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (abs(roundedDb) >= 0.25f) c.accent else c.textSecondary,
            style = tabular
        )

        Box(
            modifier = Modifier
                .width(34.dp)
                .height(180.dp)
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { isDragging = true },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val padPx = 11.dp.toPx()
                            val usable = (trackHeightPx - padPx * 2f).coerceAtLeast(1f)
                            val span = MAX_BAND_GAIN_DB - MIN_BAND_GAIN_DB
                            val prev = currentGain
                            val deltaDb = (-dragAmount / usable) * span
                            currentGain = (currentGain + deltaDb).coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
                            val snapped = (currentGain * 2f).roundToInt() / 2f
                            if ((prev < 0f && snapped >= 0f) || (prev > 0f && snapped <= 0f)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onGainChange(snapped)
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 11.dp.toPx()
                val cx = size.width / 2f
                val topY = pad
                val bottomY = (size.height - pad).coerceAtLeast(topY + 1f)
                val usableH = bottomY - topY
                val midY = topY + usableH * 0.5f
                val trackStroke = 4.dp.toPx()

                // Inactive thin track
                drawLine(
                    color = if (c.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f),
                    start = Offset(cx, topY),
                    end = Offset(cx, bottomY),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round
                )

                // Center 0dB tick
                drawLine(
                    color = c.textTertiary.copy(alpha = 0.6f),
                    start = Offset(cx - 5.dp.toPx(), midY),
                    end = Offset(cx + 5.dp.toPx(), midY),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val fractionFromBottom = ((gainDb - MIN_BAND_GAIN_DB) / (MAX_BAND_GAIN_DB - MIN_BAND_GAIN_DB)).coerceIn(0f, 1f)
                val thumbY = bottomY - usableH * fractionFromBottom

                // Active glow from 0dB center line
                if (abs(thumbY - midY) > 1f) {
                    drawLine(
                        color = c.accent.copy(alpha = 0.28f),
                        start = Offset(cx, midY),
                        end = Offset(cx, thumbY),
                        strokeWidth = 9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = c.accent,
                        start = Offset(cx, midY),
                        end = Offset(cx, thumbY),
                        strokeWidth = trackStroke,
                        cap = StrokeCap.Round
                    )
                }

                // Pure white circular thumb
                val r = 9.5.dp.toPx() * thumbScale
                drawCircle(
                    color = Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.18f),
                    radius = r + 1.dp.toPx(),
                    center = Offset(cx, thumbY + 1.dp.toPx())
                )
                drawCircle(
                    color = Color.White,
                    radius = r,
                    center = Offset(cx, thumbY)
                )
            }
        }

        Text(
            text = freqLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = c.textSecondary,
            style = tabular
        )
    }
}
