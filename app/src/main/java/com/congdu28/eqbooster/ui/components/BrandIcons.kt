package com.congdu28.eqbooster.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.R
import com.congdu28.eqbooster.model.ChipsetVendor
import com.congdu28.eqbooster.model.SpeakerType
import com.congdu28.eqbooster.ui.theme.EqTheme

private data class BrandBadgeStyle(
    val background: Color,
    val foreground: Color,
    val accent: Color,
    val border: Color
)

@Composable
private fun BrandMedallionBox(
    style: BrandBadgeStyle,
    selected: Boolean,
    restrainedUnselected: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable (fg: Color, subFg: Color) -> Unit
) {
    val c = EqTheme.colors
    val shape = RoundedCornerShape(10.dp)
    val bg = if (selected) c.accent else if (restrainedUnselected) c.surfaceElevated else style.background
    val fg = if (selected) Color.White else if (restrainedUnselected) c.textPrimary.copy(alpha = 0.90f) else style.foreground
    val subFg = if (selected) Color.White.copy(alpha = 0.85f) else if (restrainedUnselected) c.accent else style.accent
    val borderColor = if (selected) c.accent else if (restrainedUnselected) c.separator else style.border

    Box(
        modifier = modifier
            .width(50.dp)
            .height(30.dp)
            .clip(shape)
            .background(bg)
            .border(0.5.dp, borderColor, shape)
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
    sizeFraction: Float = 0.90f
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
    val c = EqTheme.colors
    val style = when (brandId) {
        "none" -> BrandBadgeStyle(
            background = if (selected) c.accent else c.surfaceElevated,
            foreground = if (selected) c.onAccent else c.textPrimary,
            accent = if (selected) c.onAccent else c.accent,
            border = c.separator
        )
        "bose" -> BrandBadgeStyle(Color(0xFF14161A), Color.White, Color(0xFF93C5FD), Color(0x40FFFFFF))
        "harman_kardon" -> BrandBadgeStyle(Color(0xFF1E293B), Color.White, Color(0xFF38BDF8), Color(0x3838BDF8))
        "jbl" -> BrandBadgeStyle(Color(0xFFFF4F00), Color.White, Color(0xFFFFD6C2), Color(0x44FFFFFF))
        "sony_clear" -> BrandBadgeStyle(Color(0xFF0052CC), Color.White, Color(0xFF93C5FD), Color(0x40FFFFFF))
        "sony_xbass" -> BrandBadgeStyle(Color(0xFF3730A3), Color.White, Color(0xFF22D3EE), Color(0x4422D3EE))
        "marshall" -> BrandBadgeStyle(Color(0xFF1A1714), Color(0xFFE5C158), Color.White, Color(0x70E5C158))
        "focal" -> BrandBadgeStyle(Color(0xFF1E181C), Color(0xFFE11D48), Color.White, Color(0x55E11D48))
        "sennheiser" -> BrandBadgeStyle(Color(0xFF0F5CA8), Color.White, Color(0xFFBAE6FD), Color(0x40FFFFFF))
        "bang_olufsen" -> BrandBadgeStyle(Color(0xFF22252A), Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0x40FFFFFF))
        "bowers_wilkins" -> BrandBadgeStyle(Color(0xFF232933), Color(0xFFF3E8D2), Color(0xFFD6B98D), Color(0x45F3E8D2))
        "devialet" -> BrandBadgeStyle(Color(0xFF18181B), Color(0xFFE8C37A), Color.White, Color(0x55E8C37A))
        "beats" -> BrandBadgeStyle(Color(0xFFE01F3D), Color.White, Color(0xFFFFCBD3), Color(0x44FFFFFF))
        "klipsch" -> BrandBadgeStyle(Color(0xFF221915), Color(0xFFE07A38), Color(0xFFFDBA74), Color(0x55E07A38))
        else -> BrandBadgeStyle(c.surfaceElevated, c.textPrimary, c.accent, c.separator)
    }

    BrandMedallionBox(style = style, selected = selected, modifier = modifier) { fg, subFg ->
        when (brandId) {
            "none" -> Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
                val cy = size.height / 2f
                drawLine(fg, Offset(0f, cy), Offset(size.width, cy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(subFg, radius = 3.2.dp.toPx(), center = Offset(size.width / 2f, cy))
            }

            "bose" -> VectorBrandLogo(R.drawable.ic_logo_bose, fg, 0.94f)
            "jbl" -> VectorBrandLogo(R.drawable.ic_logo_jbl, fg, 0.88f)
            "sony_clear" -> VectorBrandLogo(R.drawable.ic_logo_sony, fg, 0.90f)
            "sony_xbass" -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    VectorBrandLogo(R.drawable.ic_logo_sony, fg, 0.88f)
                }
                Text(
                    text = "EXTRA BASS",
                    fontSize = 5.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp,
                    color = subFg,
                    lineHeight = 6.sp
                )
            }
            "sennheiser" -> VectorBrandLogo(R.drawable.ic_logo_sennheiser, fg, 0.88f)
            "beats" -> VectorBrandLogo(R.drawable.ic_logo_beats, fg, 0.84f)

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
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontFamily = FontFamily.Serif,
                letterSpacing = (-0.3).sp,
                color = fg
            )

            "focal" -> Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                val r = size.minDimension * 0.44f
                val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(fg, 35f, 290f, false, Offset(center.x - r, center.y - r), Size(r * 2f, r * 2f), style = stroke)
                val r2 = r * 0.56f
                drawArc(subFg, 200f, 250f, false, Offset(center.x - r2, center.y - r2), Size(r2 * 2f, r2 * 2f), style = stroke)
                drawCircle(fg, radius = 2.dp.toPx(), center = center)
            }

            "bang_olufsen" -> Text(
                text = "B&O",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = fg
            )

            "bowers_wilkins" -> Text(
                text = "B&W",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 0.3.sp,
                color = fg
            )

            "devialet" -> Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                val w = size.minDimension * 1.15f
                val h = size.minDimension * 0.84f
                val left = center.x - w / 2f
                val top = center.y - h / 2f
                drawOval(fg, Offset(left, top), Size(w, h), style = Stroke(width = 1.9.dp.toPx()))
                drawCircle(subFg, radius = h * 0.28f, center = center)
            }

            "klipsch" -> Text(
                text = "Klipsch",
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                color = fg
            )

            else -> Text("EQ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
        }
    }
}

