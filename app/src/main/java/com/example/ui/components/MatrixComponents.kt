package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ImmersiveAudioManager
import com.example.ui.theme.BgPrimary
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IceWhite
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.ProvideSharedAiEdgePulse
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.neonEdgeBloom
import com.example.ui.theme.rememberAiEdgePulse

/**
 * Deep Matrix digital-rain & animated fractal lightning cinematic backdrop with always-on
 * glowing perimeter edge lighting and synchronized storm flash response.
 */
@Composable
fun MatrixCinematicBackground(
    modifier: Modifier = Modifier,
    showMatrixRain: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    if (LocalIsInCyberBackground.current) {
        Box(modifier = modifier, content = content)
        return
    }

    val atmosphericBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF010503),
                BgPrimary,
                Color(0xFF020B07)
            )
        )
    }

    CompositionLocalProvider(LocalIsInCyberBackground provides true) {
        ProvideSharedAiEdgePulse(idleAlpha = 0.78f) {
            val aiPulse = rememberAiEdgePulse(idleAlpha = 0.78f)
            val stormFlash = aiPulse.stormFlashIntensity
            val surging = aiPulse.isActive || stormFlash > 0.14f
            val screenRimBrush = aiPulse.edgeBrush(EmeraldAccent, CyanPrimary)

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(atmosphericBrush)
            ) {
                if (showMatrixRain) {
                    Box(modifier = Modifier.fillMaxSize().alpha(0.90f)) {
                        com.example.wallpaper.MatrixRain(modifier = Modifier.fillMaxSize())
                    }
                }

                // Subtle atmospheric emerald/cyan storm glow tint around screen edges
                if (stormFlash > 0.04f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        EmeraldAccent.copy(alpha = (0.09f * stormFlash).coerceIn(0f, 0.12f))
                                    )
                                )
                            )
                    )
                }

                content()

                // Ambient glowing perimeter screen edge lighting (always visible, surges on lightning)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .neonEdgeBloom(
                            cornerRadius = 0.dp,
                            primaryAccent = EmeraldAccent,
                            secondaryAccent = CyanPrimary,
                            intensity = 0.85f + 0.65f * stormFlash,
                            isPulsing = surging
                        )
                        .border(
                            width = if (surging) (1.8f * aiPulse.borderWidthScale).coerceAtMost(3.2f).dp else 1.5.dp,
                            brush = screenRimBrush,
                            shape = RectangleShape
                        )
                )

                if (aiPulse.isActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(2.5.dp, aiPulse.edgeBrush(CyanPrimary, EmeraldAccent), shape = RectangleShape)
                            .testTag("aiforge_active_edge_pulse_frame")
                    )
                }
            }
        }
    }
}

