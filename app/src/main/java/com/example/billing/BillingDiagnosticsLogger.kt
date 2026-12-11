package com.example.billing

import android.util.Log
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Structured Google Play Billing Library event and error code logger.
 * Captures and formats response codes, token purchase attempts, subscription activations,
 * acknowledgement states, and diagnostic failure reasons to assist in debugging payment flows
 * in the Android Logcat console and in-app diagnostic views.
 */
object BillingDiagnosticsLogger {

    private const val TAG = "AiForgeBillingLog"

    enum class BillingEventCategory {
        CONNECTION,
        PRODUCT_QUERY,
        TOKEN_PURCHASE,
        SUBSCRIPTION_ACTIVATION,
        ACKNOWLEDGE_OR_CONSUME,
        SANDBOX_FALLBACK,
        ERROR
    }

    data class BillingLogEntry(
        val id: String = "BLG-${System.currentTimeMillis()}-${(100..999).random()}",
        val timestamp: Long = System.currentTimeMillis(),
        val formattedTime: String = formatTime(timestamp),
        val category: BillingEventCategory,
        val operation: String,
        val productId: String = "N/A",
        val responseCode: Int = BillingResponseCode.OK,
        val responseCodeName: String = mapResponseCodeToName(responseCode),
        val debugMessage: String = "",
        val isError: Boolean = responseCode != BillingResponseCode.OK,
        val remediationHint: String = getRemediationForCode(responseCode)
    )

    private val _logEntries = MutableStateFlow<List<BillingLogEntry>>(emptyList())
    val logEntries: StateFlow<List<BillingLogEntry>> = _logEntries.asStateFlow()

    /**
     * Logs a Google Play Billing connection or setup result.
     */
    fun logConnectionResult(billingResult: BillingResult, detail: String = "") {
        val code = billingResult.responseCode
        val entry = BillingLogEntry(
            category = if (code == BillingResponseCode.OK) BillingEventCategory.CONNECTION else BillingEventCategory.ERROR,
            operation = "BillingClient.startConnection",
            responseCode = code,
            debugMessage = detail.ifBlank { billingResult.debugMessage },
            isError = code != BillingResponseCode.OK && code != BillingResponseCode.BILLING_UNAVAILABLE
        )
        recordAndPrint(entry)
    }

    /**
     * Logs a ProductDetails query event and any associated response code.
     */
    fun logProductQueryResult(
        billingResult: BillingResult,
        queriedProductIds: List<String>,
        foundCount: Int
    ) {
        val code = billingResult.responseCode
        val entry = BillingLogEntry(
            category = BillingEventCategory.PRODUCT_QUERY,
            operation = "queryProductDetailsAsync (found $foundCount/${queriedProductIds.size})",
            productId = queriedProductIds.joinToString(","),
            responseCode = code,
            debugMessage = billingResult.debugMessage.ifBlank { "Queried ${queriedProductIds.size} SKUs; matched $foundCount" },
            isError = code != BillingResponseCode.OK
        )
        recordAndPrint(entry)
    }

    /**
     * Specifically tracks Pay-As-You-Go token pack purchase flows and error codes.
     */
    fun logTokenPurchaseEvent(
        productId: String,
        stage: String,
        responseCode: Int = BillingResponseCode.OK,
        debugMessage: String = ""
    ) {
        val entry = BillingLogEntry(
            category = if (responseCode == BillingResponseCode.OK) BillingEventCategory.TOKEN_PURCHASE else BillingEventCategory.ERROR,
            operation = "TokenPurchase[$stage]",
            productId = productId,
            responseCode = responseCode,
            debugMessage = debugMessage,
            isError = responseCode != BillingResponseCode.OK
        )
        recordAndPrint(entry)
    }

    /**
     * Specifically tracks recurring subscription tier activations and error codes.
     */
    fun logSubscriptionActivationEvent(
        productId: String,
        stage: String,
        responseCode: Int = BillingResponseCode.OK,
        debugMessage: String = ""
    ) {
        val entry = BillingLogEntry(
            category = if (responseCode == BillingResponseCode.OK) BillingEventCategory.SUBSCRIPTION_ACTIVATION else BillingEventCategory.ERROR,
            operation = "SubscriptionActivation[$stage]",
            productId = productId,
            responseCode = responseCode,
            debugMessage = debugMessage,
            isError = responseCode != BillingResponseCode.OK
        )
        recordAndPrint(entry)
    }

    /**
     * Logs purchase consumption (INAPP tokens) or acknowledgement (SUBS plans).
     */
    fun logAcknowledgeOrConsume(
        productId: String,
        isSubscription: Boolean,
        billingResult: BillingResult,
        orderId: String? = null
    ) {
        val code = billingResult.responseCode
        val actionLabel = if (isSubscription) "acknowledgePurchase" else "consumeAsync"
        val entry = BillingLogEntry(
            category = if (code == BillingResponseCode.OK) BillingEventCategory.ACKNOWLEDGE_OR_CONSUME else BillingEventCategory.ERROR,
            operation = "$actionLabel (order=${orderId ?: "N/A"})",
            productId = productId,
            responseCode = code,
            debugMessage = billingResult.debugMessage,
            isError = code != BillingResponseCode.OK
        )
        recordAndPrint(entry)
    }

