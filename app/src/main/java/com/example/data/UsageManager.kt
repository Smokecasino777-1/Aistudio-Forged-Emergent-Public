package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import android.util.Log
import com.example.auth.CustomerAuthManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class UsageRecordState(
    val userId: String = "guest",
    val email: String = "",
    val canonicalEmail: String = "",
    val isEmailVerified: Boolean = false,
    val deviceFingerprint: String = "",
    val utcMonth: String = "",
    val usedGenerations: Int = 0,
    val monthlyLimit: Int = 5,
    val isLimitReached: Boolean = false,
    val isMultiAccountBlocked: Boolean = false,
    val multiAccountBlockReason: String? = null,
    val isFirestoreSynced: Boolean = false,
    val lastSyncedTimestamp: Long = 0L
)

data class AuthVerificationCheckResult(
    val allowed: Boolean,
    val deviceFingerprint: String,
    val canonicalEmail: String,
    val isEmailVerified: Boolean,
    val failureReason: String? = null
)

/**
 * Singleton UsageManager that tracks monthly generation counts in Cloud Firestore per user ID
 * (`/users/{userId}/usage/{utcMonth}`), enforces the 5-generation monthly limit for Free Starter
 * (and respective package tier limits), and integrates hardware device fingerprinting + email
 * verification/canonicalization checks to block multi-account circumvention.
 */
object UsageManager {
    const val DEFAULT_FREE_MONTHLY_LIMIT = 5
    private const val PREFS_NAME = "aiforge_usage_manager_prefs"
    private const val VAULT_PREFS_NAME = "aiforge_device_hardware_vault_prefs"

    private const val SYNC_DEDUPE_WINDOW_MS = 3_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _usageState = MutableStateFlow(UsageRecordState())
    val usageState: StateFlow<UsageRecordState> = _usageState.asStateFlow()

