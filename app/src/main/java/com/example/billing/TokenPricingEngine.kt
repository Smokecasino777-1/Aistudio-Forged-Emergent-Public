package com.example.billing

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ai.AiProviderConfigurationService
import com.example.ai.ModelDeploymentState
import com.example.audio.ImmersiveAudioManager
import com.example.auth.CustomerAuthManager
import com.example.data.AllowanceManager
import com.example.data.SubscriptionPlan
import com.example.ui.theme.*
import kotlin.math.max
import kotlin.math.roundToInt

enum class DigitalGoodActionType(
    val title: String,
    val baseCredits: Int,
    val featureSlotKey: String,
    val requiresUpgradedTier: Boolean = false
) {
    CREATE_IMAGE("AI Image / Avatar / Wallpaper", 5, "IMAGE", false),
    EDIT_REMIX_IMAGE("AI Image Edit, Inpaint & 4K Upscale", 6, "IMAGE", false),
    ANIMATE_IMAGE_TO_VIDEO("Animate 2D Image into Motion Video (Max 30s)", 12, "VIDEO", true),
    CREATE_3D_STL("3D CAD / STL Mesh Creation", 8, "CAD_3D", false),
    THREE_JS_SCENE("Three.js 3D WebGL Interactive Scene", 8, "CAD_3D", false),
    REPAIR_3D_MESH("3D Mesh Manifold & STL Repair", 6, "CAD_3D", true),
    CREATE_AI_GAME("AI Playable 3D / WebGL Game Creation", 12, "CAD_3D", true),
    GOOGLE_MAPS_WORLD_SYNC("Google Maps 3D Terrain & Geospatial Data", 4, "CAD_3D", false),
    GOOGLE_SEARCH_GROUNDING("Google Search Live Web Data Grounding", 2, "CHAT", false),
    VOICE_CONVERSATION_TURN("Live AI Voice Conversation Turn", 2, "VOICE_MUSIC", false),
    CREATE_SHORT_VIDEO("AI Video Clip Generation (Max 30s)", 10, "VIDEO", true),
    STUDIO_LONG_VIDEO("Studio Video Generation (Max 30s)", 10, "VIDEO", true),
    VIDEO_SPLICE_FIX("AI Video Fix & Frame Inpaint", 6, "VIDEO", true),
    VIDEO_RECREATE_CLIP("AI Video Recreate & Scene Regen", 8, "VIDEO", true),
    VIDEO_ENHANCE_CLIP("AI Video Enhance & 4K HDR Upscale", 7, "VIDEO", true),
    VIDEO_EXTEND_CLIP("AI Video Length Extension (+5s / +15s / +30s)", 10, "VIDEO", true),
    STUDIO_MUSIC_FLOW("Google Music Flow Audio Track (Max 30s)", 5, "VOICE_MUSIC", false),
    CHAT_PROMPT("Forger Ai Assistant Prompt", 1, "CHAT", false),
    CLOUD_DEPLOY_HOST("AI Full-Stack Cloud Deployment & Hosting", 15, "CHAT", true),
    REMOTE_TASK_BROWSER("Remote Tasking Browser Execution", 5, "CHAT", true)
}

data class TokenCostQuote(
    val actionType: DigitalGoodActionType,
    val customLabel: String,
    val baseCost: Int,
    val durationSeconds: Int,
    val durationExtraCredits: Int,
    val activeProviderName: String,
    val activeModelId: String,
    val modelMultiplier: Float,
    val tierDiscountPercent: Int,
    val finalCreditCost: Int,
    val isPausedOrUnavailable: Boolean,
    val requiresTierUpgrade: Boolean,
    val isAdminExempt: Boolean,
    val currentTotalDurationSeconds: Int = 0,
    val repeatCount: Int = 1,
    val progressiveLengthSurcharge: Int = 0
)

object TokenPricingEngine {

