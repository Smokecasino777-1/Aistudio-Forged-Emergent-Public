package com.example.billing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AllowanceManager
import com.example.ui.components.AnimatedCyberBackground
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.neonEdgeBloom
import com.example.ui.theme.rememberAiEdgePulse
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PurchaseHistoryScreen(
    subscriptionManager: SubscriptionManager,
    onBuyMoreClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allowanceManager = remember { AllowanceManager(context) }
    val creditTxManager = remember { CreditTransactionManager.getInstance(context) }
    
    val uiState by subscriptionManager.uiState.collectAsState()
    val transactions by creditTxManager.transactions.collectAsState()
    val purchases = uiState.purchaseHistory
    
    var selectedTab by remember { mutableIntStateOf(0) }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    AnimatedCyberBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Balance Header Component
            ForgeCreditsDisplayComponent(
                allowanceManager = allowanceManager,
                onBuyMoreClick = onBuyMoreClick
            )

            // Header Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "BILLING & USAGE LEDGER",
                            style = backlitTitleStyle(glowColor = EmeraldAccent, blurRadius = 14f),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Firestore Synced • Real-Time Credit Usage",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .background(NeonCyan.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (selectedTab == 0) "${transactions.size} RECENT TX" else "${purchases.size} ORDERS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Billing Ledger Status Banner
            BillingSyncLoadingIndicator(
                message = uiState.firestoreStatusMessage
            )

            // Vico 30-Day Daily Credit Consumption Bar Chart
            BillingDailyCreditBarChart()

            val aiPulse = rememberAiEdgePulse(idleAlpha = 0.80f)
            // Category Tab Selector
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0x4204150D),
                contentColor = NeonCyan,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = EmeraldAccent,
                        height = 3.dp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .neonEdgeBloom(cornerRadius = 10.dp, primaryAccent = EmeraldAccent, secondaryAccent = NeonCyan, intensity = 0.72f)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.2.dp, aiPulse.edgeBrush(EmeraldAccent, NeonCyan), RoundedCornerShape(10.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "CREDIT USAGE (${transactions.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == 0) NeonCyan else TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "SPARK ORDERS (${purchases.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedTab == 1) NeonLime else TextSecondary,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                )
            }

            if (selectedTab == 0) {
                // Tab 0: Credit Usage Transactions Ledger
                if (transactions.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No Credit Transactions Recorded",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Your AI video, image, chat, and 3D mesh generations will be logged here with detailed credit deduction tracking.",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    transactions.forEach { tx ->
                        CreditTransactionCard(tx = tx, dateFormat = dateFormat)
                    }
                }
            } else {
                // Tab 1: Token Package Purchase Orders
                if (purchases.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CyberSurface),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShoppingBag,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No Past Purchases Found in Firestore Ledger",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "When you purchase subscription plans or Spark token packs, your transaction history will appear here and sync securely across your devices.",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    purchases.forEach { order ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neonEdgeBloom(
                                    cornerRadius = 12.dp,
                                    primaryAccent = if (order.firestoreSynced) NeonLime else EmeraldAccent,
                                    secondaryAccent = NeonCyan,
                                    intensity = 0.72f
                                ),
                            colors = CardDefaults.cardColors(containerColor = Color(0x4004140D)),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, if (order.firestoreSynced) NeonLime.copy(alpha = 0.75f) else CyberBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingBag,
                                            contentDescription = null,
                                            tint = NeonMagenta,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = order.packageTitle,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                    }
                                    Text(
                                        text = order.priceLabel,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Order ID: ${order.orderId}",
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Text(
                                        text = dateFormat.format(Date(order.timestamp)),
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "+${order.tokensAdded} Sparks Credited",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NeonLime
                                    )

                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (order.firestoreSynced) NeonLime.copy(alpha = 0.15f) else CyberSurfaceVariant,
                                                RoundedCornerShape(4.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (order.firestoreSynced) "Firestore Synced" else "Local Pending",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (order.firestoreSynced) NeonLime else TextMuted,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditTransactionCard(
    tx: CreditTransaction,
    dateFormat: SimpleDateFormat,
    modifier: Modifier = Modifier
) {
    val categoryIcon: ImageVector = when (tx.category) {
        TransactionCategory.VIDEO -> Icons.Default.Videocam
        TransactionCategory.IMAGE -> Icons.Default.Image
        TransactionCategory.CHAT -> Icons.Default.Forum
        TransactionCategory.CAD_3D -> Icons.Default.Category
        TransactionCategory.MUSIC -> Icons.Default.Audiotrack
        TransactionCategory.TOP_UP -> Icons.Default.Bolt
        TransactionCategory.PLAN_RENEWAL -> Icons.Default.WorkspacePremium
    }

    val categoryColor: Color = when (tx.category) {
        TransactionCategory.VIDEO -> NeonCyan
        TransactionCategory.IMAGE -> NeonMagenta
        TransactionCategory.CHAT -> NeonLime
        TransactionCategory.CAD_3D -> NeonAmber
        TransactionCategory.MUSIC -> NeonViolet
        TransactionCategory.TOP_UP -> NeonLime
        TransactionCategory.PLAN_RENEWAL -> NeonCyan
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .neonEdgeBloom(
                cornerRadius = 12.dp,
                primaryAccent = categoryColor,
                secondaryAccent = EmeraldAccent,
                intensity = 0.72f
            ),
        colors = CardDefaults.cardColors(containerColor = Color(0x4004140D)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, if (tx.isSyncedToCloud) categoryColor.copy(alpha = 0.70f) else CyberBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.16f))
                    .border(1.dp, categoryColor.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = tx.category.displayName,
                    tint = categoryColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tx.category.displayName.uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = categoryColor,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = if (tx.amount > 0) "+${tx.amount} CREDITS" else "${tx.amount} CREDITS",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (tx.amount > 0) NeonLime else NeonRed,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = tx.description,
                    fontSize = 12.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Balance after: ${tx.resultingBalance} • ${dateFormat.format(Date(tx.timestamp))}",
                        fontSize = 12.sp,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace
                    )

                    Box(
                        modifier = Modifier
                            .background(
                                if (tx.isSyncedToCloud) NeonLime.copy(alpha = 0.15f) else CyberSurfaceVariant,
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (tx.isSyncedToCloud) "Synced" else "Local",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.isSyncedToCloud) NeonLime else TextMuted,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
