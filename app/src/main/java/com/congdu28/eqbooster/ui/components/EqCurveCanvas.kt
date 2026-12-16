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
import com.congdu28.eqbooster.ui.theme.EqColors

@Composable
fun EqCurveCanvas(
    effectiveBandsDb: List<Float>,
    userBandsDb: List<Float>? = null,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val lineBrush = if (isActive) {
        Brush.horizontalGradient(listOf(EqColors.CyanAccent, EqColors.CoralAccent))
    } else {
        Brush.horizontalGradient(listOf(EqColors.TextSecondary, EqColors.TextSecondary))
    }
    val fillBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(
                EqColors.CyanAccent.copy(alpha = 0.28f),
                EqColors.CoralAccent.copy(alpha = 0.04f),
                Color.Transparent
            )
        )
    } else {
        Brush.verticalGradient(listOf(EqColors.TextSecondary.copy(alpha = 0.1f), Color.Transparent))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(EqColors.Obsidian)
            .border(1.dp, EqColors.CardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val midY = h / 2f

            // Horizontal dB reference lines (+10, 0, -10)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            val dbRefs = floatArrayOf(-10f, -5f, 0f, 5f, 10f)
            for (db in dbRefs) {
                val y = dbToY(db, h)
                drawLine(
                    color = if (db == 0f) EqColors.CardBorder.copy(alpha = 0.9f) else EqColors.CardBorder.copy(alpha = 0.35f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = if (db == 0f) 1.5f else 1f,
                    pathEffect = if (db == 0f) null else dashEffect
                )
            }

            // Optional secondary user-only curve
            if (userBandsDb != null && userBandsDb.size == EQ_BAND_COUNT) {
                val userPoints = List(EQ_BAND_COUNT) { idx ->
                    val x = idx.toFloat() / (EQ_BAND_COUNT - 1) * w
                    val y = dbToY(userBandsDb[idx], h)
                    Offset(x, y)
                }
                val userPath = buildSmoothCurvePath(userPoints)
                drawPath(
                    path = userPath,
                    color = EqColors.TextSecondary.copy(alpha = 0.45f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashEffect)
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
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEachIndexed { idx, pt ->
                val gain = effectiveBandsDb.getOrElse(idx) { 0f }
                val dotColor = when {
                    !isActive -> EqColors.TextSecondary
                    gain >= 4f -> EqColors.CoralAccent
                    else -> EqColors.CyanAccent
                }
                drawCircle(
                    color = dotColor.copy(alpha = 0.25f),
                    radius = 6.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = dotColor,
                    radius = 3.2.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

@Composable
fun MiniCurvePreview(
    bandsDb: List<Float>,
    accentColor: Color = EqColors.CyanAccent,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(EqColors.Obsidian)
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val w = size.width
        val h = size.height
        drawLine(
            color = EqColors.CardBorder.copy(alpha = 0.6f),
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
