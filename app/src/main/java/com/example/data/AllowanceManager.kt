package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.provider.Settings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.billing.CreditTransactionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

enum class BillingCycle(
    val id: String,
    val label: String,
    val badgeText: String,
    val discountMultiplier: Double
) {
    MONTHLY("MONTHLY", "Monthly Plan", "Flexible Monthly", 1.0),
    YEARLY("YEARLY", "Yearly Plan (Save 20%)", "20% OFF + BONUS CREDITS", 0.80)
}

enum class SubscriptionPlan(
    val id: String,
    val displayName: String,
    val priceLabel: String,
    val yearlyPriceLabel: String,
    val priceUsd: Double,
    val yearlyPriceUsd: Double,
    val monthlyLimit: Int,
    val yearlyBonusCredits: Int,
    val isPaidSubscription: Boolean,
    val featuresSummary: String,
    val revenueCatEntitlementId: String?,
    val revenueCatMonthlyPackageId: String?,
    val revenueCatAnnualPackageId: String?,
    val supportsYearly: Boolean
) {
    FREE(
        id = "plan_free",
        displayName = "Free Starter",
        priceLabel = "$0.00 / mo",
        yearlyPriceLabel = "$0.00 / yr",
        priceUsd = 0.0,
        yearlyPriceUsd = 0.0,
        monthlyLimit = 5,
        yearlyBonusCredits = 0,
        isPaidSubscription = false,
        featuresSummary = "5 Forge Credits (~1 Image / 1 Music / 5 AI Chats) • Device-bound starter trial • Anti-abuse locked",
        revenueCatEntitlementId = null,
        revenueCatMonthlyPackageId = null,
        revenueCatAnnualPackageId = null,
        supportsYearly = false
    ),
    PRO_9_99(
        id = "plan_pro_9_99",
        displayName = "Pro Plus",
        priceLabel = "$9.99 / mo",
        yearlyPriceLabel = "$94.99 / yr ($7.92/mo)",
        priceUsd = 9.99,
        yearlyPriceUsd = 94.99,
        monthlyLimit = 100,
        yearlyBonusCredits = 250,
        isPaidSubscription = true,
        featuresSummary = "100 Forge Credits/mo (~20 Images, 12 3D/Three.js, or 10 Videos) • 1080p/4K Export • 10% Credit Discount",
        revenueCatEntitlementId = "pro_plus",
        revenueCatMonthlyPackageId = "\$rc_monthly",
        revenueCatAnnualPackageId = "\$rc_annual",
        supportsYearly = true
    ),
    CREATOR_PRO_49_99(
        id = "plan_creator_pro_49_99",
        displayName = "Creator Pro",
        priceLabel = "$49.99 / mo",
        yearlyPriceLabel = "$479.99 / yr ($40.00/mo)",
        priceUsd = 49.99,
        yearlyPriceUsd = 479.99,
        monthlyLimit = 800,
        yearlyBonusCredits = 1500,
        isPaidSubscription = true,
        featuresSummary = "800 Forge Credits/mo (~160 Images, 100 3D/Game, or 80 Videos) • Full Studio & 3D STL • 20% Credit Discount",
        revenueCatEntitlementId = "creator_pro",
        revenueCatMonthlyPackageId = "creator_monthly",
        revenueCatAnnualPackageId = "creator_annual",
        supportsYearly = true
    ),
    ENTERPRISE_199_99(
        id = "plan_enterprise_199_99",
        displayName = "Enterprise Sovereign",
        priceLabel = "$199.99 / mo",
        yearlyPriceLabel = "$199.99 / mo (Monthly only)",
        priceUsd = 199.99,
        yearlyPriceUsd = 0.0,
        monthlyLimit = 5000,
        yearlyBonusCredits = 0,
        isPaidSubscription = true,
        featuresSummary = "5,000 Forge Credits/mo (~1,000 Images, 625 3D, or 500 Videos) • Dedicated 4K 120FPS GPU • 25% Credit Discount • Monthly only (Play $999.99 cap)",
        revenueCatEntitlementId = "enterprise",
        revenueCatMonthlyPackageId = "enterprise_monthly",
        revenueCatAnnualPackageId = null,
        supportsYearly = false
    );

    fun effectiveCycle(requested: BillingCycle): BillingCycle =
        if (requested == BillingCycle.YEARLY && supportsYearly) BillingCycle.YEARLY else BillingCycle.MONTHLY

    fun revenueCatPackageIdFor(cycle: BillingCycle): String? =
        if (effectiveCycle(cycle) == BillingCycle.YEARLY) revenueCatAnnualPackageId else revenueCatMonthlyPackageId

    fun priceLabelForCycle(cycle: BillingCycle): String =
        if (cycle == BillingCycle.YEARLY && supportsYearly) yearlyPriceLabel else priceLabel

    fun callAllowanceSummary(): String {
        val approxImages = monthlyLimit / 5
        val approx3d = monthlyLimit / 8
        val approxVideos = monthlyLimit / 10
        val approxChats = monthlyLimit
        return "AI Call Capacity: ~$approxImages Images • ~$approx3d 3D/Three.js • ~$approxVideos Videos • $approxChats Chats"
    }

    companion object {
        const val REVENUECAT_OFFERING_DEFAULT = "default"
        const val ENTITLEMENT_PRO_PLUS = "pro_plus"
        const val ENTITLEMENT_CREATOR_PRO = "creator_pro"
        const val ENTITLEMENT_ENTERPRISE = "enterprise"

        fun fromId(id: String?): SubscriptionPlan {
            if (id.isNullOrBlank()) return FREE
            return entries.find {
                it.id == id ||
                    it.name == id ||
                    it.revenueCatEntitlementId == id ||
                    it.revenueCatMonthlyPackageId == id ||
                    it.revenueCatAnnualPackageId == id
            } ?: FREE
        }

        /**
         * Resolves the highest active subscription tier from RevenueCat active entitlement IDs.
         * Priority: enterprise > creator_pro > pro_plus > FREE.
         */
        fun resolveFromActiveEntitlements(activeEntitlementIds: Set<String>): SubscriptionPlan {
            return when {
                ENTITLEMENT_ENTERPRISE in activeEntitlementIds -> ENTERPRISE_199_99
                ENTITLEMENT_CREATOR_PRO in activeEntitlementIds -> CREATOR_PRO_49_99
                ENTITLEMENT_PRO_PLUS in activeEntitlementIds -> PRO_9_99
                else -> FREE
            }
        }
    }
}

