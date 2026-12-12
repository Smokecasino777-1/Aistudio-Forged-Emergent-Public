package com.example.billing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ImmersiveAudioManager
import com.example.data.BillingCycle
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import com.example.ui.components.AiForgeBrandLogo
import com.example.ui.theme.*

private enum class UpgradeModeTab(val title: String) {
    PAY_AS_YOU_GO("Pay-As-You-Go Sparks"),
    RECURRING_SUBS("Subscription Plans")
}

@Composable
fun UpgradeSubscriptionScreen(
    subscriptionManager: SubscriptionManager,
    googleBillingManager: GoogleBillingManager? = null,
    onNavigateBack: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {}
) {
    BackHandler { onNavigateBack() }

    val context = LocalContext.current
    val activity = remember(context) { context.findUpgradeActivity() }
    val uiState by subscriptionManager.uiState.collectAsState()
    val density = rememberAnimatedDensityDimensions()

    var selectedTab by remember { mutableStateOf(UpgradeModeTab.PAY_AS_YOU_GO) }
    var selectedCycle by remember { mutableStateOf(BillingCycle.MONTHLY) }

    val payAsYouGoPackages = remember {
        TokenPackage.entries.toList()
    }

    val subscriptionPlans = remember {
        SubscriptionPlan.entries.toList()
    }

    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.82f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp)
            .testTag("upgrade_subscription_screen"),
        contentPadding = PaddingValues(top = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row: Back button, AiForge Emblem & Title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        ImmersiveAudioManager.playClickSound()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x4504160E))
                        .border(1.2.dp, aiPulse.edgeBrush(EmeraldAccent, NeonCyan), RoundedCornerShape(10.dp))
                        .testTag("upgrade_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Navigate back",
                        tint = NeonCyan
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    AiForgeBrandLogo(
                        size = 38.dp,
                        badgeColor = NeonAmber,
                        modifier = Modifier.testTag("upgrade_header_brand_logo")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "AIFORGE UPGRADE HUB",
                            style = backlitTitleStyle(glowColor = EmeraldAccent, blurRadius = 14f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Pay-As-You-Go Sparks & Sovereign Tiers",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextSecondary
                        )
                    }
                }

                IconButton(
                    onClick = {
                        ImmersiveAudioManager.playClickSound()
                        onNavigateToHistory()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x4504160E))
                        .border(1.2.dp, aiPulse.edgeBrush(NeonAmber, EmeraldAccent), RoundedCornerShape(10.dp))
                        .testTag("upgrade_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = "Purchase history",
                        tint = NeonAmber
                    )
                }
            }
        }

        // Status Card: Current Balance & Active Tier
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .neonEdgeBloom(
                        cornerRadius = 16.dp,
                        primaryAccent = EmeraldAccent,
                        secondaryAccent = NeonCyan,
                        intensity = 0.88f + 0.35f * aiPulse.stormFlashIntensity,
                        isPulsing = aiPulse.isActive
                    )
                    .testTag("upgrade_status_summary_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0x4204150D)),
                border = BorderStroke(
                    1.4.dp,
                    aiPulse.edgeBrush(EmeraldAccent, NeonCyan)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CURRENT MEMBERSHIP",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TextMuted,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.activePlan.displayName,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                        }

                        // Spark Tokens Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(NeonAmber.copy(alpha = 0.18f))
                                .border(1.dp, NeonAmber, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .testTag("upgrade_spark_tokens_pill")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ElectricBolt,
                                    contentDescription = "Sparks",
                                    tint = NeonAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${uiState.sparkTokens} Sparks",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = uiState.revenueCatStatusMessage.ifBlank { uiState.firestoreStatusMessage },
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            subscriptionManager.restorePurchases()
                        },
                        enabled = !uiState.isProcessingPurchase,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("upgrade_restore_purchases_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restore Google Play purchases",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore Play Subscriptions",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Notification Banner
        item {
            AnimatedVisibility(
                visible = uiState.uiNotificationBanner != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                uiState.uiNotificationBanner?.let { message ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upgrade_notification_banner"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = NeonCyan.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, NeonCyan)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = message,
                                fontSize = 13.sp,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { subscriptionManager.clearBanner() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Vico 30-Day Daily Credit Consumption Bar Chart
        item {
            BillingDailyCreditBarChart()
        }

        // Segmented Switch: Pay-As-You-Go vs Recurring Subscriptions
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neonEdgeBloom(cornerRadius = 14.dp, primaryAccent = EmeraldAccent, secondaryAccent = NeonCyan, intensity = 0.72f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x4204150D))
                    .border(1.2.dp, aiPulse.edgeBrush(EmeraldAccent, NeonCyan), RoundedCornerShape(14.dp))
                    .padding(4.dp)
                    .testTag("upgrade_segment_toggle")
            ) {
                UpgradeModeTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val tabBg by animateColorAsState(
                        targetValue = if (isSelected) NeonCyan.copy(alpha = 0.25f) else Color.Transparent,
                        label = "tab_bg"
                    )
                    val tabBorder by animateColorAsState(
                        targetValue = if (isSelected) NeonCyan else Color.Transparent,
                        label = "tab_border"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tabBg)
                            .border(1.dp, tabBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                ImmersiveAudioManager.playClickSound()
                                selectedTab = tab
                            }
                            .padding(vertical = 12.dp)
                            .testTag("upgrade_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.title,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) TextPrimary else TextMuted
                        )
                    }
                }
            }
        }

        // Mode Content: Pay-As-You-Go Token Packages ($2.99 to $500.00)
        if (selectedTab == UpgradeModeTab.PAY_AS_YOU_GO) {
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "PAY-AS-YOU-GO SPARK TOKENS ($2.99 – $500.00)",
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = NeonAmber,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Consumable non-expiring Spark packs via Google Play (no subscription required). Usable for 3D STL, video synthesis, and 4K avatars.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            items(payAsYouGoPackages) { pkg ->
                val livePrice = remember(uiState.localizedPrices, pkg) {
                    subscriptionManager.localizedPriceForTokenPack(pkg)
                }
                TokenPackageCard(
                    pkg = pkg,
                    displayPrice = livePrice,
                    isProcessing = uiState.isProcessingPurchase,
                    onBuyClick = {
                        ImmersiveAudioManager.playClickSound()
                        if (activity != null) {
                            subscriptionManager.launchTokenPackPurchase(activity, pkg)
                        } else {
                            subscriptionManager.showNotificationBanner("Unable to launch Google Play Billing from this screen context.")
                        }
                    }
                )
            }
        } else {
            // Mode Content: Recurring Subscription Plans
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "RECURRING SUBSCRIPTION TIERS",
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Monthly or yearly billing with Google Play",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }

                        // Monthly / Yearly toggle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x4204150D))
                                .border(1.2.dp, aiPulse.edgeBrush(EmeraldAccent, NeonCyan), RoundedCornerShape(10.dp))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedCycle == BillingCycle.MONTHLY) NeonCyan.copy(alpha = 0.25f) else Color.Transparent)
                                    .clickable { selectedCycle = BillingCycle.MONTHLY }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Monthly",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedCycle == BillingCycle.MONTHLY) TextPrimary else TextMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selectedCycle == BillingCycle.YEARLY) NeonMagenta.copy(alpha = 0.25f) else Color.Transparent)
                                    .clickable { selectedCycle = BillingCycle.YEARLY }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Save 20%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selectedCycle == BillingCycle.YEARLY) TextPrimary else TextMuted
                                )
                            }
                        }
                    }
                }
            }

            items(subscriptionPlans) { plan ->
                val effectiveCycle = plan.effectiveCycle(selectedCycle)
                val livePrice = remember(uiState.localizedPrices, plan, effectiveCycle) {
                    subscriptionManager.localizedPriceForPlan(plan, effectiveCycle)
                }
                SubscriptionPlanCard(
                    plan = plan,
                    cycle = selectedCycle,
                    displayPrice = livePrice,
                    isActive = uiState.activePlan == plan,
                    isProcessing = uiState.isProcessingPurchase,
                    onSelect = {
                        ImmersiveAudioManager.playClickSound()
                        if (plan == SubscriptionPlan.FREE) {
                            subscriptionManager.cancelPaidSubscription()
                        } else if (activity != null) {
                            subscriptionManager.launchSubscriptionPurchase(activity, plan, effectiveCycle)
                        } else {
                            subscriptionManager.showNotificationBanner("Unable to launch Google Play Billing from this screen context.")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TokenPackageCard(
    pkg: TokenPackage,
    displayPrice: String,
    isProcessing: Boolean,
    onBuyClick: () -> Unit
) {
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .neonEdgeBloom(
                cornerRadius = 14.dp,
                primaryAccent = EmeraldAccent,
                secondaryAccent = NeonAmber,
                intensity = 0.78f + 0.30f * aiPulse.stormFlashIntensity,
                isPulsing = aiPulse.isActive
            )
            .testTag("token_package_card_${pkg.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x4004140D)),
        border = BorderStroke(1.25.dp, aiPulse.edgeBrush(EmeraldAccent, NeonAmber))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = pkg.title,
                        style = backlitTitleStyle(glowColor = EmeraldAccent, blurRadius = 10f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(NeonAmber.copy(alpha = 0.2f))
                            .border(0.5.dp, NeonAmber, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+${pkg.tokens} Sparks",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = NeonAmber
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pkg.description,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "AI Calls: ~${pkg.tokens / 5} Images • ~${pkg.tokens / 8} 3D/Three.js • ~${pkg.tokens / 10} Videos",
                    fontSize = 12.sp,
                    color = NeonCyan,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Purchase Button with AiForge Brand Logo
            Button(
                onClick = onBuyClick,
                enabled = !isProcessing,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("buy_token_pack_${pkg.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyberSurfaceHighlight
                ),
                border = BorderStroke(1.dp, NeonAmber),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AiForgeBrandLogo(size = 18.dp, badgeColor = NeonAmber)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = displayPrice,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionPlanCard(
    plan: SubscriptionPlan,
    cycle: BillingCycle,
    displayPrice: String,
    isActive: Boolean,
    isProcessing: Boolean,
    onSelect: () -> Unit
) {
    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.82f)
    val borderColor = when {
        isActive -> NeonCyan
        plan == SubscriptionPlan.ENTERPRISE_199_99 -> NeonMagenta
        plan == SubscriptionPlan.CREATOR_PRO_49_99 -> NeonAmber
        else -> EmeraldAccent
    }
    val secondaryColor = if (borderColor == EmeraldAccent) NeonCyan else EmeraldAccent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .neonEdgeBloom(
                cornerRadius = 16.dp,
                primaryAccent = borderColor,
                secondaryAccent = secondaryColor,
                intensity = (if (isActive) 1.05f else 0.80f) + 0.32f * aiPulse.stormFlashIntensity,
                isPulsing = isActive || aiPulse.isActive
            )
            .testTag("subscription_plan_card_${plan.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0x4204150D)),
        border = BorderStroke(if (isActive) 2.dp else 1.3.dp, aiPulse.edgeBrush(borderColor, secondaryColor))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plan.displayName,
                        style = backlitTitleStyle(glowColor = borderColor, blurRadius = 12f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = displayPrice,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan
                    )
                    if (plan.isPaidSubscription && !plan.supportsYearly && cycle == BillingCycle.YEARLY) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Monthly billing only (Google Play $999.99 annual cap)",
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = NeonAmber
                        )
                    }
                }

                if (isActive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonCyan.copy(alpha = 0.25f))
                            .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "ACTIVE PLAN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = plan.featuresSummary,
                fontSize = 13.sp,
                color = TextSecondary,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = plan.callAllowanceSummary(),
                fontSize = 12.sp,
                color = NeonCyan,
                fontFamily = FontFamily.Monospace
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onSelect,
                enabled = !isActive && !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("select_plan_button_${plan.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isActive) CyberSurfaceHighlight else NeonCyan.copy(alpha = 0.22f)
                ),
                border = BorderStroke(1.dp, if (isActive) CyberBorder else NeonCyan),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AiForgeBrandLogo(size = 20.dp, badgeColor = NeonCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isActive) "Current Plan" else if (plan == SubscriptionPlan.FREE) "Downgrade to Free" else "Subscribe with Google Play",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) TextMuted else TextPrimary
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findUpgradeActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findUpgradeActivity()
    else -> null
}