@Composable
fun AudioBrandWordmark(
    brandId: String,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    Box(
        modifier = modifier.height(22.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        when (brandId) {
            "none" -> Canvas(modifier = Modifier.width(36.dp).height(16.dp)) {
                val cy = size.height / 2f
                drawLine(
                    color = c.textPrimary,
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = c.textPrimary,
                    radius = 3.dp.toPx(),
                    center = Offset(size.width / 2f, cy)
                )
            }

            "bose" -> Text(
                text = "BOSE",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                letterSpacing = 0.8.sp,
                color = c.textPrimary
            )

            "harman_kardon" -> Column(verticalArrangement = Arrangement.spacedBy(1.5.dp)) {
                Text(
                    text = "harman/kardon",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp,
                    color = c.textPrimary
                )
                Box(
                    modifier = Modifier
                        .width(50.dp)
                        .height(1.dp)
                        .background(c.textSecondary.copy(alpha = 0.55f))
                )
            }

            "jbl" -> Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFFFF5500))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "JBL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    lineHeight = 12.sp
                )
            }

            "sony_clear" -> Text(
                text = "SONY",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                letterSpacing = 1.sp,
                color = c.textPrimary
            )

            "sony_xbass" -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF5E5CE6))
                        .padding(horizontal = 6.dp, vertical = 1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "XB",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        lineHeight = 11.sp
                    )
                }
                Text(
                    text = "SONY",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 0.8.sp,
                    color = c.textPrimary
                )
            }

            "marshall" -> Text(
                text = "Marshall",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontFamily = FontFamily.Serif,
                color = Color(0xFFD4AF37)
            )

            "focal" -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val r = size.minDimension * 0.44f
                    val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(
                        color = Color(0xFFEF4444),
                        radius = r,
                        center = center,
                        style = stroke
                    )
                    drawCircle(
                        color = Color(0xFFEF4444),
                        radius = 2.dp.toPx(),
                        center = center
                    )
                }
                Text(
                    text = "FOCAL",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = c.textPrimary
                )
            }

            "sennheiser" -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 16.dp, height = 13.dp)
                        .clip(RoundedCornerShape(3.5.dp))
                        .background(Color(0xFF0EA5E9))
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    VectorBrandLogo(R.drawable.ic_logo_sennheiser, Color.White, 0.90f)
                }
                Text(
                    text = "SENNHEISER",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = c.textPrimary
                )
            }

            "bang_olufsen" -> Text(
                text = "B&O",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = c.textPrimary
            )

            "bowers_wilkins" -> Text(
                text = "B&W",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                color = if (c.isDark) Color(0xFFE8D8BE) else c.textPrimary
            )

            "devialet" -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Canvas(modifier = Modifier.size(14.dp)) {
                    val w = size.width * 0.92f
                    val h = size.height * 0.70f
                    drawOval(
                        color = Color(0xFFE8C37A),
                        topLeft = Offset(center.x - w / 2f, center.y - h / 2f),
                        size = Size(w, h),
                        style = Stroke(width = 1.7.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFFE8C37A),
                        radius = h * 0.25f,
                        center = center
                    )
                }
                Text(
                    text = "DEVIALET",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = c.textPrimary
                )
            }

            "beats" -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE01F3D)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "b",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        lineHeight = 10.sp
                    )
                }
                Text(
                    text = "beats",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
            }

            "klipsch" -> Text(
                text = "Klipsch",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFE07A38)
            )

            else -> Text(
                text = "EQ",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
        }
    }
}

