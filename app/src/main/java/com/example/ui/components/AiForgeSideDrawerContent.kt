package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.AppNavDestination
import com.example.auth.CustomerAuthManager
import com.example.auth.CustomerUser
import com.example.data.sync.CloudSyncState
import com.example.ui.theme.*
import java.util.Locale

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation

@Composable
fun AiForgeSideDrawerContent(
    customerUser: CustomerUser,
    syncState: CloudSyncState,
    currentDestination: AppNavDestination,
    currentThemeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onToggleCloudSync: (Boolean) -> Unit,
    onGoogleSignInClick: () -> Unit,
    onManageSessionClick: () -> Unit,
    onAccountSettingsClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onNavigateToDestination: (AppNavDestination) -> Unit,
    onCloseDrawer: () -> Unit,
    authManager: CustomerAuthManager? = null
) {
    val context = LocalContext.current
    val resolvedAuthManager = remember(authManager, context) {
        authManager ?: CustomerAuthManager.getInstance(context)
    }
    var hiddenLogoTapCount by remember { mutableIntStateOf(0) }
    val isVerifiedAdminSession = remember(customerUser) {
        resolvedAuthManager.isAuthenticatedMasterAdmin()
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(com.example.ui.theme.CyberDrawerSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Drawer Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyberBackground)
                        .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                        .clickable {
                            hiddenLogoTapCount++
                            if (hiddenLogoTapCount >= 3) {
                                hiddenLogoTapCount = 0
                                onManageSessionClick()
                            }
                        }
                        .testTag("drawer_hidden_admin_spot"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "AF",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        color = NeonCyan
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "AiForge Command",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Forged With Intelligence • Made By AI",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NeonCyan
                    )
                }
            }

            IconButton(
                onClick = onCloseDrawer,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("drawer_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close navigation drawer",
                    tint = TextSecondary
                )
            }
        }

        // User Profile Details Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_user_profile_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (customerUser.isLoggedIn) NeonCyan.copy(alpha = 0.5f) else CyberBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Avatar
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CyberBackground)
                            .border(1.5.dp, if (customerUser.isLoggedIn) NeonCyan else CyberBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!customerUser.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = customerUser.photoUrl,
                                contentDescription = "User profile photo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = customerUser.avatarInitials,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if (customerUser.isLoggedIn) NeonCyan else TextMuted
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = customerUser.displayName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = customerUser.email,
                            fontSize = 13.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(NeonCyan.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = customerUser.authProvider,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .background(NeonLime.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = customerUser.planTier,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonLime
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "UID: ${customerUser.id}",
                    fontSize = 12.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "ACCOUNT SHORTCUTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ElevatedButton(
                        onClick = onGoogleSignInClick,
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonCyan,
                            contentColor = CyberBackground
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("drawer_google_signin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (customerUser.isLoggedIn) "Switch" else "Sign In",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onAccountSettingsClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        border = BorderStroke(1.dp, CyberBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("drawer_account_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = NeonCyan
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Account",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onManageSessionClick,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("drawer_manage_session_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ManageAccounts,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Session",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (customerUser.isLoggedIn) {
                        OutlinedButton(
                            onClick = onSignOutClick,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                            border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("drawer_sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sign Out",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // App Theme Toggles Section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_theme_section_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CyberBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (currentThemeMode == AppThemeMode.DAYLIGHT_SYNTH) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = NeonAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "APP THEME",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonAmber
                            )
                            Text(
                                text = currentThemeMode.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }

                    Switch(
                        checked = currentThemeMode != AppThemeMode.DAYLIGHT_SYNTH,
                        onCheckedChange = { darkEnabled ->
                            onThemeModeChange(
                                if (darkEnabled) AppThemeMode.CYBER_DARK else AppThemeMode.DAYLIGHT_SYNTH
                            )
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberBackground,
                            checkedTrackColor = NeonAmber,
                            uncheckedThumbColor = CyberBackground,
                            uncheckedTrackColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("drawer_theme_toggle_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        val isSelected = currentThemeMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) NeonCyan.copy(alpha = 0.15f) else CyberBackground.copy(alpha = 0.5f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) NeonCyan else CyberBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onThemeModeChange(mode) }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("drawer_theme_mode_${mode.name}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = if (isSelected) NeonCyan else TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = mode.label,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) NeonCyan else TextPrimary
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                            if (isSelected) {
                                Text(
                                    text = "ACTIVE",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan
                                )
                            }
                        }
                    }
                }
            }
        }

        // Matrix Live Wallpaper & Storm Controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.4.dp, ElectricBlue.copy(alpha = 0.72f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ELECTRIC RAIN & WALLPAPER",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan
                )
                Text(
                    text = "Electric Blue Storm Locked • 3-Layer Parallax Rain + Fractal Lightning",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                ElevatedButton(
                    onClick = {
                        com.example.audio.ImmersiveAudioManager.playClickSound()
                        onCloseDrawer()
                        com.example.wallpaper.setMatrixLiveWallpaper(context)
                    },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = ElectricBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("drawer_set_live_wallpaper_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Set Matrix Live Wallpaper",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Layout Density Mode Toggle (Compact vs Spacious)
        val densityController = LocalDensityState.current
        val isSpacious = densityController.mode == UiDensityMode.EXPANDED
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_density_section_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CyberBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isSpacious) Icons.Default.AspectRatio else Icons.Default.Compress,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "LAYOUT DENSITY",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            Text(
                                text = if (isSpacious) "Spacious" else "Compact",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }

                    Switch(
                        checked = isSpacious,
                        onCheckedChange = { _ ->
                            densityController.toggleMode()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CyberBackground,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = CyberBackground,
                            uncheckedTrackColor = NeonAmber
                        ),
                        modifier = Modifier.testTag("drawer_density_toggle_switch")
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Adjusts spacing across Editor, CAD Viewer, and Creator Zone.",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }

        // More Workspaces Quick Links (Sell Studio & Creator Zone moved from bottom bar)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MORE WORKSPACES",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonGreen
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigateToDestination(AppNavDestination.SELL) },
                        border = BorderStroke(1.dp, NeonGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("drawer_more_sell_button")
                    ) {
                        Text("Sell Studio", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onNavigateToDestination(AppNavDestination.SOCIAL_HUB) },
                        border = BorderStroke(1.dp, NeonCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("drawer_more_creator_zone_button")
                    ) {
                        Text("Creator Zone", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = { onNavigateToDestination(AppNavDestination.AI_STUDIO) },
                    border = BorderStroke(1.dp, NeonOrange),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("drawer_more_ai_studio_button")
                ) {
                    Text("AI Studio (Video & Music)", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }

        // App Local Storage & Direct Phone Downloads Badge Card in Drawer
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_storage_card"),
            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CyberBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderSpecial,
                        contentDescription = null,
                        tint = NeonLime,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "LOCAL STORAGE & EXPORTS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonLime
                        )
                        Text(
                            text = "On-device SQLite DB • Pictures/AiForge",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = CyberBorder)

        Text(
            text = "NAVIGATION & LEGAL",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        AppNavDestination.entries.forEach { dest ->
            val isSelected = currentDestination == dest
            val isAdminDest = dest == AppNavDestination.ADMIN_DASHBOARD
            val isVerifiedAdmin = customerUser.isLoggedIn &&
                customerUser.isAdmin &&
                customerUser.email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)

            if (isAdminDest && !isVerifiedAdmin) {
                return@forEach
            }

            NavigationDrawerItem(
                label = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (dest) {
                                AppNavDestination.HOME -> "Home Dashboard"
                                AppNavDestination.VIEWER_3D -> "3D Print & CAD Studio"
                                AppNavDestination.AI_STUDIO -> "Studio (Video & Music)"
                                AppNavDestination.SELL -> "Sell Studio & Storefront"
                                AppNavDestination.BROWSER -> "AI Research Browser"
                                AppNavDestination.SOCIAL_HUB -> "Creator Zone & STL Market"
                                AppNavDestination.CREATOR_ZONE -> "Creator Earnings & Store"
                                AppNavDestination.PROFILE -> "Profile & Analytics"
                                AppNavDestination.BILLING -> "Billing & Spark Packs"
                                AppNavDestination.SETTINGS -> "Settings"
                                AppNavDestination.ABOUT -> "About & Licenses"
                                AppNavDestination.PRIVACY_POLICY -> "Privacy Policy"
                                AppNavDestination.TERMS_OF_SERVICE -> "Terms of Service"
                                AppNavDestination.ADMIN_DASHBOARD -> "Admin Console"
                                else -> dest.label
                            },
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAdminDest) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .background(
                                        NeonMagenta.copy(alpha = 0.2f),
                                        RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "UNLOCKED",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonMagenta
                                )
                            }
                        }
                    }
                },
                icon = {
                    Icon(
                        imageVector = dest.icon,
                        contentDescription = dest.label,
                        modifier = Modifier.size(20.dp)
                    )
                },
                selected = isSelected,
                onClick = { onNavigateToDestination(dest) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = if (isAdminDest) NeonMagenta.copy(alpha = 0.16f) else NeonCyan.copy(alpha = 0.16f),
                    unselectedContainerColor = Color.Transparent,
                    selectedIconColor = if (isAdminDest) NeonMagenta else NeonCyan,
                    unselectedIconColor = if (isAdminDest && isVerifiedAdmin) NeonMagenta else TextSecondary,
                    selectedTextColor = if (isAdminDest) NeonMagenta else NeonCyan,
                    unselectedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("drawer_nav_${dest.name}")
            )
        }
    }
}
