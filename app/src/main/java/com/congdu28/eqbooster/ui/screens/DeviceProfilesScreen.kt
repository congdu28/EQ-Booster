package com.congdu28.eqbooster.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.ui.components.DeviceBrandIcon
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosHairlineDivider
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosPillChip
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.MiniCurvePreview
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme

@Composable
fun DeviceProfilesScreen(
    detectedDevice: DetectedDeviceInfo,
    profiles: List<DeviceProfile>,
    selectedProfileId: String,
    onSelectProfile: (String) -> Unit,
    onApplyDetectedProfile: () -> Unit
) {
    val c = EqTheme.colors
    var searchQuery by remember { mutableStateOf("") }
    var selectedBrandId by remember { mutableStateOf("all") }

    val brands = remember(profiles) {
        val unique = profiles.distinctBy { it.brandId }.map { it.brandId to it.brandName }
        listOf("all" to "Tất cả") + unique
    }

    val filteredProfiles by remember(profiles) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            profiles.filter { profile ->
                val brandOk = selectedBrandId == "all" || profile.brandId == selectedBrandId
                val queryOk = q.isEmpty() ||
                    profile.brandName.lowercase().contains(q) ||
                    profile.modelName.lowercase().contains(q) ||
                    profile.description.lowercase().contains(q)
                brandOk && queryOk
            }
        }
    }

    val currentActive = remember(profiles, selectedProfileId, detectedDevice) {
        profiles.firstOrNull { it.id == selectedProfileId } ?: detectedDevice.matchedProfile
    }
    val isMatchedApplied = selectedProfileId == detectedDevice.matchedProfile.id

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        item(key = "dev_header") {
            IosLargeHeader(
                title = "Thiết bị",
                subtitle = "Tự động chuyển cấu hình theo Loa ngoài, Tai nghe & Bluetooth"
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Compact Active Device Card
        item(key = "dev_detected_card") {
            IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DeviceBrandIcon(
                        profileId = currentActive.id,
                        brandId = currentActive.brandId,
                        speakerType = currentActive.speakerType,
                        selected = true,
                        size = 46.dp,
                        cornerRadius = 13.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "THIẾT BỊ ĐANG DÙNG",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            color = c.accent,
                            maxLines = 1
                        )
                        Text(
                            text = detectedDevice.displayName,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${currentActive.modelName} • ${currentActive.speakerType.label}",
                            fontSize = 12.sp,
                            color = c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    val pillModifier = Modifier
                        .clip(CircleShape)
                        .background(c.accent.copy(alpha = 0.16f))
                        .let { mod ->
                            if (!isMatchedApplied) {
                                mod.iosPressable(hapticOnClick = true, onClick = onApplyDetectedProfile)
                            } else {
                                mod
                            }
                        }
                        .padding(horizontal = 13.dp, vertical = 7.dp)

                    Box(modifier = pillModifier, contentAlignment = Alignment.Center) {
                        Text(
                            text = if (isMatchedApplied) "Đang dùng" else "Tự động",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.accent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // iOS Search Bar
        item(key = "dev_search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Tìm dòng máy hoặc tai nghe AutoEQ...",
                        fontSize = 14.sp,
                        color = c.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = c.textSecondary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Xóa tìm kiếm",
                                tint = c.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.separator,
                    focusedContainerColor = c.surface,
                    unfocusedContainerColor = c.surface,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Pill-Shaped Brand Filter Row
        item(key = "dev_brand_row") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(brands, key = { it.first }) { (brandId, brandLabel) ->
                    IosPillChip(
                        label = brandLabel,
                        selected = brandId == selectedBrandId,
                        onClick = { selectedBrandId = brandId }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item(key = "dev_list_header") {
            IosSectionHeader(
                title = "Danh sách cấu hình",
                trailingText = "${filteredProfiles.size} mẫu",
                trailingColor = c.textSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (filteredProfiles.isEmpty()) {
            item(key = "dev_empty_state") {
                IosGroupedCard(contentPadding = PaddingValues(20.dp)) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Không tìm thấy cấu hình phù hợp",
                            fontSize = 14.sp,
                            color = c.textSecondary
                        )
                    }
                }
            }
        } else {
            itemsIndexed(filteredProfiles, key = { _, profile -> profile.id }) { index, profile ->
                val isFirst = index == 0
                val isLast = index == filteredProfiles.lastIndex
                val isSelected = profile.id == selectedProfileId

                val itemShape = when {
                    isFirst && isLast -> RoundedCornerShape(20.dp)
                    isFirst -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                    isLast -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                    else -> RectangleShape
                }
                val rowBg = if (isSelected) {
                    c.accent.copy(alpha = if (c.isDark) 0.15f else 0.10f).compositeOver(c.surface)
                } else {
                    c.surface
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemShape)
                        .background(rowBg)
                        .iosGroupedItemBorder(
                            isFirst = isFirst,
                            isLast = isLast,
                            cornerRadius = 20.dp,
                            borderColor = c.separator
                        )
                        .iosPressable(hapticOnClick = true) { onSelectProfile(profile.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DeviceBrandIcon(
                            profileId = profile.id,
                            brandId = profile.brandId,
                            speakerType = profile.speakerType,
                            selected = isSelected,
                            size = 42.dp,
                            cornerRadius = 11.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = profile.modelName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) c.accent else c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${profile.brandName} • ${profile.speakerType.label}",
                                fontSize = 12.sp,
                                color = c.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        MiniCurvePreview(
                            bandsDb = profile.correctionCurve,
                            accentColor = if (isSelected) c.accent else c.textSecondary.copy(alpha = 0.72f),
                            showFrame = false,
                            modifier = Modifier
                                .width(58.dp)
                                .height(24.dp)
                        )
                    }

                    if (!isLast) {
                        IosHairlineDivider()
                    }
                }
            }
        }

        item(key = "dev_bottom_spacer") {
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun Modifier.iosGroupedItemBorder(
    isFirst: Boolean,
    isLast: Boolean,
    cornerRadius: Dp,
    borderColor: Color
): Modifier = drawWithContent {
    drawContent()
    val strokePx = 0.75.dp.toPx()
    val half = strokePx / 2f
    val r = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val style = Stroke(width = strokePx)

    when {
        isFirst && isLast -> {
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(half, half),
                size = Size(size.width - strokePx, size.height - strokePx),
                cornerRadius = CornerRadius(r, r),
                style = style
            )
        }
        isFirst -> {
            val path = Path().apply {
                moveTo(half, size.height)
                lineTo(half, half + r)
                arcTo(
                    rect = Rect(half, half, half + 2f * r, half + 2f * r),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(size.width - half - r, half)
                arcTo(
                    rect = Rect(size.width - half - 2f * r, half, size.width - half, half + 2f * r),
                    startAngleDegrees = 270f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                lineTo(size.width - half, size.height)
            }
            drawPath(path = path, color = borderColor, style = style)
        }
        isLast -> {
            val path = Path().apply {
                moveTo(half, 0f)
                lineTo(half, size.height - half - r)
                arcTo(
                    rect = Rect(half, size.height - half - 2f * r, half + 2f * r, size.height - half),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = -90f,
                    forceMoveTo = false
                )
                lineTo(size.width - half - r, size.height - half)
                arcTo(
                    rect = Rect(
                        size.width - half - 2f * r,
                        size.height - half - 2f * r,
                        size.width - half,
                        size.height - half
                    ),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = -90f,
                    forceMoveTo = false
                )
                lineTo(size.width - half, 0f)
            }
            drawPath(path = path, color = borderColor, style = style)
        }
        else -> {
            drawLine(
                color = borderColor,
                start = Offset(half, 0f),
                end = Offset(half, size.height),
                strokeWidth = strokePx
            )
            drawLine(
                color = borderColor,
                start = Offset(size.width - half, 0f),
                end = Offset(size.width - half, size.height),
                strokeWidth = strokePx
            )
        }
    }
}
