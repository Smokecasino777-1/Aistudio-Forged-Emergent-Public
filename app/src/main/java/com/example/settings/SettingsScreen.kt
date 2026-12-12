package com.example.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.CustomerAuthManager
import com.example.data.AllowanceManager
import com.example.data.local.CreationDatabase
import com.example.data.sync.CloudSyncManager
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.MatrixGlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.StatusToggleRow
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.LocalDensityState
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UiDensityMode
import com.example.ui.theme.backlitTitleStyle
import com.example.wallpaper.setMatrixLiveWallpaper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    authManager: CustomerAuthManager,
    allowanceManager: AllowanceManager,
    cloudSyncManager: CloudSyncManager,
    currentThemeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    isMasterAdmin: Boolean,
    onNavigateBack: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToBilling: () -> Unit,
    onNavigateToPurchaseHistory: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit,
    onNavigateToTermsOfService: () -> Unit,
    onNavigateToAdminDashboard: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val densityController = LocalDensityState.current

    val customerUser by authManager.currentUser.collectAsState()
    val allowanceState by allowanceManager.state.collectAsState()
    val syncState by cloudSyncManager.syncState.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("settings_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Column {
                    Text(
                        text = "Settings",
                        style = backlitTitleStyle(
                            glowColor = EmeraldAccent,
                            blurRadius = 14f,
                            base = MaterialTheme.typography.titleLarge
                        ),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Account, workspace preferences & legal",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Account Card
            MatrixGlassCard(accent = CyanPrimary.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CyanPrimary.copy(alpha = 0.16f))
                            .border(1.dp, CyanPrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = customerUser.avatarInitials,
                            style = MaterialTheme.typography.titleSmall,
                            color = CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = customerUser.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = customerUser.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${customerUser.authProvider} • ${allowanceState.activePlan.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassOutlinedButton(
                        text = "Account & Usage",
                        icon = Icons.Default.Person,
                        onClick = onNavigateToProfile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_open_profile_button")
                    )
                    GlassOutlinedButton(
                        text = "Sign Out",
                        icon = Icons.AutoMirrored.Filled.Logout,
                        accent = ErrorCrimson,
                        onClick = { authManager.logout() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_sign_out_button")
                    )
                }
            }

            // Workspace & Visuals Card
            MatrixGlassCard {
                Text(
                    text = "Workspace & Appearance",
                    style = backlitTitleStyle(glowColor = EmeraldAccent, blurRadius = 12f, base = MaterialTheme.typography.titleMedium),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                StatusToggleRow(
                    title = "Cloud Sync",
                    subtitle = if (syncState.isAutoSyncEnabled) {
                        "${syncState.syncedCount} synced • ${syncState.pendingCount} pending"
                    } else {
                        "Local-only mode"
                    },
                    checked = syncState.isAutoSyncEnabled,
                    onCheckedChange = { enabled ->
                        cloudSyncManager.setCloudSyncEnabled(enabled)
                    },
                    switchTestTag = "settings_cloud_sync_switch"
                )

                if (syncState.isAutoSyncEnabled) {
                    GlassOutlinedButton(
                        text = "Sync Now",
                        icon = Icons.Default.CloudSync,
                        onClick = {
                            cloudSyncManager.performSync { _, msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .testTag("settings_sync_now_button")
                    )
                }

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 6.dp))

                val isCompact = densityController.mode == UiDensityMode.COMPACT
                StatusToggleRow(
                    title = "Compact Layout Density",
                    subtitle = if (isCompact) "Compact spacing active" else "Spacious spacing active",
                    checked = isCompact,
                    onCheckedChange = { compact ->
                        densityController.applyDensityMode(
                            if (compact) UiDensityMode.COMPACT else UiDensityMode.EXPANDED
                        )
                    },
                    switchTestTag = "settings_density_switch"
                )

                HorizontalDivider(color = OutlineSubtle.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 8.dp))

                Text(
                    text = "Theme Palette",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = currentThemeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onThemeModeChange(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AppThemeMode.CYBER_DARK -> "Matrix Glass"
                                        AppThemeMode.HIGH_CONTRAST -> "High Contrast"
                                        AppThemeMode.DAYLIGHT_SYNTH -> "Daylight"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanPrimary.copy(alpha = 0.20f),
                                selectedLabelColor = CyanPrimary,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = OutlineSubtle,
                                selectedBorderColor = CyanPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_theme_${mode.name}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                GlassOutlinedButton(
                    text = "Set Matrix Live Wallpaper",
                    icon = Icons.Default.Wallpaper,
                    onClick = { setMatrixLiveWallpaper(context) },
                    modifier = Modifier.testTag("settings_wallpaper_button")
                )
            }

            // Billing & Legal Card
            MatrixGlassCard {
                Text(
                    text = "Billing & Legal",
                    style = backlitTitleStyle(glowColor = CyanPrimary, blurRadius = 12f, base = MaterialTheme.typography.titleMedium),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                SettingsRowItem(
                    title = "Plans & Spark Packs",
                    subtitle = "${allowanceState.activePlan.displayName} • ${allowanceState.remainingAllowance} credits",
                    icon = Icons.Default.AccountBalanceWallet,
                    onClick = onNavigateToBilling,
                    testTag = "settings_open_billing_button"
                )
                SettingsRowItem(
                    title = "Purchase History",
                    subtitle = "Receipts & credit ledger",
                    icon = Icons.Default.History,
                    onClick = onNavigateToPurchaseHistory,
                    testTag = "settings_open_history_button"
                )
                SettingsRowItem(
                    title = "About AiForge",
                    subtitle = "App info, open-source licenses & AI disclosures",
                    icon = Icons.Default.Info,
                    onClick = onNavigateToAbout,
                    testTag = "settings_open_about_button"
                )
                SettingsRowItem(
                    title = "Privacy Policy",
                    subtitle = "Data collection, local storage & encryption",
                    icon = Icons.Default.VerifiedUser,
                    onClick = onNavigateToPrivacyPolicy,
                    testTag = "settings_open_privacy_button"
                )
                SettingsRowItem(
                    title = "Terms of Service",
                    subtitle = "Licensing, commercial ownership & billing terms",
                    icon = Icons.Default.Gavel,
                    onClick = onNavigateToTermsOfService,
                    testTag = "settings_open_terms_button"
                )
            }

            // Admin Console (Strictly visible ONLY to Master Owner)
            if (isMasterAdmin) {
                MatrixGlassCard(accent = EmeraldAccent.copy(alpha = 0.6f)) {
                    NeonPrimaryButton(
                        text = "Open Admin Console",
                        icon = Icons.Default.AdminPanelSettings,
                        onClick = onNavigateToAdminDashboard,
                        modifier = Modifier.testTag("settings_open_admin_button")
                    )
                }
            }

            // Account & Local Data Deletion Card
            MatrixGlassCard(accent = ErrorCrimson.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = ErrorCrimson
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Delete Account & Local Data",
                        style = MaterialTheme.typography.titleSmall,
                        color = ErrorCrimson,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Permanently deletes your local library creations, wipes media files on this device, and signs you out.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                GlassOutlinedButton(
                    text = "Delete Account & Data",
                    accent = ErrorCrimson,
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.testTag("settings_delete_account_button")
                )
            }

            Spacer(modifier = Modifier.height(72.dp))
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BgSecondary,
            title = {
                Text(
                    text = "Delete Account & Local Data?",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = "This wipes all locally stored creations and media files on your device and signs out your session.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                ElevatedButton(
                    onClick = {
                        showDeleteDialog = false
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                runCatching { CreationDatabase.getDatabase(context).creationDao().deleteAllCreations() }
                                runCatching {
                                    File(context.filesDir, "creations").deleteRecursively()
                                    File(context.filesDir, "captures").deleteRecursively()
                                }
                            }
                            allowanceManager.wipeAllAllowanceData()
                            cloudSyncManager.setCloudSyncEnabled(false)
                            cloudSyncManager.refreshCounts()
                            authManager.logout {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Account signed out and local data deleted.")
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = ErrorCrimson,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("settings_confirm_delete_button")
                ) {
                    Text("Confirm Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = CyanPrimary,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}
