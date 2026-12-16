package com.congdu28.eqbooster.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.ui.components.DeviceBrandIcon
import com.congdu28.eqbooster.ui.components.IosActionButton
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosPillChip
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.MiniCurvePreview
import com.congdu28.eqbooster.ui.components.iosPressable
import com.congdu28.eqbooster.ui.theme.EqTheme

@OptIn(ExperimentalLayoutApi::class)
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "dev_header") {
            IosLargeHeader(
                title = "Thiết bị",
                subtitle = "Tối ưu đường cong âm học theo từng dòng máy & tai nghe"
            )
        }

        // Auto-detected Device Card
        item(key = "dev_detected_card") {
            val matched = detectedDevice.matchedProfile
            IosGroupedCard(highlightBorderColor = c.accent.copy(alpha = 0.35f)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DeviceBrandIcon(
                            profileId = matched.id,
                            brandId = matched.brandId,
                            speakerType = matched.speakerType,
                            selected = selectedProfileId == matched.id
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "ĐIỆN THOẠI CỦA BẠN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = c.accent
                            )
                            Text(
                                text = detectedDevice.displayName,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = "Khuyên dùng: ${matched.brandName} • ${matched.modelName}",
                        fontSize = 13.sp,
                        color = c.textSecondary
                    )
                    val alreadyApplied = selectedProfileId == matched.id
                    IosActionButton(
                        label = if (alreadyApplied) "Đang áp dụng cấu hình chuẩn cho máy" else "Áp dụng cấu hình tự động",
                        isPrimary = !alreadyApplied,
                        enabled = !alreadyApplied,
                        onClick = onApplyDetectedProfile
                    )
                }
            }
        }

        // iOS Search Bar
        item(key = "dev_search_bar") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text("Tìm hãng, dòng máy hoặc tai nghe...", fontSize = 14.sp, color = c.textTertiary)
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = c.textSecondary) },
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
        }

        item(key = "dev_list_header") {
            IosSectionHeader(
                title = "Danh sách cấu hình",
                trailingText = "${filteredProfiles.size} mẫu"
            )
        }

        items(filteredProfiles, key = { it.id }) { profile ->
            val isSelected = profile.id == selectedProfileId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .iosPressable(hapticOnClick = true) { onSelectProfile(profile.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) c.accentSoft else c.surface
                ),
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.dp else 0.75.dp,
                    color = if (isSelected) c.accent else c.separator
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DeviceBrandIcon(
                        profileId = profile.id,
                        brandId = profile.brandId,
                        speakerType = profile.speakerType,
                        selected = isSelected
                    )

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = profile.brandName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.accent
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(c.surfaceElevated)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = profile.speakerType.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = c.textSecondary
                                )
                            }
                        }

                        Text(
                            text = profile.modelName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile.description,
                            fontSize = 11.sp,
                            color = c.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MiniCurvePreview(
                            bandsDb = profile.correctionCurve,
                            accentColor = if (isSelected) c.accent else c.textSecondary,
                            modifier = Modifier
                                .width(68.dp)
                                .height(38.dp)
                        )
                        if (isSelected) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = c.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Đang dùng",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.accent
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
