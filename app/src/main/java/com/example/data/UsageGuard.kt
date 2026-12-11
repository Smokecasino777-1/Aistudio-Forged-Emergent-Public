package com.example.data

import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.about.LegalAgreementManager
import com.example.admin.AdminKillSwitchManager
import com.example.auth.CustomerAuthManager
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
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class UsageGuardBlockType {
    NONE,
    LEGAL_AGREEMENT_REQUIRED,
    ACCOUNT_SIGN_IN_REQUIRED,
    MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED
}

data class UsageGuardDecision(
    val allowed: Boolean,
    val blockType: UsageGuardBlockType = UsageGuardBlockType.NONE,
    val usedCount: Int = 0,
    val monthlyLimit: Int = 5,
    val sparkTokens: Int = 0,
    val activePlanName: String = "Free Starter",
    val message: String = "Quota verified."
)

data class FirestoreGenerationLogEntry(
    val logId: String,
    val userId: String,
    val userEmail: String,
    val modeLabel: String,
    val promptSummary: String,
    val modelUsed: String,
    val timestamp: Long
)

/**
 * UsageGuard utility that hooks into the AI generation flow before any AI request:
 * 1. Verifies LegalDisclaimer acceptance (`LegalAgreementManager`).
 * 2. Verifies account authentication (with unlimited bypass for Owner `jraycwalker@gmail.com`).
 * 3. Queries the user's monthly generation quota in Cloud Firestore (`/users/{userId}/usage/{utcMonth}`).
 * 4. If the monthly limit is reached or exceeded, blocks the request and notifies the user to upgrade their plan.
 * 5. Records completed generation logs to Firestore (`/users/{userId}/generation_logs/{logId}`) for AdminDashboard telemetry.
 */
object UsageGuard {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _lastDecision = MutableStateFlow(UsageGuardDecision(allowed = true))
    val lastDecision: StateFlow<UsageGuardDecision> = _lastDecision.asStateFlow()

    private fun resolveDatabaseId(context: Context): String {
        return runCatching {
            val resId = context.resources.getIdentifier(
                "firestore_database_id",
                "string",
                context.packageName
            )
            if (resId != 0) context.getString(resId) else "(default)"
        }.getOrDefault("(default)")
    }

    /**
     * Synchronous pre-check suitable for immediate UI button handlers before launching a coroutine,
     * backed by the latest synced Firestore + AllowanceManager state.
     */
    fun evaluateImmediateGuard(
        context: Context,
        allowanceManager: AllowanceManager
    ): UsageGuardDecision {
        val appContext = context.applicationContext
        val allowance = allowanceManager.state.value
        val isAdmin = allowance.isUnlimitedAdmin ||
            allowance.currentAccountEmail.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)

        // 0. Master Kill Switches: generation_enabled & free_tier_enabled
        if (!AdminKillSwitchManager.generationEnabled && !isAdmin) {
            val decision = UsageGuardDecision(
                allowed = false,
                blockType = UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED,
                message = "Master Kill Switch: Generation Engine is currently disabled by Admin."
            )
            _lastDecision.value = decision
            return decision
        }
        if (!AdminKillSwitchManager.freeTierEnabled && allowance.activePlan == SubscriptionPlan.FREE && !isAdmin) {
            val decision = UsageGuardDecision(
                allowed = false,
                blockType = UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED,
                message = "Master Kill Switch: Free tier generations are currently disabled by Admin."
            )
            _lastDecision.value = decision
            return decision
        }

        // 1. Gate all generation features until LegalDisclaimer agreement is confirmed
        if (!LegalAgreementManager.isLegalAgreementConfirmed(appContext)) {
            val decision = UsageGuardDecision(
                allowed = false,
                blockType = UsageGuardBlockType.LEGAL_AGREEMENT_REQUIRED,
                usedCount = allowance.usedAllowance,
                monthlyLimit = allowance.activePlan.monthlyLimit,
                sparkTokens = allowance.sparkTokens,
                activePlanName = allowance.activePlan.displayName,
                message = "Legal Disclaimer Required: Please review and accept the Privacy Policy and Terms of Service to unlock AI generation."
            )
            _lastDecision.value = decision
            return decision
        }

        // 2. Owner/Admin has unlimited no-lock access
        if (isAdmin) {
            val decision = UsageGuardDecision(
                allowed = true,
                blockType = UsageGuardBlockType.NONE,
                usedCount = 0,
                monthlyLimit = 999999,
                sparkTokens = allowance.sparkTokens,
                activePlanName = "Enterprise Sovereign (Admin Unlimited)",
                message = "Admin Unlimited Access Verified."
            )
            _lastDecision.value = decision
            return decision
        }

