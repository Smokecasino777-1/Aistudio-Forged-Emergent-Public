package com.example.data.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class FirestorePublicCreation(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val title: String = "",
    val type: String = "IMAGE",
    val priceUsd: Double = 0.0,
    val priceLabel: String = "FREE",
    val description: String = "",
    val promptUsed: String = "",
    val likesCount: Int = 0,
    val likedUserIds: List<String> = emptyList(),
    val commentsCount: Int = 0,
    val isForSale: Boolean = false,
    val accentColorHex: String = "#00F0FF",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreCreationComment(
    @DocumentId val commentId: String = "",
    val creationId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreMarketplaceSale(
    @DocumentId val saleId: String = "",
    val sellerUid: String = "",
    val buyerUid: String = "",
    val creationId: String = "",
    val itemTitle: String = "",
    val itemType: String = "",
    val priceUsd: Double = 0.0,
    val priceLabel: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class FirestoreCreatorStats(
    @DocumentId val docId: String = "summary",
    val userId: String = "",
    val totalRevenueUsd: Double = 0.0,
    val totalSalesCount: Int = 0,
    val totalViewsCount: Int = 0,
    val totalLikesCount: Int = 0,
    val creatorLevel: Int = 3,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
