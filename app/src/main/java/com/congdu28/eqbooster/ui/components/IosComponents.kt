package com.congdu28.eqbooster.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.R
import com.congdu28.eqbooster.ui.theme.EqTheme
import com.congdu28.eqbooster.update.AppUpdater
import com.congdu28.eqbooster.update.UpdateReleaseInfo
import com.congdu28.eqbooster.update.UpdateState
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.iosPressable(
    enabled: Boolean = true,
    scaleDown: Float = 0.96f,
    alphaDown: Float = 0.72f,
    hapticOnClick: Boolean = false,
    onClick: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iosPressScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed && enabled) alphaDown else if (enabled) 1f else 0.5f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iosPressAlpha"
    )

    this
        .scale(scale)
        .alpha(alpha)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null
        ) {
            if (hapticOnClick) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}

@Composable
fun AppBrandLogo(
    size: Dp = 40.dp,
    cornerRadius: Dp = 11.dp,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    Image(
        painter = painterResource(id = R.drawable.app_brand_logo),
        contentDescription = "EQ Booster Logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .border(0.75.dp, c.separator, RoundedCornerShape(cornerRadius))
    )
}

@Composable
fun IosLargeHeader(
    title: String,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val c = EqTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            Box(modifier = Modifier.padding(end = 12.dp)) {
                leading()
            }
        }
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = c.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

enum class ChevronDirection {
    DOWN,
    RIGHT
}

@Composable
fun IosChevronIcon(
    expanded: Boolean,
    tint: Color,
    direction: ChevronDirection = ChevronDirection.DOWN,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    val targetRotation = when (direction) {
        ChevronDirection.DOWN -> if (expanded) 180f else 0f
        ChevronDirection.RIGHT -> if (expanded) 0f else -90f
    }
    val rotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iosChevronRot"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .rotate(rotation)
    ) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.66f)
            lineTo(w * 0.78f, h * 0.36f)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = 1.9.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun IosSectionHeader(
    title: String,
    trailingText: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    trailingColor: Color? = null,
    trailingExpanded: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = c.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            val resolvedTrailingColor = trailingColor ?: c.accent
            val actionMod = if (onTrailingClick != null) {
                Modifier
                    .clip(CircleShape)
                    .iosPressable(hapticOnClick = true, onClick = onTrailingClick)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            } else {
                Modifier.padding(start = 8.dp)
            }
            if (trailingExpanded != null) {
                Row(
                    modifier = actionMod,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = trailingText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = resolvedTrailingColor,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    IosChevronIcon(
                        expanded = trailingExpanded,
                        tint = resolvedTrailingColor,
                        size = 13.dp
                    )
                }
            } else {
                Text(
                    text = trailingText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = resolvedTrailingColor,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = actionMod
                )
            }
        }
    }
}

@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    highlightBorderColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = EqTheme.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = c.surface),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(
            width = if (highlightBorderColor != null) 0.75.dp else 0.5.dp,
            color = highlightBorderColor ?: c.separator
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
        color = EqTheme.colors.separator
    )
}