        // 3. Require account authentication
        if (!allowance.isAccountAuthenticated) {
            val decision = UsageGuardDecision(
                allowed = false,
                blockType = UsageGuardBlockType.ACCOUNT_SIGN_IN_REQUIRED,
                usedCount = allowance.usedAllowance,
                monthlyLimit = allowance.activePlan.monthlyLimit,
                sparkTokens = allowance.sparkTokens,
                activePlanName = allowance.activePlan.displayName,
                message = allowanceManager.getBlockingReason()
            )
            _lastDecision.value = decision
            return decision
        }

        // 4. Check monthly generation quota + Spark tokens
        val usageSnapshot = UsageManager.usageState.value
        val effectiveUsed = maxOf(allowance.usedAllowance, usageSnapshot.usedGenerations)
        val effectiveLimit = if (allowance.isSecondaryAccountFreeBlocked) 0 else allowance.activePlan.monthlyLimit
        val hasPlanQuota = effectiveUsed < effectiveLimit
        val hasSparkTokens = allowance.sparkTokens > 0

        if (!hasPlanQuota && !hasSparkTokens) {
            val upgradeMsg = if (allowance.isSecondaryAccountFreeBlocked) {
                "Anti-Double-Account Shield: The 5 free monthly generations on this device were already claimed by the primary account on this device. Please upgrade your plan ($9.99–$199.99/mo) or purchase a Spark Token Pack to continue."
            } else {
                "Monthly generation quota reached ($effectiveUsed/$effectiveLimit used on ${allowance.activePlan.displayName}). Please upgrade your plan ($9.99 Pro Plus up to $199.99 Enterprise Sovereign) or purchase a Spark Token Pack to continue creating."
            }
            val decision = UsageGuardDecision(
                allowed = false,
                blockType = UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED,
                usedCount = effectiveUsed,
                monthlyLimit = effectiveLimit,
                sparkTokens = allowance.sparkTokens,
                activePlanName = allowance.activePlan.displayName,
                message = upgradeMsg
            )
            _lastDecision.value = decision
            return decision
        }

