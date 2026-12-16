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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.congdu28.eqbooster.data.DetectedDeviceInfo
import com.congdu28.eqbooster.model.DeviceProfile
import com.congdu28.eqbooster.model.SpeakerType
import com.congdu28.eqbooster.ui.components.MiniCurvePreview
import com.congdu28.eqbooster.ui.theme.EqColors

@Composable
fun DeviceProfilesScreen(
    detectedDevice: DetectedDeviceInfo,
    profiles: List<DeviceProfile>,
    selectedProfileId: String,
    onSelectProfile: (String) -> Unit,
    onApplyDetectedProfile: () -> Unit
) {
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
            .background(EqColors.Obsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Auto-detected Device Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = EqColors.CardDark),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, EqColors.CyanAccent.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Thiết Bị Của Bạn (Tự Nhận Diện)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EqColors.CyanAccent
                    )
                    Text(
                        text = detectedDevice.displayName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = EqColors.TextPrimary
                    )
                    Text(
                        text = "Khuyến nghị: ${detectedDevice.matchedProfile.brandName} • ${detectedDevice.matchedProfile.modelName}",
                        fontSize = 13.sp,
                        color = EqColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val alreadyApplied = selectedProfileId == detectedDevice.matchedProfile.id
                        Button(
                            onClick = onApplyDetectedProfile,
                            enabled = !alreadyApplied,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EqColors.CyanAccent,
                                contentColor = EqColors.Obsidian,
                                disabledContainerColor = EqColors.SurfaceDark,
                                disabledContentColor = EqColors.EmeraldSafe
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (alreadyApplied) "Đang áp dụng cấu hình máy này" else "Dùng cấu hình tự động cho máy này",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Search Box
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Tìm hãng hoặc dòng máy (vd: Samsung A54, Redmi, JBL...)", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = EqColors.CyanAccent) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EqColors.CyanAccent,
                    unfocusedBorderColor = EqColors.CardBorder,
                    focusedContainerColor = EqColors.SurfaceDark,
                    unfocusedContainerColor = EqColors.SurfaceDark,
                    focusedTextColor = EqColors.TextPrimary,
                    unfocusedTextColor = EqColors.TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Brand Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(brands) { (brandId, brandLabel) ->
                    val selected = brandId == selectedBrandId
                    FilterChip(
                        selected = selected,
                        onClick = { selectedBrandId = brandId },
                        label = { Text(brandLabel, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EqColors.CyanAccent,
                            selectedLabelColor = EqColors.Obsidian,
                            containerColor = EqColors.CardDark,
                            labelColor = EqColors.TextSecondary
                        )
                    )
                }
            }
        }

        items(filteredProfiles, key = { it.id }) { profile ->
            val isSelected = profile.id == selectedProfileId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectProfile(profile.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) EqColors.CyanDim.copy(alpha = 0.4f) else EqColors.CardDark
                ),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) EqColors.CyanAccent else EqColors.CardBorder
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
                                color = EqColors.CyanAccent
                            )
                            val badgeColor = when (profile.speakerType) {
                                SpeakerType.STEREO -> EqColors.EmeraldSafe
                                SpeakerType.MONO -> EqColors.AmberWarn
                                SpeakerType.SIGNATURE -> EqColors.CoralAccent
                                SpeakerType.HEADPHONE -> androidx.compose.ui.graphics.Color(0xFFA78BFA)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor.copy(alpha = 0.16f))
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
                            fontWeight = FontWeight.Bold,
                            color = EqColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile.description,
                            fontSize = 12.sp,
                            color = EqColors.TextSecondary,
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
                            accentColor = if (isSelected) EqColors.CyanAccent else EqColors.CoralAccent,
                            modifier = Modifier
                                .width(84.dp)
                                .height(42.dp)
                        )
                        if (isSelected) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = EqColors.CyanAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Đang dùng",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = EqColors.CyanAccent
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
