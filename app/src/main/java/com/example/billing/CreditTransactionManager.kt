package com.example.billing

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.compose.ui.graphics.Color
import com.example.MainActivity
import com.example.R
import com.example.data.AllowanceManager
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonRed
import com.example.ui.theme.NeonViolet
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class TransactionCategory(
    val displayName: String,
    val iconTag: String,
    val isCreditDeduction: Boolean
) {
    VIDEO("Video Generation", "VIDEO", true),
    IMAGE("AI Image & Wallpaper", "IMAGE", true),
    CHAT("Chat & AI Assistant", "CHAT", true),
    CAD_3D("3D CAD & STL Mesh", "CAD_3D", true),
    MUSIC("Music Flow Composition", "MUSIC", true),
    TOP_UP("Spark Token Top-Up", "TOP_UP", false),
    PLAN_RENEWAL("Monthly Plan Reset", "PLAN_RENEWAL", false)
}

data class CreditTransaction(
    val id: String,
    val timestamp: Long,
    val amount: Int, // Negative for deduction (-10), positive for top-up (+200)
    val category: TransactionCategory,
    val description: String,
    val resultingBalance: Int,
    val isSyncedToCloud: Boolean = false
)

/**
 * Manages Credit Transactions Ledger, Low-Balance System Alerts (< 50 Credits),
 * and Cloud Firestore sync for transaction history.
 */
class CreditTransactionManager(private val context: Context) {

    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("aiforge_credit_transactions_prefs", Context.MODE_PRIVATE)

    private val _transactions = MutableStateFlow<List<CreditTransaction>>(loadLocalTransactions())
    val transactions: StateFlow<List<CreditTransaction>> = _transactions.asStateFlow()

    private val _lowBalanceToastEvents = MutableSharedFlow<String>(replay = 0)
    val lowBalanceToastEvents: SharedFlow<String> = _lowBalanceToastEvents

    private var lastLowBalanceAlertTime: Long = 0L

    companion object {
        private const val TAG = "CreditTxManager"
        const val LOW_BALANCE_THRESHOLD = 50
        private const val CHANNEL_ID = "aiforge_low_balance_channel"
        private const val NOTIFICATION_ID = 9482

        @Volatile
        private var instance: CreditTransactionManager? = null

        fun getInstance(context: Context): CreditTransactionManager {
            return instance ?: synchronized(this) {
                instance ?: CreditTransactionManager(context.applicationContext).also { instance = it }
            }
        }
    }

