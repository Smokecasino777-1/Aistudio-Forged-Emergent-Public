package com.example.analytics

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Lightweight local analytics tracker monitoring key user interactions (generation starts,
 * library views, subscription visits, creation details, and admin access) without triggering
 * Google Measurement or Firebase Installations network startup errors.
 */
object AnalyticsTracker {
    private const val TAG = "AnalyticsTracker"
    private const val PREFS_NAME = "aiforge_local_analytics"
    private const val MAX_RECENT_EVENTS = 100

    private var prefs: SharedPreferences? = null
    private val recentEvents = CopyOnWriteArrayList<String>()

    fun init(context: Context) {
        if (prefs == null) {
            runCatching {
                prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            }.onFailure { e ->
                Log.w(TAG, "AnalyticsTracker init notice: ${e.message}")
            }
        }
    }

    fun logEvent(eventName: String, params: Bundle? = null) {
        runCatching {
            val entry = "${System.currentTimeMillis()}:$eventName"
            recentEvents.add(entry)
            while (recentEvents.size > MAX_RECENT_EVENTS) {
                recentEvents.removeAt(0)
            }
            prefs?.let { store ->
                val countKey = "count_$eventName"
                store.edit().putInt(countKey, store.getInt(countKey, 0) + 1).apply()
            }
            Log.d(TAG, "Event: $eventName, params=$params")
        }.onFailure { e ->
            Log.w(TAG, "Failed to log event $eventName: ${e.message}")
        }
    }

    fun logGenerationStart(modeLabel: String, promptLength: Int) {
        val bundle = Bundle().apply {
            putString("generation_mode", modeLabel)
            putInt("prompt_length", promptLength)
            putLong("timestamp", System.currentTimeMillis())
        }
        logEvent("ai_generation_start", bundle)
    }

    fun logLibraryView(itemCount: Int, filterType: String?) {
        val bundle = Bundle().apply {
            putInt("library_item_count", itemCount)
            putString("filter_type", filterType ?: "ALL")
            putLong("timestamp", System.currentTimeMillis())
        }
        logEvent("library_screen_view", bundle)
    }

    fun logSubscriptionPageView(tierId: String?) {
        val bundle = Bundle().apply {
            putString("tier_id", tierId ?: "overview")
            putLong("timestamp", System.currentTimeMillis())
        }
        logEvent("subscription_page_visit", bundle)
    }

    fun logCreationDetailView(creationType: String, creationId: Long) {
        val bundle = Bundle().apply {
            putString("creation_type", creationType)
            putLong("creation_id", creationId)
            putLong("timestamp", System.currentTimeMillis())
        }
        logEvent("creation_detail_view", bundle)
    }

    fun logAdminDashboardAccess(userEmail: String) {
        val bundle = Bundle().apply {
            putString("admin_email", userEmail)
            putLong("timestamp", System.currentTimeMillis())
        }
        logEvent("admin_dashboard_access", bundle)
    }

    fun logLegalAgreementAccepted(userId: String) {
        val bundle = Bundle().apply {
            putString("user_id", userId)
            putLong("timestamp", System.currentTimeMillis())
        }
        logEvent("legal_agreement_accepted", bundle)
    }
}
