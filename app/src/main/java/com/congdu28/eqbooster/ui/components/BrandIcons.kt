package com.congdu28.eqbooster.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.model.SpeakerType
import com.congdu28.eqbooster.ui.theme.EqTheme

@Composable
fun AudioBrandIcon(
    brandId: String,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val bg = if (selected) c.accent else c.surfaceElevated
    val fg = if (selected) c.onAccent else c.textPrimary
    val subFg = if (selected) c.onAccent.copy(alpha = 0.85f) else c.accent

    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(0.75.dp, if (selected) c.accent else c.separator, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (brandId) {
            "none" -> Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val cy = size.height / 2f
                drawLine(fg, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(fg, radius = 3.2.dp.toPx(), center = Offset(size.width / 2f, cy))
            }

            "bose" -> Text(
                text = "B",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                color = fg
            )

            "harman_kardon" -> Text(
                text = "h/k",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = fg
            )

            "jbl" -> Text(
                text = "JBL",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-0.3).sp,
                color = fg
            )

            "sony_clear" -> Text(
                text = "S+",
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg
            )

            "sony_xbass" -> Text(
                text = "XB",
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                color = fg
            )

            "marshall" -> Text(
                text = "M",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                color = fg
            )

            "focal" -> Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = fg,
                    startAngle = 35f,
                    sweepAngle = 290f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = subFg,
                    startAngle = 210f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.24f, size.height * 0.24f),
                    size = Size(size.width * 0.52f, size.height * 0.52f),
                    style = stroke
                )
                drawCircle(fg, radius = 2.dp.toPx(), center = center)
            }

            "sennheiser" -> Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val w = size.width
                val h = size.height
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val p1 = Path().apply {
                    moveTo(w * 0.1f, h * 0.28f)
                    cubicTo(w * 0.45f, h * 0.28f, w * 0.42f, h * 0.72f, w * 0.85f, h * 0.72f)
                }
                val p2 = Path().apply {
                    moveTo(w * 0.15f, h * 0.72f)
                    cubicTo(w * 0.52f, h * 0.72f, w * 0.55f, h * 0.28f, w * 0.9f, h * 0.28f)
                }
                drawPath(p1, color = fg, style = stroke)
                drawPath(p2, color = subFg, style = stroke)
            }

            "bang_olufsen" -> Text(
                text = "B&O",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = fg
            )

            "bowers_wilkins" -> Text(
                text = "B&W",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
                color = fg
            )

            "devialet" -> Canvas(modifier = Modifier.fillMaxSize().padding(6.5.dp)) {
                val stroke = Stroke(width = 1.8.dp.toPx())
                drawOval(
                    color = fg,
                    topLeft = Offset(0f, size.height * 0.14f),
                    size = Size(size.width, size.height * 0.72f),
                    style = stroke
                )
                drawCircle(
                    color = subFg,
                    radius = size.minDimension * 0.2f,
                    center = center
                )
            }

            "beats" -> Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val r = size.minDimension * 0.36f
                val cx = size.width * 0.52f
                val cy = size.height * 0.58f
                drawCircle(color = fg, radius = r, center = Offset(cx, cy), style = stroke)
                drawLine(
                    color = fg,
                    start = Offset(cx - r, size.height * 0.1f),
                    end = Offset(cx - r, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            "klipsch" -> Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val w = size.width
                val h = size.height
                val sw = 2.dp.toPx()
                drawLine(fg, Offset(w * 0.24f, h * 0.14f), Offset(w * 0.24f, h * 0.86f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.26f, h * 0.5f), Offset(w * 0.82f, h * 0.16f), sw, StrokeCap.Round)
                drawLine(subFg, Offset(w * 0.26f, h * 0.5f), Offset(w * 0.82f, h * 0.84f), sw, StrokeCap.Round)
            }

            else -> Text(
                text = "EQ",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
fun BoostModeIcon(
    modeId: String,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val bg = if (selected) c.accent else c.surfaceElevated
    val fg = if (selected) c.onAccent else c.textPrimary
    val subFg = if (selected) c.onAccent.copy(alpha = 0.82f) else c.accent

    Box(
        modifier = modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(0.75.dp, if (selected) c.accent else c.separator, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = size.width
            val h = size.height
            val sw = 1.8.dp.toPx()
            val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

            when (modeId) {
                "balanced" -> {
                    val p = Path().apply {
                        moveTo(0f, h * 0.5f)
                        cubicTo(w * 0.25f, h * 0.1f, w * 0.35f, h * 0.9f, w * 0.5f, h * 0.5f)
                        cubicTo(w * 0.65f, h * 0.1f, w * 0.75f, h * 0.9f, w, h * 0.5f)
                    }
                    drawPath(p, color = fg, style = stroke)
                }

                "safe_loud" -> {
                    val cone = Path().apply {
                        moveTo(w * 0.08f, h * 0.36f)
                        lineTo(w * 0.32f, h * 0.36f)
                        lineTo(w * 0.54f, h * 0.16f)
                        lineTo(w * 0.54f, h * 0.84f)
                        lineTo(w * 0.32f, h * 0.64f)
                        lineTo(w * 0.08f, h * 0.64f)
                        close()
                    }
                    drawPath(cone, color = fg, style = stroke)
                    drawArc(subFg, -45f, 90f, false, Offset(w * 0.45f, h * 0.25f), Size(w * 0.4f, h * 0.5f), style = stroke)
                    drawArc(fg, -50f, 100f, false, Offset(w * 0.5f, h * 0.1f), Size(w * 0.5f, h * 0.8f), style = stroke)
                }

                "mega_bass" -> {
                    drawCircle(fg, radius = w * 0.42f, center = center, style = stroke)
                    drawCircle(subFg, radius = w * 0.24f, center = center, style = stroke)
                    drawCircle(fg, radius = w * 0.09f, center = center)
                }

                "vocal_clear" -> {
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(w * 0.32f, h * 0.06f),
                        size = Size(w * 0.36f, h * 0.56f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.18f, w * 0.18f),
                        style = stroke
                    )
                    drawArc(subFg, 0f, 180f, false, Offset(w * 0.2f, h * 0.32f), Size(w * 0.6f, h * 0.44f), style = stroke)
                    drawLine(fg, Offset(w * 0.5f, h * 0.76f), Offset(w * 0.5f, h * 0.94f), sw, StrokeCap.Round)
                }

                "fps_gaming" -> {
                    drawCircle(fg, radius = w * 0.34f, center = center, style = stroke)
                    drawLine(subFg, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h * 0.28f), sw, StrokeCap.Round)
                    drawLine(subFg, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h), sw, StrokeCap.Round)
                    drawLine(subFg, Offset(0f, h * 0.5f), Offset(w * 0.28f, h * 0.5f), sw, StrokeCap.Round)
                    drawLine(subFg, Offset(w * 0.72f, h * 0.5f), Offset(w, h * 0.5f), sw, StrokeCap.Round)
                }

                "cinema_3d" -> {
                    drawOval(fg, Offset(w * 0.04f, h * 0.26f), Size(w * 0.92f, h * 0.48f), style = stroke)
                    drawOval(subFg, Offset(w * 0.26f, h * 0.04f), Size(w * 0.48f, h * 0.92f), style = stroke)
                }

                "edm_vinahouse" -> {
                    val bolt = Path().apply {
                        moveTo(w * 0.58f, h * 0.04f)
                        lineTo(w * 0.24f, h * 0.54f)
                        lineTo(w * 0.52f, h * 0.54f)
                        lineTo(w * 0.42f, h * 0.96f)
                        lineTo(w * 0.76f, h * 0.44f)
                        lineTo(w * 0.48f, h * 0.44f)
                        close()
                    }
                    drawPath(bolt, color = fg, style = stroke)
                }

                "acoustic_bolero" -> {
                    drawCircle(fg, radius = w * 0.14f, center = Offset(w * 0.3f, h * 0.75f), style = stroke)
                    drawCircle(fg, radius = w * 0.14f, center = Offset(w * 0.72f, h * 0.65f), style = stroke)
                    drawLine(fg, Offset(w * 0.44f, h * 0.75f), Offset(w * 0.44f, h * 0.2f), sw, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.86f, h * 0.65f), Offset(w * 0.86f, h * 0.12f), sw, StrokeCap.Round)
                    drawLine(subFg, Offset(w * 0.44f, h * 0.2f), Offset(w * 0.86f, h * 0.12f), sw * 1.2f, StrokeCap.Round)
                }

                "night_soft" -> {
                    drawArc(fg, 40f, 250f, false, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), style = stroke)
                    drawCircle(subFg, radius = 1.8.dp.toPx(), center = Offset(w * 0.74f, h * 0.24f))
                }

                else -> {
                    val xs = floatArrayOf(w * 0.22f, w * 0.5f, w * 0.78f)
                    val ys = floatArrayOf(h * 0.32f, h * 0.68f, h * 0.4f)
                    xs.forEachIndexed { idx, x ->
                        drawLine(fg, Offset(x, h * 0.1f), Offset(x, h * 0.9f), sw, StrokeCap.Round)
                        drawCircle(if (idx == 1) subFg else fg, radius = 2.4.dp.toPx(), center = Offset(x, ys[idx]))
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceBrandIcon(
    brandId: String,
    speakerType: SpeakerType,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val bg = if (selected) c.accent else c.surfaceElevated
    val fg = if (selected) c.onAccent else c.textPrimary

    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(0.75.dp, if (selected) c.accent else c.separator, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        when {
            speakerType == SpeakerType.HEADPHONE -> Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val w = size.width
                val h = size.height
                val sw = 1.9.dp.toPx()
                val stroke = Stroke(width = sw, cap = StrokeCap.Round)
                drawArc(fg, 180f, 180f, false, Offset(w * 0.12f, h * 0.14f), Size(w * 0.76f, h * 0.76f), style = stroke)
                drawRoundRect(fg, Offset(w * 0.08f, h * 0.5f), Size(w * 0.2f, h * 0.36f), androidx.compose.ui.geometry.CornerRadius(4f, 4f))
                drawRoundRect(fg, Offset(w * 0.72f, h * 0.5f), Size(w * 0.2f, h * 0.36f), androidx.compose.ui.geometry.CornerRadius(4f, 4f))
            }

            speakerType == SpeakerType.SIGNATURE -> Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
                val w = size.width
                val h = size.height
                val sw = 1.8.dp.toPx()
                drawLine(fg, Offset(w * 0.15f, h * 0.65f), Offset(w * 0.15f, h * 0.35f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.38f, h * 0.85f), Offset(w * 0.38f, h * 0.15f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.62f, h * 0.75f), Offset(w * 0.62f, h * 0.25f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.85f, h * 0.6f), Offset(w * 0.85f, h * 0.4f), sw, StrokeCap.Round)
            }

            else -> {
                val badge = when (brandId) {
                    "samsung" -> "SM"
                    "xiaomi" -> "MI"
                    "oppo" -> "OP"
                    "vivo" -> "VV"
                    "realme" -> "RM"
                    "honor" -> "HN"
                    "sony" -> "SN"
                    "google_oneplus" -> "G+"
                    else -> if (speakerType == SpeakerType.MONO) "1x" else "2x"
                }
                Text(
                    text = badge,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
        }
    }
}
