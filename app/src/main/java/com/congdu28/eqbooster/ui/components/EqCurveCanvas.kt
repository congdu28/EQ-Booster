package com.congdu28.eqbooster.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import com.congdu28.eqbooster.ui.theme.EqTheme

private val DB_GRID_REFS = floatArrayOf(-10f, -5f, 0f, 5f, 10f)
private val EQ_SCALE_LABELS = listOf("31", "125", "500", "2k", "8k", "16k")

@Composable
fun AudioSpectrumBadge(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val shouldAnimate = isActive && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)

    if (shouldAnimate) {
        AnimatedSpectrumBadge(modifier = modifier)
    } else {
        val c = EqTheme.colors
        val tint = if (isActive) c.accent else c.textTertiary
        Canvas(modifier = modifier.size(width = 22.dp, height = 18.dp)) {
            val barW = size.width / 6.5f
            val gap = (size.width - barW * 4f) / 3f
            val h = size.height * 0.22f
            for (idx in 0 until 4) {
                val x = idx * (barW + gap)
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(x, size.height - h),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
    }
}

@Composable
private fun AnimatedSpectrumBadge(modifier: Modifier = Modifier) {
    val c = EqTheme.colors
    val transition = rememberInfiniteTransition(label = "spectrum")
    val bar0 by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b0"
    )
    val bar1 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.98f,
        animationSpec = infiniteRepeatable(tween(370, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(470, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Canvas(modifier = modifier.size(width = 22.dp, height = 18.dp)) {
        val barW = size.width / 6.5f
        val gap = (size.width - barW * 4f) / 3f
        val levels = floatArrayOf(bar0, bar1, bar2, bar3)
        for (idx in 0 until 4) {
            val h = size.height * levels[idx].coerceIn(0.15f, 1f)
            val x = idx * (barW + gap)
            drawRoundRect(
                color = c.accent,
                topLeft = Offset(x, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

@Composable
fun EqCurveCanvas(
    effectiveBandsDb: List<Float>,
    userBandsDb: List<Float>? = null,
    isActive: Boolean = true,
    showFrame: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val curveColor = if (isActive) c.accent else c.textTertiary
    val fillBrush = remember(isActive, c.accent, c.textTertiary, c.isDark) {
        if (isActive) {
            Brush.verticalGradient(
                listOf(
                    c.accent.copy(alpha = if (c.isDark) 0.25f else 0.17f),
                    c.accent.copy(alpha = 0.04f),
                    Color.Transparent
                )
            )
        } else {
            Brush.verticalGradient(listOf(c.textTertiary.copy(alpha = 0.08f), Color.Transparent))
        }
    }

    val curvePath = remember { Path() }
    val fillPath = remember { Path() }
    val userPath = remember { Path() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 6f)) }
    val xs = remember { FloatArray(EQ_BAND_COUNT) }
    val ys = remember { FloatArray(EQ_BAND_COUNT) }
    val userXs = remember { FloatArray(EQ_BAND_COUNT) }
    val userYs = remember { FloatArray(EQ_BAND_COUNT) }

    val animatedBands = List(EQ_BAND_COUNT) { idx ->
        val animated by animateFloatAsState(
            targetValue = effectiveBandsDb.getOrElse(idx) { 0f },
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
            label = "eqBand$idx"
        )
        animated
    }

    val scaleStyle = remember { TextStyle(fontFeatureSettings = "tnum") }

    val frameModifier = if (showFrame) {
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.canvasBackground)
            .border(0.75.dp, c.separator, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    } else {
        modifier.fillMaxWidth()
    }

    Column(
        modifier = frameModifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h / 2f

                // Ultra-subtle background grid (alpha ~6%)
                val gridColor = c.gridLine
                for (db in DB_GRID_REFS) {
                    val y = dbToY(db, h)
                    drawLine(
                        color = if (db == 0f) c.separator else gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (db == 0f) 1.dp.toPx() else 0.75.dp.toPx()
                    )
                }
                for (i in 1 until EQ_BAND_COUNT - 1) {
                    val x = i.toFloat() / (EQ_BAND_COUNT - 1) * w
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 0.75.dp.toPx()
                    )
                }

                // Optional dashed user-only curve
                if (userBandsDb != null && userBandsDb.size == EQ_BAND_COUNT) {
                    for (idx in 0 until EQ_BAND_COUNT) {
                        userXs[idx] = idx.toFloat() / (EQ_BAND_COUNT - 1) * w
                        userYs[idx] = dbToY(userBandsDb[idx], h)
                    }
                    writeSmoothCurvePath(userPath, userXs, userYs, EQ_BAND_COUNT)
                    drawPath(
                        path = userPath,
                        color = c.textSecondary.copy(alpha = 0.42f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
                    )
                }

                for (idx in 0 until EQ_BAND_COUNT) {
                    xs[idx] = idx.toFloat() / (EQ_BAND_COUNT - 1) * w
                    ys[idx] = dbToY(animatedBands[idx], h)
                }
                writeSmoothCurvePath(curvePath, xs, ys, EQ_BAND_COUNT)

                fillPath.reset()
                fillPath.addPath(curvePath)
                fillPath.lineTo(w, midY)
                fillPath.lineTo(0f, midY)
                fillPath.close()
                drawPath(path = fillPath, brush = fillBrush)

                // Soft glowing outer halo on curve
                if (isActive) {
                    drawPath(
                        path = curvePath,
                        color = curveColor.copy(alpha = 0.22f),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Crisp Bezier curve
                drawPath(
                    path = curvePath,
                    color = curveColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Subtle nodes
                val haloRadius = 4.5.dp.toPx()
                val dotRadius = 2.2.dp.toPx()
                val dotColor = if (isActive) Color.White else curveColor
                val haloColor = curveColor.copy(alpha = 0.24f)
                for (idx in 0 until EQ_BAND_COUNT) {
                    val center = Offset(xs[idx], ys[idx])
                    drawCircle(color = haloColor, radius = haloRadius, center = center)
                    drawCircle(color = dotColor, radius = dotRadius, center = center)
                }
            }
        }

        // Tabular frequency scale labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            EQ_SCALE_LABELS.forEach { hz ->
                Text(
                    text = hz,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textTertiary,
                    style = scaleStyle
                )
            }
        }
    }
}

@Composable
fun MiniCurvePreview(
    bandsDb: List<Float>,
    accentColor: Color = EqTheme.colors.accent,
    showFrame: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val strokePath = remember { Path() }
    val fillPath = remember { Path() }
    val fillBrush = remember(accentColor) {
        Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.18f), Color.Transparent))
    }
    val count = bandsDb.size.coerceAtLeast(2)
    val xs = remember(count) { FloatArray(count) }
    val ys = remember(count) { FloatArray(count) }

    val canvasModifier = if (showFrame) {
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.canvasBackground)
            .border(0.5.dp, c.separator, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp)
    } else {
        modifier.padding(horizontal = 2.dp, vertical = 4.dp)
    }

    Canvas(modifier = canvasModifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        drawLine(
            color = c.gridLine,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 0.75.dp.toPx()
        )
        for (idx in 0 until count) {
            xs[idx] = idx.toFloat() / (count - 1) * w
            ys[idx] = dbToY(bandsDb.getOrElse(idx) { 0f }, h)
        }
        writeSmoothCurvePath(strokePath, xs, ys, count)

        fillPath.reset()
        fillPath.addPath(strokePath)
        fillPath.lineTo(w, midY)
        fillPath.lineTo(0f, midY)
        fillPath.close()

        drawPath(path = fillPath, brush = fillBrush)
        drawPath(
            path = strokePath,
            color = accentColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

private fun dbToY(db: Float, height: Float): Float {
    val clamped = db.coerceIn(MIN_BAND_GAIN_DB, MAX_BAND_GAIN_DB)
    val normalized = (MAX_BAND_GAIN_DB - clamped) / (MAX_BAND_GAIN_DB - MIN_BAND_GAIN_DB)
    return normalized * height
}

private fun writeSmoothCurvePath(path: Path, xs: FloatArray, ys: FloatArray, count: Int) {
    path.reset()
    if (count <= 0) return
    path.moveTo(xs[0], ys[0])
    for (i in 0 until count - 1) {
        val midX = (xs[i] + xs[i + 1]) / 2f
        path.cubicTo(midX, ys[i], midX, ys[i + 1], xs[i + 1], ys[i + 1])
    }
}
