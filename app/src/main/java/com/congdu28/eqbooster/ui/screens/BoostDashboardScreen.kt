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
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosHairlineDivider
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.IosStatusPill
import com.congdu28.eqbooster.ui.theme.EqTheme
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
    val c = EqTheme.colors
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
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Apple iOS Large Header + Master Power Switch
        item {
            IosLargeHeader(
                title = "EQ Booster",
                subtitle = if (holdingCompare) "Đang nghe âm gốc (A/B)" else runtimeState.statusMessage,
                trailing = {
                    Switch(
                        checked = settings.isMasterEnabled,
                        onCheckedChange = onToggleMaster,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = c.green,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = c.surfaceElevated,
                            uncheckedBorderColor = c.separator
                        )
                    )
                }
            )
        }

        // Update Available Banner (when new release exists)
        if (updateState is UpdateState.Available ||
            updateState is UpdateState.Downloading ||
            updateState is UpdateState.ReadyToInstall
        ) {
            item {
                val bannerText = when (updateState) {
                    is UpdateState.Available -> "Có bản cập nhật mới v${updateState.info.versionName} • Chạm để tải & cài"
                    is UpdateState.Downloading -> "Đang tải bản cập nhật v${updateState.info.versionName} (${(updateState.progressFraction * 100).toInt()}%)"
                    is UpdateState.ReadyToInstall -> "Đã tải xong v${updateState.info.versionName} • Chạm để cài đặt ngay"
                    else -> ""
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(c.accentSoft)
                        .border(0.8.dp, c.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenUpdateDialog)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bannerText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accent,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Cập nhật",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.accent,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // Hero Acoustic Card
        item {
            IosGroupedCard(
                highlightBorderColor = if (settings.isMasterEnabled && !holdingCompare) c.accent.copy(alpha = 0.35f) else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IosStatusPill(
                            label = "${runtimeState.activeOutputRoute.label} • ${runtimeState.outputDeviceName}",
                            tint = c.accent,
                            modifier = Modifier.weight(1f)
                        )
                        IosStatusPill(
                            label = runtimeState.activeEngineLabel,
                            tint = if (runtimeState.isServiceRunning) c.green else c.textSecondary
                        )
                    }

                    val dacRateKhz = hardwareInfo.outputCaps.maxSampleRateHz / 1000
                    Text(
                        text = "DSP: ${hardwareInfo.socName} • ${dacRateKhz}kHz/${hardwareInfo.outputCaps.bitDepthLabel}" +
                            if (hardwareInfo.outputCaps.isHiResCapable) " • Hi-Res" else "",
                        fontSize = 12.sp,
                        color = c.textSecondary,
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.background)
                            .clickable(onClick = onOpenDeviceTab)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activeDeviceProfile.brandName} • ${activeDeviceProfile.modelName}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Thiết bị: ${detectedDevice.displayName}",
                                fontSize = 11.sp,
                                color = c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Thay đổi ›",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent
                        )
                    }

                    // A/B Compare Tactile Pill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (holdingCompare) c.orange.copy(alpha = 0.16f) else c.surfaceElevated)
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
                            .padding(vertical = 11.dp),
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
                            color = if (holdingCompare) c.orange else c.textPrimary
                        )
                    }
                }
            }
        }

        // Famous Audio Brand Tunings
        item {
            IosSectionHeader("Tuning Hãng Âm Thanh Nổi Tiếng")
        }

        item {
            IosGroupedCard(
                highlightBorderColor = if (activeBrandTuning.id != "none") c.orange.copy(alpha = 0.45f) else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chất âm đặc trưng",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary
                        )
                        Text(
                            text = activeBrandTuning.brandName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (activeBrandTuning.id != "none") c.orange else c.textSecondary
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(audioBrandTunings, key = { it.id }) { tuning ->
                            val selected = tuning.id == profile.audioBrandTuningId
                            Card(
                                modifier = Modifier
                                    .width(138.dp)
                                    .clickable { onSelectBrandTuning(tuning.id) },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selected) c.orange.copy(alpha = 0.14f) else c.background
                                ),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.2.dp else 0.5.dp,
                                    color = if (selected) c.orange else c.separator.copy(alpha = 0.7f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = tuning.brandName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) c.orange else c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tuning.signatureTitle,
                                        fontSize = 11.sp,
                                        color = c.textSecondary,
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
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                        IosSliderRow(
                            label = "Độ đậm chất âm ${activeBrandTuning.brandName}",
                            valueText = "${(profile.audioBrandTuningIntensity * 100f).roundToInt()}%",
                            value = profile.audioBrandTuningIntensity,
                            valueRange = 0f..1f,
                            accent = c.orange,
                            onValueChange = onBrandTuningIntensityChange
                        )
                    }
                }
            }
        }

        // Quick Boost Modes
        item {
            IosSectionHeader("Chế Độ Boost Nhanh (${boostModes.size})")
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
                            containerColor = if (selected) c.accentSoft else c.surface
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = if (selected) 1.2.dp else 0.5.dp,
                            color = if (selected) c.accent else c.separator.copy(alpha = 0.6f)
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
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) c.accent else c.textTertiary)
                                )
                                Text(
                                    text = mode.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) c.accent else c.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = mode.subtitle,
                                fontSize = 11.sp,
                                color = c.textSecondary,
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

        // Amplifier & Speaker Protection Grouped Card
        item {
            IosSectionHeader("Khuếch Đại & Bảo Vệ Loa")
        }

        item {
            IosGroupedCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                IosSliderRow(
                    label = "Tăng Âm Tổng (Pre-Amp)",
                    valueText = EqCurveCalculator.formatDb(profile.preAmpDb),
                    value = profile.preAmpDb,
                    valueRange = -6f..12f,
                    accent = c.accent,
                    onValueChange = onPreAmpChange
                )
                IosHairlineDivider()
                IosSliderRow(
                    label = "Kích Âm Sạch (Loudness)",
                    valueText = "${(profile.loudnessBoostMb / 10f).roundToInt()}%",
                    value = profile.loudnessBoostMb.toFloat(),
                    valueRange = 0f..1000f,
                    accent = c.orange,
                    onValueChange = { onLoudnessChange(it.roundToInt()) }
                )
                IosHairlineDivider()
                IosSliderRow(
                    label = "Tăng Lực Bass",
                    valueText = "${(profile.bassBoostStrength / 10f).roundToInt()}%",
                    value = profile.bassBoostStrength.toFloat(),
                    valueRange = 0f..1000f,
                    accent = c.accent,
                    onValueChange = { onBassChange(it.roundToInt()) }
                )
                IosHairlineDivider()
                IosSliderRow(
                    label = "Không Gian Vòm 3D",
                    valueText = "${(profile.virtualizerStrength / 10f).roundToInt()}%",
                    value = profile.virtualizerStrength.toFloat(),
                    valueRange = 0f..1000f,
                    accent = c.purple,
                    onValueChange = { onVirtualizerChange(it.roundToInt()) }
                )
                IosHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = if (profile.limiterEnabled) "Limiter Bảo Vệ Loa" else "Đã tắt Limiter bảo vệ loa",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (profile.limiterEnabled) c.green else c.orange
                        )
                        Text(
                            text = "Chặn đỉnh âm lượng gây rè & bảo vệ màng loa",
                            fontSize = 12.sp,
                            color = c.textSecondary
                        )
                    }
                    Switch(
                        checked = profile.limiterEnabled,
                        onCheckedChange = onLimiterToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = c.green,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = c.surfaceElevated
                        )
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun IosSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    val c = EqTheme.colors
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, fontSize = 14.sp, color = c.textPrimary)
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = c.surfaceElevated
            )
        )
    }
}
