package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.data.local.Creation
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Repository facilitating Cloud Firestore synchronization of Creation metadata.
 * Uses provisioned database ID from R.string.firestore_database_id.
 */
class FirestoreCreationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // Secondary constructor that resolves the custom database ID from string resources
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth
    )

    fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be authenticated before performing Cloud Firestore operations.")
    }

    /**
     * Real-time observation of user creations via first-party Query.snapshots() Flow.
     */
    fun observeUserCreations(userId: String): Flow<List<FirestoreCreation>> {
        val path = "users/$userId/creations"
        return db.collection("users").document(userId).collection("creations")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreCreation::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.LIST, path)
                throw error
            }
    }

    /**
     * Fetches all cloud creation records for the specified user.
     */
    suspend fun getUserCreations(userId: String): Result<List<FirestoreCreation>> {
        val path = "users/$userId/creations"
        return try {
            val querySnapshot = db.collection("users").document(userId).collection("creations")
                .get()
                .await()
            val list = querySnapshot.toObjects(
                FirestoreCreation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    /**
     * Gets a single creation by ID.
     */
    suspend fun getCreation(userId: String, creationId: String): Result<FirestoreCreation?> {
        val path = "users/$userId/creations/$creationId"
        return try {
            val doc = db.collection("users").document(userId)
                .collection("creations").document(creationId)
                .get()
                .await()
            val item = doc.toObject(
                FirestoreCreation::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(item)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Saves creation metadata to Cloud Firestore.
     * Generates a new document ID if not provided.
     */
    suspend fun saveCreation(userId: String, creation: FirestoreCreation): Result<String> {
        val collectionRef = db.collection("users").document(userId).collection("creations")
        val docRef = if (creation.id.isNotBlank()) {
            collectionRef.document(creation.id)
        } else {
            collectionRef.document()
        }

        // Write payload using server timestamps and avoiding redundant "id" key
        val payload = mutableMapOf<String, Any>(
            "userId" to userId,
            "title" to creation.title,
            "type" to creation.type,
            "prompt" to creation.prompt,
            "timestamp" to creation.timestamp,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (creation.localFilePath.isNotBlank()) payload["localFilePath"] = creation.localFilePath
        if (creation.parameters.isNotBlank()) payload["parameters"] = creation.parameters
        if (creation.previewColorHex.isNotBlank()) payload["previewColorHex"] = creation.previewColorHex
        payload["isFavorite"] = creation.isFavorite

        return try {
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Updates an existing creation's mutable fields.
     */
    suspend fun updateCreation(userId: String, creation: FirestoreCreation): Result<Unit> {
        require(creation.id.isNotBlank()) { "Creation ID must not be blank for update" }
        val docRef = db.collection("users").document(userId)
            .collection("creations").document(creation.id)

        val updates = mutableMapOf<String, Any>(
            "title" to creation.title,
            "prompt" to creation.prompt,
            "isFavorite" to creation.isFavorite,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (creation.localFilePath.isNotBlank()) updates["localFilePath"] = creation.localFilePath
        if (creation.parameters.isNotBlank()) updates["parameters"] = creation.parameters
        if (creation.previewColorHex.isNotBlank()) updates["previewColorHex"] = creation.previewColorHex

        return try {
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Deletes a creation document from Cloud Firestore.
     */
    suspend fun deleteCreation(userId: String, creationId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
            .collection("creations").document(creationId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Synchronizes a local Room Creation record to Cloud Firestore.
     */
    suspend fun syncLocalCreation(userId: String, localCreation: Creation): Result<String> {
        val firestoreModel = FirestoreCreation.fromRoomCreation(localCreation, userId)
        return saveCreation(userId, firestoreModel)
    }
}
