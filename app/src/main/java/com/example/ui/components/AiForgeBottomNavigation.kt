package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppNavDestination
import com.example.ui.theme.*

private data class PrimaryBottomNavItem(
    val destination: AppNavDestination,
    val label: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector,
    val accentColor: Color
)

private val PrimaryNavItems = listOf(
    PrimaryBottomNavItem(
        destination = AppNavDestination.HOME,
        label = "Home",
        filledIcon = Icons.Filled.Home,
        outlinedIcon = Icons.Outlined.Home,
        accentColor = CyanPrimary
    ),
    PrimaryBottomNavItem(
        destination = AppNavDestination.CREATE,
        label = "Create",
        filledIcon = Icons.Filled.AutoAwesome,
        outlinedIcon = Icons.Outlined.AutoAwesome,
        accentColor = CyanPrimary
    ),
    PrimaryBottomNavItem(
        destination = AppNavDestination.AI_STUDIO,
        label = "Studio",
        filledIcon = Icons.Filled.Tune,
        outlinedIcon = Icons.Outlined.Tune,
        accentColor = EmeraldAccent
    ),
    PrimaryBottomNavItem(
        destination = AppNavDestination.ASSISTANT,
        label = "Assistant",
        filledIcon = Icons.Filled.SmartToy,
        outlinedIcon = Icons.Outlined.SmartToy,
        accentColor = VioletAccent
    ),
    PrimaryBottomNavItem(
        destination = AppNavDestination.LIBRARY,
        label = "Library",
        filledIcon = Icons.Filled.PhotoLibrary,
        outlinedIcon = Icons.Outlined.PhotoLibrary,
        accentColor = CyanPrimary
    )
)

@Composable
fun AiForgeBottomNavigation(
    currentDestination: AppNavDestination,
    onDestinationSelected: (AppNavDestination) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = BgSecondary.copy(alpha = 0.56f),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(aiPulse.edgeBrush(EmeraldAccent, CyanPrimary))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(66.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrimaryNavItems.forEach { item ->
                    val isSelected = currentDestination == item.destination
                    val tintColor = if (isSelected) item.accentColor else TextSecondary

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 2.dp, vertical = 5.dp)
                            .then(
                                if (isSelected) {
                                    Modifier.neonEdgeBloom(
                                        cornerRadius = 14.dp,
                                        primaryAccent = item.accentColor,
                                        secondaryAccent = EmeraldAccent,
                                        intensity = 0.85f
                                    )
                                } else Modifier
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) item.accentColor.copy(alpha = 0.16f) else Color.Transparent
                            )
                            .border(
                                width = if (isSelected) 1.2.dp else 0.dp,
                                color = if (isSelected) item.accentColor.copy(alpha = 0.78f) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .semantics { selected = isSelected }
                            .clickable(role = Role.Tab) {
                                com.example.util.HapticHelper.performSelection(haptic)
                                com.example.audio.ImmersiveAudioManager.playClickSound()
                                onDestinationSelected(item.destination)
                            }
                            .testTag("nav_item_${item.destination.name}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.filledIcon else item.outlinedIcon,
                            contentDescription = item.label,
                            modifier = Modifier.size(22.dp),
                            tint = tintColor
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = tintColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiForgeNavigationRail(
    currentDestination: AppNavDestination,
    onDestinationSelected: (AppNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)

    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(86.dp)
            .neonEdgeBloom(
                cornerRadius = 18.dp,
                primaryAccent = EmeraldAccent,
                secondaryAccent = CyanPrimary,
                intensity = 0.80f
            )
            .border(
                1.4.dp,
                aiPulse.edgeBrush(EmeraldAccent, CyanPrimary),
                RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
            )
            .testTag("aiforge_adaptive_navigation_rail"),
        shape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp),
        color = BgSecondary.copy(alpha = 0.56f),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryNavItems.forEach { item ->
                val isSelected = currentDestination == item.destination
                val tintColor = if (isSelected) item.accentColor else TextSecondary

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) item.accentColor.copy(alpha = 0.18f) else Color.Transparent
                        )
                        .border(
                            width = if (isSelected) 1.2.dp else 0.dp,
                            color = if (isSelected) item.accentColor.copy(alpha = 0.78f) else Color.Transparent,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .semantics { selected = isSelected }
                        .clickable(role = Role.Tab) {
                            com.example.util.HapticHelper.performSelection(haptic)
                            com.example.audio.ImmersiveAudioManager.playClickSound()
                            onDestinationSelected(item.destination)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("nav_item_${item.destination.name}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isSelected) item.filledIcon else item.outlinedIcon,
                        contentDescription = item.label,
                        modifier = Modifier.size(22.dp),
                        tint = tintColor
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = tintColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
