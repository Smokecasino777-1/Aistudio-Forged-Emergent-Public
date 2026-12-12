package com.example.billing

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AllowanceManager
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import com.example.data.TokenPurchaseOrder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class BillingFlowStage(val label: String) {
    IDLE("Ready"),
    INITIALIZING_BILLING_CLIENT("Connecting to Billing Client..."),
    VERIFYING_PAYMENT_TOKEN("Authorizing One-Time Token Pack Payment..."),
    PERSISTING_TO_FIRESTORE("Writing Purchase Status to Cloud Firestore..."),
    COMPLETED("Purchase Verified & Tokens Credited"),
    ERROR("Billing Flow Error")
}

data class SubscriptionUiState(
    val activePlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val isPaidSubscriptionActive: Boolean = false,
    val isUnlimitedAdmin: Boolean = false,
    val sparkTokens: Int = 0,
    val remainingAllowance: Int = 5,
    val billingStage: BillingFlowStage = BillingFlowStage.IDLE,
    val isProcessingPurchase: Boolean = false,
    val lastPurchaseOrder: TokenPurchaseOrder? = null,
    val purchaseHistory: List<TokenPurchaseOrder> = emptyList(),
    val firestoreStatusMessage: String = "Firestore Billing Ledger Ready",
    val uiNotificationBanner: String? = null,
    val revenueCatConfigured: Boolean = false,
    val revenueCatOfferingLoaded: Boolean = false,
    val revenueCatStatusMessage: String = "RevenueCat offering 'default'",
    val localizedPrices: Map<String, String> = emptyMap(),
    val activeEntitlements: Set<String> = emptySet()
)

enum class PremiumFeature(val title: String, val minimumPlan: SubscriptionPlan) {
    HIGH_RES_1080P("High-Resolution 1080p Export", SubscriptionPlan.PRO_9_99),
    FAST_3D_AND_VIDEO("Fast 3D STL & Video Generation", SubscriptionPlan.CREATOR_PRO_49_99),
    TEAM_CLOUD_SYNC("Multi-Device Team Cloud Sync", SubscriptionPlan.CREATOR_PRO_49_99),
    DEDICATED_GPU_4K("Dedicated GPU & Unlimited 4K", SubscriptionPlan.ENTERPRISE_199_99)
}

/**
 * SubscriptionManager ViewModel backed by RevenueCat Android SDK ("default" offering)
 * for Google Play subscriptions (pro_plus, creator_pro, enterprise) and all 11 consumable
 * Spark Token packs (tokens_50 through tokens_20000), with Cloud Firestore purchase ledger sync.
 */
