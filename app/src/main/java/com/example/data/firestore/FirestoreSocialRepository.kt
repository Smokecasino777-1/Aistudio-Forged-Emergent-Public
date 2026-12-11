package com.example.data.firestore

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing social features.")
    }

    /**
     * Real-time observation of public community creations for Social Hub & Marketplace.
     */
    fun observePublicCreations(): Flow<List<FirestorePublicCreation>> {
        val path = "public_creations"
        return db.collection("public_creations")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestorePublicCreation::class.java,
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
     * Publishes a new creation to the public community feed and marketplace.
     */
    suspend fun publishPublicCreation(
        title: String,
        type: String,
        priceUsd: Double,
        priceLabel: String,
        description: String,
        promptUsed: String,
        isForSale: Boolean,
        authorName: String = "Creator",
        authorHandle: String = "@creator",
        accentColorHex: String = "#00F0FF"
    ): Result<String> {
        val uid = requireUserId()
        val docRef = db.collection("public_creations").document()

        val payload = mutableMapOf<String, Any>(
            "authorUid" to uid,
            "authorName" to authorName,
            "authorHandle" to authorHandle,
            "title" to title,
            "type" to type,
            "priceUsd" to priceUsd,
            "priceLabel" to priceLabel,
            "description" to description,
            "promptUsed" to promptUsed,
            "likesCount" to 1,
            "likedUserIds" to listOf(uid),
            "commentsCount" to 0,
            "isForSale" to isForSale,
            "accentColorHex" to accentColorHex,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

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
     * Toggles community like for a public creation using FieldValue.arrayUnion / arrayRemove.
     */
    suspend fun toggleLikeCreation(creationId: String, currentIsLiked: Boolean): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("public_creations").document(creationId)

        val updates = if (currentIsLiked) {
            mapOf(
                "likesCount" to FieldValue.increment(-1),
                "likedUserIds" to FieldValue.arrayRemove(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        } else {
            mapOf(
                "likesCount" to FieldValue.increment(1),
                "likedUserIds" to FieldValue.arrayUnion(uid),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }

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
     * Observes real-time comments under a public creation.
     */
    fun observeComments(creationId: String): Flow<List<FirestoreCreationComment>> {
        val path = "public_creations/$creationId/comments"
        return db.collection("public_creations").document(creationId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreCreationComment::class.java,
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
     * Adds a comment to a public creation and increments commentsCount.
     */
    suspend fun addComment(
        creationId: String,
        text: String,
        authorName: String = "User",
        authorHandle: String = "@user"
    ): Result<String> {
        val uid = requireUserId()
        val creationRef = db.collection("public_creations").document(creationId)
        val commentRef = creationRef.collection("comments").document()

        val commentPayload = mapOf(
            "creationId" to creationId,
            "authorUid" to uid,
            "authorName" to authorName,
            "authorHandle" to authorHandle,
            "text" to text,
            "createdAt" to FieldValue.serverTimestamp()
        )

        return try {
            commentRef.set(commentPayload).await()
            creationRef.update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(commentRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    /**
     * Observes real-time creator dashboard stats for the authenticated user.
     */
    fun observeCreatorStats(userId: String): Flow<FirestoreCreatorStats?> {
        val path = "users/$userId/creator_stats/summary"
        return db.collection("users").document(userId)
            .collection("creator_stats").document("summary")
            .snapshots()
            .map { doc ->
                if (doc.exists()) {
                    doc.toObject(
                        FirestoreCreatorStats::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else null
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, OperationType.GET, path)
                throw error
            }
    }

    /**
     * Observes marketplace sales for the creator.
     */
    fun observeMarketplaceSales(userId: String): Flow<List<FirestoreMarketplaceSale>> {
        val path = "users/$userId/marketplace_sales"
        return db.collection("users").document(userId)
            .collection("marketplace_sales")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    FirestoreMarketplaceSale::class.java,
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
     * Records a marketplace sale and credits seller revenue in Firestore.
     */
    suspend fun recordMarketplaceSaleAndCreditSeller(
        sellerUid: String,
        buyerUid: String,
        creationId: String,
        itemTitle: String,
        itemType: String,
        priceUsd: Double,
        priceLabel: String
    ): Result<Unit> {
        val saleRef = db.collection("users").document(sellerUid)
            .collection("marketplace_sales").document()

        val salePayload = mapOf(
            "sellerUid" to sellerUid,
            "buyerUid" to buyerUid,
            "creationId" to creationId,
            "itemTitle" to itemTitle,
            "itemType" to itemType,
            "priceUsd" to priceUsd,
            "priceLabel" to priceLabel,
            "timestamp" to System.currentTimeMillis(),
            "createdAt" to FieldValue.serverTimestamp()
        )

        val statsRef = db.collection("users").document(sellerUid)
            .collection("creator_stats").document("summary")

        val statsUpdate = mapOf(
            "userId" to sellerUid,
            "totalRevenueUsd" to FieldValue.increment(priceUsd),
            "totalSalesCount" to FieldValue.increment(1),
            "totalViewsCount" to FieldValue.increment(10),
            "totalLikesCount" to FieldValue.increment(1),
            "creatorLevel" to 3,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            saleRef.set(salePayload).await()
            statsRef.set(statsUpdate, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, saleRef.path)
            Result.failure(e)
        }
    }
}