    private fun isMasterAdminSession(context: Context): Boolean {
        val authUser = CustomerAuthManager(context).currentUser.value
        val allowanceState = AllowanceManager(context).state.value
        return allowanceState.isUnlimitedAdmin ||
            authUser.isAdmin ||
            authUser.email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)
    }

    /**
     * Calculates the unified Forge Credit / Spark Token price combining:
     * 1. Fixed category base cost
     * 2. Video/Audio duration scaling (30s max initial generation: 5s, 15s, 30s)
     * 3. Repeatable Video Editor extensions (+5s, +15s, +30s) with escalating progressive surcharges
     *    as cumulative video duration and repeat count increase
     * 4. Dynamic AI model complexity multiplier from AiProviderConfigurationService
     * 5. Subscription tier discount (Pro 10%, Creator 20%, Enterprise 25%, Admin 100% exempt)
     */
    fun calculateQuote(
        context: Context,
        actionType: DigitalGoodActionType,
        durationSeconds: Int = 0,
        customDescription: String = actionType.title,
        currentTotalDurationSeconds: Int = 0,
        repeatCount: Int = 1
    ): TokenCostQuote {
        val providerService = AiProviderConfigurationService.getInstance(context)
        val isAdmin = isMasterAdminSession(context)
        val currentPlan = AllowanceManager.getCurrentPlan(context)
        val sparkBalance = AllowanceManager.getSparkTokens(context)

        val slot = providerService.getActiveSlotForFeature(actionType.featureSlotKey)
        val modelMultiplier = slot?.complexityMultiplier ?: 1.0f
        val activeModelId = slot?.activeModelName ?: "gemini-3.8-flash"
        val activeProviderName = slot?.providerId?.displayName ?: "Google Gemini (AI Studio / Firebase AI)"
        val isSlotUnavailable = slot != null &&
            (slot.state == ModelDeploymentState.PAUSED ||
                slot.state == ModelDeploymentState.REMOVED)

        val safeRepeats = repeatCount.coerceAtLeast(1)

        // Progressive cumulative duration surcharge for repeatable +5s, +15s, +30s extensions
        val progressiveSurcharge = if (actionType == DigitalGoodActionType.VIDEO_EXTEND_CLIP) {
            var surchargeSum = 0
            for (r in 0 until safeRepeats) {
                val cumulativeEndSec = currentTotalDurationSeconds + ((r + 1) * durationSeconds)
                // Escalating surcharge for longer and longer total duration brackets + repeat step compounding
                val bracketSurcharge = (cumulativeEndSec / 15) * 4
                val repeatStepSurcharge = r * 6
                surchargeSum += bracketSurcharge + repeatStepSurcharge
            }
            surchargeSum
        } else {
            0
        }

        // Duration scaling: 30s max initial generation, plus progressive extension pricing for +5s / +15s / +30s
        val durationExtra = when (actionType) {
            DigitalGoodActionType.CREATE_SHORT_VIDEO,
            DigitalGoodActionType.STUDIO_LONG_VIDEO,
            DigitalGoodActionType.ANIMATE_IMAGE_TO_VIDEO -> {
                val cappedGenDuration = durationSeconds.coerceAtMost(30)
                when {
                    cappedGenDuration <= 5 -> 0        // Base credits for 5s initial gen
                    cappedGenDuration <= 15 -> 8       // +8 credits for 15s initial gen
                    else -> 20                         // +20 credits for 30s max initial gen
                }
            }
            DigitalGoodActionType.VIDEO_EXTEND_CLIP -> {
                val perRepeatIncrementExtra = when {
                    durationSeconds <= 5 -> 5          // +5s extension increment
                    durationSeconds <= 15 -> 15        // +15s extension increment
                    else -> 30                         // +30s extension increment
                }
                (perRepeatIncrementExtra * safeRepeats) + progressiveSurcharge
            }
            DigitalGoodActionType.VIDEO_SPLICE_FIX,
            DigitalGoodActionType.VIDEO_RECREATE_CLIP,
            DigitalGoodActionType.VIDEO_ENHANCE_CLIP -> {
                when {
                    durationSeconds <= 5 -> 0
                    durationSeconds <= 15 -> 4
                    durationSeconds <= 30 -> 10
                    else -> 10 + ((durationSeconds - 30) / 15) * 5
                }
            }
            DigitalGoodActionType.STUDIO_MUSIC_FLOW -> {
                val cappedMusicDuration = durationSeconds.coerceAtMost(30)
                when {
                    cappedMusicDuration <= 5 -> 0      // 5 credits for 5s
                    cappedMusicDuration <= 15 -> 3     // 8 credits for 15s
                    else -> 7                          // 12 credits for 30s max initial gen
                }
            }
            else -> 0
        }

        val effectiveBaseCredits = actionType.baseCredits * safeRepeats
        val rawSubtotal = ((effectiveBaseCredits + durationExtra) * modelMultiplier).roundToInt()

        val discountPercent = when (currentPlan) {
            SubscriptionPlan.FREE -> 0
            SubscriptionPlan.PRO_9_99 -> 10
            SubscriptionPlan.CREATOR_PRO_49_99 -> 20
            SubscriptionPlan.ENTERPRISE_199_99 -> 25
        }

        val discountedCost = max(1, (rawSubtotal * (100 - discountPercent) / 100.0f).roundToInt())
        val finalCost = if (isAdmin) 0 else discountedCost

        // Check if locked by subscription tier (unless user is Admin, on paid tier, or holds purchased Spark Tokens)
        val requiresUpgrade = !isAdmin &&
            actionType.requiresUpgradedTier &&
            currentPlan == SubscriptionPlan.FREE &&
            sparkBalance < finalCost

        return TokenCostQuote(
            actionType = actionType,
            customLabel = customDescription,
            baseCost = effectiveBaseCredits,
            durationSeconds = durationSeconds * safeRepeats,
            durationExtraCredits = durationExtra,
            activeProviderName = activeProviderName,
            activeModelId = activeModelId,
            modelMultiplier = modelMultiplier,
            tierDiscountPercent = discountPercent,
            finalCreditCost = finalCost,
            isPausedOrUnavailable = isSlotUnavailable && !isAdmin,
            requiresTierUpgrade = requiresUpgrade,
            isAdminExempt = isAdmin,
            currentTotalDurationSeconds = currentTotalDurationSeconds,
            repeatCount = safeRepeats,
            progressiveLengthSurcharge = progressiveSurcharge
        )
    }
}