    /**
     * Logs sandbox fallback execution when Play Store Billing is unavailable on emulator/device.
     */
    fun logSandboxFallback(productId: String, reason: String, success: Boolean, resultMessage: String) {
        val entry = BillingLogEntry(
            category = BillingEventCategory.SANDBOX_FALLBACK,
            operation = "executeSandboxPurchase ($reason)",
            productId = productId,
            responseCode = if (success) BillingResponseCode.OK else BillingResponseCode.ERROR,
            debugMessage = resultMessage,
            isError = !success
        )
        recordAndPrint(entry)
    }

    /**
     * Maps standard Google Play BillingResponseCode integers to human-readable constant names.
     */
    fun mapResponseCodeToName(code: Int): String = when (code) {
        BillingResponseCode.OK -> "OK (0)"
        BillingResponseCode.USER_CANCELED -> "USER_CANCELED (1)"
        BillingResponseCode.SERVICE_UNAVAILABLE -> "SERVICE_UNAVAILABLE (2)"
        BillingResponseCode.BILLING_UNAVAILABLE -> "BILLING_UNAVAILABLE (3)"
        BillingResponseCode.ITEM_UNAVAILABLE -> "ITEM_UNAVAILABLE (4)"
        BillingResponseCode.DEVELOPER_ERROR -> "DEVELOPER_ERROR (5)"
        BillingResponseCode.ERROR -> "ERROR (6)"
        BillingResponseCode.ITEM_ALREADY_OWNED -> "ITEM_ALREADY_OWNED (7)"
        BillingResponseCode.ITEM_NOT_OWNED -> "ITEM_NOT_OWNED (8)"
        BillingResponseCode.NETWORK_ERROR -> "NETWORK_ERROR (12)"
        BillingResponseCode.SERVICE_DISCONNECTED -> "SERVICE_DISCONNECTED (-1)"
        BillingResponseCode.FEATURE_NOT_SUPPORTED -> "FEATURE_NOT_SUPPORTED (-2)"
        else -> "UNKNOWN_CODE ($code)"
    }

    /**
     * Provides actionable console debugging hints for each Google Play Billing error code.
     */
    fun getRemediationForCode(code: Int): String = when (code) {
        BillingResponseCode.OK -> "Transaction succeeded normally."
        BillingResponseCode.USER_CANCELED -> "User dismissed the Google Play purchase sheet. No action required."
        BillingResponseCode.SERVICE_UNAVAILABLE -> "Network connection down or Play Store background service unreachable. Retry with backoff."
        BillingResponseCode.BILLING_UNAVAILABLE -> "Google Play Billing unavailable on this device/emulator or Play account not signed in. Sandbox fallback used."
        BillingResponseCode.ITEM_UNAVAILABLE -> "Product SKU is not active in Google Play Console or not published to the internal testing track."
        BillingResponseCode.DEVELOPER_ERROR -> "Invalid arguments passed to BillingClient, or APK signature/applicationId does not match Play Console release."
        BillingResponseCode.ERROR -> "Fatal error during Google Play API action. Check Play Store account country and payment method."
        BillingResponseCode.ITEM_ALREADY_OWNED -> "Consumable token pack was not consumed previously. Trigger consumeAsync() on existing purchase."
        BillingResponseCode.ITEM_NOT_OWNED -> "Attempted to consume or acknowledge an item the user does not own."
        BillingResponseCode.NETWORK_ERROR -> "Network failure communicating with Google Play servers. Check device Wi-Fi/cellular connectivity."
        BillingResponseCode.SERVICE_DISCONNECTED -> "Play Store service binding dropped. Re-invoke startConnection()."
        BillingResponseCode.FEATURE_NOT_SUPPORTED -> "Requested billing feature (e.g., subscriptions) is not supported by the installed Play Store version."
        else -> "Inspect Play Console Order Management and Logcat tag '$TAG' for full stack context."
    }

    fun clearLogs() {
        _logEntries.value = emptyList()
    }

    private fun recordAndPrint(entry: BillingLogEntry) {
        _logEntries.update { current ->
            (listOf(entry) + current).take(60)
        }

        val consoleLine = buildString {
            append("[${entry.category}] ")
            append("op=${entry.operation} | ")
            append("sku=${entry.productId} | ")
            append("code=${entry.responseCodeName}")
            if (entry.debugMessage.isNotBlank()) {
                append(" | msg=\"${entry.debugMessage}\"")
            }
            if (entry.isError) {
                append(" | hint=\"${entry.remediationHint}\"")
            }
        }

        runCatching {
            if (entry.isError) {
                Log.w(TAG, consoleLine)
            } else {
                Log.i(TAG, consoleLine)
            }
        }
    }

    private fun formatTime(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        return sdf.format(Date(millis))
    }
}
