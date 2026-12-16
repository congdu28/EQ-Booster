package com.congdu28.eqbooster.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.congdu28.eqbooster.model.SpeakerType
import com.congdu28.eqbooster.ui.components.IosGroupedCard
import com.congdu28.eqbooster.ui.components.IosLargeHeader
import com.congdu28.eqbooster.ui.components.IosSectionHeader
import com.congdu28.eqbooster.ui.components.MiniCurvePreview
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

    val filteredProfiles = remember(profiles, searchQuery, selectedBrandId) {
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IosLargeHeader(
                title = "Thiết bị",
                subtitle = "Cấu hình tối ưu theo từng dòng điện thoại & tai nghe"
            )
        }

        // Auto-detected Device Card
        item {
            IosGroupedCard(highlightBorderColor = c.accent.copy(alpha = 0.4f)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ĐIỆN THOẠI CỦA BẠN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.accent
                    )
                    Text(
                        text = detectedDevice.displayName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                    Text(
                        text = "Khuyên dùng: ${detectedDevice.matchedProfile.brandName} • ${detectedDevice.matchedProfile.modelName}",
                        fontSize = 13.sp,
                        color = c.textSecondary
                    )
                    val alreadyApplied = selectedProfileId == detectedDevice.matchedProfile.id
                    Button(
                        onClick = onApplyDetectedProfile,
                        enabled = !alreadyApplied,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accent,
                            contentColor = c.onAccent,
                            disabledContainerColor = c.surfaceElevated,
                            disabledContentColor = c.green
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (alreadyApplied) "Đang áp dụng cấu hình chuẩn cho máy" else "Áp dụng cấu hình tự động cho máy này",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // iOS-style Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text("Tìm hãng, dòng máy hoặc tai nghe (AirPods, JBL, Samsung...)", fontSize = 13.sp, color = c.textTertiary)
                },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = c.textSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = c.surface,
                    unfocusedContainerColor = c.surface,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Brand Filter Pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(brands) { (brandId, brandLabel) ->
                    val selected = brandId == selectedBrandId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) c.accent else c.surface)
                            .clickable { selectedBrandId = brandId }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = brandLabel,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) c.onAccent else c.textSecondary
                        )
                    }
                }
            }
        }

        item {
            IosSectionHeader("Danh sách cấu hình (${filteredProfiles.size})")
        }

        items(filteredProfiles, key = { it.id }) { profile ->
            val isSelected = profile.id == selectedProfileId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectProfile(profile.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) c.accentSoft else c.surface
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.2.dp else 0.5.dp,
                    color = if (isSelected) c.accent else c.separator.copy(alpha = 0.6f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile.brandName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = c.accent
                            )
                            val badgeColor = when (profile.speakerType) {
                                SpeakerType.STEREO -> c.green
                                SpeakerType.MONO -> c.orange
                                SpeakerType.SIGNATURE -> c.orange
                                SpeakerType.HEADPHONE -> c.purple
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = profile.speakerType.label,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = badgeColor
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
                            fontSize = 12.sp,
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
                            accentColor = if (isSelected) c.accent else c.orange,
                            modifier = Modifier
                                .width(84.dp)
                                .height(42.dp)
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

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}
