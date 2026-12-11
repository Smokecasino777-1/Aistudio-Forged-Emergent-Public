package com.example.about

import android.content.Context
import android.content.SharedPreferences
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UsageManager
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceHighlight
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.TextMuted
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

data class LegalAgreementState(
    val isConfirmed: Boolean = true,
    val acceptedTimestamp: Long = 0L,
    val policyVersion: String = "2.0",
    val isFirestoreSynced: Boolean = false,
    val syncedUserId: String = ""
)

/**
 * Manages the user's Legal Disclaimer agreement (Privacy Policy & Terms of Service),
 * persists agreement status to Cloud Firestore (`/users/{userId}/legal/terms_v2`),
 * and gates all AI generation features until the agreement is confirmed.
 */
object LegalAgreementManager {
    private const val PREFS_NAME = "aiforge_legal_agreement_prefs"
    private const val CURRENT_POLICY_VERSION = "2.0"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(LegalAgreementState())
    val state: StateFlow<LegalAgreementState> = _state.asStateFlow()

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

    fun initialize(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val confirmed = prefs.getBoolean("legal_accepted_v2", true)
        val acceptedAt = prefs.getLong("legal_accepted_timestamp", 0L)
        val firestoreSynced = prefs.getBoolean("legal_firestore_synced", false)
        val syncedUid = prefs.getString("legal_synced_uid", "") ?: ""

        _state.value = LegalAgreementState(
            isConfirmed = confirmed,
            acceptedTimestamp = acceptedAt,
            policyVersion = CURRENT_POLICY_VERSION,
            isFirestoreSynced = firestoreSynced,
            syncedUserId = syncedUid
        )

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (fbUser != null) {
            if (confirmed && (!firestoreSynced || syncedUid != fbUser.uid)) {
                syncAgreementToFirestore(appContext, fbUser.uid, fbUser.email.orEmpty())
            } else if (!confirmed) {
                fetchAgreementFromFirestore(appContext, fbUser.uid)
            }
        }
    }

    fun isLegalAgreementConfirmed(context: Context): Boolean {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val confirmed = prefs.getBoolean("legal_accepted_v2", true) || _state.value.isConfirmed
        if (confirmed != _state.value.isConfirmed) {
            _state.value = _state.value.copy(isConfirmed = confirmed)
        }
        return confirmed
    }

    /**
     * Records the user's legal agreement locally and writes the agreement record to Cloud Firestore
     * at `/users/{userId}/legal/terms_v2`.
     */
    fun recordAgreementAccepted(
        context: Context,
        userId: String = "",
        userEmail: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()
        val prefs: SharedPreferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val effectiveUid = fbUser?.uid ?: userId.ifBlank { "guest" }
        val effectiveEmail = fbUser?.email ?: userEmail

        prefs.edit()
            .putBoolean("legal_accepted_v2", true)
            .putLong("legal_accepted_timestamp", now)
            .putString("legal_policy_version", CURRENT_POLICY_VERSION)
            .apply()

        _state.value = LegalAgreementState(
            isConfirmed = true,
            acceptedTimestamp = now,
            policyVersion = CURRENT_POLICY_VERSION,
            isFirestoreSynced = fbUser != null,
            syncedUserId = effectiveUid
        )

        if (fbUser != null) {
            syncAgreementToFirestore(appContext, fbUser.uid, effectiveEmail, onComplete)
        } else {
            onComplete(true)
        }
    }

    fun syncAgreementToFirestore(
        context: Context,
        uid: String,
        email: String,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val effectiveUid = fbUser?.uid ?: ""
        if (fbUser == null || effectiveUid.isBlank() || uid.isBlank() || uid == "guest") {
            onComplete(false)
            return
        }
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val acceptedAtMillis = prefs.getLong("legal_accepted_timestamp", System.currentTimeMillis())
        val fingerprint = UsageManager.getDeviceFingerprint(appContext)

        scope.launch {
            runCatching {
                val db = Firebase.firestore(resolveDatabaseId(appContext))
                val payload = mapOf(
                    "userId" to effectiveUid,
                    "email" to email.take(160),
                    "acceptedPrivacyPolicy" to true,
                    "acceptedTermsOfService" to true,
                    "policyVersion" to CURRENT_POLICY_VERSION,
                    "deviceFingerprint" to fingerprint.take(64),
                    "acceptedAtTimestamp" to acceptedAtMillis,
                    "acceptedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users")
                    .document(effectiveUid)
                    .collection("legal")
                    .document("terms_v2")
                    .set(payload, SetOptions.merge())
                    .await()

                prefs.edit()
                    .putBoolean("legal_firestore_synced", true)
                    .putString("legal_synced_uid", effectiveUid)
                    .apply()

                _state.value = _state.value.copy(
                    isConfirmed = true,
                    isFirestoreSynced = true,
                    syncedUserId = effectiveUid
                )
                onComplete(true)
            }.onFailure { e ->
                Log.w("LegalDisclaimer", "Firestore legal sync deferred until online/auth: ${e.message}")
                onComplete(false)
            }
        }
    }

