package com.example.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.data.AllowanceManager
import com.example.data.SubscriptionPlan
import com.example.data.TokenPackage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State representation of Google Play Billing subscription status and available SKUs.
 */
data class SubscriptionBillingStatus(
    val isConnected: Boolean = false,
    val activeSubscriptionPlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val activeSubscriptionProductId: String? = null,
    val isSubscriptionAutoRenewing: Boolean = false,
    val activePurchasesCount: Int = 0,
    val lastPurchaseToken: String? = null,
    val lastPurchasedPackageTitle: String? = null,
    val lastErrorMessage: String? = null,
    val isProcessing: Boolean = false
)

/**
 * High-level SKU product information extracted from Google Play ProductDetails.
 */
data class PlayProductItem(
    val productId: String,
    val title: String,
    val description: String,
    val formattedPrice: String,
    val priceAmountMicros: Long,
    val priceCurrencyCode: String,
    val isSubscription: Boolean,
    val offerToken: String? = null,
    val productDetails: ProductDetails
)

/**
 * GooglePlayBillingService:
 * Complete Google Play Billing integration managing:
 * 1. SKU Product Queries (Subscriptions and In-App Token Packs)
 * 2. Purchase Flow Management (BillingFlow launch, acknowledgment, consumption for tokens)
 * 3. Subscription Status Updates (Real-time active subscription sync with AllowanceManager)
 */
