package com.congdu28.eqbooster.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.theme.EqTheme
import kotlin.math.roundToInt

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
    val profile = settings.currentProfile()
    val activeBoostMode = BoostModesCatalog.findById(profile.boostModeId)
    val activeBrandTuning = AudioBrandTuningsCatalog.findById(profile.audioBrandTuningId)
    val effectiveBands = remember(activeDeviceProfile, activeBoostMode, activeBrandTuning, profile) {
        EqCurveCalculator.computeEffectiveBands(
            deviceCurve = activeDeviceProfile.correctionCurve,
            boostOffsets = activeBoostMode.bandOffsetsDb,
            userBands = profile.userBandGainsDb,
            bassStrength = profile.bassBoostStrength,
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EqCurveCanvas(
                        effectiveBandsDb = effectiveBands,
                        userBandsDb = profile.userBandGainsDb,
                        isActive = settings.isMasterEnabled
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onResetFlat,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(0.8.dp, c.separator),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = c.textPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Về 0 dB", fontSize = 12.sp, color = c.textPrimary)
                        }
                        OutlinedButton(
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(0.8.dp, c.accent.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp), tint = c.accent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lưu", fontSize = 12.sp, color = c.accent)
                        }
                        Button(
                            onClick = { showShareDialog = true },
                            modifier = Modifier.weight(1.1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = c.accent,
                                contentColor = c.onAccent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chia sẻ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    feedbackMessage?.let { msg ->
                        Text(text = msg, fontSize = 12.sp, color = c.green, fontWeight = FontWeight.Medium)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (idx in 0 until EQ_BAND_COUNT) {
                            val gain = profile.userBandGainsDb.getOrElse(idx) { 0f }
                            VerticalEqBandFader(
                                freqLabel = EQ_BAND_LABELS[idx],
                                gainDb = gain,
                                onGainChange = { nextGain -> onBandChange(idx, nextGain) }
                            )
                        }
                    }
                }
            }
        }

        // L/R Balance Card
        item {
            IosSectionHeader("Cân Bằng Âm Thanh")
        }

        item {
            IosGroupedCard {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Loa Trái / Phải",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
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
                            modifier = Modifier.clickable { onBalanceChange(0f) }
                        )
                    }
                    Slider(
                        value = profile.channelBalance.coerceIn(-1f, 1f),
                        onValueChange = onBalanceChange,
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = c.accent,
                            inactiveTrackColor = c.surfaceElevated
                        )
                    )
                }
            }
        }

        // Saved Custom Presets
        item {
            IosSectionHeader("Preset Đã Lưu (${settings.customPresets.size})")
        }

        if (settings.customPresets.isEmpty()) {
            item {
                IosGroupedCard {
                    Text(
                        text = "Chưa có preset cá nhân. Kéo 10 thanh EQ theo ý thích rồi bấm \"Lưu\" hoặc nhập mã EQB1 từ bạn bè.",
                        fontSize = 13.sp,
                        color = c.textSecondary
                    )
                }
            }
        } else {
            items(settings.customPresets, key = { it.id }) { preset ->
                IosGroupedCard(
                    modifier = Modifier.clickable {
                        onApplyPreset(preset)
                        feedbackMessage = "Đã áp dụng preset \"${preset.name}\""
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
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
                                color = c.textSecondary
                            )
                        }
                        IconButton(onClick = { onDeletePreset(preset.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Xóa", tint = c.textSecondary)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    if (showSaveDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = c.surface,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Lưu Preset Mới", color = c.textPrimary) },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    placeholder = { Text("Ví dụ: Nghe nhạc EDM xe hơi") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePreset(presetName)
                        feedbackMessage = "Đã lưu preset mới!"
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Hủy", color = c.textSecondary) }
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
            shape = RoundedCornerShape(20.dp),
            title = { Text("Chia Sẻ / Nhập Mã Preset", color = c.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("1. Xuất mã gửi qua Zalo/Messenger:", fontSize = 12.sp, color = c.accent, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = shareName,
                        onValueChange = { shareName = it },
                        label = { Text("Tên preset") },
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val code = onExportShareCode(shareName)
                            clipboard.setText(AnnotatedString(code))
                            feedbackMessage = "Đã sao chép mã Preset vào Clipboard!"
                            showShareDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Sao Chép Mã Preset") }

                    Text("2. Hoặc dán mã EQB1:... nhận từ bạn bè:", fontSize = 12.sp, color = c.orange, fontWeight = FontWeight.SemiBold)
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
                Button(
                    onClick = {
                        if (onImportShareCode(importCode)) {
                            feedbackMessage = "Đã nhập & áp dụng preset từ mã chia sẻ!"
                            showShareDialog = false
                        } else {
                            importError = "Mã preset không hợp lệ. Hãy kiểm tra lại chuỗi EQB1:..."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)
                ) { Text("Nhập Mã") }
            },
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) { Text("Đóng", color = c.textSecondary) }
            }
        )
    }
}

@Composable
private fun VerticalEqBandFader(
    freqLabel: String,
    gainDb: Float,
    onGainChange: (Float) -> Unit
) {
    val c = EqTheme.colors
    val roundedDb = (gainDb * 2f).roundToInt() / 2f
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var currentGain by remember(gainDb) { mutableFloatStateOf(gainDb) }

    Column(
        modifier = Modifier.width(42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (roundedDb > 0f) "+${roundedDb.toInt()}" else "${roundedDb.toInt()}",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = when {
                roundedDb > 0.2f -> c.accent
                roundedDb < -0.2f -> c.orange
                else -> c.textSecondary
            }
        )

        Box(
            modifier = Modifier
                .width(34.dp)
                .height(176.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.canvasBackground)
                .border(0.8.dp, c.separator.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val span = MAX_BAND_GAIN_DB - MIN_BAND_GAIN_DB
                            val deltaDb = (-dragAmount / trackHeightPx) * span
                            currentGain = (currentGain + deltaDb).coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
                            onGainChange((currentGain * 2f).roundToInt() / 2f)
                        }
                    )
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            val fraction = ((gainDb - MIN_BAND_GAIN_DB) / (MAX_BAND_GAIN_DB - MIN_BAND_GAIN_DB)).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction)
                    .background(
                        if (gainDb >= 0f) c.accent.copy(alpha = 0.24f)
                        else c.orange.copy(alpha = 0.22f)
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(c.separator)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = ((1f - fraction) * 154f).dp)
                    .size(width = 24.dp, height = 10.dp)
                    .clip(CircleShape)
                    .background(if (gainDb >= 0f) c.accent else c.orange)
            )
        }

        Text(
            text = freqLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = c.textSecondary
        )
    }
}
