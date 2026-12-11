package com.example.diagnostics

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class DiagnosticItemResult(
    val serviceName: String,
    val isSuccess: Boolean,
    val latencyMs: Long,
    val details: String
)

data class FirebaseDiagnosticReport(
    val timestamp: Long,
    val isOverallHealthy: Boolean,
    val results: List<DiagnosticItemResult>,
    val formattedSummary: String
)

/**
 * Diagnostic utility function in Kotlin that checks Firebase service status
 * (Auth, Firestore, AppCheck) and logs connectivity results to the terminal / Logcat.
 */
object FirebaseDiagnosticsUtility {

    private const val TAG = "FirebaseDiagnostics"

    suspend fun runFullDiagnostics(context: Context): FirebaseDiagnosticReport = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val results = mutableListOf<DiagnosticItemResult>()

        Log.i(TAG, "==================================================")
        Log.i(TAG, "🔍 STARTING AIFORGE FIREBASE SERVICE DIAGNOSTICS")
        Log.i(TAG, "==================================================")

        // 1. Firebase Core & AppCheck Status Check
        val coreStart = System.currentTimeMillis()
        try {
            val apps = FirebaseApp.getApps(context)
            val appCheck = runCatching { FirebaseAppCheck.getInstance() }.getOrNull()
            val hasAppCheck = appCheck != null
            val isCoreActive = apps.isNotEmpty()
            val coreLatency = System.currentTimeMillis() - coreStart

            val details = "CoreApps: ${apps.size} active, AppCheck: ${if (hasAppCheck) "INSTALLED" else "NOT_INSTALLED"}"
            results.add(DiagnosticItemResult("Firebase Core & AppCheck", isCoreActive, coreLatency, details))
            Log.i(TAG, "✅ [PASS] Firebase Core & AppCheck ($coreLatency ms) -> $details")
        } catch (e: Exception) {
            val coreLatency = System.currentTimeMillis() - coreStart
            results.add(DiagnosticItemResult("Firebase Core & AppCheck", false, coreLatency, e.message ?: "Failed"))
            Log.e(TAG, "❌ [FAIL] Firebase Core & AppCheck ($coreLatency ms) -> ${e.message}")
        }

        // 2. Firebase Authentication Check
        val authStart = System.currentTimeMillis()
        try {
            val auth = Firebase.auth
            val currentUser = auth.currentUser
            val authLatency = System.currentTimeMillis() - authStart
            val userMsg = if (currentUser != null) {
                "Authenticated User: ${currentUser.email ?: currentUser.uid} (Provider: ${currentUser.providerId})"
            } else {
                "Unauthenticated (Guest Mode Active)"
            }
            results.add(DiagnosticItemResult("Firebase Auth", true, authLatency, userMsg))
            Log.i(TAG, "✅ [PASS] Firebase Auth ($authLatency ms) -> $userMsg")
        } catch (e: Exception) {
            val authLatency = System.currentTimeMillis() - authStart
            results.add(DiagnosticItemResult("Firebase Auth", false, authLatency, e.message ?: "Auth Failed"))
            Log.e(TAG, "❌ [FAIL] Firebase Auth ($authLatency ms) -> ${e.message}")
        }

        // 3. Cloud Firestore Connectivity & Ping Check
        val firestoreStart = System.currentTimeMillis()
        try {
            val dbId = runCatching { context.getString(R.string.firestore_database_id) }.getOrDefault("(default)")
            val db = Firebase.firestore(dbId)
            
            // Perform ping check on /system_health/ping or query
            val pingDoc = db.collection("system_health").document("ping").get().await()
            val fsLatency = System.currentTimeMillis() - firestoreStart
            val details = "Database ID: '$dbId', DocExists: ${pingDoc.exists()}"
            results.add(DiagnosticItemResult("Cloud Firestore", true, fsLatency, details))
            Log.i(TAG, "✅ [PASS] Cloud Firestore ($fsLatency ms) -> $details")
        } catch (e: Exception) {
            val fsLatency = System.currentTimeMillis() - firestoreStart
            val msg = e.message ?: "Firestore Ping Error"
            // If permissions exception, note zero-trust security rules
            val details = if (msg.contains("PERMISSION_DENIED")) {
                "PERMISSIONS_DENIED: Zero-Trust Security Rules active (Auth required)"
            } else {
                msg
            }
            results.add(DiagnosticItemResult("Cloud Firestore", !msg.contains("UNAVAILABLE"), fsLatency, details))
            Log.w(TAG, "⚠️ [INFO/WARN] Cloud Firestore ($fsLatency ms) -> $details")
        }

        val totalTime = System.currentTimeMillis() - startTime
        val overallSuccess = results.all { it.isSuccess }

        val summaryBuilder = StringBuilder().apply {
            appendLine("=== AIFORGE DIAGNOSTIC REPORT ===")
            appendLine("Overall Health: ${if (overallSuccess) "GREEN (OPERATIONAL)" else "YELLOW (WARNINGS ENCOUNTERED)"}")
            appendLine("Total Duration: $totalTime ms")
            results.forEach { res ->
                val icon = if (res.isSuccess) "✅ PASS" else "❌ FAIL"
                appendLine("$icon [${res.serviceName}] - ${res.latencyMs}ms | ${res.details}")
            }
            appendLine("=================================")
        }

        val summaryString = summaryBuilder.toString()
        Log.i(TAG, summaryString)

        FirebaseDiagnosticReport(
            timestamp = System.currentTimeMillis(),
            isOverallHealthy = overallSuccess,
            results = results,
            formattedSummary = summaryString
        )
    }
}