@Composable
fun IosToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val haptic = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.green else c.surfaceElevated,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iosSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iosSwitchThumb"
    )

    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.75.dp, if (checked) c.green else c.separator, CircleShape)
            .iosPressable(scaleDown = 0.94f, alphaDown = 0.9f, hapticOnClick = true) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun IosThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val haptic = LocalHapticFeedback.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val zeroIncluded = 0f > valueRange.start && 0f < valueRange.endInclusive
    val zeroFraction = ((0f - valueRange.start) / span).coerceIn(0f, 1f)

    val thumbRadiusScale by animateFloatAsState(
        targetValue = if (isDragging) 1.15f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "sliderThumbScale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val padPx = 11.dp.toPx()
                    val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                    val nextFrac = ((offset.x - padPx) / usable).coerceIn(0f, 1f)
                    val nextVal = valueRange.start + nextFrac * span
                    if (zeroIncluded && ((currentValue < 0f && nextVal >= 0f) || (currentValue > 0f && nextVal <= 0f))) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnValueChange(nextVal)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        val padPx = 11.dp.toPx()
                        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                        dragFraction = ((startOffset.x - padPx) / usable).coerceIn(0f, 1f)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val padPx = 11.dp.toPx()
                        val usable = (widthPx - padPx * 2f).coerceAtLeast(1f)
                        val prevVal = valueRange.start + dragFraction * span
                        dragFraction = (dragFraction + dragAmount / usable).coerceIn(0f, 1f)
                        val nextVal = valueRange.start + dragFraction * span

                        if (zeroIncluded && ((prevVal < 0f && nextVal >= 0f) || (prevVal > 0f && nextVal <= 0f))) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!zeroIncluded && prevVal > valueRange.start && nextVal <= valueRange.start) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        currentOnValueChange(nextVal)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp)) {
            val pad = 11.dp.toPx()
            val cy = size.height / 2f
            val startX = pad
            val endX = (size.width - pad).coerceAtLeast(startX + 1f)
            val usableW = endX - startX
            val trackStroke = 4.dp.toPx()

            // Background thin track
            drawLine(
                color = if (c.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f),
                start = Offset(startX, cy),
                end = Offset(endX, cy),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )

            // Center 0 dB tick if bidirectional range
            if (zeroIncluded) {
                val zeroX = startX + usableW * zeroFraction
                drawLine(
                    color = c.textTertiary.copy(alpha = 0.6f),
                    start = Offset(zeroX, cy - 5.dp.toPx()),
                    end = Offset(zeroX, cy + 5.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val activeStartX = if (zeroIncluded) startX + usableW * zeroFraction else startX
            val thumbX = startX + usableW * fraction

            // Soft glowing outer halo on active segment
            drawLine(
                color = c.accent.copy(alpha = 0.28f),
                start = Offset(activeStartX, cy),
                end = Offset(thumbX, cy),
                strokeWidth = 9.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Crisp active track
            drawLine(
                color = c.accent,
                start = Offset(activeStartX, cy),
                end = Offset(thumbX, cy),
                strokeWidth = trackStroke,
                cap = StrokeCap.Round
            )

            // Pure white circular thumb
            val radius = 10.5.dp.toPx() * thumbRadiusScale
            drawCircle(
                color = Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.18f),
                radius = radius + 1.dp.toPx(),
                center = Offset(thumbX, cy + 1.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = radius,
                center = Offset(thumbX, cy)
            )
            if (!c.isDark) {
                drawCircle(
                    color = Color.Black.copy(alpha = 0.12f),
                    radius = radius,
                    center = Offset(thumbX, cy),
                    style = Stroke(width = 0.75.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun IosControlCenterSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val haptic = LocalHapticFeedback.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentValue by rememberUpdatedState(value)

    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val zeroIncluded = 0f > valueRange.start && 0f < valueRange.endInclusive
    val zeroFraction = ((0f - valueRange.start) / span).coerceIn(0f, 1f)
    val tabular = remember { TextStyle(fontFeatureSettings = "tnum") }

    val fillAlpha by animateFloatAsState(
        targetValue = when {
            isDragging -> if (c.isDark) 0.42f else 0.28f
            else -> if (c.isDark) 0.30f else 0.18f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ccFillAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surfaceElevated)
            .border(0.75.dp, c.separator, RoundedCornerShape(14.dp))
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val usable = widthPx.coerceAtLeast(1f)
                    val nextFrac = (offset.x / usable).coerceIn(0f, 1f)
                    val nextVal = valueRange.start + nextFrac * span
                    if (zeroIncluded && ((currentValue < 0f && nextVal >= 0f) || (currentValue > 0f && nextVal <= 0f))) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    currentOnValueChange(nextVal)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isDragging = true
                        val usable = widthPx.coerceAtLeast(1f)
                        dragFraction = (startOffset.x / usable).coerceIn(0f, 1f)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val usable = widthPx.coerceAtLeast(1f)
                        val prevVal = valueRange.start + dragFraction * span
                        dragFraction = (dragFraction + dragAmount / usable).coerceIn(0f, 1f)
                        val nextVal = valueRange.start + dragFraction * span

                        if (zeroIncluded && ((prevVal < 0f && nextVal >= 0f) || (prevVal > 0f && nextVal <= 0f))) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!zeroIncluded && prevVal > valueRange.start && nextVal <= valueRange.start) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        currentOnValueChange(nextVal)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(44.dp)) {
            val w = size.width
            val h = size.height
            val startX = if (zeroIncluded) w * zeroFraction else 0f
            val thumbX = (w * fraction).coerceIn(0f, w)
            val left = minOf(startX, thumbX)
            val fillW = (maxOf(startX, thumbX) - left).coerceAtLeast(0f)

            if (fillW > 0.5f) {
                drawRect(
                    color = c.accent.copy(alpha = fillAlpha),
                    topLeft = Offset(left, 0f),
                    size = Size(fillW, h)
                )
            }

            if (zeroIncluded) {
                drawLine(
                    color = c.textTertiary.copy(alpha = 0.5f),
                    start = Offset(startX, h * 0.25f),
                    end = Offset(startX, h * 0.75f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Crisp pill handle bar at fill edge
            val capW = 3.dp.toPx()
            val capH = h * 0.50f
            val capX = (thumbX - capW / 2f).coerceIn(3.dp.toPx(), (w - capW - 3.dp.toPx()).coerceAtLeast(3.dp.toPx()))
            drawRoundRect(
                color = if (fraction > 0.01f || zeroIncluded) c.accent else c.textTertiary.copy(alpha = 0.5f),
                topLeft = Offset(capX, (h - capH) / 2f),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capW / 2f, capW / 2f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            )
            Text(
                text = valueText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.accent,
                softWrap = false,
                style = tabular
            )
        }
    }
}

@Composable
fun LockGlyphIcon(
    locked: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(14.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        // Lock body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.44f),
            size = Size(w * 0.68f, h * 0.48f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = stroke
        )
        // Shackle
        val shackleLeft = if (locked) w * 0.28f else w * 0.46f
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = if (locked) 180f else 155f,
            useCenter = false,
            topLeft = Offset(shackleLeft, h * 0.12f),
            size = Size(w * 0.44f, h * 0.48f),
            style = stroke
        )
    }
}

@Composable
fun IosPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) c.accent else c.surfaceElevated,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "iosPillBg"
    )
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(
                width = 0.75.dp,
                color = if (selected) c.accent else c.separator,
                shape = CircleShape
            )
            .iosPressable(hapticOnClick = true, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) c.onAccent else c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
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
                    .iosPressable(scaleDown = 0.98f, hapticOnClick = true) { onSelect(idx) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) c.textPrimary else c.textSecondary,
                    maxLines = 1,
                    softWrap = false,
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
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 11.dp, vertical = 5.dp)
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
fun IosActionButton(
    label: String,
    isPrimary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isPrimary) c.accent else c.surfaceElevated)
            .border(
                width = 0.75.dp,
                color = if (isPrimary) c.accent else c.separator,
                shape = RoundedCornerShape(12.dp)
            )
            .iosPressable(enabled = enabled, hapticOnClick = true, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isPrimary) c.onAccent else c.textPrimary,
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
        HorizontalDivider(thickness = 0.5.dp, color = c.separator)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            labels.forEachIndexed { idx, label ->
                val selected = selectedTab == idx
                val tint = if (selected) c.accent else c.textSecondary
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .iosPressable(scaleDown = 0.94f, hapticOnClick = true) { onSelectTab(idx) }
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
    val tabular = TextStyle(fontFeatureSettings = "tnum")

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppBrandLogo(size = 32.dp, cornerRadius = 8.dp)
                Text(titleText, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (updateState) {
                    is UpdateState.Checking -> {
                        Text("Đang kết nối máy chủ cập nhật...", fontSize = 13.sp, color = c.textSecondary)
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().clip(CircleShape),
                            color = c.accent,
                            trackColor = c.surfaceElevated
                        )
                    }

                    is UpdateState.UpToDate -> {
                        Text(
                            "EQ Booster v${updateState.currentVersion} là phiên bản mới nhất hiện tại.",
                            fontSize = 13.sp,
                            color = c.textSecondary,
                            style = tabular
                        )
                    }

                    is UpdateState.Available -> {
                        val info = updateState.info
                        Text(
                            "Hiện tại: v$currentVersion → Mới: v${info.versionName} (${AppUpdater.formatFileSize(info.apkSizeBytes)})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                            style = tabular
                        )
                        if (info.releaseNotes.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(c.background)
                                    .border(0.75.dp, c.separator, RoundedCornerShape(14.dp))
                                    .padding(12.dp)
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
                            color = c.textPrimary,
                            style = tabular
                        )
                        LinearProgressIndicator(
                            progress = { updateState.progressFraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = c.accent,
                            trackColor = c.surfaceElevated
                        )
                        Text(
                            "${AppUpdater.formatFileSize(updateState.downloadedBytes)} / ${AppUpdater.formatFileSize(updateState.totalBytes)}",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            style = tabular
                        )
                    }

                    is UpdateState.ReadyToInstall -> {
                        Text(
                            "Đã tải xong ${updateState.info.apkFileName} (${AppUpdater.formatFileSize(updateState.apkFile.length())}).",
                            fontSize = 13.sp,
                            color = c.green,
                            fontWeight = FontWeight.SemiBold,
                            style = tabular
                        )
                        if (updateState.needsInstallPermission) {
                            Text(
                                "Android yêu cầu bật quyền \"Cho phép cài đặt từ nguồn này\" cho EQ Booster ở lần cập nhật trực tiếp đầu tiên.",
                                fontSize = 12.sp,
                                color = c.warning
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
                        Text("Phiên bản hiện tại: v$currentVersion", fontSize = 13.sp, color = c.textSecondary, style = tabular)
                    }
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is UpdateState.Available -> {
                    IosActionButton(
                        label = "Tải & Cài Đặt Ngay",
                        isPrimary = true,
                        onClick = { onStartDownload(updateState.info) }
                    )
                }

                is UpdateState.ReadyToInstall -> {
                    if (updateState.needsInstallPermission) {
                        IosActionButton(
                            label = "Cấp Quyền Cài APK",
                            isPrimary = true,
                            onClick = onOpenInstallPermission
                        )
                    } else {
                        IosActionButton(
                            label = "Cài Đặt Ngay",
                            isPrimary = true,
                            onClick = onInstallApk
                        )
                    }
                }

                is UpdateState.Error -> {
                    IosActionButton(
                        label = "Thử lại",
                        isPrimary = true,
                        onClick = onRetryCheck
                    )
                }

                else -> {
                    Text(
                        text = "Đóng",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accent,
                        modifier = Modifier
                            .iosPressable(hapticOnClick = true, onClick = onDismiss)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        },
        dismissButton = {
            if (updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall || updateState is UpdateState.Error) {
                Text(
                    text = "Để sau",
                    fontSize = 14.sp,
                    color = c.textSecondary,
                    modifier = Modifier
                        .iosPressable(onClick = onDismiss)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    )
}
