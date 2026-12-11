package com.example.ai

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.initialize

private const val TAG = "AppCheckInit"

// App Check contract keys defined by the Firebase SDK and runtime harness
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

private fun resolveStringRes(context: Context, name: String): String {
    val resId = context.resources.getIdentifier(name, "string", context.packageName)
    return if (resId != 0) runCatching { context.getString(resId) }.getOrDefault("") else ""
}

@SuppressLint("ApplySharedPref")
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        // 1. Ensure Firebase is initialized once with validated FirebaseOptions before installing App Check
        if (FirebaseApp.getApps(context).isEmpty()) {
            val resourceOptions = runCatching { FirebaseOptions.fromResource(context) }.getOrNull()
            val validatedOptions = resourceOptions?.takeIf {
                it.apiKey.isNotBlank() && it.applicationId.isNotBlank() && !it.projectId.isNullOrBlank()
            } ?: run {
                val apiKey = resolveStringRes(context, "google_api_key")
                val appId = resolveStringRes(context, "google_app_id")
                val projectId = resolveStringRes(context, "project_id")
                val storageBucket = resolveStringRes(context, "google_storage_bucket")
                val gcmSenderId = resolveStringRes(context, "gcm_defaultSenderId")
                if (apiKey.isNotBlank() && appId.isNotBlank() && projectId.isNotBlank()) {
                    FirebaseOptions.Builder()
                        .setApiKey(apiKey)
                        .setApplicationId(appId)
                        .setProjectId(projectId)
                        .apply {
                            if (storageBucket.isNotBlank()) setStorageBucket(storageBucket)
                            if (gcmSenderId.isNotBlank()) setGcmSenderId(gcmSenderId)
                        }
                        .build()
                } else {
                    null
                }
            }

            if (validatedOptions != null) {
                FirebaseApp.initializeApp(context, validatedOptions)
                Log.d(TAG, "FirebaseApp initialized with validated options (projectId=${validatedOptions.projectId}).")
            } else {
                try {
                    Firebase.initialize(context)
                    Log.d(TAG, "Firebase.initialize completed successfully.")
                } catch (e: Exception) {
                    Log.w(TAG, "Firebase.initialize notice: ${e.message}")
                    runCatching { FirebaseApp.initializeApp(context) }
                }
            }
        }

        if (BuildConfig.DEBUG) {
            // 2. Debug build: use DebugAppCheckProviderFactory only
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // CRITICAL: MUST use commit() instead of apply() so the secret is written
                // synchronously before DebugAppCheckProviderFactory reads it.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra; using DebugAppCheckProviderFactory.")
            }

            Firebase.appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed for debug build.")
        } else {
            // 3. Play release build: strictly use PlayIntegrityAppCheckProviderFactory
            Firebase.appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed for Play release build.")
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
