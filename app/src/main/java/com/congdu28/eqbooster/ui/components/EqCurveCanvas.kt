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
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import com.congdu28.eqbooster.ui.theme.EqTheme

@Composable
fun AudioSpectrumBadge(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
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

    val levels = if (isActive) floatArrayOf(bar0, bar1, bar2, bar3) else floatArrayOf(0.22f, 0.22f, 0.22f, 0.22f)
    val tint = if (isActive) c.accent else c.textTertiary

    Canvas(modifier = modifier.size(width = 22.dp, height = 18.dp)) {
        val barW = size.width / 6.5f
        val gap = (size.width - barW * 4f) / 3f
        levels.forEachIndexed { idx, frac ->
            val h = size.height * frac.coerceIn(0.15f, 1f)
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

@Composable
fun EqCurveCanvas(
    effectiveBandsDb: List<Float>,
    userBandsDb: List<Float>? = null,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val curveColor = if (isActive) c.accent else c.textTertiary
    val fillBrush = if (isActive) {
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

    val animatedBands = List(EQ_BAND_COUNT) { idx ->
        val animated by animateFloatAsState(
            targetValue = effectiveBandsDb.getOrElse(idx) { 0f },
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
            label = "eqBand$idx"
        )
        animated
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.canvasBackground)
            .border(0.75.dp, c.separator, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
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
                val dbRefs = floatArrayOf(-10f, -5f, 0f, 5f, 10f)
                for (db in dbRefs) {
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
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    val userPoints = List(EQ_BAND_COUNT) { idx ->
                        val x = idx.toFloat() / (EQ_BAND_COUNT - 1) * w
                        val y = dbToY(userBandsDb[idx], h)
                        Offset(x, y)
                    }
                    val userPath = buildSmoothCurvePath(userPoints)
                    drawPath(
                        path = userPath,
                        color = c.textSecondary.copy(alpha = 0.42f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
                    )
                }

                val points = List(EQ_BAND_COUNT) { idx ->
                    val x = idx.toFloat() / (EQ_BAND_COUNT - 1) * w
                    val y = dbToY(animatedBands[idx], h)
                    Offset(x, y)
                }
                val curvePath = buildSmoothCurvePath(points)

                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(w, midY)
                    lineTo(0f, midY)
                    close()
                }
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
                points.forEach { pt ->
                    drawCircle(
                        color = curveColor.copy(alpha = 0.24f),
                        radius = 4.5.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = if (isActive) Color.White else curveColor,
                        radius = 2.2.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        // Tabular frequency scale labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val scaleLabels = listOf("31", "125", "500", "2k", "8k", "16k")
            scaleLabels.forEach { hz ->
                Text(
                    text = hz,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.textTertiary,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
fun MiniCurvePreview(
    bandsDb: List<Float>,
    accentColor: Color = EqTheme.colors.accent,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(c.canvasBackground)
            .border(0.75.dp, c.separator, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        drawLine(
            color = c.gridLine,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 0.75.dp.toPx()
        )
        val count = bandsDb.size.coerceAtLeast(2)
        val points = List(count) { idx ->
            val x = idx.toFloat() / (count - 1) * w
            val y = dbToY(bandsDb.getOrElse(idx) { 0f }, h)
            Offset(x, y)
        }
        val path = buildSmoothCurvePath(points)
        val fillPath = Path().apply {
            addPath(path)
            lineTo(w, midY)
            lineTo(0f, midY)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.18f), Color.Transparent))
        )
        drawPath(
            path = path,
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

private fun buildSmoothCurvePath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    return path
}
