package com.congdu28.eqbooster.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.AppSettings
import com.congdu28.eqbooster.model.AudioBrandTuning
import com.congdu28.eqbooster.model.AudioBrandTuningsCatalog
import com.congdu28.eqbooster.model.BoostMode
import com.congdu28.eqbooster.model.BoostModesCatalog
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.EqCurveCalculator
import com.congdu28.eqbooster.model.HardwareAudioInfo
import com.congdu28.eqbooster.model.ServiceRuntimeState
import com.congdu28.eqbooster.ui.components.EqCurveCanvas
import com.congdu28.eqbooster.ui.theme.EqColors
import kotlin.math.roundToInt

@Composable
fun BoostDashboardScreen(
    settings: AppSettings,
    runtimeState: ServiceRuntimeState,
    hardwareInfo: HardwareAudioInfo,
    detectedDevice: DetectedDeviceInfo,
    activeDeviceProfile: DeviceProfile,
    boostModes: List<BoostMode>,
    audioBrandTunings: List<AudioBrandTuning>,
    onToggleMaster: (Boolean) -> Unit,
    onBypassChanged: (Boolean) -> Unit,
    onSelectBoostMode: (String) -> Unit,
    onSelectBrandTuning: (String) -> Unit,
    onBrandTuningIntensityChange: (Float) -> Unit,
    onPreAmpChange: (Float) -> Unit,
    onBassChange: (Int) -> Unit,
    onLoudnessChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onLimiterToggle: (Boolean) -> Unit,
    onOpenDeviceTab: () -> Unit
) {
    val profile = settings.currentProfile()
    val activeBoostMode = BoostModesCatalog.findById(profile.boostModeId)
    val activeBrandTuning = AudioBrandTuningsCatalog.findById(profile.audioBrandTuningId)
    val previewBands = remember(activeDeviceProfile, activeBoostMode, activeBrandTuning, profile) {
        EqCurveCalculator.computeEffectiveBands(
            deviceCurve = activeDeviceProfile.correctionCurve,
            boostOffsets = activeBoostMode.bandOffsetsDb,
            userBands = profile.userBandGainsDb,
            bassStrength = profile.bassBoostStrength,
            brandTuningOffsets = activeBrandTuning.bandOffsetsDb,
            brandTuningIntensity = profile.audioBrandTuningIntensity
        )
    }
    var holdingCompare by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(EqColors.Obsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master Hero Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (settings.isMasterEnabled && !holdingCompare) EqColors.CyanAccent.copy(alpha = 0.45f)
                    else EqColors.CardBorder
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EQ Booster",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = EqColors.TextPrimary
                            )
                            Text(
                                text = runtimeState.statusMessage,
                                fontSize = 12.sp,
                                color = if (holdingCompare) EqColors.AmberWarn
                                else if (settings.isMasterEnabled) EqColors.CyanAccent
                                else EqColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = settings.isMasterEnabled,
                            onCheckedChange = onToggleMaster,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EqColors.Obsidian,
                                checkedTrackColor = EqColors.CyanAccent,
                                uncheckedThumbColor = EqColors.TextSecondary,
                                uncheckedTrackColor = EqColors.Obsidian
                            )
                        )
                    }

                    // Status Pills Row (Output + Engine)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusChip(
                            label = "${runtimeState.activeOutputRoute.label}: ${runtimeState.outputDeviceName}",
                            color = EqColors.CyanAccent,
                            modifier = Modifier.weight(1f)
                        )
                        StatusChip(
                            label = runtimeState.activeEngineLabel,
                            color = if (runtimeState.isServiceRunning) EqColors.EmeraldSafe else EqColors.TextSecondary
                        )
                    }

                    // Chipset & Hardware DAC Pill
                    val dacRateKhz = hardwareInfo.outputCaps.maxSampleRateHz / 1000
                    val chipBadge = "${hardwareInfo.socName} • ${dacRateKhz}kHz / ${hardwareInfo.outputCaps.bitDepthLabel}" +
                        if (hardwareInfo.outputCaps.isHiResCapable) " • Hi-Res" else ""
                    StatusChip(
                        label = "Phần cứng DSP: $chipBadge",
                        color = if (hardwareInfo.outputCaps.isHiResCapable) EqColors.CoralAccent else Color(0xFF38BDF8),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Detected Phone / Active Acoustic Profile Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EqColors.Obsidian)
                            .border(1.dp, EqColors.CardBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenDeviceTab)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Cấu hình máy: ${activeDeviceProfile.brandName} • ${activeDeviceProfile.modelName}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = EqColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Máy đang dùng: ${detectedDevice.displayName} (Chạm để đổi)",
                                fontSize = 11.sp,
                                color = EqColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Đổi",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = EqColors.CyanAccent,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    EqCurveCanvas(
                        effectiveBandsDb = previewBands,
                        isActive = settings.isMasterEnabled && !holdingCompare
                    )

                    // Hold to A/B Compare Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (holdingCompare) EqColors.AmberWarn.copy(alpha = 0.22f)
                                else EqColors.SurfaceDark
                            )
                            .border(
                                1.dp,
                                if (holdingCompare) EqColors.AmberWarn else EqColors.CardBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .pointerInput(settings.isMasterEnabled) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    holdingCompare = true
                                    onBypassChanged(true)
                                    waitForUpOrCancellation()
                                    holdingCompare = false
                                    onBypassChanged(false)
                                }
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (holdingCompare) {
                                "ĐANG NGHE ÂM GỐC (Thả tay để bật lại Boost)"
                            } else {
                                "Nhấn giữ để nghe Âm Gốc (So sánh A/B)"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (holdingCompare) EqColors.AmberWarn else EqColors.TextPrimary
                        )
                    }
                }
            }
        }

        // Famous Audio Brand Tunings Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    1.dp,
                    if (activeBrandTuning.id != "none") EqColors.CoralAccent.copy(alpha = 0.5f) else EqColors.CardBorder
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tuning Hãng Âm Thanh Nổi Tiếng",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = EqColors.TextPrimary
                        )
                        Text(
                            text = activeBrandTuning.brandName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (activeBrandTuning.id != "none") EqColors.CoralAccent else EqColors.TextSecondary
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(audioBrandTunings, key = { it.id }) { tuning ->
                            val selected = tuning.id == profile.audioBrandTuningId
                            Card(
                                modifier = Modifier
                                    .width(142.dp)
                                    .clickable { onSelectBrandTuning(tuning.id) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) EqColors.CoralAccent.copy(alpha = 0.16f)
                                    else EqColors.Obsidian
                                ),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) EqColors.CoralAccent else EqColors.CardBorder
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = tuning.brandName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) EqColors.CoralAccent else EqColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tuning.signatureTitle,
                                        fontSize = 10.sp,
                                        color = EqColors.TextSecondary,
                                        maxLines = 2,
                                        minLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (activeBrandTuning.id != "none") {
                        Text(
                            text = activeBrandTuning.description,
                            fontSize = 11.sp,
                            color = EqColors.TextSecondary
                        )
                        BoostSliderRow(
                            label = "Độ đậm chất âm ${activeBrandTuning.brandName}",
                            valueText = "${(profile.audioBrandTuningIntensity * 100f).roundToInt()}%",
                            value = profile.audioBrandTuningIntensity,
                            valueRange = 0f..1f,
                            accent = EqColors.CoralAccent,
                            onValueChange = onBrandTuningIntensityChange
                        )
                    }
                }
            }
        }

        // Boost Sliders & Limiter Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, EqColors.CardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Bộ Khuếch Đại & Bảo Vệ Loa",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = EqColors.TextPrimary
                    )

                    BoostSliderRow(
                        label = "Tăng Âm Tổng (Pre-Amp)",
                        valueText = EqCurveCalculator.formatDb(profile.preAmpDb),
                        value = profile.preAmpDb,
                        valueRange = -6f..12f,
                        accent = EqColors.CyanAccent,
                        onValueChange = onPreAmpChange
                    )

                    BoostSliderRow(
                        label = "Kích Âm Lượng Sạch (Loudness)",
                        valueText = "${(profile.loudnessBoostMb / 10f).roundToInt()}%",
                        value = profile.loudnessBoostMb.toFloat(),
                        valueRange = 0f..1000f,
                        accent = EqColors.CoralAccent,
                        onValueChange = { onLoudnessChange(it.roundToInt()) }
                    )

                    BoostSliderRow(
                        label = "Tăng Lực Bass",
                        valueText = "${(profile.bassBoostStrength / 10f).roundToInt()}%",
                        value = profile.bassBoostStrength.toFloat(),
                        valueRange = 0f..1000f,
                        accent = EqColors.CyanAccent,
                        onValueChange = { onBassChange(it.roundToInt()) }
                    )

                    BoostSliderRow(
                        label = "Không Gian Vòm 3D",
                        valueText = "${(profile.virtualizerStrength / 10f).roundToInt()}%",
                        value = profile.virtualizerStrength.toFloat(),
                        valueRange = 0f..1000f,
                        accent = Color(0xFF38BDF8),
                        onValueChange = { onVirtualizerChange(it.roundToInt()) }
                    )

                    // Limiter Guard
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(EqColors.Obsidian)
                            .border(
                                1.dp,
                                if (profile.limiterEnabled) EqColors.EmeraldSafe.copy(alpha = 0.5f)
                                else EqColors.AmberWarn.copy(alpha = 0.6f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = if (profile.limiterEnabled) {
                                    "Limiter Chống Rè Loa: ĐANG BẬT"
                                } else {
                                    "Cảnh báo: Đã tắt Limiter bảo vệ loa"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (profile.limiterEnabled) EqColors.EmeraldSafe else EqColors.AmberWarn
                            )
                            Text(
                                text = "Chặn đỉnh âm lượng gây vỡ tiếng, bảo vệ màng loa khi kích to.",
                                fontSize = 11.sp,
                                color = EqColors.TextSecondary
                            )
                        }
                        Switch(
                            checked = profile.limiterEnabled,
                            onCheckedChange = onLimiterToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EqColors.Obsidian,
                                checkedTrackColor = EqColors.EmeraldSafe
                            )
                        )
                    }
                }
            }
        }

        // 10 Quick Boost Modes Grid
        item {
            Text(
                text = "Chế Độ Boost Nhanh (${boostModes.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = EqColors.TextPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        val rows = boostModes.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (mode in pair) {
                    val selected = mode.id == profile.boostModeId
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectBoostMode(mode.id) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) EqColors.CyanDim.copy(alpha = 0.45f) else EqColors.CardDark
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) EqColors.CyanAccent else EqColors.CardBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) EqColors.CyanAccent else EqColors.TextSecondary.copy(alpha = 0.4f))
                                )
                                Text(
                                    text = mode.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) EqColors.CyanAccent else EqColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = mode.subtitle,
                                fontSize = 11.sp,
                                color = EqColors.TextSecondary,
                                minLines = 2,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun StatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BoostSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, fontSize = 13.sp, color = EqColors.TextPrimary)
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = EqColors.Obsidian
            )
        )
    }
}