class GooglePlayBillingService(
    context: Context,
    private val allowanceManager: AllowanceManager? = null
) : PurchasesUpdatedListener {

    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _billingStatus = MutableStateFlow(SubscriptionBillingStatus())
    val billingStatus: StateFlow<SubscriptionBillingStatus> = _billingStatus.asStateFlow()

    private val _productsMap = MutableStateFlow<Map<String, PlayProductItem>>(emptyMap())
    val productsMap: StateFlow<Map<String, PlayProductItem>> = _productsMap.asStateFlow()

    private var billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            com.android.billingclient.api.PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    private var retryConnectionAttempt = 0
    private val maxRetryAttempts = 5

    companion object {
        private const val TAG = "PlayBillingService"

        // Subscription Product IDs configured in Google Play Console
        const val SUB_PRO_PLUS_9_99 = "plan_pro_9_99"
        const val SUB_CREATOR_PRO_49_99 = "plan_creator_pro_49_99"
        const val SUB_ENTERPRISE_199_99 = "plan_enterprise_199_99"

        // In-App One-Time Token Pack Product IDs (Consumable — synced across all 11 TokenPackage SKUs)
        const val TOKEN_PACK_50 = "tokens_50"
        const val TOKEN_PACK_200 = "tokens_200"
        const val TOKEN_PACK_1000 = "tokens_1000"

        val ALL_SUBSCRIPTION_IDS = listOf(
            SUB_PRO_PLUS_9_99,
            SUB_CREATOR_PRO_49_99,
            SUB_ENTERPRISE_199_99
        )

        val ALL_INAPP_IDS: List<String> = com.example.data.TokenPackage.entries.map { it.id }
    }

    init {
        startBillingConnection()
    }

    // =========================================================================
    // 1. Connection Management
    // =========================================================================

    fun startBillingConnection(onConnected: (() -> Unit)? = null) {
        if (billingClient.isReady) {
            _billingStatus.update { it.copy(isConnected = true) }
            onConnected?.invoke()
            queryAllProductDetails()
            queryActiveSubscriptionsAndPurchases()
            return
        }

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                when (billingResult.responseCode) {
                    BillingClient.BillingResponseCode.OK -> {
                        Log.i(TAG, "Google Play Billing setup successful.")
                        retryConnectionAttempt = 0
                        _billingStatus.update { it.copy(isConnected = true, lastErrorMessage = null) }
                        queryAllProductDetails()
                        queryActiveSubscriptionsAndPurchases()
                        onConnected?.invoke()
                    }
                    BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                        Log.i(TAG, "Google Play Billing service unavailable on device (Emulator/Sandbox mode active).")
                        _billingStatus.update {
                            it.copy(
                                isConnected = false,
                                lastErrorMessage = null
                            )
                        }
                    }
                    else -> {
                        Log.w(TAG, "Billing setup notice: code=${billingResult.responseCode}, ${billingResult.debugMessage}")
                        _billingStatus.update {
                            it.copy(
                                isConnected = false,
                                lastErrorMessage = "Billing setup notice: ${billingResult.debugMessage}"
                            )
                        }
                        retryConnectionWithBackoff()
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.w(TAG, "Google Play Billing service disconnected.")
                _billingStatus.update { it.copy(isConnected = false) }
                retryConnectionWithBackoff()
            }
        })
    }

    private fun retryConnectionWithBackoff() {
        if (retryConnectionAttempt >= maxRetryAttempts) {
            Log.w(TAG, "Reached maximum billing connection retry attempts ($maxRetryAttempts).")
            return
        }
        val delayMs = 1000L * (1 shl retryConnectionAttempt)
        retryConnectionAttempt++
        Log.d(TAG, "Retrying billing connection in ${delayMs}ms (attempt $retryConnectionAttempt)...")
        scope.launch {
            delay(delayMs)
            startBillingConnection()
        }
    }

    // =========================================================================
    // 2. SKU Product Queries (Subscriptions and In-App Token Packs)
    // =========================================================================

    /**
     * Queries both subscriptions and consumable token packs from Google Play Console
     * using separate SUBS and INAPP product type queries as required by Play Billing Library.
     */
    fun queryAllProductDetails(onComplete: ((Map<String, PlayProductItem>) -> Unit)? = null) {
        if (!billingClient.isReady) {
            startBillingConnection { queryAllProductDetails(onComplete) }
            return
        }

        runCatching {
            val subsProducts = ALL_SUBSCRIPTION_IDS.map { id ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            }
            val inAppProducts = ALL_INAPP_IDS.map { id ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }

            val itemsMap = mutableMapOf<String, PlayProductItem>()

            fun parseAndStoreDetails(productDetailsList: List<ProductDetails>) {
                synchronized(itemsMap) {
                    for (details in productDetailsList) {
                        val isSub = details.productType == BillingClient.ProductType.SUBS
                        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
                        val formattedPrice = if (isSub) {
                            details.subscriptionOfferDetails?.firstOrNull()
                                ?.pricingPhases?.pricingPhaseList?.firstOrNull()
                                ?.formattedPrice ?: "$0.00"
                        } else {
                            details.oneTimePurchaseOfferDetails?.formattedPrice ?: "$0.00"
                        }

                        val priceMicros = if (isSub) {
                            details.subscriptionOfferDetails?.firstOrNull()
                                ?.pricingPhases?.pricingPhaseList?.firstOrNull()
                                ?.priceAmountMicros ?: 0L
                        } else {
                            details.oneTimePurchaseOfferDetails?.priceAmountMicros ?: 0L
                        }

                        val currencyCode = if (isSub) {
                            details.subscriptionOfferDetails?.firstOrNull()
                                ?.pricingPhases?.pricingPhaseList?.firstOrNull()
                                ?.priceCurrencyCode ?: "USD"
                        } else {
                            details.oneTimePurchaseOfferDetails?.priceCurrencyCode ?: "USD"
                        }

                        itemsMap[details.productId] = PlayProductItem(
                            productId = details.productId,
                            title = details.title,
                            description = details.description,
                            formattedPrice = formattedPrice,
                            priceAmountMicros = priceMicros,
                            priceCurrencyCode = currencyCode,
                            isSubscription = isSub,
                            offerToken = offerToken,
                            productDetails = details
                        )
                    }
                    _productsMap.value = itemsMap.toMap()
                }
            }

            val subsParams = QueryProductDetailsParams.newBuilder()
                .setProductList(subsProducts)
                .build()
            val inAppParams = QueryProductDetailsParams.newBuilder()
                .setProductList(inAppProducts)
                .build()

            billingClient.queryProductDetailsAsync(subsParams) { subsResult, subsRes ->
                if (subsResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    parseAndStoreDetails(subsRes.productDetailsList ?: emptyList())
                } else {
                    Log.w(TAG, "Subscription product details query notice: ${subsResult.debugMessage}")
                }
                billingClient.queryProductDetailsAsync(inAppParams) { inAppResult, inAppRes ->
                    if (inAppResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        parseAndStoreDetails(inAppRes.productDetailsList ?: emptyList())
                    } else {
                        Log.w(TAG, "In-app product details query notice: ${inAppResult.debugMessage}")
                    }
                    onComplete?.invoke(_productsMap.value)
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "Product details query skipped: ${e.message}")
            onComplete?.invoke(_productsMap.value)
        }
    }

    fun getProductItem(productId: String): PlayProductItem? {
        return _productsMap.value[productId]
    }

    // =========================================================================
    // 3. Purchase Flow Management
    // =========================================================================

    /**
     * Launches the official Google Play purchase flow for a product.
     */
    fun launchPurchaseFlow(
        activity: Activity,
        productId: String,
        selectedOfferToken: String? = null
    ): Boolean {
        if (!billingClient.isReady || !_billingStatus.value.isConnected) {
            if (!com.example.BuildConfig.DEBUG) {
                _billingStatus.update {
                    it.copy(
                        isProcessing = false,
                        lastErrorMessage = "Google Play Billing is not connected. Verify Play Store sign-in and retry."
                    )
                }
                return false
            }
            Log.i(TAG, "Play Store billing not ready on this device. Executing DEBUG sandbox purchase for $productId.")
            executeSandboxPurchase(productId)
            return true
        }

        val item = _productsMap.value[productId]
        if (item == null) {
            if (!com.example.BuildConfig.DEBUG) {
                _billingStatus.update {
                    it.copy(
                        isProcessing = false,
                        lastErrorMessage = "Product '$productId' details unavailable from Play Store."
                    )
                }
                return false
            }
            Log.i(TAG, "Product $productId details not found in cache. Executing DEBUG sandbox purchase.")
            executeSandboxPurchase(productId)
            return true
        }

        _billingStatus.update { it.copy(isProcessing = true, lastErrorMessage = null) }

        val productDetailsParamsList = if (item.isSubscription) {
            val token = selectedOfferToken ?: item.offerToken ?: ""
            listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(item.productDetails)
                    .setOfferToken(token)
                    .build()
            )
        } else {
            listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(item.productDetails)
                    .build()
            )
        }

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        val responseCode = billingClient.launchBillingFlow(activity, billingFlowParams).responseCode
        return responseCode == BillingClient.BillingResponseCode.OK
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        _billingStatus.update { it.copy(isProcessing = false) }

        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    for (purchase in purchases) {
                        handleSinglePurchase(purchase)
                    }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                Log.d(TAG, "User canceled the purchase flow.")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                Log.i(TAG, "Item is already owned. Syncing active subscriptions...")
                queryActiveSubscriptionsAndPurchases()
            }
            else -> {
                Log.e(TAG, "Purchase failed: code=${billingResult.responseCode}, ${billingResult.debugMessage}")
                _billingStatus.update {
                    it.copy(lastErrorMessage = "Purchase error: ${billingResult.debugMessage}")
                }
            }
        }
    }

    private fun handleSinglePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val productIds = purchase.products
            val isSubscription = productIds.any { ALL_SUBSCRIPTION_IDS.contains(it) }

            if (isSubscription) {
                // Subscription purchase: Acknowledge purchase to confirm recurring billing
                if (!purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { ackResult ->
                        if (ackResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            Log.i(TAG, "Subscription acknowledged: ${purchase.orderId}")
                            updateSubscriptionState(productIds.firstOrNull(), purchase)
                        } else {
                            Log.e(TAG, "Failed to acknowledge subscription: ${ackResult.debugMessage}")
                        }
                    }
                } else {
                    updateSubscriptionState(productIds.firstOrNull(), purchase)
                }
            } else {
                // In-app token pack purchase: Consume so the user can purchase more tokens later
                val consumeParams = ConsumeParams.newBuilder()
                    .setPurchaseToken(purchase.purchaseToken)
                    .build()
                billingClient.consumeAsync(consumeParams) { consumeResult, _ ->
                    if (consumeResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        Log.i(TAG, "Token pack consumed successfully: ${purchase.orderId}")
                        creditTokensToAllowance(productIds.firstOrNull(), purchase)
                    } else {
                        Log.e(TAG, "Failed to consume token pack: ${consumeResult.debugMessage}")
                    }
                }
            }
        } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            Log.i(TAG, "Purchase is pending user payment authorization: ${purchase.orderId}")
            _billingStatus.update {
                it.copy(lastErrorMessage = "Purchase is pending payment verification.")
            }
        }
    }

    // =========================================================================
    // 4. Subscription Status Updates & Quota Sync
    // =========================================================================

    /**
     * Queries active subscriptions and in-app purchases to update subscription status.
     */
    fun queryActiveSubscriptionsAndPurchases(onComplete: ((SubscriptionPlan) -> Unit)? = null) {
        if (!billingClient.isReady) {
            startBillingConnection { queryActiveSubscriptionsAndPurchases(onComplete) }
            return
        }

        // 1. Query Subscriptions
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                val activeSubPurchase = purchases.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                if (activeSubPurchase != null) {
                    val activeId = activeSubPurchase.products.firstOrNull()
                    val plan = mapProductIdToSubscriptionPlan(activeId)
                    _billingStatus.update {
                        it.copy(
                            activeSubscriptionPlan = plan,
                            activeSubscriptionProductId = activeId,
                            isSubscriptionAutoRenewing = activeSubPurchase.isAutoRenewing,
                            activePurchasesCount = purchases.size,
                            lastPurchaseToken = activeSubPurchase.purchaseToken
                        )
                    }
                    allowanceManager?.selectSubscriptionPlan(plan)
                    onComplete?.invoke(plan)
                } else {
                    _billingStatus.update {
                        it.copy(
                            activeSubscriptionPlan = SubscriptionPlan.FREE,
                            activeSubscriptionProductId = null,
                            isSubscriptionAutoRenewing = false
                        )
                    }
                    onComplete?.invoke(SubscriptionPlan.FREE)
                }
            } else {
                Log.e(TAG, "Query subscriptions error: ${billingResult.debugMessage}")
                onComplete?.invoke(SubscriptionPlan.FREE)
            }
        }

        // 2. Query In-App Purchases for any pending consumable credits
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(inAppParams) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                for (purchase in purchases) {
                    if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                        // Consume any unconsumed token pack purchases found
                        val consumeParams = ConsumeParams.newBuilder()
                            .setPurchaseToken(purchase.purchaseToken)
                            .build()
                        billingClient.consumeAsync(consumeParams) { res, _ ->
                            if (res.responseCode == BillingClient.BillingResponseCode.OK) {
                                creditTokensToAllowance(purchase.products.firstOrNull(), purchase)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun updateSubscriptionState(productId: String?, purchase: Purchase) {
        val plan = mapProductIdToSubscriptionPlan(productId)
        _billingStatus.update {
            it.copy(
                activeSubscriptionPlan = plan,
                activeSubscriptionProductId = productId,
                isSubscriptionAutoRenewing = purchase.isAutoRenewing,
                lastPurchaseToken = purchase.purchaseToken,
                lastPurchasedPackageTitle = plan.displayName
            )
        }
        allowanceManager?.selectSubscriptionPlan(plan)
        Log.i(TAG, "Active subscription set to ${plan.displayName} (${plan.priceLabel})")
    }

    private fun creditTokensToAllowance(productId: String?, purchase: Purchase) {
        val tokenPack = TokenPackage.fromId(productId)

        if (tokenPack != null) {
            allowanceManager?.purchaseTokenPackage(
                tokenPackage = tokenPack,
                firestoreSynced = false,
                externalTransactionId = purchase.orderId
            )
            _billingStatus.update {
                it.copy(
                    lastPurchaseToken = purchase.purchaseToken,
                    lastPurchasedPackageTitle = "${tokenPack.title} (+${tokenPack.tokens} Sparks)"
                )
            }
            Log.i(TAG, "Credited ${tokenPack.tokens} Spark tokens to user allowance.")
        }
    }

    private fun mapProductIdToSubscriptionPlan(productId: String?): SubscriptionPlan {
        return SubscriptionPlan.fromId(productId)
    }

    private fun executeSandboxPurchase(productId: String) {
        if (!com.example.BuildConfig.DEBUG) return
        val tokenPack = TokenPackage.fromId(productId)
        if (tokenPack != null) {
            allowanceManager?.purchaseTokenPackage(tokenPack)
            return
        }
        val plan = SubscriptionPlan.fromId(productId)
        if (plan.isPaidSubscription) {
            allowanceManager?.selectSubscriptionPlan(plan)
            _billingStatus.update { it.copy(activeSubscriptionPlan = plan, activeSubscriptionProductId = productId) }
        }
    }

    fun endConnection() {
        if (billingClient.isReady) {
            billingClient.endConnection()
            _billingStatus.update { it.copy(isConnected = false) }
        }
    }
}