    init {
        createNotificationChannel()
        syncWithFirestore()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Forge Credit Alerts"
            val descriptionText = "Notifications for low credit balance alerts (<50 credits)"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Checks if the user's remaining balance has fallen below 50 credits,
     * triggering both a local system notification and an in-app Toast event.
     */
    fun checkAndTriggerLowBalanceAlert(currentBalance: Int, isUnlimitedAdmin: Boolean = false) {
        if (isUnlimitedAdmin) return

        if (currentBalance < LOW_BALANCE_THRESHOLD) {
            val now = System.currentTimeMillis()
            // Throttle notification to once per 10 minutes to avoid spamming
            if (now - lastLowBalanceAlertTime > 10 * 60 * 1000L) {
                lastLowBalanceAlertTime = now
                val alertMsg = "Low Balance Warning: You have $currentBalance Forge Credits remaining (<$LOW_BALANCE_THRESHOLD threshold). Top up to continue generating media."
                
                // 1. Send in-app SharedFlow toast event
                scope.launch {
                    _lowBalanceToastEvents.emit(alertMsg)
                }

                // 2. Post Android system notification
                sendLowBalanceNotification(currentBalance)
            }
        }
    }

    private fun sendLowBalanceNotification(remainingCredits: Int) {
        try {
            val intent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                appContext, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("🪙 Low Forge Credit Balance ($remainingCredits Left)")
                .setContentText("Your balance is below 50 credits. Tap to top up Spark tokens and keep creating.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)

            val notificationManager =
                appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(NOTIFICATION_ID, builder.build())
        } catch (e: Exception) {
            Log.w(TAG, "Notification post skipped: ${e.message}")
        }
    }

    /**
     * Records a new transaction (credit deduction or top-up addition).
     */
    fun recordTransaction(
        amount: Int,
        category: TransactionCategory,
        description: String,
        resultingBalance: Int,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        val tx = CreditTransaction(
            id = "TX-${timestampMs.toString().takeLast(7)}-${(100..999).random()}",
            timestamp = timestampMs,
            amount = amount,
            category = category,
            description = description,
            resultingBalance = resultingBalance,
            isSyncedToCloud = false
        )

        val currentList = _transactions.value.toMutableList()
        currentList.add(0, tx)
        val trimmed = currentList.take(500)
        _transactions.value = trimmed
        saveLocalTransactions(trimmed)

        // Check for low balance alert
        checkAndTriggerLowBalanceAlert(resultingBalance)

        // Sync transaction to Firestore
        persistTransactionToFirestore(tx)
    }

    /**
     * Aggregates real credit consumption per UTC calendar day over the last 30 days
     * for the Vico daily credit consumption bar chart in the billing modal.
     */
    fun getLast30DaysCreditConsumption(
        referenceTimestampMs: Long = System.currentTimeMillis()
    ): DailyCreditConsumption30DaySummary {
        return build30DayCreditConsumptionSummary(_transactions.value, referenceTimestampMs)
    }

    private fun loadLocalTransactions(): List<CreditTransaction> {
        return runCatching {
            val raw = prefs.getString("local_tx_ledger", "[]") ?: "[]"
            val array = JSONArray(raw)
            val list = mutableListOf<CreditTransaction>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catStr = obj.optString("category", "CHAT")
                val category = runCatching { TransactionCategory.valueOf(catStr) }.getOrDefault(TransactionCategory.CHAT)
                list.add(
                    CreditTransaction(
                        id = obj.optString("id", "TX-${i}"),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        amount = obj.optInt("amount", -1),
                        category = category,
                        description = obj.optString("description", "AI Action"),
                        resultingBalance = obj.optInt("resultingBalance", 5),
                        isSyncedToCloud = obj.optBoolean("isSyncedToCloud", false)
                    )
                )
            }
            list
        }.getOrElse {
            emptyList()
        }
    }

    fun clearLocalLedger() {
        _transactions.value = emptyList()
        prefs.edit().remove("local_tx_ledger").commit()
    }

    private fun saveLocalTransactions(list: List<CreditTransaction>) {
        runCatching {
            val array = JSONArray()
            list.forEach { tx ->
                val obj = JSONObject().apply {
                    put("id", tx.id)
                    put("timestamp", tx.timestamp)
                    put("amount", tx.amount)
                    put("category", tx.category.name)
                    put("description", tx.description)
                    put("resultingBalance", tx.resultingBalance)
                    put("isSyncedToCloud", tx.isSyncedToCloud)
                }
                array.put(obj)
            }
            prefs.edit().putString("local_tx_ledger", array.toString()).apply()
        }
    }

    private fun persistTransactionToFirestore(tx: CreditTransaction) {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        scope.launch {
            runCatching {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = Firebase.firestore(dbId)
                val data = hashMapOf(
                    "transactionId" to tx.id,
                    "userId" to uid,
                    "amount" to tx.amount,
                    "category" to tx.category.name,
                    "description" to tx.description,
                    "resultingBalance" to tx.resultingBalance,
                    "timestamp" to tx.timestamp,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                db.collection("users")
                    .document(uid)
                    .collection("transactions")
                    .document(tx.id)
                    .set(data)
                    .await()

                // Mark local tx as synced
                val updated = _transactions.value.map {
                    if (it.id == tx.id) it.copy(isSyncedToCloud = true) else it
                }
                _transactions.value = updated
                saveLocalTransactions(updated)
            }
        }
    }

    private fun syncWithFirestore() {
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        scope.launch {
            runCatching {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = Firebase.firestore(dbId)
                val snap = db.collection("users")
                    .document(uid)
                    .collection("transactions")
                    .limit(30)
                    .get()
                    .await()

                val cloudList = snap.documents.mapNotNull { doc ->
                    val id = doc.getString("transactionId") ?: doc.id
                    val amount = (doc.getLong("amount") ?: 0L).toInt()
                    val catStr = doc.getString("category") ?: "CHAT"
                    val category = runCatching { TransactionCategory.valueOf(catStr) }.getOrDefault(TransactionCategory.CHAT)
                    val desc = doc.getString("description") ?: "AI Action"
                    val bal = (doc.getLong("resultingBalance") ?: 0L).toInt()
                    val ts = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    CreditTransaction(
                        id = id,
                        timestamp = ts,
                        amount = amount,
                        category = category,
                        description = desc,
                        resultingBalance = bal,
                        isSyncedToCloud = true
                    )
                }.sortedByDescending { it.timestamp }

                if (cloudList.isNotEmpty()) {
                    _transactions.value = cloudList
                    saveLocalTransactions(cloudList)
                }
            }
        }
    }
}

data class DailyCreditConsumptionPoint(
    val dayIndex: Int, // 1..30 (30 = Today)
    val dateIso: String, // YYYY-MM-DD (UTC)
    val dayLabel: String, // e.g. "Nov 17"
    val creditsUsed: Int,
    val transactionCount: Int
)

data class DailyCreditConsumption30DaySummary(
    val points: List<DailyCreditConsumptionPoint>,
    val totalCredits30Days: Int,
    val averageDailyCredits: Double,
    val peakDayLabel: String,
    val peakCreditsUsed: Int,
    val activeDaysCount: Int
)

fun build30DayCreditConsumptionSummary(
    transactions: List<CreditTransaction>,
    referenceTimestampMs: Long = System.currentTimeMillis()
): DailyCreditConsumption30DaySummary {
    val utcZone = java.util.TimeZone.getTimeZone("UTC")
    val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
        timeZone = utcZone
    }
    val labelFormat = java.text.SimpleDateFormat("MMM d", java.util.Locale.US).apply {
        timeZone = utcZone
    }
    val dayMillis = 24L * 60L * 60L * 1000L

    // Bucket deductions by UTC date string
    val creditsByIso = mutableMapOf<String, Int>()
    val countByIso = mutableMapOf<String, Int>()

    for (tx in transactions) {
        val deduction = when {
            tx.amount < 0 -> kotlin.math.abs(tx.amount)
            tx.category.isCreditDeduction && tx.amount > 0 -> tx.amount
            else -> 0
        }
        if (deduction > 0) {
            val dateKey = isoFormat.format(java.util.Date(tx.timestamp))
            creditsByIso[dateKey] = (creditsByIso[dateKey] ?: 0) + deduction
            countByIso[dateKey] = (countByIso[dateKey] ?: 0) + 1
        }
    }

    val points = (0 until 30).map { index ->
        val daysAgo = 29 - index
        val dayTimestamp = referenceTimestampMs - (daysAgo * dayMillis)
        val dateObj = java.util.Date(dayTimestamp)
        val dateIso = isoFormat.format(dateObj)
        val dayLabel = labelFormat.format(dateObj)
        DailyCreditConsumptionPoint(
            dayIndex = index + 1,
            dateIso = dateIso,
            dayLabel = dayLabel,
            creditsUsed = creditsByIso[dateIso] ?: 0,
            transactionCount = countByIso[dateIso] ?: 0
        )
    }

    val totalCredits = points.sumOf { it.creditsUsed }
    val avgDaily = totalCredits / 30.0
    val peakPoint = points.maxByOrNull { it.creditsUsed } ?: points.last()
    val activeDays = points.count { it.creditsUsed > 0 }

    return DailyCreditConsumption30DaySummary(
        points = points,
        totalCredits30Days = totalCredits,
        averageDailyCredits = avgDaily,
        peakDayLabel = peakPoint.dayLabel,
        peakCreditsUsed = peakPoint.creditsUsed,
        activeDaysCount = activeDays
    )
}