class SubscriptionManager(
    context: Context,
    private val allowanceManager: AllowanceManager,
    private val googleBillingManager: GoogleBillingManager,
    private val revenueCatBillingManager: RevenueCatBillingManager = RevenueCatBillingManager(context, allowanceManager)
) : ViewModel() {

    fun canAccessPlan(targetPlan: SubscriptionPlan): Boolean {
        val current = _uiState.value
        if (current.isUnlimitedAdmin) return true
        return current.activePlan.priceUsd >= targetPlan.priceUsd
    }

    fun isFeatureUnlocked(feature: PremiumFeature): Boolean {
        return canAccessPlan(feature.minimumPlan) || _uiState.value.sparkTokens > 0
    }

    fun getFeatureLockReason(feature: PremiumFeature): String {
        return "Feature locked. Requires ${feature.minimumPlan.displayName} (${feature.minimumPlan.priceLabel}) or active Spark tokens."
    }

    private val appContext: Context = context.applicationContext
    private val firestore: FirebaseFirestore? by lazy {
        try {
            val dbId = appContext.getString(R.string.firestore_database_id)
            Firebase.firestore(dbId)
        } catch (e: Exception) {
            Log.w(TAG, "Named Firestore DB unavailable: ${e.message}")
            null
        }
    }

    private val _uiState = MutableStateFlow(buildInitialUiState())
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    init {
        revenueCatBillingManager.setOnEntitlementSyncedListener {
            viewModelScope.launch {
                persistSubscriptionStatusToFirestore()
            }
        }
        viewModelScope.launch {
            allowanceManager.state.collect { allowance ->
                _uiState.update { current ->
                    current.copy(
                        activePlan = allowance.activePlan,
                        isPaidSubscriptionActive = allowance.isPaidSubscriptionActive,
                        isUnlimitedAdmin = allowance.isUnlimitedAdmin,
                        sparkTokens = allowance.sparkTokens,
                        remainingAllowance = allowance.remainingAllowance,
                        lastPurchaseOrder = allowance.lastTokenOrder ?: current.lastPurchaseOrder
                    )
                }
            }
        }
        viewModelScope.launch {
            revenueCatBillingManager.state.collect { rcState ->
                _uiState.update { current ->
                    current.copy(
                        revenueCatConfigured = rcState.isConfigured,
                        revenueCatOfferingLoaded = rcState.isOfferingLoaded,
                        revenueCatStatusMessage = rcState.statusMessage,
                        localizedPrices = rcState.localizedPricesByPackageId,
                        activeEntitlements = rcState.activeEntitlementIds
                    )
                }
            }
        }
        syncPurchaseHistoryFromFirestore()
    }

    private fun buildInitialUiState(): SubscriptionUiState {
        val allowance = allowanceManager.state.value
        val rc = revenueCatBillingManager.state.value
        return SubscriptionUiState(
            activePlan = allowance.activePlan,
            isPaidSubscriptionActive = allowance.isPaidSubscriptionActive,
            isUnlimitedAdmin = allowance.isUnlimitedAdmin,
            sparkTokens = allowance.sparkTokens,
            remainingAllowance = allowance.remainingAllowance,
            lastPurchaseOrder = allowance.lastTokenOrder,
            revenueCatConfigured = rc.isConfigured,
            revenueCatOfferingLoaded = rc.isOfferingLoaded,
            revenueCatStatusMessage = rc.statusMessage,
            localizedPrices = rc.localizedPricesByPackageId,
            activeEntitlements = rc.activeEntitlementIds
        )
    }

    fun syncRevenueCatUser(firebaseUid: String?) {
        revenueCatBillingManager.syncAppUserId(firebaseUid)
    }

    fun localizedPriceForPlan(plan: SubscriptionPlan, cycle: com.example.data.BillingCycle): String {
        return revenueCatBillingManager.localizedPriceForPlan(plan, cycle)
    }

    fun localizedPriceForTokenPack(tokenPackage: TokenPackage): String {
        return revenueCatBillingManager.localizedPriceForTokenPack(tokenPackage)
    }

    /**
     * Launches a subscription purchase through RevenueCat's "default" offering.
     * Enterprise Sovereign is strictly Monthly-only (enterprise_monthly) due to Play's $999.99 cap.
     */
    fun launchSubscriptionPurchase(
        activity: android.app.Activity,
        plan: SubscriptionPlan,
        cycle: com.example.data.BillingCycle = com.example.data.BillingCycle.MONTHLY,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        if (plan == SubscriptionPlan.FREE) {
            cancelPaidSubscription {
                onResult(true, "Switched to Free Starter.")
            }
            return
        }
        if (_uiState.value.isProcessingPurchase) return

        val effectiveCycle = plan.effectiveCycle(cycle)
        _uiState.update {
            it.copy(
                isProcessingPurchase = true,
                billingStage = BillingFlowStage.VERIFYING_PAYMENT_TOKEN,
                uiNotificationBanner = null
            )
        }

        revenueCatBillingManager.purchaseSubscription(
            activity = activity,
            plan = plan,
            requestedCycle = effectiveCycle
        ) { success, appliedCycle, message ->
            viewModelScope.launch {
                if (success) {
                    val synced = persistSubscriptionStatusToFirestore()
                    BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                        productId = plan.revenueCatPackageIdFor(appliedCycle) ?: plan.id,
                        stage = "REVENUECAT_PURCHASE_COMPLETED",
                        responseCode = com.android.billingclient.api.BillingClient.BillingResponseCode.OK,
                        debugMessage = "entitlement=${plan.revenueCatEntitlementId} | cycle=${appliedCycle.name} | firestoreSynced=$synced"
                    )
                    _uiState.update {
                        it.copy(
                            isProcessingPurchase = false,
                            billingStage = BillingFlowStage.COMPLETED,
                            firestoreStatusMessage = if (synced) {
                                "Entitlement ${plan.revenueCatEntitlementId} synced to Cloud Firestore"
                            } else {
                                "Entitlement ${plan.revenueCatEntitlementId} active on device"
                            },
                            uiNotificationBanner = message
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isProcessingPurchase = false,
                            billingStage = BillingFlowStage.IDLE,
                            uiNotificationBanner = message
                        )
                    }
                }
                onResult(success, message)
            }
        }
    }

    /**
     * Launches a consumable Spark Token Pack purchase (tokens_50 .. tokens_20000)
     * through RevenueCat's "default" offering. No entitlement is attached to consumables.
     */
    fun launchTokenPackPurchase(
        activity: android.app.Activity,
        tokenPackage: TokenPackage,
        onResult: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        if (_uiState.value.isProcessingPurchase) return

        _uiState.update {
            it.copy(
                isProcessingPurchase = true,
                billingStage = BillingFlowStage.VERIFYING_PAYMENT_TOKEN,
                uiNotificationBanner = null
            )
        }

        revenueCatBillingManager.purchaseTokenPackage(
            activity = activity,
            tokenPackage = tokenPackage
        ) { success, transactionId, message ->
            if (success) {
                _uiState.update { it.copy(isProcessingPurchase = false) }
                purchaseTokenPack(
                    tokenPackage = tokenPackage,
                    externalTransactionId = transactionId
                ) {
                    onResult(true, message)
                }
            } else {
                _uiState.update {
                    it.copy(
                        isProcessingPurchase = false,
                        billingStage = BillingFlowStage.IDLE,
                        uiNotificationBanner = message
                    )
                }
                onResult(false, message)
            }
        }
    }

    fun restorePurchases(onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        if (_uiState.value.isProcessingPurchase) return
        _uiState.update {
            it.copy(
                isProcessingPurchase = true,
                billingStage = BillingFlowStage.INITIALIZING_BILLING_CLIENT,
                uiNotificationBanner = null
            )
        }
        revenueCatBillingManager.restorePurchases { success, restoredPlan, message ->
            viewModelScope.launch {
                if (success) {
                    persistSubscriptionStatusToFirestore()
                }
                _uiState.update {
                    it.copy(
                        isProcessingPurchase = false,
                        billingStage = if (success) BillingFlowStage.COMPLETED else BillingFlowStage.ERROR,
                        activePlan = restoredPlan,
                        isPaidSubscriptionActive = restoredPlan.isPaidSubscription,
                        uiNotificationBanner = message
                    )
                }
                onResult(success, message)
            }
        }
    }

    /**
     * Launches the RevenueCat / Google Play billing flow for any subscription plan or token pack ID.
     */
    fun launchRealBillingFlow(
        activity: android.app.Activity,
        productId: String,
        cycle: com.example.data.BillingCycle = allowanceManager.getActiveBillingCycle()
    ) {
        val tokenPack = TokenPackage.fromId(productId)
        if (tokenPack != null) {
            launchTokenPackPurchase(activity, tokenPack)
            return
        }
        val plan = SubscriptionPlan.fromId(productId)
        if (plan.isPaidSubscription) {
            launchSubscriptionPurchase(activity, plan, cycle)
            return
        }
        googleBillingManager.launchBillingFlow(activity, productId)
    }

    /**
     * Credits a Spark Token Pack (standalone non-subscription or subscription top-up),
     * deduplicates by externalTransactionId when provided, writes the purchase document & updated
     * balance to Firestore, and triggers immediate UI state updates.
     */
    fun purchaseTokenPack(
        tokenPackage: TokenPackage,
        externalTransactionId: String? = null,
        onComplete: (TokenPurchaseOrder) -> Unit = {}
    ) {
        if (_uiState.value.isProcessingPurchase) return

        viewModelScope.launch {
            val wasStandaloneNonSubscription = !allowanceManager.state.value.activePlan.isPaidSubscription
            try {
                _uiState.update {
                    it.copy(
                        isProcessingPurchase = true,
                        billingStage = BillingFlowStage.INITIALIZING_BILLING_CLIENT,
                        uiNotificationBanner = null
                    )
                }
                delay(180)

                _uiState.update {
                    it.copy(billingStage = BillingFlowStage.VERIFYING_PAYMENT_TOKEN)
                }
                delay(180)

                // Credit tokens locally in AllowanceManager (deduplicated by externalTransactionId)
                val localOrder = allowanceManager.purchaseTokenPackage(
                    tokenPackage = tokenPackage,
                    firestoreSynced = false,
                    externalTransactionId = externalTransactionId
                )

                _uiState.update {
                    it.copy(billingStage = BillingFlowStage.PERSISTING_TO_FIRESTORE)
                }

                // Store purchase status & updated token balance in Cloud Firestore
                val syncedToFirestore = persistPurchaseToFirestore(localOrder)
                val finalOrder = localOrder.copy(firestoreSynced = syncedToFirestore)
                allowanceManager.updateRecentOrderSyncStatus(finalOrder)

                val modeSummary = if (wasStandaloneNonSubscription) {
                    "Standalone Non-Subscription Token Pack (+${tokenPackage.tokens} Sparks)"
                } else {
                    "Subscription Top-Up (+${tokenPackage.tokens} Sparks)"
                }
                val firestoreNote = if (syncedToFirestore) {
                    "Stored in Cloud Firestore (/users/{uid}/purchases/${finalOrder.orderId})"
                } else {
                    "Saved locally (Sign in with Google to sync purchase ledger to Firestore)"
                }

                BillingDiagnosticsLogger.logTokenPurchaseEvent(
                    productId = tokenPackage.id,
                    stage = "FIRESTORE_SYNC_COMPLETED",
                    responseCode = com.android.billingclient.api.BillingClient.BillingResponseCode.OK,
                    debugMessage = "orderId=${finalOrder.orderId} | tokens=+${tokenPackage.tokens} | firestoreSynced=$syncedToFirestore"
                )

                _uiState.update { current ->
                    val updatedHistory = listOf(finalOrder) + current.purchaseHistory.filterNot { it.orderId == finalOrder.orderId }
                    current.copy(
                        isProcessingPurchase = false,
                        billingStage = BillingFlowStage.COMPLETED,
                        lastPurchaseOrder = finalOrder,
                        purchaseHistory = updatedHistory.take(15),
                        firestoreStatusMessage = firestoreNote,
                        uiNotificationBanner = "Purchased ${tokenPackage.title} (${tokenPackage.priceLabel}) • $modeSummary"
                    )
                }

                onComplete(finalOrder)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Token pack billing flow failed", e)
                BillingDiagnosticsLogger.logTokenPurchaseEvent(
                    productId = tokenPackage.id,
                    stage = "FLOW_EXCEPTION",
                    responseCode = com.android.billingclient.api.BillingClient.BillingResponseCode.ERROR,
                    debugMessage = e.localizedMessage ?: "Unknown exception"
                )
                _uiState.update {
                    it.copy(
                        isProcessingPurchase = false,
                        billingStage = BillingFlowStage.ERROR,
                        firestoreStatusMessage = "Billing error: ${e.localizedMessage ?: "Unknown error"}"
                    )
                }
            }
        }
    }

    /**
     * Executes marketplace asset purchase transaction, writing sale records and updating seller's creator stats in Firestore.
     */
    fun purchaseMarketplaceItem(
        buyerUid: String,
        creationId: String,
        sellerUid: String,
        itemTitle: String,
        itemType: String,
        priceUsd: Double,
        priceLabel: String,
        socialRepository: com.example.data.firestore.FirestoreSocialRepository? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isProcessingPurchase = true,
                        billingStage = BillingFlowStage.VERIFYING_PAYMENT_TOKEN
                    )
                }
                delay(250)

                if (socialRepository != null && sellerUid.isNotBlank()) {
                    socialRepository.recordMarketplaceSaleAndCreditSeller(
                        sellerUid = sellerUid,
                        buyerUid = buyerUid,
                        creationId = creationId,
                        itemTitle = itemTitle,
                        itemType = itemType,
                        priceUsd = priceUsd,
                        priceLabel = priceLabel
                    )
                }

                _uiState.update { current ->
                    current.copy(
                        isProcessingPurchase = false,
                        billingStage = BillingFlowStage.COMPLETED,
                        uiNotificationBanner = "Purchased $itemTitle ($priceLabel) • Downloaded to Library & synced to Creator Zone"
                    )
                }
                onComplete(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Marketplace purchase failed", e)
                _uiState.update {
                    it.copy(
                        isProcessingPurchase = false,
                        billingStage = BillingFlowStage.ERROR,
                        firestoreStatusMessage = "Marketplace purchase error: ${e.localizedMessage}"
                    )
                }
                onComplete(false)
            }
        }
    }


    fun selectSubscriptionPlan(
        plan: SubscriptionPlan,
        cycle: com.example.data.BillingCycle? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (cycle != null) {
                allowanceManager.selectSubscriptionPlan(plan, cycle)
            } else {
                allowanceManager.selectSubscriptionPlan(plan)
            }
            val synced = persistSubscriptionStatusToFirestore()
            BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                productId = plan.id,
                stage = "ACTIVATION_COMMITTED",
                responseCode = com.android.billingclient.api.BillingClient.BillingResponseCode.OK,
                debugMessage = "plan=${plan.displayName} | cycle=${cycle?.name ?: "MONTHLY"} | firestoreSynced=$synced"
            )
            _uiState.update {
                it.copy(
                    activePlan = plan,
                    isPaidSubscriptionActive = plan.isPaidSubscription,
                    firestoreStatusMessage = if (synced) {
                        "Plan ${plan.displayName} synced to Cloud Firestore"
                    } else {
                        "Plan ${plan.displayName} active on device"
                    },
                    uiNotificationBanner = "Activated ${plan.displayName} (${plan.priceLabel}) — ${plan.monthlyLimit} gens/mo"
                )
            }
            onComplete()
        }
    }

    fun cancelPaidSubscription(onComplete: () -> Unit = {}) {
        selectSubscriptionPlan(SubscriptionPlan.FREE, null, onComplete)
    }

    fun clearBanner() {
        _uiState.update { it.copy(uiNotificationBanner = null, billingStage = BillingFlowStage.IDLE) }
    }

    fun showNotificationBanner(message: String) {
        _uiState.update { it.copy(uiNotificationBanner = message) }
    }

    /**
     * Writes the token purchase record and current subscription status to Cloud Firestore
     * when a Firebase user is signed in.
     */
    private suspend fun persistPurchaseToFirestore(order: TokenPurchaseOrder): Boolean {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return false
        val db = firestore ?: return false

        return try {
            val purchaseData = hashMapOf(
                "userId" to uid,
                "orderId" to order.orderId,
                "packageId" to order.packageId,
                "packageTitle" to order.packageTitle,
                "tokensAdded" to order.tokensAdded,
                "priceLabel" to order.priceLabel,
                "purchasedWithoutSubscription" to order.purchasedWithoutSubscription,
                "status" to "COMPLETED",
                "timestamp" to order.timestamp,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("purchases")
                .document(order.orderId)
                .set(purchaseData)
                .await()

            persistSubscriptionStatusToFirestore()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Firestore purchase write skipped/failed: ${e.message}")
            false
        }
    }

    private suspend fun persistSubscriptionStatusToFirestore(): Boolean {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return false
        val db = firestore ?: return false
        val currentAllowance = allowanceManager.state.value

        return try {
            val statusData = hashMapOf(
                "userId" to uid,
                "activePlanId" to currentAllowance.activePlan.id,
                "isPaidSubscriptionActive" to currentAllowance.activePlan.isPaidSubscription,
                "sparkTokens" to currentAllowance.sparkTokens,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users")
                .document(uid)
                .collection("subscription")
                .document("status")
                .set(statusData, SetOptions.merge())
                .await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Firestore subscription status write failed: ${e.message}")
            false
        }
    }

    fun syncPurchaseHistoryFromFirestore() {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        val db = firestore ?: return

        viewModelScope.launch {
            try {
                val snapshot = db.collection("users")
                    .document(uid)
                    .collection("purchases")
                    .get()
                    .await()

                val loadedOrders = snapshot.documents.mapNotNull { doc ->
                    val orderId = doc.getString("orderId") ?: return@mapNotNull null
                    val packageId = doc.getString("packageId") ?: ""
                    val packageTitle = doc.getString("packageTitle") ?: "Spark Token Pack"
                    val tokensAdded = (doc.getLong("tokensAdded") ?: 0L).toInt()
                    val priceLabel = doc.getString("priceLabel") ?: "$4.99"
                    val withoutSub = doc.getBoolean("purchasedWithoutSubscription") ?: true
                    val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    TokenPurchaseOrder(
                        orderId = orderId,
                        packageId = packageId,
                        packageTitle = packageTitle,
                        tokensAdded = tokensAdded,
                        priceLabel = priceLabel,
                        purchasedWithoutSubscription = withoutSub,
                        timestamp = timestamp,
                        firestoreSynced = true
                    )
                }.sortedByDescending { it.timestamp }

                if (loadedOrders.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            purchaseHistory = loadedOrders,
                            lastPurchaseOrder = loadedOrders.first(),
                            firestoreStatusMessage = "Synced ${loadedOrders.size} token purchase(s) from Firestore"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not load purchase history from Firestore: ${e.message}")
            }
        }
    }

    companion object {
        private const val TAG = "SubscriptionManager"

        fun provideFactory(
            context: Context,
            allowanceManager: AllowanceManager,
            googleBillingManager: GoogleBillingManager,
            revenueCatBillingManager: RevenueCatBillingManager = RevenueCatBillingManager(context, allowanceManager)
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SubscriptionManager(
                    context = context.applicationContext,
                    allowanceManager = allowanceManager,
                    googleBillingManager = googleBillingManager,
                    revenueCatBillingManager = revenueCatBillingManager
                )
            }
        }
    }
}