    private fun fetchAgreementFromFirestore(context: Context, uid: String) {
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
        if (uid.isBlank() || uid == "guest") return
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        scope.launch {
            runCatching {
                val db = Firebase.firestore(resolveDatabaseId(appContext))
                val snapshot = db.collection("users")
                    .document(uid)
                    .collection("legal")
                    .document("terms_v2")
                    .get()
                    .await()
                if (snapshot.exists()) {
                    val acceptedPrivacy = snapshot.getBoolean("acceptedPrivacyPolicy") == true
                    val acceptedTerms = snapshot.getBoolean("acceptedTermsOfService") == true
                    if (acceptedPrivacy && acceptedTerms) {
                        val ts = snapshot.getLong("acceptedAtTimestamp") ?: System.currentTimeMillis()
                        prefs.edit()
                            .putBoolean("legal_accepted_v2", true)
                            .putLong("legal_accepted_timestamp", ts)
                            .putBoolean("legal_firestore_synced", true)
                            .putString("legal_synced_uid", uid)
                            .apply()
                        _state.value = LegalAgreementState(
                            isConfirmed = true,
                            acceptedTimestamp = ts,
                            policyVersion = CURRENT_POLICY_VERSION,
                            isFirestoreSynced = true,
                            syncedUserId = uid
                        )
                    }
                }
            }.onFailure { e ->
                Log.w("LegalDisclaimer", "Could not fetch remote legal status: ${e.message}")
            }
        }
    }
}

/**
 * First-launch LegalDisclaimer modal component containing links to the Privacy Policy
 * and Terms of Service, an 'Accept' button that records the user's agreement in Firestore,
 * and gating explanation for all AI generation features.
 */
@Composable
fun LegalDisclaimer(
    userId: String = "",
    userEmail: String = "",
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onAccepted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val legalState by LegalAgreementManager.state.collectAsState()
    var hasCheckedAcknowledge by remember { mutableStateOf(true) }
    var isSavingAgreement by remember { mutableStateOf(false) }

    if (legalState.isConfirmed) return

    Dialog(
        onDismissRequest = {
            // Non-dismissible until user accepts or inspects Privacy Policy / Terms of Service
        },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .testTag("legal_disclaimer_dialog"),
            shape = RoundedCornerShape(18.dp),
            color = CyberSurface,
            border = BorderStroke(1.5.dp, NeonCyan)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(CyberSurfaceHighlight, CircleShape)
                            .border(1.dp, NeonCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = "Legal Disclaimer",
                            tint = NeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LEGAL DISCLAIMER & AI TERMS",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Required on first launch • Recorded in Cloud Firestore",
                            fontSize = 12.sp,
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                HorizontalDivider(color = CyberBorder)

                // Key Legal Disclosures
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CyberSurfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyberBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Welcome to AiForge Studio. Before unlocking AI generation features (Images, Videos, 3D STL Models, Music, Avatars & Assistant), please review and accept our legal policies:",
                            fontSize = 13.sp,
                            color = TextPrimary,
                            lineHeight = 18.sp
                        )
                        Text(
                            text = "• Monthly Allowance & Anti-Abuse: Free Starter includes 5 monthly generations bound 1-per-device fingerprint and tracked per User ID in Cloud Firestore.\n" +
                                "• AI Content Responsibility: You retain responsibility for prompts and generated assets in compliance with Google Play and safety policies.\n" +
                                "• Cloud Sync & Account Deletion: You can toggle Cloud Sync or permanently delete your account and data at any time in Profile.",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Links to Privacy Policy and Terms of Service
                Text(
                    text = "REVIEW OFFICIAL LEGAL DOCUMENTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonAmber,
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenPrivacyPolicy()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("legal_disclaimer_privacy_link")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Policy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Privacy Policy",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenTermsOfService()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonMagenta),
                        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("legal_disclaimer_terms_link")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Terms of Service",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Checkbox confirmation
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CyberBackground.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .border(1.dp, CyberBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = hasCheckedAcknowledge,
                        onCheckedChange = { hasCheckedAcknowledge = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = NeonLime,
                            uncheckedColor = TextMuted,
                            checkmarkColor = CyberBackground
                        ),
                        modifier = Modifier.testTag("legal_disclaimer_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "I have read and agree to the AiForge Privacy Policy and Terms of Service.",
                        fontSize = 12.sp,
                        color = TextPrimary,
                        lineHeight = 16.sp
                    )
                }

                // Accept Button
                ElevatedButton(
                    onClick = {
                        if (!hasCheckedAcknowledge || isSavingAgreement) return@ElevatedButton
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isSavingAgreement = true
                        LegalAgreementManager.recordAgreementAccepted(
                            context = context,
                            userId = userId,
                            userEmail = userEmail
                        ) {
                            isSavingAgreement = false
                            onAccepted()
                        }
                    },
                    enabled = hasCheckedAcknowledge && !isSavingAgreement,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = NeonLime,
                        contentColor = CyberBackground,
                        disabledContainerColor = CyberSurfaceVariant,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("legal_disclaimer_accept_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSavingAgreement) "RECORDING AGREEMENT..." else "ACCEPT & UNLOCK AIFORGE",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Inline gate banner displayed in generation screens if the LegalDisclaimer agreement
 * has not yet been confirmed.
 */
@Composable
fun LegalAgreementGateBanner(
    onReviewAndAcceptClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("legal_agreement_gate_banner"),
        colors = CardDefaults.cardColors(containerColor = NeonAmber.copy(alpha = 0.14f)),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, NeonAmber)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = NeonAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "LEGAL AGREEMENT REQUIRED",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = NeonAmber,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "All AI generation features are gated until you accept the Privacy Policy and Terms of Service.",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            ElevatedButton(
                onClick = onReviewAndAcceptClick,
                colors = ButtonDefaults.elevatedButtonColors(
                    containerColor = NeonAmber,
                    contentColor = CyberBackground
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("legal_gate_review_button")
            ) {
                Text("Review & Accept", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