        val decision = UsageGuardDecision(
            allowed = true,
            blockType = UsageGuardBlockType.NONE,
            usedCount = effectiveUsed,
            monthlyLimit = effectiveLimit,
            sparkTokens = allowance.sparkTokens,
            activePlanName = allowance.activePlan.displayName,
            message = "Quota verified (${allowance.remainingAllowance} remaining)."
        )
        _lastDecision.value = decision
        return decision
    }

    /**
     * Suspending pre-flight hook called right before any AI request:
     * Queries the user's monthly generation quota in Cloud Firestore (`/users/{userId}/usage/{utcMonth}`)
     * and blocks the request if the limit is reached or exceeded, notifying the user to upgrade their plan.
     */
    suspend fun checkFirestoreQuotaBeforeAiRequest(
        context: Context,
        allowanceManager: AllowanceManager
    ): UsageGuardDecision = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val immediate = evaluateImmediateGuard(appContext, allowanceManager)
        if (!immediate.allowed) {
            return@withContext immediate
        }

        val allowance = allowanceManager.state.value
        val isAdmin = allowance.isUnlimitedAdmin ||
            allowance.currentAccountEmail.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)
        if (isAdmin) {
            return@withContext immediate
        }

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (fbUser != null) {
            val monthKey = UsageManager.getCurrentUtcMonth()
            val remoteUsed = withTimeoutOrNull(2500L) {
                runCatching {
                    val db = Firebase.firestore(resolveDatabaseId(appContext))
                    val doc = db.collection("users")
                        .document(fbUser.uid)
                        .collection("usage")
                        .document(monthKey)
                        .get()
                        .await()
                    if (doc.exists()) {
                        (doc.getLong("usedGenerations") ?: 0L).toInt()
                    } else {
                        0
                    }
                }.getOrDefault(0)
            } ?: 0

            val effectiveUsed = maxOf(immediate.usedCount, remoteUsed)
            val effectiveLimit = immediate.monthlyLimit
            if (effectiveUsed >= effectiveLimit && allowance.sparkTokens <= 0) {
                val blockedDecision = UsageGuardDecision(
                    allowed = false,
                    blockType = UsageGuardBlockType.MONTHLY_QUOTA_EXCEEDED_UPGRADE_REQUIRED,
                    usedCount = effectiveUsed,
                    monthlyLimit = effectiveLimit,
                    sparkTokens = allowance.sparkTokens,
                    activePlanName = allowance.activePlan.displayName,
                    message = "Firestore Quota Guard: Monthly limit reached ($effectiveUsed/$effectiveLimit generations used on ${allowance.activePlan.displayName}). Upgrade your plan ($9.99–$199.99/mo) or buy Spark Tokens to unlock more generations."
                )
                _lastDecision.value = blockedDecision
                return@withContext blockedDecision
            }
        }

        return@withContext immediate
    }

    /**
     * Records a completed AI generation in UsageManager + Cloud Firestore (`/users/{userId}/generation_logs/{logId}`)
     * so AdminDashboard can fetch and display aggregate generation logs from Firestore.
     */
    fun recordCompletedAiGeneration(
        context: Context,
        allowanceManager: AllowanceManager,
        modeLabel: String,
        promptSummary: String,
        modelUsed: String,
        consumeCredit: Boolean = true
    ) {
        val appContext = context.applicationContext
        UsageManager.recordGenerationUsed(
            context = appContext,
            allowanceManager = allowanceManager,
            consumeAllowance = consumeCredit
        )

        val allowance = allowanceManager.state.value
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val uid = fbUser?.uid ?: return
        val email = fbUser.email ?: allowance.currentAccountEmail.ifBlank { "authenticated@aiforge.io" }
        val now = System.currentTimeMillis()
        val logId = "gen_${now}_${(1000..9999).random()}"

        scope.launch {
            runCatching {
                val db = Firebase.firestore(resolveDatabaseId(appContext))
                val logPayload = mapOf(
                    "userId" to uid,
                    "userEmail" to email.take(160),
                    "modeLabel" to modeLabel.take(48),
                    "promptSummary" to promptSummary.take(300),
                    "modelUsed" to modelUsed.take(80),
                    "utcMonth" to UsageManager.getCurrentUtcMonth(),
                    "timestamp" to now,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("users")
                    .document(uid)
                    .collection("generation_logs")
                    .document(logId)
                    .set(logPayload, SetOptions.merge())
                    .await()
            }.onFailure { e ->
                Log.w("UsageGuard", "Firestore generation log write deferred: ${e.message}")
            }
        }
    }
}

/**
 * Modal dialog displayed by UsageGuard when a user's monthly generation quota in Firestore
 * is reached or exceeded, notifying the user to upgrade their plan ($9.99–$199.99/mo) or buy Spark Tokens.
 */
@Composable
fun UsageGuardUpgradeDialog(
    decision: UsageGuardDecision,
    onUpgradePlanClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("usage_guard_upgrade_dialog"),
            shape = RoundedCornerShape(16.dp),
            color = CyberSurface,
            border = BorderStroke(1.5.dp, NeonRed)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(CyberSurfaceHighlight, CircleShape)
                            .border(1.dp, NeonRed, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Monthly Quota Reached",
                            tint = NeonRed,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "MONTHLY QUOTA REACHED",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonRed,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "UsageGuard • ${decision.usedCount}/${decision.monthlyLimit} used on ${decision.activePlanName}",
                            fontSize = 12.sp,
                            color = NeonAmber,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyberBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = decision.message,
                            fontSize = 14.sp,
                            color = TextPrimary,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = "• Free Starter ($0.00): 5 Forge Credits trial\n" +
                                "• Pro Plus ($9.99/mo): 100 Forge Credits/mo • 10% Credit Discount\n" +
                                "• Creator Pro ($49.99/mo): 800 Forge Credits/mo • 20% Credit Discount\n" +
                                "• Enterprise Sovereign ($199.99/mo): 5,000 Forge Credits/mo • 25% Discount\n" +
                                "• Or purchase non-expiring Pay-As-You-Go Spark Packs (50–20,000 CR).",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 17.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        border = BorderStroke(1.dp, CyberBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("usage_guard_dismiss_button")
                    ) {
                        Text("Close", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    ElevatedButton(
                        onClick = {
                            onDismiss()
                            onUpgradePlanClick()
                        },
                        colors = ButtonDefaults.elevatedButtonColors(
                            containerColor = NeonLime,
                            contentColor = CyberBackground
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 52.dp)
                            .testTag("usage_guard_upgrade_plan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upgrade Plan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
