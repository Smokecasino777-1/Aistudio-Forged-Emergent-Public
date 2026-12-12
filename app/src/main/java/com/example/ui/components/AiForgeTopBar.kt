package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.example.AppNavDestination
import com.example.ai.ConnectivityHealthLevel
import com.example.ai.TunnelHealthState
import com.example.auth.CustomerAuthManager
import com.example.auth.CustomerUser
import com.example.ui.theme.*

@Composable
fun AiForgeTopBar(
    currentDestination: AppNavDestination,
    customerUser: CustomerUser,
    remainingAllowance: Int,
    maxAllowance: Int,
    isUnlimitedAdmin: Boolean = false,
    isSplitWorkspaceActive: Boolean = false,
    currentThemeMode: AppThemeMode = AppThemeMode.CYBER_DARK,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    tunnelHealthState: TunnelHealthState? = null,
    onConnectivityBadgeClick: () -> Unit = {},
    onToggleSplitWorkspace: (() -> Unit)? = null,
    onNavigateDestination: ((AppNavDestination) -> Unit)? = null,
    onMenuClick: () -> Unit = {},
    onProfileClick: () -> Unit,
    onBillingClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onAdminConsoleClick: () -> Unit = {},
    onLoginClick: () -> Unit,
    onLogoClick: () -> Unit,
    onCameraClick: () -> Unit = {},
    onLimitsPillClick: () -> Unit = {},
    onAiPowerHubClick: () -> Unit = {},
    onAppDebuggerClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var overflowExpanded by remember { mutableStateOf(false) }
    val isMaxAnimations by CinematicModeState.isMaxAnimationsEnabled.collectAsState()
    val densityState = LocalDensityState.current
    val isSpacious = densityState.mode == UiDensityMode.EXPANDED
    val isLightTheme = currentThemeMode == AppThemeMode.DAYLIGHT_SYNTH
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)
    val topBarSurfaceColor = if (isLightTheme) Color(0xFFF1F5F9).copy(alpha = 0.95f) else BgSecondary.copy(alpha = 0.54f)
    val topBarTitleColor = if (isLightTheme) Color(0xFF0F172A) else TextPrimary
    val topBarTaglineColor = if (isLightTheme) Color(0xFF0369A1) else TextSecondary
    val pillBgColor = if (isLightTheme) Color(0xFFE2E8F0) else Color(0x52041810)
    val hairlineColor = if (isLightTheme) Color(0xFFCBD5E1) else OutlineSubtle
    val isMasterAdmin = customerUser.isLoggedIn &&
        customerUser.isAdmin &&
        customerUser.email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(topBarSurfaceColor)
            .statusBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 6.dp)
        ) {
            val showTagline = maxWidth >= 340.dp
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Drawer button + AF Matrix emblem + AiForge title
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = {
                            com.example.audio.ImmersiveAudioManager.playClickSound()
                            onMenuClick()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_bar_drawer_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open navigation drawer",
                            tint = CyanPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                com.example.audio.ImmersiveAudioManager.playSynthPulse()
                                onLogoClick()
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(CyanPrimary.copy(alpha = 0.14f))
                                .border(1.2.dp, CyanPrimary.copy(alpha = 0.72f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "AF",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isLightTheme) Color(0xFF007A87) else CyanPrimary
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = "AiForge",
                                style = if (isLightTheme) {
                                    androidx.compose.ui.text.TextStyle.Default
                                } else {
                                    backlitTitleStyle(glowColor = EmeraldAccent, blurRadius = 12f)
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = topBarTitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 20.sp
                            )
                            if (showTagline) {
                                Text(
                                    text = "Forged With Intelligence • Made By AI",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = topBarTaglineColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 11.sp,
                                    modifier = Modifier.testTag("top_bar_brand_tagline")
                                )
                            }
                        }
                    }
                }

                // Right: Admin Status (Owner only) + Billing/Credits Pill + Theme + Settings + Overflow
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    if (isMasterAdmin) {
                        val activeHealth = tunnelHealthState ?: remember { TunnelHealthState() }
                        val isHealthy = activeHealth.overallLevel == ConnectivityHealthLevel.ONLINE
                        val dotColor = if (isHealthy) EmeraldAccent else WarningAmber
                        val isRobo = remember {
                            android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
                        }
                        val pulseAlpha = if (!isHealthy && !isRobo) {
                            val transition = rememberInfiniteTransition(label = "admin_health_pulse")
                            transition.animateFloat(
                                initialValue = 0.50f,
                                targetValue = 1.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(900),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "admin_health_dot_alpha"
                            ).value
                        } else {
                            1.0f
                        }
                        val statusA11yText =
                            "AI Studio API and WebSocket tunnel status: ${activeHealth.overallLevel.displayTitle}, ${activeHealth.badgeLabel}"

                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable {
                                    com.example.audio.ImmersiveAudioManager.playClickSound()
                                    onConnectivityBadgeClick()
                                }
                                .padding(horizontal = 2.dp)
                                .semantics(mergeDescendants = true) {
                                    contentDescription = statusA11yText
                                }
                                .testTag("top_bar_connectivity_status_badge"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(pillBgColor)
                                    .border(1.dp, dotColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .graphicsLayer { alpha = pulseAlpha }
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = activeHealth.badgeLabel,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    color = dotColor
                                )
                            }
                        }
                    }

                    // Billing / Credits Pill
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = {
                                com.example.audio.ImmersiveAudioManager.playClickSound()
                                onLimitsPillClick()
                            })
                            .padding(horizontal = 3.dp)
                            .testTag("top_bar_limits_pill_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pillBgColor)
                                .border(
                                    1.dp,
                                    when {
                                        isUnlimitedAdmin -> VioletAccent.copy(alpha = 0.75f)
                                        !customerUser.isLoggedIn -> ErrorCrimson.copy(alpha = 0.75f)
                                        else -> OutlineSubtle
                                    },
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = "Billing and credits",
                                tint = when {
                                    isUnlimitedAdmin -> VioletAccent
                                    !customerUser.isLoggedIn -> ErrorCrimson
                                    remainingAllowance > 0 -> CyanPrimary
                                    else -> ErrorCrimson
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when {
                                    isUnlimitedAdmin -> "PRO"
                                    !customerUser.isLoggedIn -> "LOCK"
                                    else -> "$remainingAllowance"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = topBarTitleColor
                            )
                        }
                    }

                    // Theme Toggle Button
                    IconButton(
                        onClick = {
                            com.example.audio.ImmersiveAudioManager.playClickSound()
                            onThemeModeChange(
                                if (isLightTheme) AppThemeMode.CYBER_DARK else AppThemeMode.DAYLIGHT_SYNTH
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_bar_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isLightTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = if (isLightTheme) "Switch to Dark Theme" else "Switch to Light Theme",
                            tint = if (isLightTheme) Color(0xFF4338CA) else WarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Settings Shortcut Button
                    IconButton(
                        onClick = {
                            com.example.audio.ImmersiveAudioManager.playClickSound()
                            onSettingsClick()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_bar_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Open Settings",
                            tint = if (currentDestination == AppNavDestination.SETTINGS) CyanPrimary else topBarTitleColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Overflow Menu
                    Box {
                        IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_bar_overflow_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More tools and workspaces",
                                tint = topBarTitleColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                            modifier = Modifier
                                .background(CyberDrawerSurface)
                                .border(1.dp, OutlineSubtle, RoundedCornerShape(14.dp))
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (customerUser.isLoggedIn) "Account (${customerUser.displayName})" else "Sign In",
                                        fontSize = 14.sp,
                                        color = CyanPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.AccountCircle, contentDescription = null, tint = CyanPrimary)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    if (customerUser.isLoggedIn) onProfileClick() else onLoginClick()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("top_bar_customer_button")
                            )

                            DropdownMenuItem(
                                text = {
                                    Text("Plans & Billing", fontSize = 14.sp, color = EmeraldAccent, fontWeight = FontWeight.SemiBold)
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = EmeraldAccent)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onBillingClick()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("top_bar_billing_menu_item")
                            )

                            DropdownMenuItem(
                                text = {
                                    Text("Matrix Live Wallpaper", fontSize = 14.sp, color = CyanPrimary, fontWeight = FontWeight.SemiBold)
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = CyanPrimary)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    com.example.audio.ImmersiveAudioManager.playClickSound()
                                    com.example.wallpaper.setMatrixLiveWallpaper(context)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("top_bar_live_wallpaper_button")
                            )

                            DropdownMenuItem(
                                text = {
                                    Text("CameraX Capture", fontSize = 14.sp, color = TextPrimary)
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        tint = if (currentDestination == AppNavDestination.CAMERA) CyanPrimary else TextSecondary
                                    )
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onCameraClick()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("top_bar_camera_button")
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isSpacious) "Density: Spacious" else "Density: Compact",
                                        fontSize = 14.sp,
                                        color = TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isSpacious) Icons.Default.AspectRatio else Icons.Default.Compress,
                                        contentDescription = null,
                                        tint = CyanPrimary
                                    )
                                },
                                onClick = {
                                    com.example.audio.ImmersiveAudioManager.playClickSound()
                                    densityState.toggleMode()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("top_bar_density_toggle_button")
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isMaxAnimations) "Max 4K + Animations (ON)" else "Enable Max 4K + Animations",
                                        fontSize = 14.sp,
                                        color = if (isMaxAnimations) EmeraldAccent else TextPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isMaxAnimations) EmeraldAccent else CyanPrimary
                                    )
                                },
                                onClick = {
                                    com.example.audio.ImmersiveAudioManager.playSynthPulse()
                                    CinematicModeState.setMaxVisualAndPerformancePreset()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("top_bar_max_visuals_button")
                            )

                            if (onToggleSplitWorkspace != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isSplitWorkspaceActive) "Exit Side-by-Side" else "Side-by-Side Workspace",
                                            fontSize = 14.sp,
                                            color = VioletAccent
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.ViewSidebar, contentDescription = null, tint = VioletAccent)
                                    },
                                    onClick = {
                                        overflowExpanded = false
                                        onToggleSplitWorkspace()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("top_bar_split_workspace_button")
                                )
                            }

                            if (onNavigateDestination != null) {
                                HorizontalDivider(color = OutlineSubtle)
                                DropdownMenuItem(
                                    text = { Text("Sell Studio", fontSize = 14.sp, color = EmeraldAccent) },
                                    leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null, tint = EmeraldAccent) },
                                    onClick = {
                                        overflowExpanded = false
                                        onNavigateDestination(AppNavDestination.SELL)
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("overflow_nav_SELL")
                                )
                                DropdownMenuItem(
                                    text = { Text("Creator Zone", fontSize = 14.sp, color = CyanPrimary) },
                                    leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null, tint = CyanPrimary) },
                                    onClick = {
                                        overflowExpanded = false
                                        onNavigateDestination(AppNavDestination.SOCIAL_HUB)
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("overflow_nav_SOCIAL_HUB")
                                )
                                DropdownMenuItem(
                                    text = { Text("3D STL Viewer", fontSize = 14.sp, color = WarningAmber) },
                                    leadingIcon = { Icon(Icons.Default.ViewInAr, contentDescription = null, tint = WarningAmber) },
                                    onClick = {
                                        overflowExpanded = false
                                        onNavigateDestination(AppNavDestination.VIEWER_3D)
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("overflow_nav_VIEWER_3D")
                                )
                                DropdownMenuItem(
                                    text = { Text("Video Timeline Editor", fontSize = 14.sp, color = CyanPrimary) },
                                    leadingIcon = { Icon(Icons.Default.Movie, contentDescription = null, tint = CyanPrimary) },
                                    onClick = {
                                        overflowExpanded = false
                                        onNavigateDestination(AppNavDestination.EDITOR)
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("overflow_nav_EDITOR")
                                )
                            }

                            if (isMasterAdmin) {
                                HorizontalDivider(color = OutlineSubtle)
                                DropdownMenuItem(
                                    text = { Text("App Debugger & Cleanup", fontSize = 14.sp, color = EmeraldAccent) },
                                    leadingIcon = { Icon(Icons.Default.BugReport, contentDescription = null, tint = EmeraldAccent) },
                                    onClick = {
                                        overflowExpanded = false
                                        com.example.audio.ImmersiveAudioManager.playClickSound()
                                        onAppDebuggerClick()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("top_bar_app_debugger_button")
                                )
                                DropdownMenuItem(
                                    text = { Text("AI Engine Power Hub", fontSize = 14.sp, color = VioletAccent) },
                                    leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null, tint = VioletAccent) },
                                    onClick = {
                                        overflowExpanded = false
                                        com.example.audio.ImmersiveAudioManager.playClickSound()
                                        onAiPowerHubClick()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("top_bar_ai_power_hub_button")
                                )
                                if (customerUser.isAdmin) {
                                    DropdownMenuItem(
                                        text = { Text("Admin Console", fontSize = 14.sp, color = VioletAccent) },
                                        leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = VioletAccent) },
                                        onClick = {
                                            overflowExpanded = false
                                            onAdminConsoleClick()
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("top_bar_admin_console_button")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    if (isLightTheme) {
                        androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(hairlineColor, hairlineColor))
                    } else {
                        aiPulse.edgeBrush(EmeraldAccent, CyanPrimary)
                    }
                )
        )
    }
}
