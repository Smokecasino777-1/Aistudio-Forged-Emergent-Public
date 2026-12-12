package com.example.billing

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.ImmersiveAudioManager
import com.example.data.AllowanceManager
import com.example.data.AllowanceState
import com.example.ui.components.AiForgeBrandLogo
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.backlitTitleStyle
import com.example.ui.theme.neonEdgeBloom
import com.example.ui.theme.rememberAiEdgePulse

/**
 * Reusable Forge Credits Display Component.
 * - Pulls current live balance from AllowanceManager / Firebase Firestore state.
 * - Triggers a low-balance alert status banner when balance < 50 credits.
 * - Provides a "Buy More" top-up button to purchase Spark Token packages or upgrade subscription plan.
 */
@Composable
fun ForgeCreditsDisplayComponent(
    allowanceManager: AllowanceManager,
    onBuyMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allowanceState by allowanceManager.state.collectAsState()
    val isLowBalance = allowanceState.remainingAllowance < CreditTransactionManager.LOW_BALANCE_THRESHOLD &&
        !allowanceState.isUnlimitedAdmin

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_glow")
    val pulseGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow_alpha"
    )

    val aiPulse = rememberAiEdgePulse(idleAlpha = 0.82f)
    val cardAccent = when {
        allowanceState.isUnlimitedAdmin -> NeonMagenta
        isLowBalance -> NeonRed
        else -> EmeraldAccent
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .neonEdgeBloom(
                cornerRadius = 16.dp,
                primaryAccent = cardAccent,
                secondaryAccent = NeonCyan,
                intensity = 0.85f + 0.30f * aiPulse.stormFlashIntensity,
                isPulsing = aiPulse.isActive || isLowBalance
            )
            .testTag("forge_credits_display_component"),
        colors = CardDefaults.cardColors(
            containerColor = Color(0x4204150D)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.4.dp,
            when {
                allowanceState.isUnlimitedAdmin -> aiPulse.edgeBrush(NeonMagenta, NeonCyan)
                isLowBalance -> aiPulse.edgeBrush(NeonRed.copy(alpha = pulseGlowAlpha), NeonAmber)
                else -> aiPulse.edgeBrush(EmeraldAccent, NeonCyan)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row: Icon, Title & Buy More Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isLowBalance) NeonRed.copy(alpha = 0.2f) else NeonAmber.copy(alpha = 0.2f)
                            )
                            .border(
                                1.dp,
                                if (isLowBalance) NeonRed else NeonAmber,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = "Forge Credits",
                            tint = if (isLowBalance) NeonRed else NeonAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "FORGE CREDITS BALANCE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isLowBalance) NeonRed else NeonAmber,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (allowanceState.isUnlimitedAdmin) "Owner Admin • Unlimited Access" else "Plan Quota + Spark Tokens",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                // Buy More Button
                ElevatedButton(
                    onClick = {
                        ImmersiveAudioManager.playSynthPulse()
                        onBuyMoreClick()
                    },
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = if (isLowBalance) NeonRed else NeonMagenta,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("buy_more_credits_button")
                ) {
                    AiForgeBrandLogo(
                        size = 18.dp,
                        badgeColor = Color.White,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BUY TOKENS & UPGRADE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Big Number Display Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = if (allowanceState.isUnlimitedAdmin) {
                            "UNLIMITED"
                        } else {
                            "${allowanceState.remainingAllowance} CREDITS"
                        },
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = when {
                            allowanceState.isUnlimitedAdmin -> NeonLime
                            isLowBalance -> NeonRed
                            else -> NeonCyan
                        },
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = if (allowanceState.isUnlimitedAdmin) {
                            "Bypasses all limits & model lock quotas"
                        } else {
                            "Plan: ${allowanceState.remainingPlanAllowance} / ${allowanceState.activePlan.monthlyLimit} • Sparks: ${allowanceState.sparkTokens}"
                        },
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            if (allowanceState.activePlan.isPaidSubscription) NeonLime.copy(alpha = 0.16f) else CyberSurfaceVariant,
                            RoundedCornerShape(6.dp)
                        )
                        .border(
                            0.5.dp,
                            if (allowanceState.activePlan.isPaidSubscription) NeonLime else CyberBorder,
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = allowanceState.activePlan.displayName.uppercase(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (allowanceState.activePlan.isPaidSubscription) NeonLime else TextSecondary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Low Balance System Alert Banner (<50 credits threshold)
            if (isLowBalance) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NeonRed.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                        .border(1.dp, NeonRed.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                        .testTag("low_balance_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Low Balance Alert",
                            tint = NeonRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LOW BALANCE ALERT (<50 CREDITS)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = NeonRed,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "You have ${allowanceState.remainingAllowance} credits left. Top up a Spark Token package ($2.99–$39.99) to ensure uninterrupted video, 3D, and AI generation.",
                                fontSize = 12.sp,
                                color = TextPrimary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
