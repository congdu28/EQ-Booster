package com.congdu28.eqbooster.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.congdu28.eqbooster.model.EQ_BAND_COUNT
import com.congdu28.eqbooster.model.MAX_BAND_GAIN_DB
import com.congdu28.eqbooster.model.MIN_BAND_GAIN_DB
import com.congdu28.eqbooster.ui.theme.EqTheme

@Composable
fun EqCurveCanvas(
    effectiveBandsDb: List<Float>,
    userBandsDb: List<Float>? = null,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val lineBrush = if (isActive) {
        Brush.horizontalGradient(listOf(c.accent, c.orange))
    } else {
        Brush.horizontalGradient(listOf(c.textTertiary, c.textTertiary))
    }
    val fillBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(
                c.accent.copy(alpha = if (c.isDark) 0.26f else 0.18f),
                c.orange.copy(alpha = 0.04f),
                Color.Transparent
            )
        )
    } else {
        Brush.verticalGradient(listOf(c.textTertiary.copy(alpha = 0.08f), Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.canvasBackground)
            .border(0.5.dp, c.separator.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val midY = h / 2f

            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
            val dbRefs = floatArrayOf(-10f, -5f, 0f, 5f, 10f)
            for (db in dbRefs) {
                val y = dbToY(db, h)
                drawLine(
                    color = if (db == 0f) c.separator else c.separator.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (db == 0f) 1.3f else 0.9f,
                    pathEffect = if (db == 0f) null else dashEffect
                )
            }

            if (userBandsDb != null && userBandsDb.size == EQ_BAND_COUNT) {
                val userPoints = List(EQ_BAND_COUNT) { idx ->
                    val x = idx.toFloat() / (EQ_BAND_COUNT - 1) * w
                    val y = dbToY(userBandsDb[idx], h)
                    Offset(x, y)
                }
                val userPath = buildSmoothCurvePath(userPoints)
                drawPath(
                    path = userPath,
                    color = c.textSecondary.copy(alpha = 0.45f),
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
                )
            }

            val points = List(EQ_BAND_COUNT) { idx ->
                val x = idx.toFloat() / (EQ_BAND_COUNT - 1) * w
                val y = dbToY(effectiveBandsDb.getOrElse(idx) { 0f }, h)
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

            drawPath(
                path = curvePath,
                brush = lineBrush,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEachIndexed { idx, pt ->
                val gain = effectiveBandsDb.getOrElse(idx) { 0f }
                val dotColor = when {
                    !isActive -> c.textTertiary
                    gain >= 4f -> c.orange
                    else -> c.accent
                }
                drawCircle(
                    color = dotColor.copy(alpha = 0.22f),
                    radius = 5.5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = dotColor,
                    radius = 2.8.dp.toPx(),
                    center = pt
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
            .border(0.5.dp, c.separator.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val w = size.width
        val h = size.height
        drawLine(
            color = c.separator.copy(alpha = 0.65f),
            start = Offset(0f, h / 2f),
            end = Offset(w, h / 2f),
            strokeWidth = 1f
        )
        val count = bandsDb.size.coerceAtLeast(2)
        val points = List(count) { idx ->
            val x = idx.toFloat() / (count - 1) * w
            val y = dbToY(bandsDb.getOrElse(idx) { 0f }, h)
            Offset(x, y)
        }
        val path = buildSmoothCurvePath(points)
        drawPath(
            path = path,
            color = accentColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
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