@Composable
fun MatrixGlassCard(
    modifier: Modifier = Modifier,
    accent: Color = OutlineSubtle,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember { RoundedCornerShape(20.dp) }
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)
    val stormFlash = aiPulse.stormFlashIntensity
    val surging = aiPulse.isActive || stormFlash > 0.16f
    val primaryRim = if (accent == OutlineSubtle) EmeraldAccent else accent
    val secondaryRim = if (primaryRim == EmeraldAccent) CyanPrimary else EmeraldAccent
    val borderBrush = remember(aiPulse, primaryRim, secondaryRim) {
        aiPulse.edgeBrush(primaryRim, secondaryRim)
    }
    val surfaceBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0x4004160E),
                Color(0x2E020B07)
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neonEdgeBloom(
                cornerRadius = 20.dp,
                primaryAccent = primaryRim,
                secondaryAccent = secondaryRim,
                intensity = (if (surging) 1.12f else 0.82f) + 0.35f * stormFlash,
                isPulsing = surging
            )
            .clip(shape)
            .border(
                width = if (surging) (1.4f * aiPulse.borderWidthScale).coerceAtMost(2.5f).dp else 1.25.dp,
                brush = borderBrush,
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable {
                        ImmersiveAudioManager.playClickSound()
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .background(surfaceBrush)
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NeonPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null
) {
    val haptic = LocalHapticFeedback.current
    val shape = remember { RoundedCornerShape(16.dp) }
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.90f)
    val stormFlash = aiPulse.stormFlashIntensity
    val gradientBrush = remember(enabled) {
        if (enabled) {
            Brush.horizontalGradient(listOf(EmeraldAccent, CyanPrimary))
        } else {
            Brush.horizontalGradient(
                listOf(
                    EmeraldAccent.copy(alpha = 0.35f),
                    CyanPrimary.copy(alpha = 0.35f)
                )
            )
        }
    }
    val rimBrush = remember(enabled) {
        Brush.horizontalGradient(
            listOf(
                IceWhite.copy(alpha = if (enabled) 0.92f else 0.35f),
                CyanPrimary.copy(alpha = if (enabled) 0.95f else 0.35f),
                EmeraldAccent.copy(alpha = if (enabled) 0.95f else 0.35f)
            )
        )
    }

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            ImmersiveAudioManager.playSynthPulse()
            onClick()
        },
        enabled = enabled && !isLoading,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color(0xFF02140B),
            disabledContainerColor = Color.Transparent,
            disabledContentColor = Color(0xFF02140B).copy(alpha = 0.65f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(
                if (enabled) {
                    Modifier.neonEdgeBloom(
                        cornerRadius = 16.dp,
                        primaryAccent = EmeraldAccent,
                        secondaryAccent = CyanPrimary,
                        intensity = 0.95f + 0.35f * stormFlash,
                        isPulsing = aiPulse.isActive || stormFlash > 0.16f
                    )
                } else Modifier
            )
            .clip(shape)
            .background(gradientBrush)
            .border(1.4.dp, rimBrush, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color(0xFF02140B),
                    strokeWidth = 2.4.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Working...",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF02140B)
                )
            } else {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF02140B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF02140B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun GlassOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    accent: Color = CyanPrimary
) {
    val haptic = LocalHapticFeedback.current
    val shape = remember { RoundedCornerShape(16.dp) }
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.78f)
    val secondary = if (accent == EmeraldAccent) CyanPrimary else EmeraldAccent
    val borderBrush = aiPulse.edgeBrush(accent, secondary)

    OutlinedButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            ImmersiveAudioManager.playClickSound()
            onClick()
        },
        enabled = enabled,
        shape = shape,
        border = BorderStroke(1.3.dp, borderBrush),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color(0x3D04150D),
            contentColor = accent
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .neonEdgeBloom(
                cornerRadius = 16.dp,
                primaryAccent = accent,
                secondaryAccent = secondary,
                intensity = 0.72f + 0.30f * aiPulse.stormFlashIntensity,
                isPulsing = aiPulse.isActive
            )
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = backlitTitleStyle(glowColor = accent, blurRadius = 10f, base = MaterialTheme.typography.labelLarge),
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    switchTestTag: String? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = backlitTitleStyle(glowColor = EmeraldAccent, blurRadius = 10f, base = MaterialTheme.typography.titleSmall),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = BgPrimary,
                checkedTrackColor = EmeraldAccent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceCard,
                uncheckedBorderColor = OutlineSubtle
            ),
            modifier = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
        )
    }
}

@Composable
fun StylePresetChips(
    presets: List<String>,
    selected: String,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { preset ->
            val isSelected = selected == preset
            FilterChip(
                selected = isSelected,
                onClick = {
                    ImmersiveAudioManager.playClickSound()
                    onSelected(preset)
                },
                label = {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldAccent.copy(alpha = 0.22f),
                    selectedLabelColor = EmeraldAccent,
                    containerColor = Color(0x4204150D),
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = OutlineSubtle,
                    selectedBorderColor = EmeraldAccent.copy(alpha = 0.90f)
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("style_preset_chip_$preset")
            )
        }
    }
}

@Composable
fun GenerationOptionsRow(
    items: List<Pair<String, String>>,
    onOptionClick: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (label, value) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0x4004140D),
                        border = BorderStroke(1.1.dp, OutlineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .neonEdgeBloom(
                                cornerRadius = 16.dp,
                                primaryAccent = EmeraldAccent,
                                secondaryAccent = CyanPrimary,
                                intensity = 0.65f
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                if (onOptionClick != null) {
                                    Modifier.clickable {
                                        ImmersiveAudioManager.playClickSound()
                                        onOptionClick(label)
                                    }
                                } else Modifier
                            )
                            .testTag("gen_option_${label.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = value,
                                style = backlitTitleStyle(glowColor = CyanPrimary, blurRadius = 10f, base = MaterialTheme.typography.titleSmall),
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun DashboardMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    MatrixGlassCard(
        modifier = modifier,
        accent = accent,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = backlitTitleStyle(glowColor = accent, blurRadius = 10f, base = MaterialTheme.typography.labelLarge),
                color = TextSecondary
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = backlitTitleStyle(glowColor = accent, blurRadius = 12f, base = MaterialTheme.typography.titleLarge),
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color = CyanPrimary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    MatrixGlassCard(
        modifier = modifier.heightIn(min = 104.dp),
        accent = accent,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = backlitTitleStyle(glowColor = accent, blurRadius = 10f, base = MaterialTheme.typography.titleSmall),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