enum class TokenPackage(
    val id: String,
    val title: String,
    val priceLabel: String,
    val priceUsd: Double,
    val tokens: Int,
    val description: String
) {
    SPARKS_50(
        id = "tokens_50",
        title = "Micro Spark Pack",
        priceLabel = "$2.99",
        priceUsd = 2.99,
        tokens = 50,
        description = "50 non-expiring tokens • Ideal for quick generation top-ups"
    ),
    SPARKS_100(
        id = "tokens_100",
        title = "$5 Starter Forge Pack",
        priceLabel = "$5.00",
        priceUsd = 5.00,
        tokens = 100,
        description = "100 non-expiring tokens • 4K images & quick avatar generations"
    ),
    SPARKS_200(
        id = "tokens_200",
        title = "Medium Spark Pack",
        priceLabel = "$9.99",
        priceUsd = 9.99,
        tokens = 200,
        description = "200 non-expiring tokens • Priority queue + 3D STL exports"
    ),
    SPARKS_450(
        id = "tokens_450",
        title = "$20 Creator Forge Pack",
        priceLabel = "$20.00",
        priceUsd = 20.00,
        tokens = 450,
        description = "450 non-expiring tokens • 3D STL models + HD video generations"
    ),
    SPARKS_1000(
        id = "tokens_1000",
        title = "Mega Spark Pack",
        priceLabel = "$39.99",
        priceUsd = 39.99,
        tokens = 1000,
        description = "1,000 non-expiring tokens • Full commercial license & dedicated route"
    ),
    SPARKS_1200(
        id = "tokens_1200",
        title = "$50 Pro Forge Pack",
        priceLabel = "$50.00",
        priceUsd = 50.00,
        tokens = 1200,
        description = "1,200 non-expiring tokens • Multi-track music + high-res 3D printing"
    ),
    SPARKS_2000(
        id = "tokens_2000",
        title = "$75 Studio Forge Pack",
        priceLabel = "$75.00",
        priceUsd = 75.00,
        tokens = 2000,
        description = "2,000 non-expiring tokens • Extended 5-min video & batch synthesis"
    ),
    SPARKS_3000(
        id = "tokens_3000",
        title = "$100 Master Forge Pack",
        priceLabel = "$100.00",
        priceUsd = 100.00,
        tokens = 3000,
        description = "3,000 non-expiring tokens • Unlimited high-priority synthesis queue"
    ),
    SPARKS_8500(
        id = "tokens_8500",
        title = "$250 Enterprise Forge Pack",
        priceLabel = "$250.00",
        priceUsd = 250.00,
        tokens = 8500,
        description = "8,500 non-expiring tokens • Enterprise batch generation & multi-marketplace"
    ),
    SPARKS_14000(
        id = "tokens_14000",
        title = "$375 Ultra Forge Pack",
        priceLabel = "$375.00",
        priceUsd = 375.00,
        tokens = 14000,
        description = "14,000 non-expiring tokens • Ultra cloud compute & priority GPU cluster"
    ),
    SPARKS_20000(
        id = "tokens_20000",
        title = "$500 Sovereign Forge Pack",
        priceLabel = "$500.00",
        priceUsd = 500.00,
        tokens = 20000,
        description = "20,000 non-expiring tokens • Maximum sovereign capacity for studios"
    );

    val revenueCatPackageId: String
        get() = id

    companion object {
        fun fromId(id: String?): TokenPackage? {
            if (id.isNullOrBlank()) return null
            return entries.find {
                it.id == id || it.revenueCatPackageId == id || it.name == id
            }
        }
    }
}

