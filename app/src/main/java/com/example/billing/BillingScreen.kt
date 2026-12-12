package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AllowanceManager
import com.example.data.BillingCycle
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import com.example.ui.components.GlassOutlinedButton
import com.example.ui.components.MatrixGlassCard
import com.example.ui.components.NeonPrimaryButton
import com.example.ui.theme.BgSecondary
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.neonEdgeBloom
import com.example.ui.theme.rememberAiEdgePulse
import kotlinx.coroutines.launch

@Composable
fun BillingScreen(
    subscriptionManager: SubscriptionManager,
    allowanceManager: AllowanceManager,
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val activity = remember(context) { context.findBillingActivity() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by subscriptionManager.uiState.collectAsState()
    val allowanceState by allowanceManager.state.collectAsState()
    var selectedCycle by remember { mutableStateOf(allowanceManager.getActiveBillingCycle()) }

    LaunchedEffect(uiState.uiNotificationBanner) {
        val message = uiState.uiNotificationBanner
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            subscriptionManager.clearBanner()
        }
    }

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
                .testTag("billing_screen"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("billing_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Billing & Plans",
                            style = backlitTitleStyle(
                                glowColor = EmeraldAccent,
                                blurRadius = 14f,
                                base = MaterialTheme.typography.titleLarge
                            ),
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Manage subscriptions & Spark credits",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onNavigateToHistory,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("billing_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Purchase history",
                        tint = CyanPrimary
                    )
                }
            }

            // Current Balance Summary
            MatrixGlassCard(accent = CyanPrimary.copy(alpha = 0.6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = allowanceState.activePlan.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (allowanceState.isUnlimitedAdmin) {
                                "Unlimited Owner Access • ${allowanceState.sparkTokens} Sparks"
                            } else {
                                "${allowanceState.remainingAllowance} total credits (${allowanceState.sparkTokens} Sparks)"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = CyanPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                GlassOutlinedButton(
                    text = "Restore Purchases",
                    icon = Icons.Default.Refresh,
                    enabled = !uiState.isProcessingPurchase,
                    onClick = {
                        subscriptionManager.restorePurchases { _, msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    },
                    modifier = Modifier.testTag("billing_restore_button")
                )
            }

            val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)
            // Monthly / Yearly Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neonEdgeBloom(cornerRadius = 14.dp, primaryAccent = EmeraldAccent, secondaryAccent = CyanPrimary, intensity = 0.72f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x4204150D))
                    .border(1.2.dp, aiPulse.edgeBrush(EmeraldAccent, CyanPrimary), RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BillingCycle.entries.forEach { cycle ->
                    val isSelected = selectedCycle == cycle
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) EmeraldAccent.copy(alpha = 0.22f) else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.2.dp, EmeraldAccent.copy(alpha = 0.85f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedCycle = cycle
                                allowanceManager.setBillingCycle(cycle)
                            }
                            .testTag(
                                if (cycle == BillingCycle.MONTHLY) "billing_cycle_monthly" else "billing_cycle_yearly"
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (cycle == BillingCycle.YEARLY) "Yearly (-20%)" else "Monthly",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) EmeraldAccent else TextSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Subscription Plans
            Text(
                text = "Subscription Plans",
                style = backlitTitleStyle(
                    glowColor = CyanPrimary,
                    blurRadius = 12f,
                    base = MaterialTheme.typography.titleMedium
                ),
                color = TextPrimary
            )

            SubscriptionPlan.entries.forEach { plan ->
                val isCurrent = uiState.activePlan == plan
                val effectiveCycle = plan.effectiveCycle(selectedCycle)
                val priceText = subscriptionManager.localizedPriceForPlan(plan, effectiveCycle)

                MatrixGlassCard(
                    accent = if (isCurrent) EmeraldAccent else OutlineSubtle,
                    modifier = Modifier.testTag("billing_plan_card_${plan.name}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = plan.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${plan.monthlyLimit} credits/mo",
                                style = MaterialTheme.typography.bodySmall,
                                color = CyanPrimary
                            )
                        }
                        Text(
                            text = priceText,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isCurrent) EmeraldAccent else TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = plan.featuresSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (isCurrent) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Active plan",
                                tint = EmeraldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Current Plan",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldAccent
                            )
                        }
                        if (plan.isPaidSubscription) {
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassOutlinedButton(
                                text = "Switch to Free Starter",
                                accent = WarningAmber,
                                onClick = { subscriptionManager.cancelPaidSubscription() },
                                modifier = Modifier.testTag("billing_cancel_plan_button")
                            )
                        }
                    } else if (plan.isPaidSubscription) {
                        NeonPrimaryButton(
                            text = "Select ${plan.displayName}",
                            isLoading = uiState.isProcessingPurchase,
                            onClick = {
                                if (activity != null) {
                                    subscriptionManager.launchSubscriptionPurchase(activity, plan, effectiveCycle) { _, msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Unable to launch Google Play Billing from this screen context.")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("billing_select_plan_${plan.name}")
                        )
                    } else {
                        GlassOutlinedButton(
                            text = "Downgrade to Free Starter",
                            onClick = { subscriptionManager.cancelPaidSubscription() },
                            modifier = Modifier.testTag("billing_select_plan_${plan.name}")
                        )
                    }
                }
            }

            // Spark Token Packs
            Text(
                text = "Pay-As-You-Go Spark Packs",
                style = backlitTitleStyle(
                    glowColor = EmeraldAccent,
                    blurRadius = 12f,
                    base = MaterialTheme.typography.titleMedium
                ),
                color = TextPrimary
            )

            TokenPackage.entries.forEach { pack ->
                val packPrice = subscriptionManager.localizedPriceForTokenPack(pack)
                MatrixGlassCard(
                    accent = VioletAccent.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.testTag("billing_pack_card_${pack.name}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "${pack.title} (+${pack.tokens})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = pack.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CyanPrimary.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !uiState.isProcessingPurchase) {
                                    if (activity != null) {
                                        subscriptionManager.launchTokenPackPurchase(activity, pack) { _, msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Unable to launch Google Play Billing from this screen context.")
                                        }
                                    }
                                }
                                .testTag("billing_buy_pack_${pack.name}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = packPrice,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CyanPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(72.dp))
        }
    }
}

private tailrec fun Context.findBillingActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findBillingActivity()
    else -> null
}
