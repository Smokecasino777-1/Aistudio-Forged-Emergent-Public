package com.example.billing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

data class SubscriptionTierBenefit(
    val name: String,
    val price: String,
    val credits: String,
    val highlight: String,
    val isPopular: Boolean = false,
    val color: Color
)

/**
 * High-converting 'Upgrade to Pro' bottom sheet UI in Jetpack Compose that displays
 * the benefits of the five subscription tiers via Google Play Billing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradeToProBottomSheet(
    isPaymentRequired402: Boolean = false,
    onDismiss: () -> Unit = {},
    onSelectTier: (String) -> Unit = {}
) {
    val tiers = remember {
        listOf(
            SubscriptionTierBenefit("Free Starter", "$0.00 / mo", "5 Forge Credits / mo", "Device-bound starter trial • 5 AI generations", false, Color(0xFF94A3B8)),
            SubscriptionTierBenefit("Pro Plus", "$9.99 / mo • $94.99 / yr", "100 Forge Credits / mo", "1080p/4K Export • 10% Credit Discount • pro_plus", false, NeonGreen),
            SubscriptionTierBenefit("Creator Pro", "$49.99 / mo • $479.99 / yr", "800 Forge Credits / mo", "Full Studio, 3D STL & Video • 20% Discount • creator_pro", true, NeonViolet),
            SubscriptionTierBenefit("Enterprise Sovereign", "$199.99 / mo (Monthly only)", "5,000 Forge Credits / mo", "Dedicated 4K 120FPS GPU • 25% Discount • enterprise", false, NeonMagenta)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF070814),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header icon & 402 notice if applicable
            Surface(
                shape = RoundedCornerShape(50),
                color = NeonViolet.copy(alpha = 0.2f),
                border = BorderStroke(1.5.dp, NeonViolet)
            ) {
                Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(32.dp))
                }
            }

            if (isPaymentRequired402) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NeonRed.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, NeonRed)
                ) {
                    Text(
                        text = "Credit Balance Depleted: Upgrade a tier or top up a Spark Token Pack via Google Play to resume instant AI generations.",
                        color = Color(0xFFFF8095),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Text(
                text = "Unlock AiForge Cinematic Studio",
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall
            )

            Text(
                text = "Choose your Google Play subscription tier to power high-definition cinematic image generation, 3D printing pipelines, and multi-shot video synthesis.",
                color = TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Vico 30-Day Daily Credit Consumption Bar Chart in Billing Modal
            BillingDailyCreditBarChart(compactMode = true)

            // Horizontal Tier Selector
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(tiers) { tier ->
                    Card(
                        onClick = { onSelectTier(tier.name) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (tier.isPopular) Color(0xFF1A1438) else Color(0xFF0E1226)
                        ),
                        border = BorderStroke(if (tier.isPopular) 2.5.dp else 1.5.dp, if (tier.isPopular) NeonViolet else tier.color.copy(alpha = 0.6f)),
                        modifier = Modifier.width(240.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tier.name, color = tier.color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                if (tier.isPopular) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = NeonViolet
                                    ) {
                                        Text("POPULAR", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            Text(tier.price, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(tier.credits, color = NeonGreen, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            HorizontalDivider(color = Color(0xFF2E1E59), thickness = 1.dp)
                            Text(tier.highlight, color = TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }

            Button(
                onClick = { onSelectTier("Creator Pro") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Upgrade to Creator Pro ($49.99/mo)", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Maybe Later", color = TextMuted, fontSize = 14.sp)
            }
        }
    }
}