data class TokenPurchaseOrder(
    val orderId: String,
    val packageId: String,
    val packageTitle: String,
    val tokensAdded: Int,
    val priceLabel: String,
    val purchasedWithoutSubscription: Boolean,
    val timestamp: Long,
    val firestoreSynced: Boolean = false
)

data class UserProfile(
    val userId: String = "usr_guest",
    val displayName: String = "Guest Creator",
    val email: String = "",
    val authProvider: String = "AiForge Auth",
    val tier: String = "Free Starter"
)

data class AllowanceState(
    val activePlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val isPaidSubscriptionActive: Boolean = false,
    val isUnlimitedAdmin: Boolean = false,
    val isAccountAuthenticated: Boolean = false,
    val currentAccountEmail: String = "",
    val deviceHardwareVaultId: String = "",
    val primaryDeviceFreeOwnerEmail: String = "",
    val isSecondaryAccountFreeBlocked: Boolean = false,
    val deviceLifetimeFreeUsed: Int = 0,
    val registeredDeviceAccountsCount: Int = 0,
    val maxAllowance: Int = 5,
    val usedAllowance: Int = 0,
    val remainingPlanAllowance: Int = 5,
    val remainingAllowance: Int = 5,
    val currentUtcMonth: String = "",
    val sparkTokens: Int = 0,
    val lastTokenOrder: TokenPurchaseOrder? = null,
    val userProfile: UserProfile = UserProfile()
)

/**
 * Enforces package limits ($0 Free Starter up to $199.99 Enterprise Sovereign + Pay-As-You-Go Spark Tokens),
 * Mandatory Account Authentication (no guest usage), and Hardware Device Vault binding so users
 * cannot create a second account on the same device to farm an extra 5 free generations.
 */
class AllowanceManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("aiforge_allowance_prefs", Context.MODE_PRIVATE)
    private val authPrefs: SharedPreferences =
        appContext.getSharedPreferences("aiforge_customer_auth_prefs", Context.MODE_PRIVATE)
    // Permanent device-level anti-abuse vault (never cleared on logout or account deletion)
    private val deviceVaultPrefs: SharedPreferences =
        appContext.getSharedPreferences("aiforge_device_hardware_vault_prefs", Context.MODE_PRIVATE)
    private val deviceVaultFile: File =
        File(appContext.filesDir, ".aiforge_device_free_tier_vault.json")

    private var recentTokenOrder: TokenPurchaseOrder? = null

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<AllowanceState> = _state.asStateFlow()

    init {
        checkAndResetMonthly()
        CoroutineScope(Dispatchers.IO).launch {
            syncDeviceVaultFromFile()
            _state.value = loadState()
        }
    }

    private fun resolveDeviceHardwareId(): String {
        val rawAndroidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()
        val clean = if (!rawAndroidId.isNullOrBlank()) rawAndroidId else "hw_aiforge_node_01"
        return "DEV-${clean.take(10).uppercase()}"
    }

    /**
     * Synchronizes the permanent device anti-abuse vault between SharedPreferences and internal file storage
     * so clearing session preferences or deleting an account cannot reset the 5 free device generations.
     */
    private fun syncDeviceVaultFromFile() {
        runCatching {
            if (deviceVaultFile.exists()) {
                val json = JSONObject(deviceVaultFile.readText())
                val filePrimaryOwner = json.optString("primaryOwnerEmail", "")
                val fileFreeUsed = json.optInt("deviceFreeUsed", 0)
                val prefPrimaryOwner = deviceVaultPrefs.getString("primary_free_owner_email", "") ?: ""
                val prefFreeUsed = deviceVaultPrefs.getInt("device_free_used_count", 0)

                val mergedOwner = prefPrimaryOwner.ifBlank { filePrimaryOwner }
                val mergedUsed = maxOf(fileFreeUsed, prefFreeUsed)

                val accountsSet = mutableSetOf<String>()
                deviceVaultPrefs.getStringSet("registered_device_emails", emptySet())?.let { accountsSet.addAll(it) }
                val arr = json.optJSONArray("registeredEmails")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val e = arr.optString(i, "").trim().lowercase()
                        if (e.isNotBlank()) accountsSet.add(e)
                    }
                }
                if (mergedOwner.isNotBlank()) accountsSet.add(mergedOwner.lowercase())

                deviceVaultPrefs.edit()
                    .putString("primary_free_owner_email", mergedOwner)
                    .putInt("device_free_used_count", mergedUsed)
                    .putStringSet("registered_device_emails", accountsSet)
                    .apply()
            } else {
                CoroutineScope(Dispatchers.IO).launch {
                    persistDeviceVaultToFile()
                }
            }
        }
    }

    private fun persistDeviceVaultToFile() {
        runCatching {
            val owner = deviceVaultPrefs.getString("primary_free_owner_email", "") ?: ""
            val freeUsed = deviceVaultPrefs.getInt("device_free_used_count", 0)
            val emails = deviceVaultPrefs.getStringSet("registered_device_emails", emptySet()) ?: emptySet()
            val json = JSONObject().apply {
                put("deviceVaultId", resolveDeviceHardwareId())
                put("primaryOwnerEmail", owner)
                put("deviceFreeUsed", freeUsed)
                put("registeredEmails", JSONArray(emails.toList()))
                put("updatedAt", System.currentTimeMillis())
            }
            deviceVaultFile.writeText(json.toString())
        }
    }

    private fun getCurrentUtcMonthKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date())
    }

    private fun isCurrentUserAdmin(): Boolean {
        val isLoggedIn = authPrefs.getBoolean("is_logged_in", false)
        val authEmail = (authPrefs.getString("email", "") ?: "").trim()
        if (!isLoggedIn || !authEmail.equals("jraycwalker@gmail.com", ignoreCase = true)) {
            return false
        }
        val explicitFlag = prefs.getBoolean("admin_unlimited_unlocked", false)
        val authAdminFlag = authPrefs.getBoolean("is_admin", false)
        return explicitFlag || authAdminFlag || authEmail.equals("jraycwalker@gmail.com", ignoreCase = true)
    }

    /**
     * Binds an authenticated account to the device anti-abuse vault.
     * - The FIRST non-admin account on this device claims the 5 Free Starter generations.
     * - Any SECOND/SUBSEQUENT account on this device is blocked from claiming a fresh set of 5 free generations.
     */
    fun bindAccountSession(email: String, isLoggedIn: Boolean, isAdmin: Boolean) {
        val normalizedEmail = email.trim().lowercase()
        val effectiveAdmin = isAdmin || (isLoggedIn && normalizedEmail.equals("jraycwalker@gmail.com", ignoreCase = true))
        authPrefs.edit()
            .putBoolean("is_logged_in", isLoggedIn)
            .putString("email", normalizedEmail)
            .putBoolean("is_admin", effectiveAdmin)
            .apply()

        if (effectiveAdmin) {
            setAdminUnlimitedAccess(true)
            return
        } else {
            prefs.edit().putBoolean("admin_unlimited_unlocked", false).apply()
        }

        if (isLoggedIn && normalizedEmail.contains("@")) {
            val existingOwner = (deviceVaultPrefs.getString("primary_free_owner_email", "") ?: "").trim().lowercase()
            val accounts = (deviceVaultPrefs.getStringSet("registered_device_emails", emptySet()) ?: emptySet()).toMutableSet()
            accounts.add(normalizedEmail)

            val editor = deviceVaultPrefs.edit().putStringSet("registered_device_emails", accounts)
            if (existingOwner.isBlank()) {
                editor.putString("primary_free_owner_email", normalizedEmail)
            }
            editor.apply()
            persistDeviceVaultToFile()
        }
        updateState()
    }

    /**
     * Checks whether registering or logging into `candidateEmail` would be a secondary account on this device.
     */
    fun isSecondAccountOnDevice(candidateEmail: String): Boolean {
        val clean = candidateEmail.trim().lowercase()
        if (clean.isBlank() || clean == "jraycwalker@gmail.com") return false
        val primaryOwner = (deviceVaultPrefs.getString("primary_free_owner_email", "") ?: "").trim().lowercase()
        return primaryOwner.isNotBlank() && primaryOwner != clean
    }

    private fun loadState(): AllowanceState {
        val currentMonth = getCurrentUtcMonthKey()
        val savedMonth = prefs.getString("saved_utc_month", "") ?: ""
        val isAdmin = isCurrentUserAdmin()

        val isLoggedIn = authPrefs.getBoolean("is_logged_in", false) || isAdmin
        val rawEmail = (authPrefs.getString("email", "") ?: "").trim().lowercase()
        val currentEmail = if (rawEmail.isBlank() && isAdmin) "jraycwalker@gmail.com" else rawEmail

        val planId = prefs.getString(
            "active_subscription_plan",
            if (isAdmin) SubscriptionPlan.ENTERPRISE_199_99.id else SubscriptionPlan.FREE.id
        )
        val activePlan = SubscriptionPlan.fromId(planId)

        val primaryOwner = (deviceVaultPrefs.getString("primary_free_owner_email", "") ?: "").trim().lowercase()
        val deviceFreeUsed = deviceVaultPrefs.getInt("device_free_used_count", 0).coerceAtLeast(0)
        val registeredAccounts = deviceVaultPrefs.getStringSet("registered_device_emails", emptySet()) ?: emptySet()

        // Secondary Account Free-Tier Block:
        // If a primary account already claimed the device's Free Starter tier and a DIFFERENT non-admin email is signed in
        // on the Free Starter plan, block free plan quota (0 free gens for secondary accounts!).
        val isSecondaryFreeBlocked = !isAdmin &&
            isLoggedIn &&
            activePlan == SubscriptionPlan.FREE &&
            primaryOwner.isNotBlank() &&
            currentEmail.contains("@") &&
            currentEmail != primaryOwner

        val used = when {
            isAdmin -> 0
            activePlan == SubscriptionPlan.FREE -> deviceFreeUsed
            savedMonth == currentMonth -> prefs.getInt("used_count", 0)
            else -> 0
        }

        val maxPlan = when {
            isAdmin -> 999999
            isSecondaryFreeBlocked -> 0
            else -> activePlan.monthlyLimit
        }

        val remainingPlan = if (isAdmin) {
            999999
        } else {
            (maxPlan - used).coerceAtLeast(0)
        }
        val sparks = prefs.getInt("spark_tokens", 0).coerceAtLeast(0)
        val totalRemaining = if (isAdmin) 999999 else (remainingPlan + sparks)
        val totalMax = if (isAdmin) 999999 else (maxPlan + sparks)

        return AllowanceState(
            activePlan = activePlan,
            isPaidSubscriptionActive = activePlan.isPaidSubscription || isAdmin,
            isUnlimitedAdmin = isAdmin,
            isAccountAuthenticated = isLoggedIn,
            currentAccountEmail = if (isLoggedIn) currentEmail else "",
            deviceHardwareVaultId = resolveDeviceHardwareId(),
            primaryDeviceFreeOwnerEmail = primaryOwner,
            isSecondaryAccountFreeBlocked = isSecondaryFreeBlocked,
            deviceLifetimeFreeUsed = deviceFreeUsed,
            registeredDeviceAccountsCount = registeredAccounts.size,
            maxAllowance = totalMax,
            usedAllowance = used,
            remainingPlanAllowance = remainingPlan,
            remainingAllowance = totalRemaining,
            currentUtcMonth = currentMonth,
            sparkTokens = sparks,
            lastTokenOrder = recentTokenOrder,
            userProfile = UserProfile(
                email = if (currentEmail.isNotBlank()) currentEmail else "Not signed in",
                tier = when {
                    isAdmin -> "ADMIN UNLIMITED (NO LIMITS/LOCKS)"
                    !isLoggedIn -> "LOCKED (ACCOUNT REQUIRED)"
                    isSecondaryFreeBlocked -> "FREE LOCKED (SECONDARY ACCOUNT SHIELD)"
                    else -> "${activePlan.displayName} (${activePlan.priceLabel})"
                }
            )
        )
    }

    private fun checkAndResetMonthly() {
        val currentMonth = getCurrentUtcMonthKey()
        val savedMonth = prefs.getString("saved_utc_month", "") ?: ""
        if (savedMonth != currentMonth) {
            prefs.edit()
                .putString("saved_utc_month", currentMonth)
                .putInt("used_count", 0)
                .apply()
            updateState()
        }
    }

    /**
     * Unlocks or locks Admin Unlimited mode (no limits or locks anywhere in the app for jraycwalker@gmail.com).
     */
    fun setAdminUnlimitedAccess(isAdmin: Boolean) {
        val isLoggedIn = authPrefs.getBoolean("is_logged_in", false)
        val authEmail = (authPrefs.getString("email", "") ?: "").trim()
        val verifiedOwner = isAdmin && isLoggedIn && authEmail.equals("jraycwalker@gmail.com", ignoreCase = true)
        prefs.edit()
            .putBoolean("admin_unlimited_unlocked", verifiedOwner)
            .apply()
        if (verifiedOwner) {
            prefs.edit()
                .putString("active_subscription_plan", SubscriptionPlan.ENTERPRISE_199_99.id)
                .apply()
        }
        updateState()
    }

    /**
     * Returns true ONLY if:
     * 1. The user is Owner/Admin (jraycwalker@gmail.com) -> Always allowed, no locks or limits.
     * 2. OR the user is signed into an authenticated account AND has remaining plan/token allowance
     *    (with secondary accounts blocked from claiming a second 5-free-gen pack on the same device).
     */
    fun canConsume(): Boolean {
        checkAndResetMonthly()
        val current = _state.value
        if (isCurrentUserAdmin() || current.isUnlimitedAdmin) {
            return true
        }
        if (!current.isAccountAuthenticated) {
            return false
        }
        return current.remainingAllowance > 0
    }

    /**
     * Explains why generation is currently locked so the UI can show a precise message.
     */
    fun getBlockingReason(): String {
        val current = _state.value
        if (isCurrentUserAdmin() || current.isUnlimitedAdmin) {
            return "Owner Unlimited Access Active — No limits or locks."
        }
        if (!current.isAccountAuthenticated) {
            return "Account Required: No one can use AiForge tools without signing into an account. Please sign in or create your account first."
        }
        if (current.isSecondaryAccountFreeBlocked && current.sparkTokens <= 0) {
            return "Anti-Double-Account Shield: The 5 free starter generations on this device were already claimed by the primary account on this device. Creating a second account does not grant extra free credits. Upgrade to a paid package ($9.99–$199.99) or buy a Spark Token Pack."
        }
        if (current.remainingAllowance <= 0) {
            return "Generation limit reached (${current.usedAllowance}/${current.activePlan.monthlyLimit} used on ${current.activePlan.displayName}). Upgrade your package plan ($9.99–$199.99) or purchase a Spark Token Pack."
        }
        return "Ready (${current.remainingAllowance} generations available)."
    }

    /**
     * Consumes 1 allowance on successful generation/assistant reply.
     * - Admin (jraycwalker@gmail.com) has NO limits or locks and never runs out of quota.
     * - Unauthenticated guests are strictly blocked.
     * - Free Starter usage is permanently recorded in the hardware device vault so making a new account
     *   cannot reset or duplicate the 5 free generations.
     */
    fun consumeSuccessfulGeneration(): Boolean {
        checkAndResetMonthly()
        val current = _state.value
        if (isCurrentUserAdmin() || current.isUnlimitedAdmin) {
            updateState()
            return true
        }
        if (!current.isAccountAuthenticated) {
            return false
        }
        if (current.remainingPlanAllowance > 0) {
            if (current.activePlan == SubscriptionPlan.FREE) {
                val newDeviceFreeUsed = current.deviceLifetimeFreeUsed + 1
                val ownerEmail = current.primaryDeviceFreeOwnerEmail.ifBlank { current.currentAccountEmail }
                deviceVaultPrefs.edit()
                    .putString("primary_free_owner_email", ownerEmail)
                    .putInt("device_free_used_count", newDeviceFreeUsed)
                    .apply()
                persistDeviceVaultToFile()
            } else {
                val newUsed = current.usedAllowance + 1
                prefs.edit()
                    .putString("saved_utc_month", getCurrentUtcMonthKey())
                    .putInt("used_count", newUsed)
                    .apply()
            }
            updateState()
            return true
        }
        if (current.sparkTokens > 0) {
            val newSparks = (current.sparkTokens - 1).coerceAtLeast(0)
            prefs.edit()
                .putInt("spark_tokens", newSparks)
                .apply()
            updateState()
            return true
        }
        return false
    }

    fun consumeCredits(amount: Int): Boolean {
        val creditsToDeduct = amount.coerceAtLeast(1)
        checkAndResetMonthly()
        val current = _state.value
        if (isCurrentUserAdmin() || current.isUnlimitedAdmin) {
            updateState()
            return true
        }
        if (!current.isAccountAuthenticated) {
            return false
        }
        if (current.remainingAllowance < creditsToDeduct) {
            return false
        }

        var remainingToCharge = creditsToDeduct
        if (current.remainingPlanAllowance > 0) {
            val fromPlan = minOf(current.remainingPlanAllowance, remainingToCharge)
            remainingToCharge -= fromPlan
            if (current.activePlan == SubscriptionPlan.FREE) {
                val newDeviceFreeUsed = current.deviceLifetimeFreeUsed + fromPlan
                val ownerEmail = current.primaryDeviceFreeOwnerEmail.ifBlank { current.currentAccountEmail }
                deviceVaultPrefs.edit()
                    .putString("primary_free_owner_email", ownerEmail)
                    .putInt("device_free_used_count", newDeviceFreeUsed)
                    .apply()
                persistDeviceVaultToFile()
            } else {
                val newUsed = current.usedAllowance + fromPlan
                prefs.edit()
                    .putString("saved_utc_month", getCurrentUtcMonthKey())
                    .putInt("used_count", newUsed)
                    .apply()
            }
        }

        if (remainingToCharge > 0) {
            val newSparks = (current.sparkTokens - remainingToCharge).coerceAtLeast(0)
            prefs.edit()
                .putInt("spark_tokens", newSparks)
                .apply()
        }
        updateState()
        return true
    }

    fun getActiveBillingCycle(): BillingCycle {
        val raw = prefs.getString("billing_cycle", BillingCycle.MONTHLY.id) ?: BillingCycle.MONTHLY.id
        return BillingCycle.entries.find { it.id == raw } ?: BillingCycle.MONTHLY
    }

    fun setBillingCycle(cycle: BillingCycle) {
        prefs.edit().putString("billing_cycle", cycle.id).apply()
        updateState()
    }

    /**
     * Switches or activates a Subscription Package Plan (Free up to $199.99/mo, Monthly or Yearly)
     * and updates generation limits immediately to match the package.
     */
    fun selectSubscriptionPlan(plan: SubscriptionPlan, cycle: BillingCycle = getActiveBillingCycle()) {
        val effectiveCycle = plan.effectiveCycle(cycle)
        val currentSparks = prefs.getInt("spark_tokens", 0).coerceAtLeast(0)
        val bonusSparks = if (plan.isPaidSubscription && effectiveCycle == BillingCycle.YEARLY) {
            plan.yearlyBonusCredits
        } else {
            0
        }
        prefs.edit()
            .putString("active_subscription_plan", plan.id)
            .putString("billing_cycle", effectiveCycle.id)
            .putString("saved_utc_month", getCurrentUtcMonthKey())
            .putInt("spark_tokens", currentSparks + bonusSparks)
            .apply()
        if (plan.isPaidSubscription) {
            prefs.edit().putInt("used_count", 0).apply()
        }
        updateState()
    }

    /**
     * Synchronizes active subscription state from RevenueCat CustomerInfo entitlements without
     * re-crediting yearly bonus sparks when the same plan is already active.
     */
    fun syncRevenueCatEntitlement(plan: SubscriptionPlan, cycle: BillingCycle = getActiveBillingCycle()) {
        val effectiveCycle = plan.effectiveCycle(cycle)
        val previousPlan = SubscriptionPlan.fromId(prefs.getString("active_subscription_plan", SubscriptionPlan.FREE.id))
        val editor = prefs.edit()
            .putString("active_subscription_plan", plan.id)
            .putString("billing_cycle", effectiveCycle.id)
            .putString("saved_utc_month", getCurrentUtcMonthKey())
        if (plan.isPaidSubscription && previousPlan != plan) {
            editor.putInt("used_count", 0)
        }
        editor.apply()
        updateState()
    }

    /**
     * Cancels an active paid subscription and returns to Free Starter ($0.00/mo) while preserving
     * all purchased Pay-As-You-Go Spark tokens and preserving the hardware device free-tier lock.
     */
    fun cancelPaidSubscription() {
        selectSubscriptionPlan(SubscriptionPlan.FREE, BillingCycle.MONTHLY)
    }

    /**
     * Checks whether a verified store transaction ID has already been credited locally.
     */
    fun hasProcessedTransaction(transactionId: String?): Boolean {
        if (transactionId.isNullOrBlank()) return false
        val processed = prefs.getStringSet("processed_token_tx_ids", emptySet()) ?: emptySet()
        return transactionId in processed
    }

    /**
     * Handles token purchase flow both when a subscription is NOT active (standalone Pay-As-You-Go mode)
     * and when topping up an active subscription. Deduplicates by externalTransactionId when provided.
     */
    fun purchaseTokenPackage(
        tokenPackage: TokenPackage,
        firestoreSynced: Boolean = false,
        externalTransactionId: String? = null
    ): TokenPurchaseOrder {
        val current = _state.value
        val txId = externalTransactionId?.takeIf { it.isNotBlank() }
        val order = TokenPurchaseOrder(
            orderId = txId ?: "ORD-${System.currentTimeMillis().toString().takeLast(6)}",
            packageId = tokenPackage.id,
            packageTitle = tokenPackage.title,
            tokensAdded = tokenPackage.tokens,
            priceLabel = tokenPackage.priceLabel,
            purchasedWithoutSubscription = !current.activePlan.isPaidSubscription,
            timestamp = System.currentTimeMillis(),
            firestoreSynced = firestoreSynced
        )
        if (txId != null && hasProcessedTransaction(txId)) {
            return recentTokenOrder?.takeIf { it.orderId == txId } ?: order
        }

        val currentSparks = prefs.getInt("spark_tokens", 0).coerceAtLeast(0)
        val editor = prefs.edit()
            .putInt("spark_tokens", currentSparks + tokenPackage.tokens)
        if (txId != null) {
            val updatedSet = (prefs.getStringSet("processed_token_tx_ids", emptySet()) ?: emptySet())
                .toMutableSet()
                .apply { add(txId) }
            editor.putStringSet("processed_token_tx_ids", updatedSet)
        }
        editor.apply()
        recentTokenOrder = order
        updateState()
        return order
    }

    fun updateRecentOrderSyncStatus(order: TokenPurchaseOrder) {
        recentTokenOrder = order
        updateState()
    }

    fun syncFromFirestoreState(plan: SubscriptionPlan, sparkTokens: Int) {
        prefs.edit()
            .putString("active_subscription_plan", plan.id)
            .putInt("spark_tokens", sparkTokens.coerceAtLeast(0))
            .apply()
        updateState()
    }

    /**
     * Resets paid plan monthly counter for testing (or Admin reset).
     * Note: Only Admin can reset the hardware device free-tier vault.
     */
    fun resetAllowanceForTesting() {
        prefs.edit()
            .putString("saved_utc_month", getCurrentUtcMonthKey())
            .putInt("used_count", 0)
            .apply()
        if (isCurrentUserAdmin()) {
            deviceVaultPrefs.edit()
                .putInt("device_free_used_count", 0)
                .apply()
            persistDeviceVaultToFile()
        }
        updateState()
    }

    /**
     * Wipes session allowance data on account deletion, while intentionally preserving
     * `deviceVaultPrefs` and `deviceVaultFile` so a user CANNOT delete their account and
     * create a new account to get another 5 free generations!
     */
    fun wipeAllAllowanceData() {
        recentTokenOrder = null
        prefs.edit()
            .putBoolean("admin_unlimited_unlocked", false)
            .putString("active_subscription_plan", SubscriptionPlan.FREE.id)
            .putString("saved_utc_month", getCurrentUtcMonthKey())
            .putInt("used_count", 0)
            .putInt("spark_tokens", 0)
            .apply()
        // Persist the device vault so the 5 free gens remain permanently consumed on this device
        persistDeviceVaultToFile()
        updateState()
    }

    fun refreshState() {
        syncDeviceVaultFromFile()
        updateState()
    }

    private fun updateState() {
        val newState = loadState()
        _state.value = newState
        try {
            CreditTransactionManager.getInstance(appContext).checkAndTriggerLowBalanceAlert(
                currentBalance = newState.remainingAllowance,
                isUnlimitedAdmin = newState.isUnlimitedAdmin
            )
        } catch (e: Exception) {
            // Ignored if context isn't ready
        }
    }

    fun recordActionCharge(actionKey: String, creditsCharged: Int) {
        val currentTotalCharged = prefs.getInt("lifetime_credits_charged", 0)
        val currentActionCount = prefs.getInt("cap_count_$actionKey", 0)
        prefs.edit()
            .putInt("lifetime_credits_charged", currentTotalCharged + creditsCharged.coerceAtLeast(0))
            .putInt("cap_count_$actionKey", currentActionCount + 1)
            .apply()
        updateState()
        if (creditsCharged > 0) {
            runCatching {
                val category = when {
                    actionKey.contains("video", ignoreCase = true) -> com.example.billing.TransactionCategory.VIDEO
                    actionKey.contains("3d", ignoreCase = true) || actionKey.contains("stl", ignoreCase = true) || actionKey.contains("cad", ignoreCase = true) -> com.example.billing.TransactionCategory.CAD_3D
                    actionKey.contains("music", ignoreCase = true) || actionKey.contains("audio", ignoreCase = true) -> com.example.billing.TransactionCategory.MUSIC
                    actionKey.contains("image", ignoreCase = true) || actionKey.contains("photo", ignoreCase = true) -> com.example.billing.TransactionCategory.IMAGE
                    else -> com.example.billing.TransactionCategory.CHAT
                }
                CreditTransactionManager.getInstance(appContext).recordTransaction(
                    amount = -creditsCharged,
                    category = category,
                    description = "AI Action: $actionKey",
                    resultingBalance = _state.value.remainingAllowance
                )
            }
        }
    }

    fun getTotalCreditsCharged(): Int = prefs.getInt("lifetime_credits_charged", 0)

    fun getCapabilityUsageCount(actionKey: String): Int = prefs.getInt("cap_count_$actionKey", 0)

    companion object {
        fun getCurrentPlan(context: Context): SubscriptionPlan {
            return AllowanceManager(context).state.value.activePlan
        }

        fun getRemainingGenerations(context: Context): Int {
            return AllowanceManager(context).state.value.remainingPlanAllowance
        }

        fun getSparkTokens(context: Context): Int {
            return AllowanceManager(context).state.value.sparkTokens
        }

        fun getRemainingCredits(context: Context): Int {
            return AllowanceManager(context).state.value.remainingAllowance
        }

        fun consumeCredits(context: Context, amount: Int): Boolean {
            return AllowanceManager(context).consumeCredits(amount)
        }

        fun recordActionCharge(context: Context, actionKey: String, creditsCharged: Int) {
            AllowanceManager(context).recordActionCharge(actionKey, creditsCharged)
        }
    }
}
