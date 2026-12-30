package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AlertType
import com.example.model.ClaimStatus
import com.example.model.ItemCategory
import com.example.model.UrgencyLevel

@Entity(tableName = "lost_items")
data class LostItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String? = null,
    val ownerId: String? = null,
    val photoPath: String? = null,
    val name: String,
    val category: String,
    val primaryColor: String,
    val shapeSize: String,
    val identifiableTrait: String,
    // Kept private — NEVER displayed publicly on feed cards or blind claim modals
    val hiddenVerificationDetail: String,
    val urgency: String,
    val isCampusWide: Boolean,
    val campusZone: String?,
    val exactSubLocation: String? = null,
    val radiusMeters: Int?,
    val postedAtMillis: Long,
    val reporterName: String,
    val reporterVerified: Boolean = true,
    val claimStatus: String = ClaimStatus.OPEN.name,
    val activeClaimNote: String? = null,
    val activeClaimHandoff: String? = null,
    val activeClaimAtMillis: Long? = null,
) {
    val categoryEnum: ItemCategory
        get() = runCatching { ItemCategory.valueOf(category) }.getOrDefault(ItemCategory.OTHER)

    val urgencyEnum: UrgencyLevel
        get() = runCatching { UrgencyLevel.valueOf(urgency) }.getOrDefault(UrgencyLevel.STANDARD)

    val claimStatusEnum: ClaimStatus
        get() = runCatching { ClaimStatus.valueOf(claimStatus) }.getOrDefault(ClaimStatus.OPEN)
}

@Entity(tableName = "campus_alerts")
data class CampusAlertEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val relatedItemId: Long?,
    val title: String,
    val body: String,
    val scopeLabel: String,
    val type: String,
    val isHighPriority: Boolean,
    val createdAtMillis: Long,
    val isRead: Boolean = false,
) {
    val typeEnum: AlertType
        get() = runCatching { AlertType.valueOf(type) }.getOrDefault(AlertType.DISPATCHED)
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val dobIso: String? = null,
    val email: String,
    val phone: String = "",
    val institution: String,
    val role: String = "Student",
    val avatarUrl: String? = null,
    val localAvatarPath: String? = null,
    val avatarSizeKb: Int? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "resolved_logs")
data class ResolvedLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val remoteId: String? = null,
    val originalItemId: String? = null,
    val itemName: String,
    val category: String,
    val campusZone: String? = null,
    val ownerId: String? = null,
    val ownerName: String? = null,
    val finderId: String? = null,
    val finderName: String? = null,
    val resolvedAtMillis: Long = System.currentTimeMillis(),
) {
    val categoryEnum: ItemCategory
        get() = runCatching { ItemCategory.valueOf(category) }.getOrDefault(ItemCategory.OTHER)
}
