package com.example.billing

import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.example.BuildConfig
import com.example.data.AllowanceManager
import com.example.data.BillingCycle
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.LogLevel
import com.revenuecat.purchases.Offering
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PurchaseParams
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.getCustomerInfoWith
import com.revenuecat.purchases.getOfferingsWith
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.revenuecat.purchases.logInWith
import com.revenuecat.purchases.logOutWith
import com.revenuecat.purchases.purchaseWith
import com.revenuecat.purchases.restorePurchasesWith
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RevenueCatBillingState(
    val isConfigured: Boolean = false,
    val isBillingAvailable: Boolean = true,
    val isOfferingLoaded: Boolean = false,
    val offeringId: String = SubscriptionPlan.REVENUECAT_OFFERING_DEFAULT,
    val localizedPricesByPackageId: Map<String, String> = emptyMap(),
    val activeEntitlementIds: Set<String> = emptySet(),
    val resolvedPlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val statusMessage: String = "RevenueCat SDK ready"
)

/**
 * Manages RevenueCat Android SDK ("default" offering) for Google Play subscriptions
 * (pro_plus, creator_pro, enterprise) and all 11 consumable Spark Token packs
 * (tokens_50 through tokens_20000).
 */
class RevenueCatBillingManager(
    context: Context,
    private val allowanceManager: AllowanceManager
) {
    private val appContext: Context = context.applicationContext

    private val _state = MutableStateFlow(RevenueCatBillingState())
    val state: StateFlow<RevenueCatBillingState> = _state.asStateFlow()

    @Volatile
    private var defaultOffering: Offering? = null

    @Volatile
    private var packagesByKey: Map<String, Package> = emptyMap()

    @Volatile
    private var lastSyncedUserId: String? = null

    @Volatile
    private var pendingAppUserId: String? = null

    @Volatile
    private var isProbingBilling: Boolean = false

    private var onEntitlementSynced: ((SubscriptionPlan) -> Unit)? = null

    private val customerInfoListener = UpdatedCustomerInfoListener { customerInfo ->
        applyCustomerInfo(customerInfo)
    }

    init {
        configureIfNeeded()
    }

    fun setOnEntitlementSyncedListener(listener: (SubscriptionPlan) -> Unit) {
        onEntitlementSynced = listener
    }

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.REVENUECAT_ANDROID_API_KEY.trim()
        return key.isNotEmpty() && !key.equals(API_KEY_PLACEHOLDER, ignoreCase = true)
    }

    private fun isRobolectricEnvironment(): Boolean {
        return Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
            Build.MODEL.contains("robolectric", ignoreCase = true)
    }

    fun configureIfNeeded(appUserId: String? = null) {
        if (!appUserId.isNullOrBlank()) {
            pendingAppUserId = appUserId.trim()
        }
        if (isRobolectricEnvironment()) {
            _state.update {
                it.copy(
                    isConfigured = false,
                    isBillingAvailable = false,
                    statusMessage = "Test harness mode (RevenueCat SDK bypassed)"
                )
            }
            return
        }

        val apiKey = BuildConfig.REVENUECAT_ANDROID_API_KEY.trim()
        if (!isApiKeyConfigured()) {
            Log.w(TAG, "REVENUECAT_ANDROID_API_KEY is not configured in Secrets panel yet.")
            _state.update {
                it.copy(
                    isConfigured = false,
                    statusMessage = "Set REVENUECAT_ANDROID_API_KEY in AI Studio Secrets to enable Play purchases"
                )
            }
            return
        }

        if (Purchases.isConfigured) {
            finalizeRevenueCatConfiguration(apiKey)
            return
        }

        if (isProbingBilling) return
        isProbingBilling = true

        // Preflight Play Billing availability before configuring RevenueCat so devices/emulators
        // without Google Play Store do not emit BILLING_UNAVAILABLE / PurchaseNotAllowedError logs.
        try {
            val probeClient = BillingClient.newBuilder(appContext)
                .setListener { _, _ -> }
                .enablePendingPurchases(
                    PendingPurchasesParams.newBuilder()
                        .enableOneTimeProducts()
                        .enablePrepaidPlans()
                        .build()
                )
                .build()

            probeClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    isProbingBilling = false
                    runCatching { probeClient.endConnection() }

                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        finalizeRevenueCatConfiguration(apiKey)
                    } else {
                        Log.i(
                            TAG,
                            "Google Play Billing unavailable on this device (code=${billingResult.responseCode}: ${billingResult.debugMessage}). Skipping RevenueCat SDK startup."
                        )
                        _state.update {
                            it.copy(
                                isConfigured = false,
                                isBillingAvailable = false,
                                statusMessage = "Google Play Billing unavailable on this device — catalog prices shown"
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    isProbingBilling = false
                    runCatching { probeClient.endConnection() }
                }
            })
        } catch (e: Exception) {
            isProbingBilling = false
            Log.i(TAG, "Play Billing preflight skipped: ${e.message}")
            _state.update {
                it.copy(
                    isConfigured = false,
                    isBillingAvailable = false,
                    statusMessage = "Google Play Billing unavailable on this device — catalog prices shown"
                )
            }
        }
    }

    private fun finalizeRevenueCatConfiguration(apiKey: String) {
        try {
            if (!Purchases.isConfigured) {
                Purchases.logLevel = LogLevel.WARN
                val builder = PurchasesConfiguration.Builder(appContext, apiKey)
                val initialUid = pendingAppUserId
                if (!initialUid.isNullOrBlank()) {
                    builder.appUserID(initialUid)
                    lastSyncedUserId = initialUid
                }
                Purchases.configure(builder.build())
            }
            Purchases.sharedInstance.updatedCustomerInfoListener = customerInfoListener
            _state.update {
                it.copy(
                    isConfigured = true,
                    isBillingAvailable = true,
                    statusMessage = "RevenueCat connected (offering: ${SubscriptionPlan.REVENUECAT_OFFERING_DEFAULT})"
                )
            }
            pendingAppUserId?.let { syncAppUserId(it) }
            refreshOfferings()
            refreshCustomerInfo()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to configure RevenueCat SDK: ${e.message}")
            _state.update {
                it.copy(
                    isConfigured = false,
                    statusMessage = "RevenueCat init error: ${e.localizedMessage ?: "Unknown"}"
                )
            }
        }
    }

    /**
     * Links the signed-in Firebase Auth UID to RevenueCat so entitlements & purchases
     * follow the user across reinstalls and devices.
     */
    fun syncAppUserId(firebaseUid: String?) {
        val normalizedUid = firebaseUid?.trim()?.takeIf { it.isNotEmpty() }
        pendingAppUserId = normalizedUid
        if (!_state.value.isConfigured || !Purchases.isConfigured) return
        if (normalizedUid == lastSyncedUserId) return

        try {
            if (normalizedUid != null) {
                Purchases.sharedInstance.logInWith(
                    appUserID = normalizedUid,
                    onError = { error ->
                        Log.w(TAG, "RevenueCat logIn failed: ${error.message}")
                    },
                    onSuccess = { customerInfo, _ ->
                        lastSyncedUserId = normalizedUid
                        applyCustomerInfo(customerInfo)
                    }
                )
            } else if (!Purchases.sharedInstance.isAnonymous) {
                Purchases.sharedInstance.logOutWith(
                    onError = { error ->
                        Log.w(TAG, "RevenueCat logOut failed: ${error.message}")
                    },
                    onSuccess = { customerInfo ->
                        lastSyncedUserId = null
                        applyCustomerInfo(customerInfo)
                    }
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "RevenueCat user sync error: ${e.message}")
        }
    }

    /**
     * Fetches the "default" (current) offering from RevenueCat containing:
     * Subscriptions: $rc_monthly, $rc_annual, creator_monthly, creator_annual, enterprise_monthly
     * Consumables:   tokens_50 .. tokens_20000 (11 packs)
     */
    fun refreshOfferings(onComplete: ((Boolean) -> Unit)? = null) {
        if (!_state.value.isConfigured || !Purchases.isConfigured) {
            onComplete?.invoke(false)
            return
        }

        try {
            Purchases.sharedInstance.getOfferingsWith(
                onError = { error ->
                    Log.w(TAG, "RevenueCat getOfferings failed: ${error.message}")
                    _state.update {
                        it.copy(
                            isOfferingLoaded = false,
                            statusMessage = "Catalog sync delayed: ${error.message}"
                        )
                    }
                    onComplete?.invoke(false)
                },
                onSuccess = { offerings ->
                    val offering = offerings[SubscriptionPlan.REVENUECAT_OFFERING_DEFAULT]
                        ?: offerings.current
                    defaultOffering = offering

                    val map = mutableMapOf<String, Package>()
                    val prices = mutableMapOf<String, String>()
                    offering?.availablePackages?.forEach { rcPackage ->
                        map[rcPackage.identifier] = rcPackage
                        val storeProductId = rcPackage.product.id.substringBefore(":")
                        map.putIfAbsent(storeProductId, rcPackage)
                        val formattedPrice = rcPackage.product.price.formatted
                        prices[rcPackage.identifier] = formattedPrice
                        prices.putIfAbsent(storeProductId, formattedPrice)
                    }
                    packagesByKey = map

                    _state.update {
                        it.copy(
                            isOfferingLoaded = offering != null && map.isNotEmpty(),
                            offeringId = offering?.identifier ?: SubscriptionPlan.REVENUECAT_OFFERING_DEFAULT,
                            localizedPricesByPackageId = prices,
                            statusMessage = if (offering != null) {
                                "RevenueCat offering '${offering.identifier}' ready (${offering.availablePackages.size} packages)"
                            } else {
                                "RevenueCat offering 'default' not found — check dashboard"
                            }
                        )
                    }
                    onComplete?.invoke(offering != null && map.isNotEmpty())
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "RevenueCat getOfferings exception: ${e.message}", e)
            onComplete?.invoke(false)
        }
    }

    fun refreshCustomerInfo(onComplete: ((SubscriptionPlan) -> Unit)? = null) {
        if (!_state.value.isConfigured || !Purchases.isConfigured) {
            onComplete?.invoke(allowanceManager.state.value.activePlan)
            return
        }
        try {
            Purchases.sharedInstance.getCustomerInfoWith(
                onError = { error ->
                    Log.w(TAG, "RevenueCat getCustomerInfo failed: ${error.message}")
                    onComplete?.invoke(allowanceManager.state.value.activePlan)
                },
                onSuccess = { customerInfo ->
                    val plan = applyCustomerInfo(customerInfo)
                    onComplete?.invoke(plan)
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "RevenueCat getCustomerInfo exception: ${e.message}")
            onComplete?.invoke(allowanceManager.state.value.activePlan)
        }
    }

    fun localizedPriceForPlan(plan: SubscriptionPlan, cycle: BillingCycle): String {
        val effectiveCycle = plan.effectiveCycle(cycle)
        val pkgId = plan.revenueCatPackageIdFor(effectiveCycle)
        val livePrice = pkgId?.let { _state.value.localizedPricesByPackageId[it] }
        return if (!livePrice.isNullOrBlank()) {
            val suffix = if (effectiveCycle == BillingCycle.YEARLY) " / yr" else " / mo"
            "$livePrice$suffix"
        } else {
            plan.priceLabelForCycle(effectiveCycle)
        }
    }

    fun localizedPriceForTokenPack(tokenPackage: TokenPackage): String {
        return _state.value.localizedPricesByPackageId[tokenPackage.revenueCatPackageId]
            ?: _state.value.localizedPricesByPackageId[tokenPackage.id]
            ?: tokenPackage.priceLabel
    }

    private fun unavailableReason(): String {
        return when {
            !isApiKeyConfigured() ->
                "RevenueCat is not configured. Add REVENUECAT_ANDROID_API_KEY in AI Studio Secrets."
            !_state.value.isBillingAvailable ->
                "Google Play Billing is unavailable on this device. Install AiForge from Google Play to purchase."
            else ->
                "Connecting to Google Play Billing. Please try again in a moment."
        }
    }

    /**
     * Launches a Google Play subscription purchase via RevenueCat's "default" offering.
     * Automatically enforces Enterprise Sovereign as Monthly-only (enterprise_monthly).
     */
    fun purchaseSubscription(
        activity: Activity,
        plan: SubscriptionPlan,
        requestedCycle: BillingCycle,
        onResult: (success: Boolean, effectiveCycle: BillingCycle, message: String) -> Unit
    ) {
        val effectiveCycle = plan.effectiveCycle(requestedCycle)
        val packageId = plan.revenueCatPackageIdFor(effectiveCycle)
        if (!plan.isPaidSubscription || packageId == null) {
            onResult(false, effectiveCycle, "Free tier does not require a store purchase.")
            return
        }

        if (!_state.value.isConfigured || !Purchases.isConfigured) {
            onResult(false, effectiveCycle, unavailableReason())
            return
        }

        val targetPackage = findPackage(packageId)
        if (targetPackage == null) {
            refreshOfferings { loaded ->
                val retryPackage = if (loaded) findPackage(packageId) else null
                if (retryPackage != null) {
                    executeSubscriptionPurchase(activity, retryPackage, plan, effectiveCycle, onResult)
                } else {
                    val msg = "Package '$packageId' not found in RevenueCat offering 'default'."
                    Log.w(TAG, msg)
                    onResult(false, effectiveCycle, msg)
                }
            }
            return
        }

        executeSubscriptionPurchase(activity, targetPackage, plan, effectiveCycle, onResult)
    }

    private fun executeSubscriptionPurchase(
        activity: Activity,
        rcPackage: Package,
        requestedPlan: SubscriptionPlan,
        effectiveCycle: BillingCycle,
        onResult: (success: Boolean, effectiveCycle: BillingCycle, message: String) -> Unit
    ) {
        try {
            val params = PurchaseParams.Builder(activity, rcPackage).build()
            Purchases.sharedInstance.purchaseWith(
                purchaseParams = params,
                onError = { error, userCancelled ->
                    val message = if (userCancelled) {
                        "Purchase cancelled."
                    } else {
                        "Purchase failed: ${error.message}"
                    }
                    Log.w(TAG, "Subscription purchase error (${rcPackage.identifier}): $message")
                    onResult(false, effectiveCycle, message)
                },
                onSuccess = { _, customerInfo ->
                    val activePlan = applyCustomerInfo(customerInfo, preferredCycle = effectiveCycle)
                    val grantedPlan = if (activePlan.isPaidSubscription) activePlan else requestedPlan
                    allowanceManager.selectSubscriptionPlan(grantedPlan, effectiveCycle)
                    onEntitlementSynced?.invoke(grantedPlan)
                    onResult(
                        true,
                        effectiveCycle,
                        "Activated ${grantedPlan.displayName} (${localizedPriceForPlan(grantedPlan, effectiveCycle)})"
                    )
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Subscription purchase exception: ${e.message}", e)
            onResult(false, effectiveCycle, "Billing error: ${e.localizedMessage ?: "Unknown"}")
        }
    }

    /**
     * Launches a Google Play consumable credit pack purchase (tokens_50 .. tokens_20000)
     * via RevenueCat's "default" offering. Consumables carry no entitlement.
     */
    fun purchaseTokenPackage(
        activity: Activity,
        tokenPackage: TokenPackage,
        onResult: (success: Boolean, transactionId: String?, message: String) -> Unit
    ) {
        if (!_state.value.isConfigured || !Purchases.isConfigured) {
            onResult(false, null, unavailableReason())
            return
        }

        val targetPackage = findPackage(tokenPackage.revenueCatPackageId)
            ?: findPackage(tokenPackage.id)

        if (targetPackage == null) {
            refreshOfferings { loaded ->
                val retryPackage = if (loaded) {
                    findPackage(tokenPackage.revenueCatPackageId) ?: findPackage(tokenPackage.id)
                } else {
                    null
                }
                if (retryPackage != null) {
                    executeTokenPackPurchase(activity, retryPackage, tokenPackage, onResult)
                } else {
                    val msg = "Credit pack '${tokenPackage.revenueCatPackageId}' not found in RevenueCat offering 'default'."
                    Log.w(TAG, msg)
                    onResult(false, null, msg)
                }
            }
            return
        }

        executeTokenPackPurchase(activity, targetPackage, tokenPackage, onResult)
    }

    private fun executeTokenPackPurchase(
        activity: Activity,
        rcPackage: Package,
        tokenPackage: TokenPackage,
        onResult: (success: Boolean, transactionId: String?, message: String) -> Unit
    ) {
        try {
            val params = PurchaseParams.Builder(activity, rcPackage).build()
            Purchases.sharedInstance.purchaseWith(
                purchaseParams = params,
                onError = { error, userCancelled ->
                    val message = if (userCancelled) {
                        "Purchase cancelled."
                    } else {
                        "Purchase failed: ${error.message}"
                    }
                    Log.w(TAG, "Token pack purchase error (${tokenPackage.id}): $message")
                    onResult(false, null, message)
                },
                onSuccess = { storeTransaction, customerInfo ->
                    applyCustomerInfo(customerInfo)
                    val txId = storeTransaction?.orderId?.takeIf { it.isNotBlank() }
                        ?: "RC-${tokenPackage.id}-${System.currentTimeMillis()}"
                    onResult(
                        true,
                        txId,
                        "Purchased ${tokenPackage.title} (+${tokenPackage.tokens} Sparks)"
                    )
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Token pack purchase exception: ${e.message}", e)
            onResult(false, null, "Billing error: ${e.localizedMessage ?: "Unknown"}")
        }
    }

    fun restorePurchases(
        onResult: (success: Boolean, activePlan: SubscriptionPlan, message: String) -> Unit
    ) {
        if (!_state.value.isConfigured || !Purchases.isConfigured) {
            onResult(
                false,
                allowanceManager.state.value.activePlan,
                unavailableReason()
            )
            return
        }

        try {
            Purchases.sharedInstance.restorePurchasesWith(
                onError = { error ->
                    Log.w(TAG, "Restore purchases failed: ${error.message}")
                    onResult(
                        false,
                        allowanceManager.state.value.activePlan,
                        "Restore failed: ${error.message}"
                    )
                },
                onSuccess = { customerInfo ->
                    val restoredPlan = applyCustomerInfo(customerInfo)
                    val msg = if (restoredPlan.isPaidSubscription) {
                        "Restored active ${restoredPlan.displayName} entitlement."
                    } else {
                        "No active subscriptions found on this Google Play account."
                    }
                    onResult(true, restoredPlan, msg)
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Restore purchases exception: ${e.message}", e)
            onResult(false, allowanceManager.state.value.activePlan, "Restore error: ${e.localizedMessage}")
        }
    }

    private fun findPackage(key: String): Package? {
        packagesByKey[key]?.let { return it }
        return defaultOffering?.availablePackages?.firstOrNull { pkg ->
            pkg.identifier == key ||
                pkg.product.id == key ||
                pkg.product.id.substringBefore(":") == key
        }
    }

    private fun applyCustomerInfo(
        customerInfo: CustomerInfo,
        preferredCycle: BillingCycle? = null
    ): SubscriptionPlan {
        val activeEntitlementIds = customerInfo.entitlements.active.keys.toSet()
        val resolvedPlan = SubscriptionPlan.resolveFromActiveEntitlements(activeEntitlementIds)
        val effectiveCycle = resolvedPlan.effectiveCycle(
            preferredCycle ?: allowanceManager.getActiveBillingCycle()
        )

        if (resolvedPlan.isPaidSubscription || allowanceManager.state.value.activePlan.isPaidSubscription) {
            allowanceManager.syncRevenueCatEntitlement(resolvedPlan, effectiveCycle)
            onEntitlementSynced?.invoke(resolvedPlan)
        }

        _state.update {
            it.copy(
                activeEntitlementIds = activeEntitlementIds,
                resolvedPlan = resolvedPlan,
                statusMessage = if (resolvedPlan.isPaidSubscription) {
                    "Active RevenueCat entitlement: ${resolvedPlan.revenueCatEntitlementId} (${resolvedPlan.displayName})"
                } else {
                    "RevenueCat synced • Free Starter"
                }
            )
        }
        return resolvedPlan
    }

    companion object {
        private const val TAG = "RevenueCatBilling"
        private const val API_KEY_PLACEHOLDER = "REVENUECAT_ANDROID_API_KEY_PLACEHOLDER"
    }
}