@Composable
fun PreFlightCreditConfirmationDialog(
    quote: TokenCostQuote,
    onConfirmProceed: () -> Unit,
    onCancel: () -> Unit,
    onNavigateToUpgradeOrTokens: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val currentPlan = remember { AllowanceManager.getCurrentPlan(context) }
    val remainingAllowance = remember { AllowanceManager.getRemainingGenerations(context) }
    val sparkTokens = remember { AllowanceManager.getSparkTokens(context) }
    val totalAvailableCredits = remainingAllowance + sparkTokens

    val infiniteTransition = rememberInfiniteTransition(label = "preflight_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 460.dp)
                .border(
                    BorderStroke(
                        width = 1.8.dp,
                        color = SolidEdgeGlow.copy(alpha = glowAlpha)
                    ),
                    RoundedCornerShape(22.dp)
                )
                .testTag("preflight_credit_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = CyberDrawerSurface.copy(alpha = 0.95f),
            tonalElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NeonAmber.copy(alpha = 0.16f))
                            .border(1.dp, NeonAmber.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Bolt,
                            contentDescription = "Forge Credits",
                            tint = NeonAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FORGE CREDIT CONFIRMATION",
                            color = NeonAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = quote.customLabel,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Main Question Prompt requested by user
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CyberSurface.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (quote.isAdminExempt) {
                                "Admin Unlimited Mode active (0 Forge Credits charged). Ready to create this digital good?"
                            } else {
                                "This will cost ${quote.finalCreditCost} Forge Credits to make this digital good. Do you want to proceed?"
                            },
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = "Click Proceed below to launch creation by AiForge, or Cancel to go back or start over.",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                // Breakdown Table
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CyberSurfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, CyberBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CostRow(
                            if (quote.repeatCount > 1) "Category Base Price (${quote.repeatCount}x Repeats)" else "Category Base Price",
                            "${quote.baseCost} Credits",
                            Color.White
                        )
                        if (quote.durationSeconds > 0) {
                            CostRow(
                                if (quote.repeatCount > 1) "Added Duration (+${quote.durationSeconds}s across ${quote.repeatCount}x repeats)" else "Duration Length (${quote.durationSeconds}s)",
                                if (quote.durationExtraCredits > 0) "+${quote.durationExtraCredits} Credits" else "Shortest Clip Base (10 CR)",
                                NeonCyan
                            )
                        }
                        if (quote.progressiveLengthSurcharge > 0) {
                            CostRow(
                                "Longer Total Duration Surcharge (${quote.currentTotalDurationSeconds}s → ${quote.currentTotalDurationSeconds + quote.durationSeconds}s)",
                                "Included (+${quote.progressiveLengthSurcharge} CR)",
                                NeonOrange
                            )
                        }
                        CostRow(
                            "Active Model (${quote.activeModelId})",
                            "${quote.modelMultiplier}x (${quote.activeProviderName})",
                            TextSecondary
                        )
                        if (quote.tierDiscountPercent > 0) {
                            CostRow(
                                "${currentPlan.displayName} Discount",
                                "-${quote.tierDiscountPercent}%",
                                NeonLime
                            )
                        }
                        HorizontalDivider(color = CyberBorder, modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TOTAL FORGE CHARGE",
                                color = NeonAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = if (quote.isAdminExempt) "0 CREDITS (ADMIN)" else "${quote.finalCreditCost} CREDITS",
                                color = if (quote.isAdminExempt) NeonLime else NeonAmber,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Your Available Balance", color = TextSecondary, fontSize = 12.sp)
                            Text(
                                text = if (quote.isAdminExempt) "UNLIMITED" else "$totalAvailableCredits Credits ($remainingAllowance Plan + $sparkTokens Spark)",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Status / Tier Gate Warnings
                if (quote.isPausedOrUnavailable) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PauseCircle, contentDescription = null, tint = NeonRed)
                            Text(
                                text = "This model slot is currently paused by the Admin. Please try again shortly or switch engines.",
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }
                } else if (quote.requiresTierUpgrade || (!quote.isAdminExempt && totalAvailableCredits < quote.finalCreditCost)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = NeonRed.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, NeonRed.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = NeonAmber)
                                Text(
                                    text = if (quote.requiresTierUpgrade) {
                                        "SUBSCRIPTION TIER OR TOKEN PACK REQUIRED"
                                    } else {
                                        "INSUFFICIENT FORGE CREDITS"
                                    },
                                    color = NeonAmber,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "Upgrade to an optional Monthly or Yearly Pro/Creator plan, or top up a Spark Token Package to unlock this creation immediately.",
                                color = Color.White,
                                fontSize = 12.sp
                            )
                            if (onNavigateToUpgradeOrTokens != null) {
                                Button(
                                    onClick = {
                                        ImmersiveAudioManager.playSynthPulse()
                                        onCancel()
                                        onNavigateToUpgradeOrTokens()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonAmber,
                                        contentColor = Color.Black
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("preflight_upgrade_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("VIEW MONTHLY / YEARLY PLANS & TOKENS", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Action Buttons: Proceed vs Cancel / Start Over
                val canProceed = !quote.isPausedOrUnavailable &&
                    !quote.requiresTierUpgrade &&
                    (quote.isAdminExempt || totalAvailableCredits >= quote.finalCreditCost)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            ImmersiveAudioManager.playClickSound()
                            onCancel()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preflight_cancel_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyberBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text(
                            text = "CANCEL / BACK",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            ImmersiveAudioManager.playSynthPulse()
                            if (!quote.isAdminExempt) {
                                AllowanceManager.consumeCredits(context, quote.finalCreditCost)
                            }
                            AllowanceManager.recordActionCharge(
                                context = context,
                                actionKey = quote.actionType.name,
                                creditsCharged = if (quote.isAdminExempt) 0 else quote.finalCreditCost
                            )
                            onConfirmProceed()
                        },
                        enabled = canProceed,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("preflight_proceed_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = Color.Black,
                            disabledContainerColor = CyberSurfaceVariant,
                            disabledContentColor = TextMuted
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (quote.isAdminExempt) {
                                "PROCEED (ADMIN)"
                            } else {
                                "PROCEED (${quote.finalCreditCost} CR)"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CostRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(text = value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
