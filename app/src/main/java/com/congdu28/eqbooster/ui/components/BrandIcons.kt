package com.congdu28.eqbooster.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.R
import com.congdu28.eqbooster.model.ChipsetVendor
import com.congdu28.eqbooster.model.SpeakerType
import com.congdu28.eqbooster.ui.theme.EqTheme

@Composable
private fun LogoBadgeContainer(
    selected: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (fg: Color, subFg: Color) -> Unit
) {
    val c = EqTheme.colors
    val bg = if (selected) c.accent else c.surfaceElevated
    val fg = if (selected) c.onAccent else c.textPrimary
    val subFg = if (selected) c.onAccent.copy(alpha = 0.85f) else c.accent

    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(0.75.dp, if (selected) c.accent else c.separator, RoundedCornerShape(9.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        content(fg, subFg)
    }
}

@Composable
private fun VectorBrandLogo(
    @DrawableRes resId: Int,
    tint: Color,
    sizeFraction: Float = 0.92f
) {
    Icon(
        painter = painterResource(id = resId),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.fillMaxSize(sizeFraction)
    )
}

@Composable
fun AudioBrandIcon(
    brandId: String,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    LogoBadgeContainer(selected = selected, modifier = modifier) { fg, subFg ->
        when (brandId) {
            "none" -> Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
                val cy = size.height / 2f
                drawLine(fg, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(fg, radius = 3.dp.toPx(), center = Offset(size.width / 2f, cy))
            }

            "bose" -> VectorBrandLogo(R.drawable.ic_logo_bose, fg)
            "jbl" -> VectorBrandLogo(R.drawable.ic_logo_jbl, fg)
            "sony_clear" -> VectorBrandLogo(R.drawable.ic_logo_sony, fg)
            "sony_xbass" -> VectorBrandLogo(R.drawable.ic_logo_sony, fg)
            "sennheiser" -> VectorBrandLogo(R.drawable.ic_logo_sennheiser, fg, 0.85f)
            "beats" -> VectorBrandLogo(R.drawable.ic_logo_beats, fg, 0.85f)

            "harman_kardon" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "harman",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                    lineHeight = 8.sp,
                    color = fg
                )
                Text(
                    text = "kardon",
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                    lineHeight = 8.sp,
                    color = subFg
                )
            }

            "marshall" -> Text(
                text = "Marshall",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontFamily = FontFamily.Serif,
                letterSpacing = (-0.3).sp,
                color = fg
            )

            "focal" -> Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                val r = size.minDimension * 0.44f
                val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawArc(fg, 35f, 290f, false, Offset(center.x - r, center.y - r), Size(r * 2f, r * 2f), style = stroke)
                val r2 = r * 0.56f
                drawArc(subFg, 200f, 250f, false, Offset(center.x - r2, center.y - r2), Size(r2 * 2f, r2 * 2f), style = stroke)
                drawCircle(fg, radius = 1.8.dp.toPx(), center = center)
            }

            "bang_olufsen" -> Text(
                text = "B&O",
                fontSize = 11.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 0.8.sp,
                color = fg
            )

            "bowers_wilkins" -> Text(
                text = "B&W",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.3.sp,
                color = fg
            )

            "devialet" -> Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                val w = size.minDimension * 1.1f
                val h = size.minDimension * 0.82f
                val left = center.x - w / 2f
                val top = center.y - h / 2f
                drawOval(fg, Offset(left, top), Size(w, h), style = Stroke(width = 1.7.dp.toPx()))
                drawCircle(subFg, radius = h * 0.28f, center = center)
            }

            "klipsch" -> Text(
                text = "Klipsch",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                color = fg
            )

            else -> Text("EQ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}

@Composable
fun DeviceBrandIcon(
    profileId: String,
    brandId: String,
    speakerType: SpeakerType,
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    LogoBadgeContainer(selected = selected, modifier = modifier) { fg, _ ->
        val mappedDrawable = when {
            profileId == "hp_airpods_pro2" -> R.drawable.ic_logo_apple
            profileId == "hp_sony_xm5" || profileId == "sig_sony_clearaudio" -> R.drawable.ic_logo_sony
            profileId == "hp_galaxy_buds_pro" -> R.drawable.ic_logo_samsung
            profileId == "hp_jbl_tune_live" || profileId == "sig_jbl_bass" -> R.drawable.ic_logo_jbl
            profileId == "hp_bose_qc_ultra" -> R.drawable.ic_logo_bose
            profileId == "hp_redmi_buds" -> R.drawable.ic_logo_xiaomi
            profileId == "sig_samsung_dolby" -> R.drawable.ic_logo_dolby
            profileId == "huawei_series" -> R.drawable.ic_logo_huawei
            profileId == "honor_series" -> R.drawable.ic_logo_honor
            profileId == "google_pixel" -> R.drawable.ic_logo_google
            profileId == "oneplus_series" -> R.drawable.ic_logo_oneplus
            profileId == "asus_rog" -> R.drawable.ic_logo_asus
            brandId == "samsung" -> R.drawable.ic_logo_samsung
            brandId == "xiaomi" -> R.drawable.ic_logo_xiaomi
            brandId == "oppo" -> R.drawable.ic_logo_oppo
            brandId == "vivo" -> R.drawable.ic_logo_vivo
            brandId == "sony" -> R.drawable.ic_logo_sony
            brandId == "honor" -> R.drawable.ic_logo_honor
            else -> null
        }

        when {
            mappedDrawable != null -> VectorBrandLogo(mappedDrawable, fg)
            profileId == "hp_marshall_major" -> Text(
                text = "Marshall",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontFamily = FontFamily.Serif,
                color = fg
            )
            profileId == "sig_harman_target" -> Text(
                text = "h/k",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            brandId == "realme" -> Text(
                text = "realme",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                color = fg
            )
            speakerType == SpeakerType.HEADPHONE -> Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val r = size.minDimension * 0.4f
                val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                drawArc(fg, 180f, 180f, false, Offset(center.x - r, center.y - r * 0.8f), Size(r * 2f, r * 1.8f), style = stroke)
                drawRoundRect(fg, Offset(center.x - r - 2.dp.toPx(), center.y - 1.dp.toPx()), Size(4.dp.toPx(), 7.dp.toPx()), CornerRadius(3f, 3f))
                drawRoundRect(fg, Offset(center.x + r - 2.dp.toPx(), center.y - 1.dp.toPx()), Size(4.dp.toPx(), 7.dp.toPx()), CornerRadius(3f, 3f))
            }
            speakerType == SpeakerType.SIGNATURE -> Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val w = size.width
                val h = size.height
                val sw = 1.8.dp.toPx()
                drawLine(fg, Offset(w * 0.15f, h * 0.7f), Offset(w * 0.15f, h * 0.3f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.38f, h * 0.9f), Offset(w * 0.38f, h * 0.1f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.62f, h * 0.8f), Offset(w * 0.62f, h * 0.2f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.85f, h * 0.65f), Offset(w * 0.85f, h * 0.35f), sw, StrokeCap.Round)
            }
            else -> Text(
                text = if (speakerType == SpeakerType.MONO) "Mono" else "Stereo",
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
fun ChipsetVendorLogo(
    vendor: ChipsetVendor,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val resId = when (vendor) {
        ChipsetVendor.QUALCOMM -> R.drawable.ic_logo_qualcomm
        ChipsetVendor.MEDIATEK -> R.drawable.ic_logo_mediatek
        ChipsetVendor.SAMSUNG_EXYNOS -> R.drawable.ic_logo_samsung
        ChipsetVendor.GOOGLE_TENSOR -> R.drawable.ic_logo_google
        ChipsetVendor.KIRIN -> R.drawable.ic_logo_huawei
        ChipsetVendor.UNISOC, ChipsetVendor.OTHER -> null
    }

    Box(
        modifier = modifier
            .width(42.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(c.accentSoft)
            .border(0.75.dp, c.accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (resId != null) {
            VectorBrandLogo(resId, c.accent)
        } else {
            Text(
                text = "DSP",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = c.accent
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
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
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
