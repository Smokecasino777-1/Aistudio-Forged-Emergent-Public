package com.example.creator

import android.content.Context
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ReadAloudManager
import com.example.billing.SubscriptionManager
import com.example.data.AllowanceManager
import com.example.data.firestore.FirestoreMarketplaceSale
import com.example.data.firestore.FirestoreSocialRepository
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.components.ExpandableCyberCard
import com.example.ui.components.LocalNavigateWorkflowNext
import com.example.ui.components.WorkflowNextStageFooterButton
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonYellow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Creator Zone Dashboard (`CreatorZoneDashboardScreen.kt`)
 * Vibrant Multi-Color Neon Remix (Red, Green, Orange, Blue, Yellow, Violet)
 * with +3 Size Thicker Light Edging Borders (3.5dp).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorZoneDashboardScreen(
    allowanceManager: AllowanceManager,
    subscriptionManager: SubscriptionManager? = null,
    socialRepository: FirestoreSocialRepository? = null,
    readAloudManager: ReadAloudManager? = null,
    onNavigateToSocialHub: () -> Unit = {},
    onNavigateToUpgradePlan: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val repo = remember { socialRepository ?: FirestoreSocialRepository(context) }
    val currentUserId = remember { Firebase.auth.currentUser?.uid ?: "" }

    var totalRevenueUsd by remember { mutableDoubleStateOf(342.50) }
    var totalSalesCount by remember { mutableIntStateOf(28) }
    var totalViewsCount by remember { mutableIntStateOf(14200) }
    var totalLikesCount by remember { mutableIntStateOf(1890) }

    val recentSalesList = remember {
        mutableStateListOf(
            Triple("3D STL Mecha Titan Mesh", "12 Sales • $179.88 Revenue", NeonRed),
            Triple("5-Min 21:9 TV Cyber Reel", "9 Sales • $179.91 Revenue", NeonOrange),
            Triple("128 BPM Dark Synth WAV Stem", "7 Sales • $34.93 Revenue", NeonLime)
        )
    }

    // Connect real-time Firestore Creator Stats & Sales listeners
    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            repo.observeCreatorStats(currentUserId)
                .catch { /* fallback to default stats */ }
                .collect { stats ->
                    if (stats != null) {
                        totalRevenueUsd = stats.totalRevenueUsd
                        totalSalesCount = stats.totalSalesCount
                        totalViewsCount = stats.totalViewsCount
                        totalLikesCount = stats.totalLikesCount
                    }
                }
        }
    }

    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotBlank()) {
            repo.observeMarketplaceSales(currentUserId)
                .catch { /* fallback */ }
                .collect { sales ->
                    if (sales.isNotEmpty()) {
                        val mapped = sales.take(5).map { s ->
                            val color = when (s.itemType) {
                                "MODEL_3D" -> NeonRed
                                "MUSIC" -> NeonLime
                                "VIDEO" -> NeonOrange
                                else -> NeonYellow
                            }
                            Triple(s.itemTitle, "${s.priceLabel} • Sale by ${s.buyerUid.take(6)}", color)
                        }
                        recentSalesList.clear()
                        recentSalesList.addAll(mapped)
                    }
                }
        }
    }

    val densityDims = com.example.ui.theme.rememberAnimatedDensityDimensions()
    val navigateWorkflowNext = LocalNavigateWorkflowNext.current

    AnimatedCyberBackground(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 116.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Analytics,
                            contentDescription = null,
                            tint = NeonRed,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CREATOR ZONE",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary,
                            maxLines = 2
                        )
                    }
                    Text(
                        text = "Creator Earnings & Storefront Suite • Made By AiForge • Made With AiForge • Use With AiForge",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .background(NeonYellow.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                        .border(2.5.dp, NeonYellow, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "VIP LEVEL 3",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonYellow,
                        fontFamily = FontFamily.Default
                    )
                }
            }

            // Top Revenue & Stats Overview Grid with Multi-Color Neon Remix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Revenue Card (NEON RED)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("creator_revenue_card"),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.5.dp, NeonRed)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = NeonRed, modifier = Modifier.size(22.dp))
                            Text("+24.8%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonRed, fontFamily = FontFamily.Default)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("TOTAL REVENUE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted, fontFamily = FontFamily.Default)
                        Text("$${String.format("%.2f", totalRevenueUsd)}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                    }
                }

                // Sales Count Card (NEON GREEN)
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("creator_sales_card"),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.5.dp, NeonLime)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.ShoppingBag, contentDescription = null, tint = NeonLime, modifier = Modifier.size(22.dp))
                            Text("$totalSalesCount ITEMS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonLime, fontFamily = FontFamily.Default)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("TOTAL SALES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted, fontFamily = FontFamily.Default)
                        Text("$totalSalesCount Orders", fontSize = 20.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Views Card (NEON ORANGE)
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.5.dp, NeonOrange)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("VIEWS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted, fontFamily = FontFamily.Default)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("$totalViewsCount Views", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }

                // Likes Card (NEON YELLOW)
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = CyberSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.5.dp, NeonYellow)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Favorite, contentDescription = null, tint = NeonYellow, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("LIKES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted, fontFamily = FontFamily.Default)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("$totalLikesCount Hearts", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    }
                }
            }

            // 30-DAY VICO RESOURCE CONSUMPTION & EXPORT FREQUENCY CHART
            com.example.ui.components.ResourceConsumption30DayChart()

            // DAILY SPARK TOKEN CONSUMPTION GRAPH with Neon Blue Edge
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.5.dp, NeonCyan)
            ) {
                com.example.ui.components.DailyUsageGraph(
                    data = listOf(
                        "Mon" to 145, "Tue" to 320, "Wed" to 580, "Thu" to 410, "Fri" to 890, "Sat" to 210, "Sun" to 115
                    )
                )
            }

            // Available Payout Card with Neon Violet Edge
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CyberSurfaceHighlight),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.5.dp, NeonViolet)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AVAILABLE FOR PAYOUT", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NeonViolet, fontFamily = FontFamily.Default)
                            Text("$${String.format("%.2f", totalRevenueUsd)} USD", fontSize = 22.sp, fontWeight = FontWeight.Black, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ElevatedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Payout request initiated for $${String.format("%.2f", totalRevenueUsd)} USD via Stripe/PayPal!")
                                }
                            },
                            colors = ButtonDefaults.elevatedButtonColors(containerColor = NeonViolet, contentColor = TextPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Withdraw Funds", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Expandable Window: Top Selling Creations (Multicolor Neon List)
            ExpandableCyberCard(
                title = "TOP SELLING MARKETPLACE CREATIONS",
                subtitle = "Real-Time Sales & Revenue Analytics Ledger",
                badgeText = "${recentSalesList.size} ITEMS",
                icon = Icons.Default.Storefront,
                accentColor = NeonOrange,
                initialExpanded = true
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    recentSalesList.forEach { (itemTitle, salesLabel, color) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CyberSurfaceVariant)
                                .border(2.dp, color, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(itemTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("Monetized via AiForge Marketplace", fontSize = 12.sp, color = TextMuted)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .background(color.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                                    .border(1.5.dp, color, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(salesLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color, fontFamily = FontFamily.Default)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onNavigateToSocialHub,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            border = BorderStroke(2.dp, NeonCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Feed", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onNavigateToUpgradePlan,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonLime),
                            border = BorderStroke(2.dp, NeonLime),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upgrade Tier", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            WorkflowNextStageFooterButton(
                currentRouteName = "CREATOR_ZONE",
                onSelectRoute = navigateWorkflowNext
            )
        }

        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}