    private val inFlightSyncKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())
    @Volatile
    private var lastCompletedSyncKey: String = ""
    @Volatile
    private var lastCompletedSyncMs: Long = 0L

    private fun stateMeaningfullyEquals(a: UsageRecordState, b: UsageRecordState): Boolean {
        return a.userId == b.userId &&
            a.email == b.email &&
            a.canonicalEmail == b.canonicalEmail &&
            a.isEmailVerified == b.isEmailVerified &&
            a.deviceFingerprint == b.deviceFingerprint &&
            a.utcMonth == b.utcMonth &&
            a.usedGenerations == b.usedGenerations &&
            a.monthlyLimit == b.monthlyLimit &&
            a.isLimitReached == b.isLimitReached &&
            a.isMultiAccountBlocked == b.isMultiAccountBlocked &&
            a.multiAccountBlockReason == b.multiAccountBlockReason &&
            a.isFirestoreSynced == b.isFirestoreSynced
    }

    private val disposableEmailDomains = setOf(
        "mailinator.com",
        "tempmail.com",
        "10minutemail.com",
        "guerrillamail.com",
        "yopmail.com",
        "trashmail.com",
        "sharklasers.com",
        "getnada.com",
        "temp-mail.org",
        "throwawaymail.com",
        "fakeinbox.com",
        "dispostable.com"
    )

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

    fun getCurrentUtcMonth(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date())
    }

    /**
     * Generates a deterministic SHA-256 hardware device fingerprint combining ANDROID_ID
     * and immutable build hardware descriptors so clearing app cache or creating a second
     * account on the same device is reliably detected.
     */
    fun getDeviceFingerprint(context: Context): String {
        val appContext = context.applicationContext
        val vaultPrefs = appContext.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)
        val cached = vaultPrefs.getString("sha256_device_fingerprint", null)
        if (!cached.isNullOrBlank()) {
            return cached
        }

        val androidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "hw_node_default" }

        val rawComposite = listOf(
            androidId,
            Build.MANUFACTURER.orEmpty(),
            Build.MODEL.orEmpty(),
            Build.BOARD.orEmpty(),
            Build.HARDWARE.orEmpty(),
            Build.DEVICE.orEmpty()
        ).joinToString("|")

        val digest = runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            val bytes = md.digest(rawComposite.toByteArray(Charsets.UTF_8))
            bytes.take(12).joinToString("") { "%02X".format(it) }
        }.getOrDefault(androidId.take(16).uppercase())

        val fingerprint = "FP-$digest"
        vaultPrefs.edit().putString("sha256_device_fingerprint", fingerprint).apply()
        return fingerprint
    }

    /**
     * Normalizes an email address to prevent "+tag" sub-addressing (`user+2@gmail.com`)
     * or Gmail dot-tricks (`u.s.e.r@gmail.com`) from being used to create multiple accounts
     * for extra free monthly generations.
     */
    fun canonicalizeEmail(rawEmail: String): String {
        val trimmed = rawEmail.trim().lowercase(Locale.US)
        if (!trimmed.contains("@")) return trimmed
        val localPart = trimmed.substringBefore("@")
        val domainPart = trimmed.substringAfter("@")

        val strippedPlus = localPart.substringBefore("+")
        val normalizedLocal = if (domainPart == "gmail.com" || domainPart == "googlemail.com") {
            strippedPlus.replace(".", "")
        } else {
            strippedPlus
        }
        val normalizedDomain = if (domainPart == "googlemail.com") "gmail.com" else domainPart
        return "$normalizedLocal@$normalizedDomain"
    }

    /**
     * Checks if the email uses a "+alias" sub-address or a disposable email domain.
     */
    fun validateEmailAndDeviceForAuth(
        context: Context,
        rawEmail: String,
        isCreatingNewAccount: Boolean,
        hasPaidSubscriptionOrTokens: Boolean
    ): AuthVerificationCheckResult {
        val appContext = context.applicationContext
        val fingerprint = getDeviceFingerprint(appContext)
        val trimmed = rawEmail.trim().lowercase(Locale.US)
        val canonical = canonicalizeEmail(trimmed)

        if (trimmed.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)) {
            return AuthVerificationCheckResult(
                allowed = true,
                deviceFingerprint = fingerprint,
                canonicalEmail = canonical,
                isEmailVerified = true
            )
        }

        val domain = trimmed.substringAfter("@", "")
        if (domain in disposableEmailDomains) {
            return AuthVerificationCheckResult(
                allowed = false,
                deviceFingerprint = fingerprint,
                canonicalEmail = canonical,
                isEmailVerified = false,
                failureReason = "Email Verification Block: Disposable or temporary email provider ('$domain') is not permitted. Please use a permanent verified email account."
            )
        }

        val localPart = trimmed.substringBefore("@", "")
        if (localPart.contains("+")) {
            return AuthVerificationCheckResult(
                allowed = false,
                deviceFingerprint = fingerprint,
                canonicalEmail = canonical,
                isEmailVerified = false,
                failureReason = "Email Alias Block: Sub-addressed '+alias' emails ('$trimmed') cannot be used to create multiple accounts to bypass the 5-generation monthly allowance."
            )
        }

        val vaultPrefs = appContext.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)
        val boundOwnerRaw = (vaultPrefs.getString("primary_free_owner_email", "") ?: "").trim().lowercase(Locale.US)
        val boundOwnerCanonical = if (boundOwnerRaw.isNotBlank()) canonicalizeEmail(boundOwnerRaw) else ""
        val deviceFreeUsed = vaultPrefs.getInt("device_free_used_count", 0).coerceAtLeast(0)

        if (boundOwnerCanonical.isNotBlank() &&
            boundOwnerCanonical != canonical &&
            deviceFreeUsed > 0 &&
            !hasPaidSubscriptionOrTokens
        ) {
            return AuthVerificationCheckResult(
                allowed = false,
                deviceFingerprint = fingerprint,
                canonicalEmail = canonical,
                isEmailVerified = false,
                failureReason = "Device Fingerprint Lock ($fingerprint): This device is already bound to '$boundOwnerRaw' ($deviceFreeUsed/$DEFAULT_FREE_MONTHLY_LIMIT monthly free generations used). Creating or switching to multiple accounts to circumvent the monthly allowance is blocked."
            )
        }

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val isVerified = fbUser?.isEmailVerified ?: true

        return AuthVerificationCheckResult(
            allowed = true,
            deviceFingerprint = fingerprint,
            canonicalEmail = canonical,
            isEmailVerified = isVerified
        )
    }

    /**
     * Sends a Firebase Auth verification email if the current Firebase user is not yet verified.
     */
    fun sendFirebaseVerificationEmail(
        onResult: (Boolean, String) -> Unit
    ) {
        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (fbUser == null) {
            onResult(false, "Sign in with Firebase Auth first to request a verification link.")
            return
        }
        if (fbUser.isEmailVerified) {
            onResult(true, "Email address ${fbUser.email} is already verified.")
            return
        }
        scope.launch {
            runCatching {
                fbUser.sendEmailVerification().await()
            }.fold(
                onSuccess = {
                    onResult(true, "Verification email sent to ${fbUser.email}. Check your inbox.")
                },
                onFailure = { e ->
                    onResult(false, "Verification email request: ${e.localizedMessage ?: "Unable to send"}")
                }
            )
        }
    }

    /**
     * Checks whether the current user is allowed to perform a generation under the monthly limit.
     * Enforces the 5-generation monthly limit (or active subscription tier limit) and blocks further
     * attempts when the limit is reached.
     */
    fun canPerformGeneration(
        context: Context,
        allowanceManager: AllowanceManager
    ): Boolean {
        val appContext = context.applicationContext
        val allowance = allowanceManager.state.value
        if (allowance.isUnlimitedAdmin || allowance.currentAccountEmail.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)) {
            return true
        }
        if (!allowance.isAccountAuthenticated) {
            return false
        }
        val usagePrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val userId = resolveActiveUserId(appContext)
        val monthKey = getCurrentUtcMonth()
        val perUserUsed = usagePrefs.getInt("usage_${userId}_$monthKey", 0)
        val effectiveUsed = maxOf(allowance.usedAllowance, perUserUsed)
        val effectiveLimit = allowance.activePlan.monthlyLimit

        if (allowance.isSecondaryAccountFreeBlocked && allowance.sparkTokens <= 0) {
            return false
        }

        val hasPlanQuota = effectiveUsed < effectiveLimit
        val hasSparkTokens = allowance.sparkTokens > 0
        return (hasPlanQuota || hasSparkTokens) && allowanceManager.canConsume()
    }

    /**
     * Synchronizes generation counts from Cloud Firestore (`/users/{userId}/usage/{utcMonth}`)
     * and enforces the highest recorded usage count across Firestore + local device fingerprint vault
     * so reinstalling or switching accounts cannot bypass the 5-generation monthly limit.
     */
    fun syncUsageFromFirestore(
        context: Context,
        userId: String,
        email: String,
        monthlyLimit: Int = DEFAULT_FREE_MONTHLY_LIMIT,
        forceRefresh: Boolean = false,
        onSynced: (UsageRecordState) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        val monthKey = getCurrentUtcMonth()
        val syncKey = "$userId|$monthKey|$monthlyLimit"
        val nowMs = System.currentTimeMillis()

        // Deduplicate overlapping in-flight or back-to-back syncs triggered across auth listeners & Compose effects
        val existingState = _usageState.value
        if (!forceRefresh && (inFlightSyncKeys.contains(syncKey) ||
                (lastCompletedSyncKey == syncKey && (nowMs - lastCompletedSyncMs) < SYNC_DEDUPE_WINDOW_MS && existingState.userId == userId))
        ) {
            onSynced(existingState)
            return
        }

        val fingerprint = getDeviceFingerprint(appContext)
        val canonical = canonicalizeEmail(email)
        val usagePrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val vaultPrefs = appContext.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)
        val allowancePrefs = appContext.getSharedPreferences("aiforge_allowance_prefs", Context.MODE_PRIVATE)

        val localUserUsed = usagePrefs.getInt("usage_${userId}_$monthKey", 0)
        val deviceFreeUsed = vaultPrefs.getInt("device_free_used_count", 0)
        val baseUsed = if (monthlyLimit == DEFAULT_FREE_MONTHLY_LIMIT) {
            maxOf(localUserUsed, deviceFreeUsed)
        } else {
            maxOf(localUserUsed, allowancePrefs.getInt("used_count", 0))
        }

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val emailVerified = fbUser?.isEmailVerified ?: email.contains("@")

        val initialState = UsageRecordState(
            userId = userId,
            email = email,
            canonicalEmail = canonical,
            isEmailVerified = emailVerified,
            deviceFingerprint = fingerprint,
            utcMonth = monthKey,
            usedGenerations = baseUsed,
            monthlyLimit = monthlyLimit,
            isLimitReached = baseUsed >= monthlyLimit,
            isFirestoreSynced = false,
            lastSyncedTimestamp = nowMs
        )
        if (!stateMeaningfullyEquals(_usageState.value, initialState)) {
            _usageState.value = initialState
        }

        val activeUid = fbUser?.uid ?: userId
        if (activeUid.isBlank() || activeUid == "guest" || fbUser == null) {
            lastCompletedSyncKey = syncKey
            lastCompletedSyncMs = nowMs
            onSynced(_usageState.value)
            return
        }

        if (!inFlightSyncKeys.add(syncKey)) {
            onSynced(_usageState.value)
            return
        }

        scope.launch {
            try {
                runCatching {
                    val db = Firebase.firestore(resolveDatabaseId(appContext))
                    val docRef = db.collection("users")
                        .document(activeUid)
                        .collection("usage")
                        .document(monthKey)

                    val snapshot = docRef.get().await()
                    val remoteUsed = if (snapshot.exists()) {
                        (snapshot.getLong("usedGenerations") ?: 0L).toInt()
                    } else {
                        0
                    }
                    val mergedUsed = maxOf(baseUsed, remoteUsed)

                    // Persist merged usage back locally so AllowanceManager and UsageManager stay in lockstep
                    usagePrefs.edit().putInt("usage_${activeUid}_$monthKey", mergedUsed).apply()
                    if (monthlyLimit == DEFAULT_FREE_MONTHLY_LIMIT && !email.equals(CustomerAuthManager.ADMIN_EMAIL, ignoreCase = true)) {
                        vaultPrefs.edit().putInt("device_free_used_count", mergedUsed).apply()
                    } else {
                        allowancePrefs.edit()
                            .putString("saved_utc_month", monthKey)
                            .putInt("used_count", mergedUsed)
                            .apply()
                    }

                    // If remote didn't exist or had a lower count than device vault, push reconciled state to Firestore
                    if (!snapshot.exists() || remoteUsed < mergedUsed) {
                        val payload = mapOf(
                            "userId" to activeUid,
                            "email" to email.take(160),
                            "canonicalEmail" to canonical.take(160),
                            "emailVerified" to emailVerified,
                            "deviceFingerprint" to fingerprint.take(64),
                            "utcMonth" to monthKey,
                            "usedGenerations" to mergedUsed,
                            "monthlyLimit" to monthlyLimit,
                            "limitReached" to (mergedUsed >= monthlyLimit),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        docRef.set(payload, SetOptions.merge()).await()
                    }

                    val syncedState = UsageRecordState(
                        userId = activeUid,
                        email = email,
                        canonicalEmail = canonical,
                        isEmailVerified = emailVerified,
                        deviceFingerprint = fingerprint,
                        utcMonth = monthKey,
                        usedGenerations = mergedUsed,
                        monthlyLimit = monthlyLimit,
                        isLimitReached = mergedUsed >= monthlyLimit,
                        isFirestoreSynced = true,
                        lastSyncedTimestamp = System.currentTimeMillis()
                    )
                    if (!stateMeaningfullyEquals(_usageState.value, syncedState)) {
                        _usageState.value = syncedState
                    }
                    lastCompletedSyncKey = syncKey
                    lastCompletedSyncMs = System.currentTimeMillis()
                    onSynced(syncedState)
                }.onFailure { e ->
                    Log.w("UsageManager", "Firestore usage sync warning: ${e.message}")
                    onSynced(_usageState.value)
                }
            } finally {
                inFlightSyncKeys.remove(syncKey)
            }
        }
    }

    /**
     * Increments the user's monthly generation count and persists it to Cloud Firestore per user ID
     * (`/users/{userId}/usage/{utcMonth}`).
     */
    fun recordGenerationUsed(
        context: Context,
        allowanceManager: AllowanceManager,
        consumeAllowance: Boolean = true
    ): Boolean {
        val appContext = context.applicationContext
        if (consumeAllowance) {
            if (!canPerformGeneration(appContext, allowanceManager)) {
                return false
            }
            val consumed = allowanceManager.consumeSuccessfulGeneration()
            if (!consumed) return false
        }

        val refreshedAllowance = allowanceManager.state.value
        val userId = resolveActiveUserId(appContext)
        val email = refreshedAllowance.currentAccountEmail
        val canonical = canonicalizeEmail(email)
        val fingerprint = getDeviceFingerprint(appContext)
        val monthKey = getCurrentUtcMonth()
        val monthlyLimit = if (refreshedAllowance.isUnlimitedAdmin) 999999 else refreshedAllowance.activePlan.monthlyLimit
        val newUsedCount = refreshedAllowance.usedAllowance

        val usagePrefs: SharedPreferences = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        usagePrefs.edit()
            .putInt("usage_${userId}_$monthKey", newUsedCount)
            .putString("last_fingerprint_$userId", fingerprint)
            .apply()

        val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val emailVerified = fbUser?.isEmailVerified ?: email.contains("@")

        val updatedState = UsageRecordState(
            userId = userId,
            email = email,
            canonicalEmail = canonical,
            isEmailVerified = emailVerified,
            deviceFingerprint = fingerprint,
            utcMonth = monthKey,
            usedGenerations = newUsedCount,
            monthlyLimit = monthlyLimit,
            isLimitReached = !refreshedAllowance.isUnlimitedAdmin &&
                newUsedCount >= monthlyLimit &&
                refreshedAllowance.sparkTokens <= 0,
            isFirestoreSynced = fbUser != null,
            lastSyncedTimestamp = System.currentTimeMillis()
        )
        _usageState.value = updatedState

        if (fbUser != null) {
            val activeUid = fbUser.uid
            scope.launch {
                runCatching {
                    val db = Firebase.firestore(resolveDatabaseId(appContext))
                    val payload = mapOf(
                        "userId" to activeUid,
                        "email" to email.take(160),
                        "canonicalEmail" to canonical.take(160),
                        "emailVerified" to emailVerified,
                        "deviceFingerprint" to fingerprint.take(64),
                        "utcMonth" to monthKey,
                        "usedGenerations" to newUsedCount,
                        "monthlyLimit" to monthlyLimit,
                        "limitReached" to (newUsedCount >= monthlyLimit),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("users")
                        .document(activeUid)
                        .collection("usage")
                        .document(monthKey)
                        .set(payload, SetOptions.merge())
                        .await()
                }.onFailure { e ->
                    Log.w("UsageManager", "Failed to write generation count to Firestore: ${e.message}")
                }
            }
        }
        return true
    }

    private fun resolveActiveUserId(context: Context): String {
        val fbUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (!fbUid.isNullOrBlank()) return fbUid
        val authPrefs = context.getSharedPreferences("aiforge_customer_auth_prefs", Context.MODE_PRIVATE)
        return authPrefs.getString("user_id", "guest") ?: "guest"
    }
}
