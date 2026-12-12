package com.example.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Tune
import com.example.admin.AdminDashboard
import com.example.audio.ReadOutLoudButton
import com.example.audio.rememberReadAloudManager
import com.example.auth.CustomerAuthManager
import com.example.auth.CustomerLoginSheet
import com.example.billing.BillingFlowStage
import com.example.billing.SubscriptionManager
import com.example.data.AllowanceManager
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import com.example.data.local.CreationDatabase
import com.example.data.sync.CloudSyncManager
import com.example.data.sync.SyncStatus
import com.example.limits.LimitsControlSheet
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.AnimatedCyberButton
import com.example.ui.components.AnimatedNeonBeaconBadge
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileScreen(
    allowanceManager: AllowanceManager,
    authManager: CustomerAuthManager,
    cloudSyncManager: CloudSyncManager,
    subscriptionManager: SubscriptionManager? = null,
    onNavigateToAbout: () -> Unit = {},
    onNavigateToPrivacyPolicy: () -> Unit = {},
    onNavigateToTermsOfService: () -> Unit = {},
    onNavigateToAdminDashboard: () -> Unit = {},
    onNavigateToPurchaseHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val readAloudManager = rememberReadAloudManager()
    val allowanceState by allowanceManager.state.collectAsState()
    val customerUser by authManager.currentUser.collectAsState()
    val syncState by cloudSyncManager.syncState.collectAsState()
    val subscriptionUiState = subscriptionManager?.uiState?.collectAsState()?.value
    val snackbarHostState = remember { SnackbarHostState() }

    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showLoginSheet by remember { mutableStateOf(false) }
    var showLimitsControlSheet by remember { mutableStateOf(false) }
    var selectedTokenPackForCheckout by remember { mutableStateOf<TokenPackage?>(null) }
    var avatarSecretTapCount by remember { mutableIntStateOf(0) }

    val isMasterOwner = customerUser.isLoggedIn &&
        customerUser.isAdmin &&
        customerUser.email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)
    val densityDims = com.example.ui.theme.rememberAnimatedDensityDimensions()

    AnimatedCyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 116.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ACCOUNT, PLANS & SYNC",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "Account portal, package tiers ($0–$199.99), Spark tokens & legal",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                // Hidden Admin Spot on Avatar Circle (3 taps or long-press opens Login Sheet)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(CyberSurfaceVariant, CircleShape)
                        .border(
                            1.dp,
                            if (isMasterOwner) NeonMagenta else NeonCyan,
                            CircleShape
                        )
                        .combinedClickable(
                            onClick = {
                                if (!customerUser.isLoggedIn) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showLoginSheet = true
                                } else {
                                    avatarSecretTapCount++
                                    if (avatarSecretTapCount >= 3) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showLoginSheet = true
                                        avatarSecretTapCount = 0
                                    }
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showLoginSheet = true
                            }
                        )
                        .testTag("profile_hidden_admin_spot"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = customerUser.avatarInitials,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMasterOwner) NeonMagenta else NeonCyan
                    )
                }
            }

            // 30-Day Vico Resource Consumption & Export Frequency Chart
            com.example.ui.components.ResourceConsumption30DayChart()

            // Account Card (Zero Admin login text shown to non-admin users)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (isMasterOwner) NeonMagenta.copy(alpha = 0.6f) else CyberBorder
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = customerUser.displayName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (customerUser.isAdmin) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = "Admin Verified",
                                        tint = NeonMagenta,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = customerUser.email,
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(
                                    if (customerUser.isAdmin) NeonMagenta.copy(alpha = 0.18f)
                                    else NeonCyan.copy(alpha = 0.15f),
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = customerUser.authProvider,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (customerUser.isAdmin) NeonMagenta else NeonCyan
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Account ID", fontSize = 12.sp, color = TextMuted)
                            Text(
                                customerUser.id,
                                fontSize = 12.sp,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Active Package Plan", fontSize = 12.sp, color = TextMuted)
                            Text(
                                "${allowanceState.activePlan.displayName} (${allowanceState.activePlan.priceLabel})",
                                fontSize = 12.sp,
                                color = NeonLime,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ElevatedButton(
                            onClick = {
                                authManager.signInWithGoogle(
                                    activityContext = context,
                                    onAuthSuccess = { user ->
                                        if (user.isAdmin) {
                                            allowanceManager.bindAccountSession(
                                                email = CustomerAuthManager.ADMIN_EMAIL,
                                                isLoggedIn = true,
                                                isAdmin = true
                                            )
                                            allowanceManager.setAdminUnlimitedAccess(true)
                                            allowanceManager.selectSubscriptionPlan(SubscriptionPlan.ENTERPRISE_199_99)
                                        }
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Signed in with Google as ${user.displayName}")
                                        }
                                    },
                                    onAuthError = { err ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(err)
                                        }
                                    }
                                )
                            },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = NeonCyan,
                                contentColor = CyberBackground
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_google_signin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (customerUser.isLoggedIn) "Switch Google" else "Google Sign-In",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        ElevatedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showLoginSheet = true
                            },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = CyberSurfaceHighlight,
                                contentColor = NeonCyan
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("switch_account_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Account Sign-In",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // AdminDashboard Composable — Strictly only displays if signed-in user email is jraycwalker@gmail.com
            if (isMasterOwner) {
                AdminDashboard(
                    userEmail = customerUser.email,
                    allowanceManager = allowanceManager,
                    cloudSyncManager = cloudSyncManager,
                    subscriptionManager = subscriptionManager,
                    onFeedbackMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )

                OutlinedButton(
                    onClick = onNavigateToAdminDashboard,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                    border = BorderStroke(1.dp, NeonMagenta),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_admin_dashboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Open Full-Screen Admin Console (${CustomerAuthManager.ADMIN_EMAIL})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Active Generation Limits & Quota Tracker Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyberBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "GENERATION ALLOWANCE & LIMITS",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            Text(
                                text = if (allowanceState.isUnlimitedAdmin || isMasterOwner) {
                                    "Owner Unlimited Mode • No Limits or Locks Active"
                                } else {
                                    "Plan: ${allowanceState.activePlan.displayName} (${allowanceState.activePlan.monthlyLimit}/mo) + ${allowanceState.sparkTokens} Sparks"
                                },
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = if (allowanceState.isUnlimitedAdmin || isMasterOwner) {
                                "UNLIMITED • NO LOCKS"
                            } else {
                                "${allowanceState.remainingAllowance} / ${allowanceState.maxAllowance}"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allowanceState.remainingAllowance > 0 || allowanceState.isUnlimitedAdmin || isMasterOwner) NeonLime else NeonRed,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val progress = if (allowanceState.isUnlimitedAdmin || isMasterOwner) {
                        1f
                    } else if (allowanceState.maxAllowance > 0) {
                        (allowanceState.remainingAllowance.toFloat() / allowanceState.maxAllowance.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (allowanceState.remainingAllowance > 0 || allowanceState.isUnlimitedAdmin || isMasterOwner) NeonCyan else NeonRed,
                        trackColor = CyberSurfaceHighlight
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (allowanceState.isUnlimitedAdmin || isMasterOwner) {
                                "Owner Bypass: All features & models unlocked • ${allowanceState.sparkTokens} Sparks"
                            } else {
                                "Plan Left: ${allowanceState.remainingPlanAllowance} • Token Balance: ${allowanceState.sparkTokens} Sparks"
                            },
                            fontSize = 12.sp,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )

                        if (isMasterOwner) {
                            TextButton(
                                onClick = {
                                    allowanceManager.resetAllowanceForTesting()
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Monthly usage counter reset for current plan.")
                                    }
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = NeonCyan)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reset Usage", fontSize = 12.sp)
                            }
                        }
                    }

                    if (isMasterOwner) {
                        Spacer(modifier = Modifier.height(6.dp))

                        // Admin-Only Anti-Double-Account & Hardware Device Lock Status Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                .border(0.5.dp, CyberBorder, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                                .testTag("profile_anti_double_account_box")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "ANTI-DOUBLE-ACCOUNT & MANDATORY AUTH SHIELD",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonAmber,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "• Hardware Vault: ${allowanceState.deviceHardwareVaultId}\n" +
                                        "• Bound 5-Free-Gen Account: ${allowanceState.primaryDeviceFreeOwnerEmail.ifBlank { "Unclaimed (1st account on device)" }}\n" +
                                        "• Device Free Generations Used: ${allowanceState.deviceLifetimeFreeUsed} / 5 (Duplicate accounts get 0 free gens)",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReadOutLoudButton(
                                textToRead = allowanceManager.getBlockingReason(),
                                readAloudManager = readAloudManager,
                                utteranceTag = "profile_limits_read_aloud",
                                labelWhenIdle = "Read Limits Out Loud",
                                labelWhenSpeaking = "Stop Reading",
                                accentColor = NeonCyan,
                                testTag = "profile_read_limits_aloud_button"
                            )

                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showLimitsControlSheet = true
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAmber),
                                border = BorderStroke(1.dp, NeonAmber),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_open_limits_inspector_button")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Check All Limits & 8 Positions", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Subscription Package Plans (Free up to $199.99/mo)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subscription_packages_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyberBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    var selectedBillingCycle by remember {
                        mutableStateOf(allowanceManager.getActiveBillingCycle())
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = NeonLime,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "SUBSCRIPTION PACKAGE PLANS (MONTHLY & YEARLY)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonLime
                                )
                                Text(
                                    text = "Choose Monthly or Yearly (Save 20% + Bonus Spark Credits)",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Monthly vs Yearly Selector Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.data.BillingCycle.entries.forEach { cycle ->
                            val isSelectedCycle = selectedBillingCycle == cycle
                            FilterChip(
                                selected = isSelectedCycle,
                                onClick = {
                                    com.example.audio.ImmersiveAudioManager.playClickSound()
                                    selectedBillingCycle = cycle
                                    allowanceManager.setBillingCycle(cycle)
                                },
                                label = {
                                    Text(
                                        text = "${cycle.label} • ${cycle.badgeText}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonAmber,
                                    selectedLabelColor = CyberBackground,
                                    containerColor = CyberSurfaceVariant,
                                    labelColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("billing_cycle_${cycle.name}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    SubscriptionPlan.entries.forEach { plan ->
                        val isCurrent = allowanceState.activePlan == plan
                        val effectiveCycle = plan.effectiveCycle(selectedBillingCycle)
                        val displayPrice = subscriptionManager?.localizedPriceForPlan(plan, effectiveCycle)
                            ?: plan.priceLabelForCycle(effectiveCycle)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("plan_card_${plan.name}"),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) NeonLime.copy(alpha = 0.12f) else CyberSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isCurrent) NeonLime else CyberBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = plan.displayName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCurrent) NeonLime else TextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = displayPrice,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = NeonCyan,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val bonusNote = when {
                                        selectedBillingCycle == com.example.data.BillingCycle.YEARLY && plan.supportsYearly && plan.yearlyBonusCredits > 0 ->
                                            " • +${plan.yearlyBonusCredits} Bonus Yearly Spark Credits!"
                                        selectedBillingCycle == com.example.data.BillingCycle.YEARLY && plan.isPaidSubscription && !plan.supportsYearly ->
                                            " • Monthly billing only (Play $999.99 cap)"
                                        else -> ""
                                    }
                                    Text(
                                        text = "${plan.monthlyLimit} generations/month • ${plan.featuresSummary}$bonusNote",
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        lineHeight = 14.sp
                                    )
                                }

                                ElevatedButton(
                                    onClick = {
                                        com.example.audio.ImmersiveAudioManager.playSynthPulse()
                                        if (subscriptionManager != null) {
                                            val activity = context.findProfileActivity()
                                            if (plan == SubscriptionPlan.FREE) {
                                                subscriptionManager.cancelPaidSubscription()
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Switched to Free Starter ($0.00/mo).")
                                                }
                                            } else if (activity != null) {
                                                subscriptionManager.launchSubscriptionPurchase(activity, plan, effectiveCycle)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        "Initiating ${plan.displayName} activation ($displayPrice)..."
                                                    )
                                                }
                                            } else {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        "Unable to open Google Play Billing from this screen context."
                                                    )
                                                }
                                            }
                                        } else {
                                            allowanceManager.selectSubscriptionPlan(plan, effectiveCycle)
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Initiating ${plan.displayName} activation ($displayPrice)..."
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isCurrent,
                                    colors = ButtonDefaults.elevatedButtonColors(
                                        containerColor = if (isCurrent) CyberSurfaceHighlight else NeonLime,
                                        contentColor = CyberBackground,
                                        disabledContainerColor = CyberSurfaceHighlight,
                                        disabledContentColor = NeonLime
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("select_plan_${plan.name}")
                                ) {
                                    Text(
                                        text = if (isCurrent) "Active" else "Select Plan",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Store & Backend Publishing Service Addon
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("store_deployment_service_card"),
                        colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonAmber)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        tint = NeonAmber,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Store & Backend Publishing Service",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonAmber
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$99.99 setup • Direct APK/AAB build prep, Google Play Console publish assistance, and Firebase Cloud backend setup.",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    lineHeight = 14.sp
                                )
                            }

                            ElevatedButton(
                                onClick = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Publishing Service Requested! AiForge team will assist with Google Play & Cloud backend deployment."
                                        )
                                    }
                                },
                                colors = ButtonDefaults.elevatedButtonColors(
                                    containerColor = NeonAmber,
                                    contentColor = CyberBackground
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("request_store_publish_button")
                            ) {
                                Text(
                                    text = "Order Service",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // View Purchase & Billing History Button
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigateToPurchaseHistory()
                },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                border = BorderStroke(1.dp, NeonCyan),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("view_purchase_history_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Analytics,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "VIEW PAST SUBSCRIPTION & TOKEN PURCHASES (FIRESTORE)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Pay-As-You-Go Token Packages (Sparks) — Buy without Subscription
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("token_packages_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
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
                                Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = NeonMagenta,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "PAY-AS-YOU-GO TOKEN PACKAGES (SPARKS)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonMagenta
                                )
                                Text(
                                    text = "Buy one-time token packs if you prefer not to subscribe",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .background(NeonMagenta.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${allowanceState.sparkTokens} SPARKS",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonMagenta,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Subscription vs Standalone Token Mode status banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (!allowanceState.isPaidSubscriptionActive) NeonAmber.copy(alpha = 0.14f)
                                else NeonLime.copy(alpha = 0.12f),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (!allowanceState.isPaidSubscriptionActive) NeonAmber.copy(alpha = 0.5f)
                                else NeonLime.copy(alpha = 0.5f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp)
                            .testTag("token_subscription_status_banner")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (!allowanceState.isPaidSubscriptionActive) {
                                    "NO PAID SUBSCRIPTION ACTIVE — STANDALONE TOKEN MODE"
                                } else {
                                    "PAID SUBSCRIPTION ACTIVE (${allowanceState.activePlan.displayName}) — TOP-UP MODE"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!allowanceState.isPaidSubscriptionActive) NeonAmber else NeonLime,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (!allowanceState.isPaidSubscriptionActive) {
                                    "You are on the $0.00 Free Starter tier. Any Spark token package purchased below unlocks full generation access without a monthly recurring charge."
                                } else {
                                    "Your monthly ${allowanceState.activePlan.monthlyLimit} plan quota is consumed first; Spark tokens act as non-expiring overflow credits."
                                },
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 14.sp
                            )
                            if (allowanceState.isPaidSubscriptionActive) {
                                TextButton(
                                    onClick = {
                                        allowanceManager.cancelPaidSubscription()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Switched to Free Starter ($0.00/mo). Your ${allowanceState.sparkTokens} Spark tokens remain active."
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = NeonAmber),
                                    modifier = Modifier.testTag("cancel_paid_subscription_button")
                                ) {
                                    Text(
                                        text = "Switch to Free Tier (Use Standalone Token Packages Only)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // SubscriptionManager Reactive UI Banner & Firestore Sync Status
                    if (subscriptionUiState != null &&
                        (subscriptionUiState.billingStage != BillingFlowStage.IDLE ||
                            subscriptionUiState.uiNotificationBanner != null)
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NeonCyan.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                                .border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                                .testTag("subscription_manager_firestore_banner")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "SUBSCRIPTION MANAGER • ${subscriptionUiState.billingStage.name}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = subscriptionUiState.uiNotificationBanner ?: subscriptionUiState.firestoreStatusMessage,
                                    fontSize = 12.sp,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    // Show last token purchase receipt if present
                    allowanceState.lastTokenOrder?.let { order ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NeonMagenta.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                .border(0.5.dp, NeonMagenta, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                                .testTag("token_purchase_receipt_banner")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "LAST TOKEN ORDER: ${order.orderId}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonMagenta,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = "${order.packageTitle} (${order.priceLabel}) • " +
                                            if (order.purchasedWithoutSubscription) "Standalone (No Subscription)" else "Subscription Top-Up",
                                        fontSize = 12.sp,
                                        color = TextPrimary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Verified Token Order",
                                    tint = NeonLime,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TokenPackage.entries.forEach { pack ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .testTag("token_pack_card_${pack.name}"),
                            colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.5.dp, CyberBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Bolt,
                                            contentDescription = null,
                                            tint = NeonAmber,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            pack.title,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            pack.priceLabel,
                                            fontSize = 12.sp,
                                            color = NeonMagenta,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                    Text(
                                        pack.description,
                                        fontSize = 12.sp,
                                        color = TextMuted
                                    )
                                }

                                ElevatedButton(
                                    onClick = {
                                        selectedTokenPackForCheckout = pack
                                    },
                                    colors = ButtonDefaults.elevatedButtonColors(
                                        containerColor = NeonMagenta,
                                        contentColor = CyberBackground
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("buy_token_pack_${pack.name}")
                                ) {
                                    Text(
                                        text = "Buy ${pack.priceLabel}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // App Local Storage & Direct Gallery Exports Card
            Card(
                modifier = Modifier.fillMaxWidth().testTag("profile_local_storage_card"),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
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
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                tint = NeonLime,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "APP STORAGE & DIRECT GALLERY EXPORTS",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonLime
                                )
                                Text(
                                    text = "On-device Room database & direct exports to Pictures/AiForge",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                        AnimatedNeonBeaconBadge(
                            text = "OFFLINE & LOCAL",
                            color = NeonLime
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Local Storage & Gallery Privacy Card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CyberSurfaceVariant, RoundedCornerShape(10.dp))
                            .border(0.5.dp, CyberBorder, RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "PRIVACY & LOCAL STORAGE GUARANTEE",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "• All generated images, music tracks, videos, and 3D STL models are saved directly on your phone's internal storage.\n" +
                                       "• Direct Download: Export any item straight to your phone's Photo/Media Gallery (Pictures/AiForge) with 1-tap.\n" +
                                       "• Offline Freedom: Access, view, play, edit, and export your entire library anytime without needing cloud connectivity.",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ElevatedButton(
                            onClick = {
                                scope.launch {
                                    val dao = CreationDatabase.getDatabase(context).creationDao()
                                    val allItems = withContext(Dispatchers.IO) { dao.getAllCreationsList() }
                                    val result = withContext(Dispatchers.IO) {
                                        com.example.library.CreationMediaExporter.exportLibraryBackup(context, allItems)
                                    }
                                    result.fold(
                                        onSuccess = { file -> snackbarHostState.showSnackbar("Exported JSON backup: ${file.name}") },
                                        onFailure = { err -> snackbarHostState.showSnackbar("Export failed: ${err.localizedMessage}") }
                                    )
                                }
                            },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = NeonCyan,
                                contentColor = CyberBackground
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_export_backup_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON Backup", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        ElevatedButton(
                            onClick = {
                                scope.launch {
                                    val dao = CreationDatabase.getDatabase(context).creationDao()
                                    val allItems = withContext(Dispatchers.IO) { dao.getAllCreationsList() }
                                    var count = 0
                                    withContext(Dispatchers.IO) {
                                        allItems.forEach { creation ->
                                            val res = com.example.library.CreationMediaExporter.exportCreationToGallery(context, creation)
                                            if (res.isSuccess) count++
                                        }
                                    }
                                    snackbarHostState.showSnackbar("Downloaded $count creations directly to Phone Gallery (Pictures/AiForge)!")
                                }
                            },
                            colors = ButtonDefaults.elevatedButtonColors(
                                containerColor = NeonLime,
                                contentColor = CyberBackground
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_download_all_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download All to Phone", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }



            // About AiForge, Licenses & Comprehensive Legal Compliance Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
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
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "LEGAL, BILLING TERMS & COMPLIANCE",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan
                                )
                                Text(
                                    text = "Privacy Policy, Terms of Service, Billing, DMCA & AI Safety",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "• Subscription Auto-Renewal & Cancellation Disclosures ($9.99–$199.99/mo)\n" +
                               "• Pay-As-You-Go Spark Token Terms & Refund Policy\n" +
                               "• GDPR / CCPA Data Privacy Rights & Immediate Data Erasure\n" +
                               "• AI Content Safety, Commercial Ownership & Copyright/DMCA Policy",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onNavigateToPrivacyPolicy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_open_privacy_policy_button")
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Privacy Policy", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onNavigateToTermsOfService,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_open_terms_of_service_button")
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Terms of Service", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onNavigateToAbout,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = BorderStroke(1.dp, NeonCyan),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_about_screen_button")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Full Legal Center, Licenses & About", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // In-App Account Deletion Flow Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = NeonRed, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "DELETE ACCOUNT & ALL DATA",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonRed
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Permanently delete your account session, wipe all local Room library records and stored media files on this device, reset package subscriptions/tokens, and revoke Google Sign-In credentials.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { showDeleteAccountDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                        border = BorderStroke(1.dp, NeonRed),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_button")
                    ) {
                        Text("Initiate Account & Data Deletion", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Delete Account Confirmation Dialog
        if (showDeleteAccountDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteAccountDialog = false },
                containerColor = CyberSurface,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = NeonRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Confirm Account & Data Deletion", color = TextPrimary, fontSize = 16.sp)
                    }
                },
                text = {
                    Column {
                        Text(
                            text = "Are you sure you want to permanently delete your AiForge account and wipe all local data?",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "• All local Room creation records and generated/captured media files (/files/creations & /files/captures) will be permanently deleted.\n" +
                                   "• Your active subscription plan and Spark token balance on this device will be reset.\n" +
                                   "• Your Google Sign-In and account session will be revoked immediately.",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 16.sp
                        )
                    }
                },
                confirmButton = {
                    ElevatedButton(
                        onClick = {
                            showDeleteAccountDialog = false
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                        CreationDatabase.getDatabase(context).creationDao().deleteAllCreations()
                                    }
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
                                        snackbarHostState.showSnackbar("Account deleted, session revoked, and all local files & records wiped.")
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonRed,
                            contentColor = TextPrimary
                        ),
                        modifier = Modifier.testTag("confirm_delete_account_button")
                    ) {
                        Text("Confirm & Delete Everything", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDeleteAccountDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Customer & Login Sheet
        if (showLoginSheet) {
            CustomerLoginSheet(
                authManager = authManager,
                onDismiss = { showLoginSheet = false },
                onAdminActivated = {
                    allowanceManager.bindAccountSession(
                        email = CustomerAuthManager.ADMIN_EMAIL,
                        isLoggedIn = true,
                        isAdmin = true
                    )
                    allowanceManager.setAdminUnlimitedAccess(true)
                    allowanceManager.selectSubscriptionPlan(SubscriptionPlan.ENTERPRISE_199_99)
                }
            )
        }

        // Token Purchase Checkout Dialog (Handles purchasing tokens with or without an active subscription)
        selectedTokenPackForCheckout?.let { pack ->
            val withoutSubscription = !allowanceState.isPaidSubscriptionActive
            AlertDialog(
                onDismissRequest = { selectedTokenPackForCheckout = null },
                containerColor = CyberSurface,
                modifier = Modifier.testTag("token_purchase_checkout_dialog"),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = NeonMagenta)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Confirm Spark Token Purchase",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${pack.title} — ${pack.priceLabel} (One-Time Charge)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonMagenta
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CyberSurfaceVariant, RoundedCornerShape(8.dp))
                                .border(0.5.dp, CyberBorder, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (withoutSubscription) {
                                        "Purchase Mode: Standalone Pay-As-You-Go (No Active Subscription)"
                                    } else {
                                        "Purchase Mode: Subscription Overflow Top-Up (${allowanceState.activePlan.displayName})"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (withoutSubscription) NeonAmber else NeonLime
                                )
                                Text(
                                    text = if (withoutSubscription) {
                                        "• You do not have a paid monthly subscription active.\n" +
                                        "• These +${pack.tokens} Spark tokens will unlock AI generation immediately without starting any recurring monthly billing.\n" +
                                        "• New total allowance after purchase: ${allowanceState.remainingAllowance + pack.tokens} generations."
                                    } else {
                                        "• Your active ${allowanceState.activePlan.displayName} monthly quota is used first.\n" +
                                        "• These +${pack.tokens} Spark tokens never expire and carry over across billing cycles.\n" +
                                        "• New total allowance after purchase: ${allowanceState.remainingAllowance + pack.tokens} generations."
                                    },
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    ElevatedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedTokenPackForCheckout = null
                            if (subscriptionManager != null) {
                                val activity = context.findProfileActivity()
                                if (activity != null) {
                                    subscriptionManager.launchTokenPackPurchase(activity, pack)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Initiating Play Store purchase for ${pack.title}...")
                                    }
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Unable to open Google Play Billing from this screen context.")
                                    }
                                }
                            } else {
                                allowanceManager.purchaseTokenPackage(pack)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Initiating Play Store purchase for ${pack.title}...")
                                }
                            }
                        },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonMagenta,
                            contentColor = CyberBackground
                        ),
                        modifier = Modifier.testTag("confirm_token_purchase_button")
                    ) {
                        Text("Complete Purchase (${pack.priceLabel})", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { selectedTokenPackForCheckout = null },
                        colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                    ) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showLimitsControlSheet && isMasterOwner) {
            LimitsControlSheet(
                allowanceManager = allowanceManager,
                readAloudManager = readAloudManager,
                onOpenAccountSignIn = { showLoginSheet = true },
                onDismiss = { showLimitsControlSheet = false }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

private tailrec fun android.content.Context.findProfileActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findProfileActivity()
    else -> null
}