@Composable
fun DeviceBrandIcon(
    profileId: String,
    brandId: String,
    speakerType: SpeakerType,
    selected: Boolean,
    size: Dp = 42.dp,
    cornerRadius: Dp = 11.dp,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val hasBrandVisual = when {
        profileId == "hp_airpods_pro2" ||
            profileId == "hp_sony_xm5" || profileId == "sig_sony_clearaudio" || brandId == "sony" ||
            profileId == "hp_galaxy_buds_pro" || brandId == "samsung" ||
            profileId == "hp_jbl_tune_live" || profileId == "sig_jbl_bass" ||
            profileId == "hp_bose_qc_ultra" ||
            profileId == "hp_redmi_buds" || brandId == "xiaomi" ||
            profileId == "sig_samsung_dolby" ||
            profileId == "hp_marshall_major" ||
            profileId == "hp_sennheiser_momentum" ||
            profileId == "hp_anker_soundcore" ||
            profileId == "sig_harman_target" ||
            profileId == "huawei_series" ||
            profileId == "honor_series" || brandId == "honor" ||
            profileId == "google_pixel" ||
            profileId == "oneplus_series" ||
            profileId == "asus_rog" ||
            brandId == "nothing" || brandId == "motorola" || brandId == "nubia" || brandId == "transsion" ||
            brandId == "oppo" || brandId == "vivo" || brandId == "realme" -> true
        else -> false
    }

    val style = when {
        profileId == "hp_airpods_pro2" -> BrandBadgeStyle(Color(0xFF242428), Color.White, Color(0xFFD1D5DB), Color(0x38FFFFFF))
        profileId == "hp_sony_xm5" || profileId == "sig_sony_clearaudio" || brandId == "sony" ->
            BrandBadgeStyle(Color(0xFF0052CC), Color.White, Color(0xFF93C5FD), Color(0x40FFFFFF))
        profileId == "hp_galaxy_buds_pro" || brandId == "samsung" ->
            BrandBadgeStyle(Color(0xFF1428A0), Color.White, Color(0xFF93C5FD), Color(0x40FFFFFF))
        profileId == "hp_jbl_tune_live" || profileId == "sig_jbl_bass" ->
            BrandBadgeStyle(Color(0xFFFF4F00), Color.White, Color(0xFFFFD6C2), Color(0x40FFFFFF))
        profileId == "hp_bose_qc_ultra" ->
            BrandBadgeStyle(Color(0xFF14161A), Color.White, Color(0xFF93C5FD), Color(0x40FFFFFF))
        profileId == "hp_redmi_buds" || brandId == "xiaomi" ->
            BrandBadgeStyle(Color(0xFFFF6900), Color.White, Color(0xFFFFEDD5), Color(0x40FFFFFF))
        profileId == "sig_samsung_dolby" ->
            BrandBadgeStyle(Color(0xFF1E1B4B), Color.White, Color(0xFFA5B4FC), Color(0x40FFFFFF))
        profileId == "hp_marshall_major" ->
            BrandBadgeStyle(Color(0xFF1A1714), Color(0xFFE5C158), Color.White, Color(0x70E5C158))
        profileId == "hp_sennheiser_momentum" ->
            BrandBadgeStyle(Color(0xFF0F5CA8), Color.White, Color(0xFFBAE6FD), Color(0x40FFFFFF))
        profileId == "hp_anker_soundcore" ->
            BrandBadgeStyle(Color(0xFF0284C7), Color.White, Color(0xFFBAE6FD), Color(0x40FFFFFF))
        profileId == "sig_harman_target" ->
            BrandBadgeStyle(Color(0xFF1E293B), Color.White, Color(0xFF38BDF8), Color(0x4038BDF8))
        profileId == "huawei_series" ->
            BrandBadgeStyle(Color(0xFFCF0A2C), Color.White, Color(0xFFFECDD3), Color(0x40FFFFFF))
        profileId == "honor_series" || brandId == "honor" ->
            BrandBadgeStyle(Color(0xFF0099FF), Color.White, Color(0xFFBAE6FD), Color(0x40FFFFFF))
        profileId == "google_pixel" ->
            BrandBadgeStyle(Color.White, Color(0xFF4285F4), Color(0xFF1A73E8), Color(0x30000000))
        profileId == "oneplus_series" ->
            BrandBadgeStyle(Color(0xFFEB0028), Color.White, Color(0xFFFECDD3), Color(0x40FFFFFF))
        profileId == "asus_rog" ->
            BrandBadgeStyle(Color(0xFFB91C1C), Color.White, Color(0xFFFCA5A5), Color(0x40FFFFFF))
        brandId == "nothing" ->
            BrandBadgeStyle(Color(0xFF18181B), Color.White, Color(0xFFEF4444), Color(0x40FFFFFF))
        brandId == "motorola" ->
            BrandBadgeStyle(Color(0xFF0F172A), Color(0xFF38BDF8), Color(0xFF38BDF8), Color(0x4038BDF8))
        brandId == "nubia" ->
            BrandBadgeStyle(Color(0xFF991B1B), Color.White, Color(0xFFFCA5A5), Color(0x40FFFFFF))
        brandId == "transsion" ->
            BrandBadgeStyle(Color(0xFF1D4ED8), Color.White, Color(0xFF93C5FD), Color(0x40FFFFFF))
        brandId == "oppo" ->
            BrandBadgeStyle(Color(0xFF046A38), Color.White, Color(0xFFA7F3D0), Color(0x40FFFFFF))
        brandId == "vivo" ->
            BrandBadgeStyle(Color(0xFF415FFF), Color.White, Color(0xFFC7D2FE), Color(0x40FFFFFF))
        brandId == "realme" ->
            BrandBadgeStyle(Color(0xFFFFC915), Color(0xFF111827), Color(0xFF111827), Color(0x40000000))
        else ->
            BrandBadgeStyle(
                background = c.surfaceElevated,
                foreground = if (selected) c.accent else c.textPrimary.copy(alpha = 0.88f),
                accent = c.accent,
                border = if (selected) c.accent else c.separator
            )
    }

    val shape = RoundedCornerShape(cornerRadius)
    val tileBg = if (hasBrandVisual) style.background else style.background
    val tileBorder = if (hasBrandVisual) {
        if (selected) c.accent else style.border
    } else {
        style.border
    }
    val fg = style.foreground

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(tileBg)
            .border(if (selected) 1.dp else 0.5.dp, tileBorder, shape)
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        val mappedDrawable = when {
            profileId == "hp_airpods_pro2" -> R.drawable.ic_logo_apple
            profileId == "hp_sony_xm5" || profileId == "sig_sony_clearaudio" -> R.drawable.ic_logo_sony
            profileId == "hp_galaxy_buds_pro" -> R.drawable.ic_logo_samsung
            profileId == "hp_jbl_tune_live" || profileId == "sig_jbl_bass" -> R.drawable.ic_logo_jbl
            profileId == "hp_bose_qc_ultra" -> R.drawable.ic_logo_bose
            profileId == "hp_sennheiser_momentum" -> R.drawable.ic_logo_sennheiser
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
            mappedDrawable != null -> VectorBrandLogo(mappedDrawable, fg, 0.86f)
            profileId == "hp_marshall_major" -> Text(
                text = "M",
                fontSize = 15.sp,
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
                text = "R",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg
            )
            profileId == "hp_anker_soundcore" -> Text(
                text = "SC",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg
            )
            brandId == "nothing" -> Text(
                text = "N",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg
            )
            brandId == "motorola" -> Text(
                text = "M",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg
            )
            brandId == "nubia" -> Text(
                text = "RM",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg
            )
            brandId == "transsion" -> Text(
                text = "T",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = fg
            )
            speakerType == SpeakerType.HEADPHONE -> Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val r = this.size.minDimension * 0.42f
                val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                drawArc(fg, 180f, 180f, false, Offset(center.x - r, center.y - r * 0.78f), Size(r * 2f, r * 1.75f), style = stroke)
                drawRoundRect(fg, Offset(center.x - r - 1.5.dp.toPx(), center.y - 1.dp.toPx()), Size(3.6.dp.toPx(), 7.dp.toPx()), CornerRadius(3f, 3f))
                drawRoundRect(fg, Offset(center.x + r - 2.1.dp.toPx(), center.y - 1.dp.toPx()), Size(3.6.dp.toPx(), 7.dp.toPx()), CornerRadius(3f, 3f))
            }
            speakerType == SpeakerType.SIGNATURE -> Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                val w = this.size.width
                val h = this.size.height
                val sw = 2.dp.toPx()
                drawLine(fg, Offset(w * 0.15f, h * 0.7f), Offset(w * 0.15f, h * 0.3f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.38f, h * 0.9f), Offset(w * 0.38f, h * 0.1f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.62f, h * 0.8f), Offset(w * 0.62f, h * 0.2f), sw, StrokeCap.Round)
                drawLine(fg, Offset(w * 0.85f, h * 0.65f), Offset(w * 0.85f, h * 0.35f), sw, StrokeCap.Round)
            }
            speakerType == SpeakerType.STEREO -> Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val w = this.size.width
                val h = this.size.height
                val sw = 1.6.dp.toPx()
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val boxW = w * 0.41f
                val boxH = h * 0.82f
                val topY = (h - boxH) / 2f
                listOf(w * 0.04f, w * 0.55f).forEach { leftX ->
                    drawRoundRect(
                        color = fg,
                        topLeft = Offset(leftX, topY),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                        style = stroke
                    )
                    val cx = leftX + boxW / 2f
                    drawCircle(fg, radius = 1.3.dp.toPx(), center = Offset(cx, topY + boxH * 0.27f))
                    drawCircle(fg, radius = boxW * 0.27f, center = Offset(cx, topY + boxH * 0.64f), style = stroke)
                }
            }
            else -> Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val w = this.size.width
                val h = this.size.height
                val sw = 1.7.dp.toPx()
                val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val boxW = w * 0.56f
                val boxH = h * 0.84f
                val leftX = (w - boxW) / 2f
                val topY = (h - boxH) / 2f
                drawRoundRect(
                    color = fg,
                    topLeft = Offset(leftX, topY),
                    size = Size(boxW, boxH),
                    cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
                    style = stroke
                )
                drawCircle(fg, radius = 1.5.dp.toPx(), center = Offset(w / 2f, topY + boxH * 0.27f))
                drawCircle(fg, radius = boxW * 0.27f, center = Offset(w / 2f, topY + boxH * 0.64f), style = stroke)
            }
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
    val style = when (vendor) {
        ChipsetVendor.QUALCOMM -> BrandBadgeStyle(Color(0xFF3253DC), Color.White, Color.White, Color(0x40FFFFFF))
        ChipsetVendor.MEDIATEK -> BrandBadgeStyle(Color(0xFFE67E22), Color.White, Color.White, Color(0x40FFFFFF))
        ChipsetVendor.SAMSUNG_EXYNOS -> BrandBadgeStyle(Color(0xFF1428A0), Color.White, Color.White, Color(0x40FFFFFF))
        ChipsetVendor.GOOGLE_TENSOR -> BrandBadgeStyle(Color.White, Color(0xFF4285F4), Color(0xFF1A73E8), Color(0x30000000))
        ChipsetVendor.KIRIN -> BrandBadgeStyle(Color(0xFFCF0A2C), Color.White, Color.White, Color(0x40FFFFFF))
        ChipsetVendor.UNISOC, ChipsetVendor.OTHER -> BrandBadgeStyle(c.accentSoft, c.accent, c.accent, c.accent.copy(alpha = 0.35f))
    }

    Box(
        modifier = modifier
            .width(48.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(style.background)
            .border(0.75.dp, style.border, RoundedCornerShape(9.dp))
            .padding(horizontal = 5.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (resId != null) {
            VectorBrandLogo(resId, style.foreground, 0.90f)
        } else {
            Text(
                text = "DSP",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = style.foreground
            )
        }
    }
}

@Composable
fun BoostModeIcon(
    modeId: String,
    selected: Boolean,
    restrainedUnselected: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = EqTheme.colors
    val categoryColor = when (modeId) {
        "balanced" -> Color(0xFF14B8A6)
        "safe_loud" -> Color(0xFF0A84FF)
        "mega_bass" -> Color(0xFFFF6B00)
        "vocal_clear" -> Color(0xFF22C55E)
        "fps_gaming" -> Color(0xFFEF4444)
        "cinema_3d" -> Color(0xFF6366F1)
        "edm_vinahouse" -> Color(0xFFA855F7)
        "acoustic_bolero" -> Color(0xFFF59E0B)
        "night_soft" -> Color(0xFF3B82F6)
        else -> Color(0xFF06B6D4)
    }

    val bg = when {
        selected -> c.accent
        restrainedUnselected -> c.surfaceElevated
        else -> categoryColor.copy(alpha = 0.17f)
    }
    val fg = when {
        selected -> Color.White
        restrainedUnselected -> c.textPrimary.copy(alpha = 0.88f)
        else -> categoryColor
    }
    val subFg = when {
        selected -> Color.White.copy(alpha = 0.82f)
        restrainedUnselected -> c.textSecondary
        else -> categoryColor.copy(alpha = 0.75f)
    }
    val border = when {
        selected -> c.accent
        restrainedUnselected -> c.separator
        else -> categoryColor.copy(alpha = 0.35f)
    }

    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(0.5.dp, border, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            val w = size.width
            val h = size.height
            val sw = 2.1.dp.toPx()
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
                        moveTo(w * 0.06f, h * 0.35f)
                        lineTo(w * 0.30f, h * 0.35f)
                        lineTo(w * 0.54f, h * 0.14f)
                        lineTo(w * 0.54f, h * 0.86f)
                        lineTo(w * 0.30f, h * 0.65f)
                        lineTo(w * 0.06f, h * 0.65f)
                        close()
                    }
                    drawPath(cone, color = fg, style = stroke)
                    drawArc(subFg, -45f, 90f, false, Offset(w * 0.45f, h * 0.25f), Size(w * 0.4f, h * 0.5f), style = stroke)
                    drawArc(fg, -50f, 100f, false, Offset(w * 0.5f, h * 0.1f), Size(w * 0.5f, h * 0.8f), style = stroke)
                }

                "mega_bass" -> {
                    drawCircle(fg, radius = w * 0.43f, center = center, style = stroke)
                    drawCircle(subFg, radius = w * 0.24f, center = center, style = stroke)
                    drawCircle(fg, radius = w * 0.10f, center = center)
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
                    drawCircle(fg, radius = w * 0.14f, center = Offset(w * 0.28f, h * 0.75f), style = stroke)
                    drawCircle(fg, radius = w * 0.14f, center = Offset(w * 0.72f, h * 0.65f), style = stroke)
                    drawLine(fg, Offset(w * 0.42f, h * 0.75f), Offset(w * 0.42f, h * 0.2f), sw, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.86f, h * 0.65f), Offset(w * 0.86f, h * 0.12f), sw, StrokeCap.Round)
                    drawLine(subFg, Offset(w * 0.42f, h * 0.2f), Offset(w * 0.86f, h * 0.12f), sw * 1.15f, StrokeCap.Round)
                }

                "night_soft" -> {
                    drawArc(fg, 40f, 250f, false, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), style = stroke)
                    drawCircle(subFg, radius = 2.dp.toPx(), center = Offset(w * 0.74f, h * 0.24f))
                }

                else -> {
                    val xs = floatArrayOf(w * 0.22f, w * 0.5f, w * 0.78f)
                    val ys = floatArrayOf(h * 0.32f, h * 0.68f, h * 0.4f)
                    xs.forEachIndexed { idx, x ->
                        drawLine(fg, Offset(x, h * 0.1f), Offset(x, h * 0.9f), sw, StrokeCap.Round)
                        drawCircle(if (idx == 1) subFg else fg, radius = 2.5.dp.toPx(), center = Offset(x, ys[idx]))
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsCategoryIcon(
    kind: String,
    modifier: Modifier = Modifier
) {
    val bgColor = when (kind) {
        "theme" -> Color(0xFF6366F1)
        "qs_tile" -> Color(0xFF0A84FF)
        "update" -> Color(0xFF30D158)
        "session" -> Color(0xFF14B8A6)
        "engine" -> Color(0xFFA855F7)
        "automation" -> Color(0xFFFF9F0A)
        "warning" -> Color(0xFFF59E0B)
        "about" -> Color(0xFF0284C7)
        else -> Color(0xFF64748B)
    }

    Box(
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = size.width
            val h = size.height
            val sw = 1.9.dp.toPx()
            val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val fg = Color.White

            when (kind) {
                "theme" -> {
                    drawArc(fg, 45f, 240f, false, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = stroke)
                    drawCircle(fg, radius = 1.7.dp.toPx(), center = Offset(w * 0.76f, h * 0.24f))
                }
                "qs_tile" -> {
                    val half = w * 0.42f
                    val gap = w * 0.16f
                    drawRoundRect(fg, Offset(0f, 0f), Size(half, half), CornerRadius(3f, 3f), style = stroke)
                    drawRoundRect(fg, Offset(half + gap, 0f), Size(half, half), CornerRadius(3f, 3f), style = stroke)
                    drawRoundRect(fg, Offset(0f, half + gap), Size(half, half), CornerRadius(3f, 3f), style = stroke)
                    drawRoundRect(fg, Offset(half + gap, half + gap), Size(half, half), CornerRadius(3f, 3f))
                }
                "update" -> {
                    drawLine(fg, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.70f), sw, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.26f, h * 0.46f), Offset(w * 0.5f, h * 0.72f), sw, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.74f, h * 0.46f), Offset(w * 0.5f, h * 0.72f), sw, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.16f, h * 0.88f), Offset(w * 0.84f, h * 0.88f), sw, StrokeCap.Round)
                }
                "session" -> {
                    drawCircle(fg, radius = w * 0.16f, center = Offset(w * 0.5f, h * 0.5f))
                    drawArc(fg, -40f, 80f, false, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), style = stroke)
                    drawArc(fg, 140f, 80f, false, Offset(w * 0.12f, h * 0.12f), Size(w * 0.76f, h * 0.76f), style = stroke)
                }
                "engine" -> {
                    val xs = floatArrayOf(w * 0.22f, w * 0.5f, w * 0.78f)
                    val ys = floatArrayOf(h * 0.30f, h * 0.70f, h * 0.42f)
                    xs.forEachIndexed { i, x ->
                        drawLine(fg, Offset(x, h * 0.10f), Offset(x, h * 0.90f), sw, StrokeCap.Round)
                        drawCircle(fg, radius = 2.dp.toPx(), center = Offset(x, ys[i]))
                    }
                }
                "automation" -> {
                    val bolt = Path().apply {
                        moveTo(w * 0.58f, h * 0.06f)
                        lineTo(w * 0.24f, h * 0.54f)
                        lineTo(w * 0.52f, h * 0.54f)
                        lineTo(w * 0.42f, h * 0.94f)
                        lineTo(w * 0.76f, h * 0.46f)
                        lineTo(w * 0.48f, h * 0.46f)
                        close()
                    }
                    drawPath(bolt, color = fg, style = stroke)
                }
                "warning" -> {
                    val tri = Path().apply {
                        moveTo(w * 0.5f, h * 0.10f)
                        lineTo(w * 0.92f, h * 0.88f)
                        lineTo(w * 0.08f, h * 0.88f)
                        close()
                    }
                    drawPath(tri, color = fg, style = stroke)
                    drawLine(fg, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.62f), sw, StrokeCap.Round)
                    drawCircle(fg, radius = 1.1.dp.toPx(), center = Offset(w * 0.5f, h * 0.76f))
                }
                "about" -> {
                    drawCircle(fg, radius = w * 0.42f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                    drawCircle(fg, radius = 1.2.dp.toPx(), center = Offset(w * 0.5f, h * 0.31f))
                    drawLine(fg, Offset(w * 0.5f, h * 0.46f), Offset(w * 0.5f, h * 0.72f), sw, StrokeCap.Round)
                }
                else -> {
                    drawCircle(fg, radius = w * 0.38f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
                    drawLine(fg, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.52f), sw, StrokeCap.Round)
                    drawLine(fg, Offset(w * 0.5f, h * 0.52f), Offset(w * 0.66f, h * 0.62f), sw, StrokeCap.Round)
                }
            }
        }
    }
}
