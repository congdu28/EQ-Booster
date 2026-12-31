package com.congdu28.eqbooster.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.congdu28.eqbooster.model.OutputRoute
import com.congdu28.eqbooster.model.SpeakerType
import com.congdu28.eqbooster.ui.components.EqCurveCanvas
import com.congdu28.eqbooster.ui.components.IosActionButton
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosHairlineDivider
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.IosThinSlider
import com.congdu28.eqbooster.ui.components.IosToggleSwitch
import com.congdu28.eqbooster.ui.components.LockGlyphIcon
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqProScreen(
    settings: AppSettings,
    activeDeviceProfile: DeviceProfile,
    activeOutputRoute: OutputRoute = OutputRoute.SPEAKER,
    hasSmartPaHardware: Boolean = false,
    onToggleMaster: (Boolean) -> Unit,
    onManualEqToggle: (Boolean) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onResetFlat: () -> Unit,
    onRestoreBands: (List<Float>) -> Unit,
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
    val effectiveUserBands = remember(profile.manualEqEnabled, profile.userBandGainsDb) {
        if (profile.manualEqEnabled) profile.userBandGainsDb else List(EQ_BAND_COUNT) { 0f }
    }
    val effectiveBands = remember(
        activeDeviceProfile,
        activeBoostMode,
        activeBrandTuning,
        profile,
        effectiveUserBands,
        activeOutputRoute,
        hasSmartPaHardware
    ) {
        val speakerProtection = EqCurveCalculator.resolveSpeakerProtectionLevel(
            isSpeakerRoute = activeOutputRoute == OutputRoute.SPEAKER,
            limiterEnabled = profile.limiterEnabled,
            speakerType = activeDeviceProfile.speakerType,
            hasSmartPaHardware = hasSmartPaHardware
        )
        val duplicateSignature = activeDeviceProfile.speakerType == SpeakerType.SIGNATURE && activeBrandTuning.id != "none"
        EqCurveCalculator.computeEffectiveBands(
            deviceCurve = activeDeviceProfile.correctionCurve,
            boostOffsets = activeBoostMode.bandOffsetsDb,
            userBands = effectiveUserBands,
            bassStrength = profile.bassBoostStrength,
            trebleStrength = profile.trebleBoostStrength,
            brandTuningOffsets = activeBrandTuning.bandOffsetsDb,
            brandTuningIntensity = profile.audioBrandTuningIntensity,
            speakerProtectionLevel = speakerProtection,
            dampDuplicateSignature = duplicateSignature,
            softHeadroomGuard = profile.limiterEnabled
        )
    }
    val hasAnyBandAdjustment = remember(profile.userBandGainsDb) {
        profile.userBandGainsDb.any { abs(it) >= 0.25f }
    }

    var showSaveDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var undoBandsSnapshot by remember { mutableStateOf<List<Float>?>(null) }
    var isEditingBands by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(profile.manualEqEnabled) {
        if (!profile.manualEqEnabled) {
            isEditingBands = false
        }
    }

    val canEditBands = profile.manualEqEnabled && isEditingBands
    val stableBandChange = remember(onBandChange) {
        { idx: Int, nextGain: Float ->
            undoBandsSnapshot = null
            onBandChange(idx, nextGain)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "eqpro_header") {
            IosLargeHeader(
                title = "EQ Pro",
                subtitle = when {
                    !settings.isMasterEnabled -> "EQ tổng đang tạm tắt"
                    !profile.manualEqEnabled -> "Thanh kéo 10-Band đang tạm tắt"
                    activeBrandTuning.id != "none" -> "Cộng hưởng ${activeBrandTuning.brandName} (${(profile.audioBrandTuningIntensity * 100f).roundToInt()}%)"
                    else -> "Tinh chỉnh 10 dải tần chuyên sâu"
                },
                trailing = {
                    IosToggleSwitch(
                        checked = settings.isMasterEnabled,
                        onCheckedChange = onToggleMaster
                    )
                }
            )
        }

        // Single-Layer 10-Band Card: Graph sits directly above the 10 faders
        item(key = "eqpro_main_card") {
            IosGroupedCard(
                highlightBorderColor = if (settings.isMasterEnabled && profile.manualEqEnabled) c.accent.copy(alpha = 0.25f) else null,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Hiệu ứng EQ Pro 10-Band",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (profile.manualEqEnabled) c.textPrimary else c.textSecondary
                            )
                            Text(
                                text = if (profile.manualEqEnabled) {
                                    "Đang bật • Cộng thêm vào cấu hình loa"
                                } else {
                                    "Đang tạm tắt • Giữ vị trí thanh kéo"
                                },
                                fontSize = 12.sp,
                                color = c.textSecondary
                            )
                        }
                        IosToggleSwitch(
                            checked = profile.manualEqEnabled,
                            onCheckedChange = { next ->
                                onManualEqToggle(next)
                                if (!next) isEditingBands = false
                                undoBandsSnapshot = null
                                feedbackMessage = null
                            }
                        )
                    }

                    IosHairlineDivider()

                    // Direct floating graph (zero nested frame)
                    EqCurveCanvas(
                        effectiveBandsDb = effectiveBands,
                        userBandsDb = if (profile.manualEqEnabled) profile.userBandGainsDb else null,
                        isActive = settings.isMasterEnabled && profile.manualEqEnabled,
                        showFrame = false
                    )

                    // Graph Legend + Compact Toolbar with Inline Lock Toggle Pill
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Inline Lock / Edit Toggle Pill
                        val lockTint = if (canEditBands) Color.White else c.textPrimary
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (canEditBands) c.accent else c.surfaceElevated)
                                .border(
                                    0.5.dp,
                                    if (canEditBands) c.accent else c.separator,
                                    CircleShape
                                )
                                .iosPressable(enabled = profile.manualEqEnabled, hapticOnClick = true) {
                                    isEditingBands = !isEditingBands
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LockGlyphIcon(locked = !canEditBands, tint = lockTint)
                            Text(
                                text = if (canEditBands) "Đang mở" else "Khóa",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = lockTint,
                                softWrap = false
                            )
                        }

                        CompactToolButton(
                            label = "Về 0",
                            enabled = canEditBands && hasAnyBandAdjustment,
                            isPrimary = false,
                            onClick = {
                                undoBandsSnapshot = profile.userBandGainsDb.toList()
                                onResetFlat()
                                feedbackMessage = "Đã đặt 10 dải về 0 dB"
                            }
                        )
                        CompactToolButton(
                            label = "Lưu",
                            enabled = true,
                            isPrimary = false,
                            onClick = { showSaveDialog = true }
                        )
                        CompactToolButton(
                            label = "Chia sẻ",
                            enabled = true,
                            isPrimary = true,
                            onClick = { showShareDialog = true }
                        )
                    }

                    feedbackMessage?.let { msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                fontSize = 12.sp,
                                color = c.green,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            val snapshot = undoBandsSnapshot
                            if (snapshot != null) {
                                Text(
                                    text = "Hoàn tác",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.accent,
                                    modifier = Modifier
                                        .iosPressable(hapticOnClick = true) {
                                            onRestoreBands(snapshot)
                                            undoBandsSnapshot = null
                                            feedbackMessage = "Đã khôi phục 10 dải trước đó"
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    IosHairlineDivider()

                    // Unboxed 10-Band Fader Strip directly below graph
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        val fitsAll = maxWidth >= 304.dp
                        if (fitsAll) {
                            val itemW = maxWidth / EQ_BAND_COUNT
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                for (idx in 0 until EQ_BAND_COUNT) {
                                    key(idx) {
                                        val gain = profile.userBandGainsDb.getOrElse(idx) { 0f }
                                        VerticalEqBandFader(
                                            bandIndex = idx,
                                            freqLabel = EQ_BAND_LABELS[idx],
                                            gainDb = gain,
                                            isEffectEnabled = profile.manualEqEnabled,
                                            canEdit = canEditBands,
                                            faderWidth = itemW,
                                            onBandGainChange = stableBandChange
                                        )
                                    }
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
                                    key(idx) {
                                        val gain = profile.userBandGainsDb.getOrElse(idx) { 0f }
                                        VerticalEqBandFader(
                                            bandIndex = idx,
                                            freqLabel = EQ_BAND_LABELS[idx],
                                            gainDb = gain,
                                            isEffectEnabled = profile.manualEqEnabled,
                                            canEdit = canEditBands,
                                            faderWidth = 34.dp,
                                            onBandGainChange = stableBandChange
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Concise inline legend + edit hint below faders
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Canvas(modifier = Modifier.width(14.dp).height(4.dp)) {
                                    drawLine(
                                        color = if (settings.isMasterEnabled) c.accent else c.textTertiary,
                                        start = Offset(0f, size.height / 2f),
                                        end = Offset(size.width, size.height / 2f),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                Text("Tổng hợp", fontSize = 10.sp, color = c.textSecondary)
                            }
                            if (profile.manualEqEnabled) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Canvas(modifier = Modifier.width(14.dp).height(4.dp)) {
                                        drawLine(
                                            color = c.textSecondary,
                                            start = Offset(0f, size.height / 2f),
                                            end = Offset(size.width, size.height / 2f),
                                            strokeWidth = 1.5.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f))
                                        )
                                    }
                                    Text("10-Band", fontSize = 10.sp, color = c.textSecondary)
                                }
                            }
                        }
                        Text(
                            text = if (canEditBands) "Chạm số dB để đặt về 0" else "Chạm \"Khóa\" để mở chỉnh",
                            fontSize = 10.sp,
                            color = if (canEditBands) c.accent else c.textTertiary
                        )
                    }
                }
            }
        }

        // L/R Balance Card (Single "Cân giữa" button inside card, auto-hidden at 0%)
        item(key = "eqpro_balance_header") {
            IosSectionHeader("Cân bằng âm thanh")
        }

        item(key = "eqpro_balance_card") {
            val balPct = (profile.channelBalance * 100f).roundToInt()
            val isOffCenter = abs(balPct) > 1
            val balText = when {
                balPct < -1 -> "Trái ${-balPct}%"
                balPct > 1 -> "Phải $balPct%"
                else -> "Cân bằng 0%"
            }

            IosGroupedCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Loa Trái / Phải",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = balText,
                                fontSize = 12.sp,
                                color = if (isOffCenter) c.accent else c.textSecondary,
                                style = tabular
                            )
                        }
                        AnimatedVisibility(
                            visible = isOffCenter,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.accentSoft)
                                    .border(0.5.dp, c.accent.copy(alpha = 0.45f), CircleShape)
                                    .iosPressable(hapticOnClick = true) { onBalanceChange(0f) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Cân giữa",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.accent
                                )
                            }
                        }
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
        item(key = "eqpro_presets_header") {
            IosSectionHeader(
                title = "Preset đã lưu",
                trailingText = "${settings.customPresets.size}"
            )
        }

        if (settings.customPresets.isEmpty()) {
            item(key = "eqpro_presets_empty") {
                IosGroupedCard(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = "Chưa có preset cá nhân. Mở khóa 10 thanh EQ để chỉnh rồi bấm \"Lưu\" hoặc nhập mã EQB1 từ bạn bè.",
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
                        undoBandsSnapshot = null
                        feedbackMessage = "Đã áp dụng preset \"${preset.name}\""
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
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
private fun CompactToolButton(
    label: String,
    enabled: Boolean,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    val c = EqTheme.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isPrimary) c.accent else c.surfaceElevated)
            .border(
                0.5.dp,
                if (isPrimary) c.accent else c.separator,
                CircleShape
            )
            .iosPressable(enabled = enabled, hapticOnClick = true, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isPrimary) c.onAccent else c.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun VerticalEqBandFader(
    bandIndex: Int,
    freqLabel: String,
    gainDb: Float,
    isEffectEnabled: Boolean,
    canEdit: Boolean,
    faderWidth: Dp = 36.dp,
    onBandGainChange: (Int, Float) -> Unit
) {
    val c = EqTheme.colors
    val haptic = LocalHapticFeedback.current
    val tabular = remember { TextStyle(fontFeatureSettings = "tnum") }
    val currentOnBandGainChange by rememberUpdatedState(onBandGainChange)

    val roundedDb = (gainDb * 2f).roundToInt() / 2f
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    var dragGain by remember { mutableFloatStateOf(gainDb) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(gainDb, isDragging) {
        if (!isDragging) {
            dragGain = gainDb
        }
    }

    val capScale by animateFloatAsState(
        targetValue = if (isDragging && canEdit) 1.12f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "faderCapScale"
    )

    Column(
        modifier = Modifier
            .width(faderWidth)
            .alpha(
                when {
                    !isEffectEnabled -> 0.42f
                    !canEdit -> 0.85f
                    else -> 1f
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val displayGain = formatCompactDb(roundedDb)
        Text(
            text = displayGain,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isEffectEnabled && abs(roundedDb) >= 0.25f) c.accent else c.textSecondary,
            maxLines = 1,
            softWrap = false,
            style = tabular,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .iosPressable(enabled = canEdit && abs(roundedDb) >= 0.25f, hapticOnClick = true) {
                    currentOnBandGainChange(bandIndex, 0f)
                }
                .padding(horizontal = 2.dp, vertical = 2.dp)
        )

        val dragModifier = if (canEdit) {
            Modifier.pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragGain = gainDb
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val padPx = 10.dp.toPx()
                        val usable = (trackHeightPx - padPx * 2f).coerceAtLeast(1f)
                        val span = MAX_BAND_GAIN_DB - MIN_BAND_GAIN_DB
                        val prevSnapped = (dragGain * 2f).roundToInt() / 2f
                        val deltaDb = (-dragAmount / usable) * span
                        dragGain = (dragGain + deltaDb).coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
                        val snapped = (dragGain * 2f).roundToInt() / 2f
                        if ((prevSnapped < 0f && snapped >= 0f) || (prevSnapped > 0f && snapped <= 0f)) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        if (abs(snapped - prevSnapped) >= 0.25f) {
                            currentOnBandGainChange(bandIndex, snapped)
                        }
                    }
                )
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .width(32.dp)
                .height(180.dp)
                .onSizeChanged { trackHeightPx = it.height.toFloat().coerceAtLeast(1f) }
                .then(dragModifier),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 10.dp.toPx()
                val cx = size.width / 2f
                val topY = pad
                val bottomY = (size.height - pad).coerceAtLeast(topY + 1f)
                val usableH = bottomY - topY
                val midY = topY + usableH * 0.5f
                val trackStroke = 3.5.dp.toPx()

                // Inactive thin track
                drawLine(
                    color = if (c.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.12f),
                    start = Offset(cx, topY),
                    end = Offset(cx, bottomY),
                    strokeWidth = trackStroke,
                    cap = StrokeCap.Round
                )

                // Center 0dB tick
                drawLine(
                    color = c.textTertiary.copy(alpha = 0.55f),
                    start = Offset(cx - 5.dp.toPx(), midY),
                    end = Offset(cx + 5.dp.toPx(), midY),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )

                val fractionFromBottom = ((gainDb - MIN_BAND_GAIN_DB) / (MAX_BAND_GAIN_DB - MIN_BAND_GAIN_DB)).coerceIn(0f, 1f)
                val thumbY = bottomY - usableH * fractionFromBottom

                // Active glow from 0dB center line
                if (isEffectEnabled && abs(thumbY - midY) > 1f) {
                    drawLine(
                        color = c.accent.copy(alpha = 0.26f),
                        start = Offset(cx, midY),
                        end = Offset(cx, thumbY),
                        strokeWidth = 8.dp.toPx(),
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

                // Sleek Apple Logic Pro horizontal fader cap (16dp x 8dp)
                val capW = 16.dp.toPx() * capScale
                val capH = 8.dp.toPx() * capScale
                val capRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.18f),
                    topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f + 1.dp.toPx()),
                    size = Size(capW, capH),
                    cornerRadius = capRadius
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f),
                    size = Size(capW, capH),
                    cornerRadius = capRadius
                )
                if (!c.isDark) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.14f),
                        topLeft = Offset(cx - capW / 2f, thumbY - capH / 2f),
                        size = Size(capW, capH),
                        cornerRadius = capRadius,
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                }
                // Crisp center grip notch on fader cap
                drawLine(
                    color = if (canEdit) c.accent else Color(0xFF9CA3AF),
                    start = Offset(cx - capW * 0.26f, thumbY),
                    end = Offset(cx + capW * 0.26f, thumbY),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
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

private fun formatCompactDb(roundedHalfDb: Float): String {
    if (abs(roundedHalfDb) < 0.05f) return "0"
    val sign = if (roundedHalfDb > 0f) "+" else ""
    val doubled = (roundedHalfDb * 2f).roundToInt()
    return if (doubled % 2 == 0) {
        "$sign${doubled / 2}"
    } else {
        "$sign$roundedHalfDb"
    }
}
