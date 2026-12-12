package com.example.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.auth.CustomerUser
import com.example.data.AllowanceManager
import com.example.data.local.Creation
import com.example.data.local.CreationDao
import com.example.data.sync.CloudSyncManager
import com.example.data.sync.SyncStatus
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.MatrixGlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.components.QuickActionCard
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.backlitTitleStyle

@Composable
fun HomeScreen(
    customerUser: CustomerUser,
    allowanceManager: AllowanceManager,
    cloudSyncManager: CloudSyncManager,
    creationDao: CreationDao,
    onNavigateToCreate: () -> Unit,
    onNavigateToAssistant: () -> Unit,
    onNavigateToStudio: () -> Unit,
    onNavigateTo3DViewer: () -> Unit,
    onNavigateToVideoEditor: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToBilling: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val allowanceState by allowanceManager.state.collectAsState()
    val syncState by cloudSyncManager.syncState.collectAsState()
    val recentProjectsFlow = remember(creationDao) { creationDao.getRecentProjectsCache(limit = 12) }
    val recentProjects by recentProjectsFlow.collectAsState(initial = emptyList())

    val creditsValue = if (allowanceState.isUnlimitedAdmin) {
        "∞"
    } else {
        allowanceState.remainingAllowance.toString()
    }
    val creditsSubtitle = if (allowanceState.isUnlimitedAdmin) {
        "Unlimited Owner • ${allowanceState.sparkTokens} Sparks"
    } else {
        "${allowanceState.activePlan.displayName} • ${allowanceState.sparkTokens} Sparks"
    }

    val syncValue = when {
        !syncState.isAutoSyncEnabled -> "Local Only"
        syncState.status == SyncStatus.SYNCING -> "Syncing..."
        else -> "${syncState.syncedCount} Synced"
    }
    val syncSubtitle = when {
        !syncState.isAutoSyncEnabled -> "Tap to enable in Settings"
        syncState.pendingCount > 0 -> "${syncState.pendingCount} pending • Tap to sync"
        else -> "Up to date"
    }
    val syncAccent = when {
        !syncState.isAutoSyncEnabled -> WarningAmber
        syncState.status == SyncStatus.SYNCING -> CyanPrimary
        else -> EmeraldAccent
    }
    val syncIcon = when {
        !syncState.isAutoSyncEnabled -> Icons.Default.CloudOff
        syncState.status == SyncStatus.SYNCING -> Icons.Default.CloudSync
        else -> Icons.Default.CloudDone
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("home_dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Greeting Header
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Welcome to AiForge",
                style = backlitTitleStyle(
                    glowColor = EmeraldAccent,
                    blurRadius = 14f,
                    base = MaterialTheme.typography.headlineMedium
                ),
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            val greetingName = customerUser.displayName.takeIf { it.isNotBlank() && customerUser.isLoggedIn }
                ?: "Creator"
            Text(
                text = "$greetingName • ${allowanceState.activePlan.displayName}",
                style = backlitTitleStyle(
                    glowColor = CyanPrimary,
                    blurRadius = 8f,
                    base = MaterialTheme.typography.bodyMedium
                ),
                color = TextSecondary
            )
        }

        // Credits & Sync Metric Cards (Zero static System status banner)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardMetricCard(
                title = "Credits",
                value = creditsValue,
                subtitle = creditsSubtitle,
                icon = Icons.Default.Bolt,
                accent = CyanPrimary,
                onClick = onNavigateToBilling,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_credits_card")
            )
            DashboardMetricCard(
                title = "Sync",
                value = syncValue,
                subtitle = syncSubtitle,
                icon = syncIcon,
                accent = syncAccent,
                onClick = {
                    if (syncState.isAutoSyncEnabled) {
                        cloudSyncManager.performSync()
                    } else {
                        onNavigateToSettings()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_sync_card")
            )
        }

        // Quick Actions 2x2 Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Quick actions",
                style = backlitTitleStyle(
                    glowColor = EmeraldAccent,
                    blurRadius = 12f,
                    base = MaterialTheme.typography.titleMedium
                ),
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    title = "Create",
                    subtitle = "Images, video & music",
                    icon = Icons.Default.AutoAwesome,
                    accent = CyanPrimary,
                    onClick = onNavigateToCreate,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_create")
                )
                QuickActionCard(
                    title = "Assistant",
                    subtitle = "Code, chat & strategy",
                    icon = Icons.Default.SmartToy,
                    accent = VioletAccent,
                    onClick = onNavigateToAssistant,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_assistant")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionCard(
                    title = "Studio",
                    subtitle = "30s cinema & Flow audio",
                    icon = Icons.Default.Movie,
                    accent = EmeraldAccent,
                    onClick = onNavigateToStudio,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_studio")
                )
                QuickActionCard(
                    title = "3D Print",
                    subtitle = "CAD sculpt & STL export",
                    icon = Icons.Default.ViewInAr,
                    accent = WarningAmber,
                    onClick = onNavigateTo3DViewer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_quick_3d")
                )
            }
        }

        // Primary CTA
        NeonPrimaryButton(
            text = "Start Creating",
            icon = Icons.Default.AutoAwesome,
            onClick = onNavigateToCreate,
            modifier = Modifier.testTag("home_start_creating_button")
        )

        // Recent Projects Carousel
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Projects",
                    style = backlitTitleStyle(
                        glowColor = CyanPrimary,
                        blurRadius = 12f,
                        base = MaterialTheme.typography.titleMedium
                    ),
                    color = TextPrimary
                )
                TextButton(
                    onClick = onNavigateToLibrary,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_view_all_library")
                ) {
                    Text(
                        text = "View all",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanPrimary
                    )
                }
            }

            if (recentProjects.isEmpty()) {
                MatrixGlassCard(
                    onClick = onNavigateToCreate,
                    modifier = Modifier.testTag("home_recent_empty_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(CyanPrimary.copy(alpha = 0.14f))
                                .border(1.dp, CyanPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = "No recent projects",
                                tint = CyanPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No creations yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Tap Start Creating to forge your first image, track, video, or 3D model.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_recent_projects_row")
                ) {
                    items(recentProjects, key = { it.id }) { creation ->
                        RecentProjectCard(
                            creation = creation,
                            onClick = {
                                when (creation.type.uppercase()) {
                                    "MODEL_3D" -> onNavigateTo3DViewer()
                                    "VIDEO" -> onNavigateToVideoEditor()
                                    else -> onNavigateToLibrary()
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(72.dp))
    }
}

@Composable
private fun RecentProjectCard(
    creation: Creation,
    onClick: () -> Unit
) {
    val typeAccent = when (creation.type.uppercase()) {
        "MODEL_3D" -> WarningAmber
        "VIDEO" -> EmeraldAccent
        "MUSIC" -> VioletAccent
        else -> CyanPrimary
    }

    MatrixGlassCard(
        modifier = Modifier
            .width(216.dp)
            .testTag("home_recent_project_${creation.id}"),
        accent = typeAccent,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(typeAccent.copy(alpha = 0.18f))
                .border(0.9.dp, typeAccent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = creation.type.replace("_", " "),
                style = MaterialTheme.typography.labelSmall,
                color = typeAccent,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = creation.title.ifBlank { "Untitled Project" },
            style = backlitTitleStyle(glowColor = typeAccent, blurRadius = 10f, base = MaterialTheme.typography.titleSmall),
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = creation.prompt.ifBlank { "Saved on device" },
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x3D03120B))
                .border(0.6.dp, OutlineSubtle.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .padding(8.dp)
        )
    }
}
