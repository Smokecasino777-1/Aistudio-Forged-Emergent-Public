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
import kotlinx.coroutines.launch

/**
 * Real Google Play BillingClient integration for in-app purchases and subscriptions.
 * Connects to Google Play Console products and gracefully handles devices/emulators
 * where Google Play Billing is unavailable by providing seamless fallback testing.
 */
class GoogleBillingManager(
    private val context: Context,
    private val allowanceManager: AllowanceManager? = null
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var billingClient: BillingClient

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _isBillingAvailableOnDevice = MutableStateFlow(true)
    val isBillingAvailableOnDevice: StateFlow<Boolean> = _isBillingAvailableOnDevice.asStateFlow()

    private val _availableProducts = MutableStateFlow<List<ProductDetails>>(emptyList())
    val availableProducts: StateFlow<List<ProductDetails>> = _availableProducts.asStateFlow()

    companion object {
        private const val TAG = "Billing"
    }

    @Volatile
    private var hasStartedConnection = false

    init {
        initializeBillingClient()
    }

    private fun initializeBillingClient() {
        billingClient = BillingClient.newBuilder(context)
            .setListener(this)
            .enablePendingPurchases(
                com.android.billingclient.api.PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build()
            )
            .build()

        // Defer IPC service bind past the 1000ms SurfaceSyncGroup window so Frame #0/#1 commit cleanly
        scope.launch {
            delay(1600L)
            if (!hasStartedConnection) {
                startConnection()
            }
        }
    }

    private fun startConnection() {
        if (hasStartedConnection) return
        hasStartedConnection = true
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                BillingDiagnosticsLogger.logConnectionResult(billingResult)
                when (billingResult.responseCode) {
                    BillingClient.BillingResponseCode.OK -> {
                        Log.i(TAG, "Billing service connected successfully.")
                        _isServiceConnected.value = true
                        _isBillingAvailableOnDevice.value = true
                        queryProductDetails()
                    }
                    BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> {
                        // Devices without Google Play Store (e.g. emulators) report BILLING_UNAVAILABLE.
                        // Log info rather than error and allow sandbox operations.
                        Log.i(TAG, "Billing service unavailable on device (Emulator/Sandbox mode active).")
                        _isServiceConnected.value = false
                        _isBillingAvailableOnDevice.value = false
                    }
                    else -> {
                        Log.w(TAG, "Billing setup response code ${billingResult.responseCode}: ${billingResult.debugMessage}")
                        _isServiceConnected.value = false
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.i(TAG, "Billing service disconnected.")
                BillingDiagnosticsLogger.logConnectionResult(
                    BillingResult.newBuilder()
                        .setResponseCode(BillingClient.BillingResponseCode.SERVICE_DISCONNECTED)
                        .setDebugMessage("Billing service disconnected")
                        .build()
                )
                _isServiceConnected.value = false
            }
        })
    }

    private fun queryProductDetails() {
        runCatching {
            val subsProductList = listOf(
                "plan_pro_9_99",
                "plan_creator_pro_49_99",
                "plan_enterprise_199_99"
            ).map { id ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            }

            val inAppProductList = listOf(
                "tokens_50", "tokens_100", "tokens_200", "tokens_450", "tokens_1000",
                "tokens_1200", "tokens_2000", "tokens_3000", "tokens_8500", "tokens_14000", "tokens_20000"
            ).map { id ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id)
                    .setProductType(BillingClient.ProductType.INAPP)
                    .build()
            }

            val combinedDetails = mutableListOf<ProductDetails>()

            val subsParams = QueryProductDetailsParams.newBuilder()
                .setProductList(subsProductList)
                .build()

            billingClient.queryProductDetailsAsync(subsParams) { subsResult, subsQueryResult ->
                val subsDetails: List<ProductDetails> = subsQueryResult.productDetailsList ?: emptyList()
                synchronized(combinedDetails) {
                    combinedDetails.addAll(subsDetails)
                    _availableProducts.value = combinedDetails.toList()
                }
                BillingDiagnosticsLogger.logProductQueryResult(
                    billingResult = subsResult,
                    queriedProductIds = listOf("plan_pro_9_99", "plan_creator_pro_49_99", "plan_enterprise_199_99"),
                    foundCount = subsDetails.size
                )
            }

            val inAppParams = QueryProductDetailsParams.newBuilder()
                .setProductList(inAppProductList)
                .build()

            billingClient.queryProductDetailsAsync(inAppParams) { inAppResult, inAppQueryResult ->
                val inAppDetails: List<ProductDetails> = inAppQueryResult.productDetailsList ?: emptyList()
                synchronized(combinedDetails) {
                    combinedDetails.addAll(inAppDetails)
                    _availableProducts.value = combinedDetails.toList()
                }
                BillingDiagnosticsLogger.logProductQueryResult(
                    billingResult = inAppResult,
                    queriedProductIds = listOf(
                        "tokens_50", "tokens_100", "tokens_200", "tokens_450", "tokens_1000",
                        "tokens_1200", "tokens_2000", "tokens_3000", "tokens_8500", "tokens_14000", "tokens_20000"
                    ),
                    foundCount = inAppDetails.size
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "Product details query skipped: ${e.message}")
        }
    }

    /**
     * Launches the Google Play billing flow for a product.
     * In DEBUG builds when Google Play is unavailable, falls back to sandbox execution for QA testing.
     * In RELEASE builds, strictly enforces Google Play Billing and never grants free entitlements.
     */
    fun launchBillingFlow(
        activity: Activity,
        productId: String,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        val isSubProduct = productId.startsWith("plan_")
        if (!_isServiceConnected.value || !_isBillingAvailableOnDevice.value) {
            if (!com.example.BuildConfig.DEBUG) {
                val msg = "Google Play Billing is currently unavailable on this device. Please ensure Play Store is signed in and retry."
                Log.w(TAG, "Release build blocked sandbox fallback for $productId: $msg")
                onComplete?.invoke(false, msg)
                return
            }
            Log.i(TAG, "Play Store billing not connected on device. Executing DEBUG sandbox purchase for $productId.")
            if (isSubProduct) {
                BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                    productId = productId,
                    stage = "LAUNCH_SANDBOX_FALLBACK",
                    responseCode = BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
                    debugMessage = "Play Store billing service disconnected or unavailable on device"
                )
            } else {
                BillingDiagnosticsLogger.logTokenPurchaseEvent(
                    productId = productId,
                    stage = "LAUNCH_SANDBOX_FALLBACK",
                    responseCode = BillingClient.BillingResponseCode.BILLING_UNAVAILABLE,
                    debugMessage = "Play Store billing service disconnected or unavailable on device"
                )
            }
            executeSandboxPurchase(productId, onComplete)
            return
        }

        val productDetails = _availableProducts.value.find { it.productId == productId }
        if (productDetails == null) {
            if (!com.example.BuildConfig.DEBUG) {
                val msg = "Product '$productId' could not be verified with Google Play Store yet. Please retry in a moment."
                Log.w(TAG, "Release build blocked SKU-missing sandbox fallback for $productId.")
                onComplete?.invoke(false, msg)
                return
            }
            Log.i(TAG, "Product $productId not cached from Play Store. Executing DEBUG sandbox purchase.")
            if (isSubProduct) {
                BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                    productId = productId,
                    stage = "SKU_NOT_FOUND_FALLBACK",
                    responseCode = BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
                    debugMessage = "ProductDetails not cached from Play Store; using sandbox"
                )
            } else {
                BillingDiagnosticsLogger.logTokenPurchaseEvent(
                    productId = productId,
                    stage = "SKU_NOT_FOUND_FALLBACK",
                    responseCode = BillingClient.BillingResponseCode.ITEM_UNAVAILABLE,
                    debugMessage = "ProductDetails not cached from Play Store; using sandbox"
                )
            }
            executeSandboxPurchase(productId, onComplete)
            return
        }

        val productDetailsParamsList = if (productDetails.productType == BillingClient.ProductType.SUBS) {
            val offerToken = productDetails.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: ""
            listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(productDetails)
                    .setOfferToken(offerToken)
                    .build()
            )
        } else {
            listOf(
                BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(productDetails)
                    .build()
            )
        }

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        val response = billingClient.launchBillingFlow(activity, billingFlowParams)
        if (isSubProduct) {
            BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                productId = productId,
                stage = "LAUNCH_BILLING_FLOW",
                responseCode = response.responseCode,
                debugMessage = response.debugMessage
            )
        } else {
            BillingDiagnosticsLogger.logTokenPurchaseEvent(
                productId = productId,
                stage = "LAUNCH_BILLING_FLOW",
                responseCode = response.responseCode,
                debugMessage = response.debugMessage
            )
        }
        if (response.responseCode != BillingClient.BillingResponseCode.OK) {
            if (!com.example.BuildConfig.DEBUG) {
                val msg = "Google Play purchase did not start (code ${response.responseCode}). No charge was made."
                Log.w(TAG, "Release billing launch error ${response.responseCode}: ${response.debugMessage}")
                onComplete?.invoke(false, msg)
                return
            }
            Log.w(TAG, "Billing launch error code ${response.responseCode}: ${response.debugMessage}. Falling back to DEBUG sandbox.")
            executeSandboxPurchase(productId, onComplete)
        }
    }

    private fun executeSandboxPurchase(
        productId: String,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        if (!com.example.BuildConfig.DEBUG) {
            onComplete?.invoke(false, "Sandbox billing is disabled in production release builds.")
            return
        }
        when (productId) {
            "plan_pro_9_99" -> {
                allowanceManager?.selectSubscriptionPlan(SubscriptionPlan.PRO_9_99)
                val msg = "Pro Plus ($9.99/mo) activated."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "SUBSCRIPTION", true, msg)
                onComplete?.invoke(true, msg)
            }
            "plan_creator_pro_49_99" -> {
                allowanceManager?.selectSubscriptionPlan(SubscriptionPlan.CREATOR_PRO_49_99)
                val msg = "Creator Pro ($49.99/mo) activated."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "SUBSCRIPTION", true, msg)
                onComplete?.invoke(true, msg)
            }
            "plan_enterprise_199_99" -> {
                allowanceManager?.selectSubscriptionPlan(SubscriptionPlan.ENTERPRISE_199_99)
                val msg = "Enterprise Sovereign ($199.99/mo) activated."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "SUBSCRIPTION", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_50" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_50)
                val msg = "+50 Spark tokens credited."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_100" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_100)
                val msg = "+100 Spark tokens credited ($5)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_200" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_200)
                val msg = "+200 Spark tokens credited."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_450" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_450)
                val msg = "+450 Spark tokens credited ($20)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_1000" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_1000)
                val msg = "+1,000 Spark tokens credited."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_1200" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_1200)
                val msg = "+1,200 Spark tokens credited ($50)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_2000" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_2000)
                val msg = "+2,000 Spark tokens credited ($75)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_3000" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_3000)
                val msg = "+3,000 Spark tokens credited ($100)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_8500" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_8500)
                val msg = "+8,500 Spark tokens credited ($250)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_14000" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_14000)
                val msg = "+14,000 Spark tokens credited ($375)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            "tokens_20000" -> {
                allowanceManager?.purchaseTokenPackage(TokenPackage.SPARKS_20000)
                val msg = "+20,000 Spark tokens credited ($500)."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "TOKEN_PACK", true, msg)
                onComplete?.invoke(true, msg)
            }
            else -> {
                val msg = "Product $productId not recognized."
                BillingDiagnosticsLogger.logSandboxFallback(productId, "UNKNOWN_SKU", false, msg)
                onComplete?.invoke(false, msg)
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        val firstSku = purchases?.firstOrNull()?.products?.firstOrNull() ?: "UNKNOWN"
        val isSub = firstSku.startsWith("plan_")
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            for (purchase in purchases) {
                val sku = purchase.products.firstOrNull() ?: "UNKNOWN"
                if (sku.startsWith("plan_")) {
                    BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                        productId = sku,
                        stage = "ON_PURCHASES_UPDATED_OK",
                        responseCode = billingResult.responseCode,
                        debugMessage = "orderId=${purchase.orderId}"
                    )
                } else {
                    BillingDiagnosticsLogger.logTokenPurchaseEvent(
                        productId = sku,
                        stage = "ON_PURCHASES_UPDATED_OK",
                        responseCode = billingResult.responseCode,
                        debugMessage = "orderId=${purchase.orderId}"
                    )
                }
                handlePurchase(purchase)
            }
        } else if (billingResult.responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            Log.d(TAG, "User canceled purchase.")
            if (isSub) {
                BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                    productId = firstSku,
                    stage = "USER_CANCELED",
                    responseCode = billingResult.responseCode,
                    debugMessage = billingResult.debugMessage
                )
            } else {
                BillingDiagnosticsLogger.logTokenPurchaseEvent(
                    productId = firstSku,
                    stage = "USER_CANCELED",
                    responseCode = billingResult.responseCode,
                    debugMessage = billingResult.debugMessage
                )
            }
        } else {
            Log.w(TAG, "Purchase update warning: ${billingResult.debugMessage}")
            if (isSub) {
                BillingDiagnosticsLogger.logSubscriptionActivationEvent(
                    productId = firstSku,
                    stage = "PURCHASE_ERROR",
                    responseCode = billingResult.responseCode,
                    debugMessage = billingResult.debugMessage
                )
            } else {
                BillingDiagnosticsLogger.logTokenPurchaseEvent(
                    productId = firstSku,
                    stage = "PURCHASE_ERROR",
                    responseCode = billingResult.responseCode,
                    debugMessage = billingResult.debugMessage
                )
            }
        }
    }

    private fun fulfillVerifiedPurchase(productId: String, orderId: String? = null) {
        val tokenPack = TokenPackage.fromId(productId)
        if (tokenPack != null) {
            allowanceManager?.purchaseTokenPackage(
                tokenPackage = tokenPack,
                firestoreSynced = false,
                externalTransactionId = orderId
            )
            return
        }
        val plan = SubscriptionPlan.fromId(productId)
        if (plan.isPaidSubscription) {
            allowanceManager?.selectSubscriptionPlan(plan)
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            val isSub = purchase.products.any { it.startsWith("plan_") }
            val prodId = purchase.products.firstOrNull() ?: "UNKNOWN"
            if (isSub) {
                if (!purchase.isAcknowledged) {
                    val acknowledgePurchaseParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(acknowledgePurchaseParams) { billingResult ->
                        BillingDiagnosticsLogger.logAcknowledgeOrConsume(
                            productId = prodId,
                            isSubscription = true,
                            billingResult = billingResult,
                            orderId = purchase.orderId
                        )
                        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                            Log.i(TAG, "Subscription purchase acknowledged: ${purchase.orderId}")
                            if (prodId != "UNKNOWN") fulfillVerifiedPurchase(prodId, purchase.orderId)
                        }
                    }
                } else {
                    if (prodId != "UNKNOWN") fulfillVerifiedPurchase(prodId, purchase.orderId)
                }
            } else {
                consumePurchase(purchase.purchaseToken, prodId, purchase.orderId) { success ->
                    if (success && prodId != "UNKNOWN") {
                        fulfillVerifiedPurchase(prodId, purchase.orderId)
                    }
                }
            }
        }
    }

    /**
     * Consumes a one-time purchase (tokens) so it can be bought again.
     */
    fun consumePurchase(
        purchaseToken: String,
        productId: String = "INAPP_TOKEN",
        orderId: String? = null,
        onComplete: (Boolean) -> Unit
    ) {
        val params = ConsumeParams.newBuilder()
            .setPurchaseToken(purchaseToken)
            .build()
        billingClient.consumeAsync(params) { billingResult, _ ->
            BillingDiagnosticsLogger.logAcknowledgeOrConsume(
                productId = productId,
                isSubscription = false,
                billingResult = billingResult,
                orderId = orderId
            )
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                Log.d(TAG, "Purchase consumed successfully")
                onComplete(true)
            } else {
                Log.w(TAG, "Consume notice: ${billingResult.debugMessage}")
                onComplete(false)
            }
        }
    }

    fun queryPurchases() {
        if (!billingClient.isReady) return

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
        ) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                for (purchase in purchases) {
                    handlePurchase(purchase)
                }
            }
        }

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                for (purchase in purchases) {
                    handlePurchase(purchase)
                }
            }
        }
    }
}
