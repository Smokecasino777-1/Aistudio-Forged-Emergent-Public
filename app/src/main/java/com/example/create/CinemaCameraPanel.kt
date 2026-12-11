package com.example.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.CinemaCameraConfig
import com.example.ai.CinemaCameraMotion
import com.example.ai.CinemaFilmLook
import com.example.ai.CinemaLens
import com.example.ai.CinemaLighting
import com.example.ai.CinemaQualityTier
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Clean 1-tap Realistic Cinema mode bar with an expandable Cinema Camera drawer
 * (Fast 1K / Pro Cinema 2K / Pro Cinema 4K, Lens, Lighting, Film Look, and Video Camera Motion + Engine).
 */
@Composable
fun CinemaCameraControlPanel(
    config: CinemaCameraConfig,
    onConfigChange: (CinemaCameraConfig) -> Unit,
    isVideoMode: Boolean,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    accentColor: Color = NeonCyan,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cinema_camera_panel_card"),
        colors = CardDefaults.cardColors(containerColor = CyberSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (config.realisticModeEnabled) 1.6.dp else 1.dp,
            color = if (config.realisticModeEnabled) accentColor.copy(alpha = 0.85f) else CyberBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top 1-Tap Realistic Cinema Bar + Expandable Cinema Camera Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isVideoMode) Icons.Default.Movie else Icons.Default.CameraAlt,
                        contentDescription = "Realistic Cinema Mode",
                        tint = if (config.realisticModeEnabled) accentColor else TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Realistic Cinema",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = if (config.realisticModeEnabled) accentColor else TextPrimary,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (config.qualityTier == CinemaQualityTier.FAST_1K) {
                                            NeonLime.copy(alpha = 0.16f)
                                        } else {
                                            NeonAmber.copy(alpha = 0.22f)
                                        },
                                        RoundedCornerShape(6.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (config.qualityTier == CinemaQualityTier.FAST_1K) NeonLime else NeonAmber,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = config.qualityTier.badge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = if (config.qualityTier == CinemaQualityTier.FAST_1K) NeonLime else NeonAmber
                                )
                            }
                        }
                        Text(
                            text = if (config.realisticModeEnabled) {
                                config.summaryChipText(includeMotion = isVideoMode)
                            } else {
                                "Standard stylized prompt mode"
                            },
                            fontSize = 11.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Switch(
                    checked = config.realisticModeEnabled,
                    onCheckedChange = { enabled ->
                        onConfigChange(config.copy(realisticModeEnabled = enabled))
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CyberBackground,
                        checkedTrackColor = accentColor,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = CyberSurfaceVariant
                    ),
                    modifier = Modifier.testTag("cinema_realistic_toggle")
                )
            }

            // Quick Tier + Expand Cinema Camera Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CinemaQualityTier.entries.forEach { tier ->
                        val selected = config.qualityTier == tier
                        val tierColor = if (tier == CinemaQualityTier.FAST_1K) NeonLime else NeonAmber
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onConfigChange(config.copy(qualityTier = tier, realisticModeEnabled = true))
                            },
                            label = {
                                Text(
                                    text = tier.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tierColor.copy(alpha = 0.22f),
                                selectedLabelColor = tierColor,
                                containerColor = CyberSurfaceVariant,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cinema_tier_${tier.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isExpanded) accentColor.copy(alpha = 0.2f) else CyberSurfaceVariant)
                        .border(
                            1.dp,
                            if (isExpanded) accentColor else CyberBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onExpandedChange(!isExpanded) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("cinema_camera_expand_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = "Cinema Camera Controls",
                        tint = if (isExpanded) accentColor else TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Camera",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isExpanded) accentColor else TextPrimary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse Cinema Camera" else "Expand Cinema Camera",
                        tint = if (isExpanded) accentColor else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expandable Pro Cinema Camera Drawer
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CyberBackground.copy(alpha = 0.65f))
                        .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                        .testTag("cinema_camera_drawer_content"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Cinema Lens
                    CinemaChipSectionLabel("CINEMA PRIME LENS")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CinemaLens.entries.forEach { lens ->
                            val selected = config.lens == lens
                            FilterChip(
                                selected = selected,
                                onClick = { onConfigChange(config.copy(lens = lens, realisticModeEnabled = true)) },
                                label = { Text(lens.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = CyberSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cinema_lens_${lens.name}")
                            )
                        }
                    }

                    // 2. Studio & Natural Lighting
                    CinemaChipSectionLabel("CINEMA LIGHTING")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CinemaLighting.entries.forEach { lighting ->
                            val selected = config.lighting == lighting
                            FilterChip(
                                selected = selected,
                                onClick = { onConfigChange(config.copy(lighting = lighting, realisticModeEnabled = true)) },
                                label = { Text(lighting.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonAmber.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonAmber,
                                    containerColor = CyberSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cinema_lighting_${lighting.name}")
                            )
                        }
                    }

                    // 3. Film Stock & Color Grade
                    CinemaChipSectionLabel("FILM STOCK & COLOR SCIENCE")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CinemaFilmLook.entries.forEach { look ->
                            val selected = config.filmLook == look
                            FilterChip(
                                selected = selected,
                                onClick = { onConfigChange(config.copy(filmLook = look, realisticModeEnabled = true)) },
                                label = { Text(look.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonViolet.copy(alpha = 0.25f),
                                    selectedLabelColor = NeonViolet,
                                    containerColor = CyberSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cinema_look_${look.name}")
                            )
                        }
                    }

                    // 4. Video-Specific Camera Motion & Video Engine Selector
                    if (isVideoMode) {
                        CinemaChipSectionLabel("CINEMA CAMERA MOTION")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CinemaCameraMotion.entries.forEach { motion ->
                                val selected = config.cameraMotion == motion
                                FilterChip(
                                    selected = selected,
                                    onClick = { onConfigChange(config.copy(cameraMotion = motion, realisticModeEnabled = true)) },
                                    label = { Text(motion.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonLime.copy(alpha = 0.22f),
                                        selectedLabelColor = NeonLime,
                                        containerColor = CyberSurfaceVariant,
                                        labelColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("cinema_motion_${motion.name}")
                                )
                            }
                        }

                        CinemaChipSectionLabel("REALISTIC VIDEO ENGINE")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NeonCyan.copy(alpha = 0.14f))
                                .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("cinema_video_engine_builtin")
                        ) {
                            Text(
                                text = "Built-in Gemini Cinema • gemini-omni-1.2-flash (Firebase AI + App Check)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaChipSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        color = TextMuted,
        fontFamily = FontFamily.Monospace
    )
}
