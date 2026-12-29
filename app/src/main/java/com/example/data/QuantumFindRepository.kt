package com.example.data

import com.example.model.AlertType
import com.example.model.ClaimStatus
import com.example.model.ItemCategory
import com.example.model.UrgencyLevel
import com.example.model.determineUrgency
import com.example.model.formatAlertScope
import kotlinx.coroutines.flow.Flow

class QuantumFindRepository(private val dao: QuantumFindDao) {
    val lostItems: Flow<List<LostItemEntity>> = dao.observeLostItems()
    val alerts: Flow<List<CampusAlertEntity>> = dao.observeAlerts()

    suspend fun submitLostItem(
        name: String,
        category: ItemCategory,
        primaryColor: String,
        shapeSize: String,
        identifiableTrait: String,
        hiddenVerificationDetail: String,
        isCampusWide: Boolean,
        campusZone: String?,
        radiusMeters: Int?,
    ): Long {
        val now = System.currentTimeMillis()
        val urgency = determineUrgency(category, name)
        val scopeLabel = formatAlertScope(isCampusWide, campusZone, radiusMeters)

        val itemId = dao.insertLostItem(
            LostItemEntity(
                name = name.trim(),
                category = category.name,
                primaryColor = primaryColor.trim(),
                shapeSize = shapeSize.trim(),
                identifiableTrait = identifiableTrait.trim(),
                hiddenVerificationDetail = hiddenVerificationDetail.trim(),
                urgency = urgency.name,
                isCampusWide = isCampusWide,
                campusZone = if (isCampusWide) null else campusZone,
                radiusMeters = if (isCampusWide) null else radiusMeters,
                postedAtMillis = now,
                reporterName = "Atharv",
                reporterVerified = true,
                claimStatus = ClaimStatus.OPEN.name,
            )
        )

        dao.insertAlert(
            CampusAlertEntity(
                relatedItemId = itemId,
                title = if (isCampusWide) {
                    "Campus-Wide Alert Dispatched"
                } else {
                    "Alert Dispatched: ${campusZone ?: "SWVSM"}"
                },
                body = "${name.trim()} (${urgency.label.lowercase().replaceFirstChar { it.uppercase() }}) broadcasted to verified SWVSM members.",
                scopeLabel = scopeLabel,
                type = if (isCampusWide) AlertType.CAMPUS_BROADCAST.name else AlertType.DISPATCHED.name,
                isHighPriority = urgency == UrgencyLevel.HIGH,
                createdAtMillis = now,
                isRead = false,
            )
        )
        return itemId
    }

    suspend fun submitBlindClaim(
        item: LostItemEntity,
        finderNote: String,
        handoffSpot: String,
    ) {
        val now = System.currentTimeMillis()
        dao.updateItemClaim(
            itemId = item.id,
            claimStatus = ClaimStatus.PENDING_REVIEW.name,
            claimNote = finderNote.trim(),
            handoffSpot = handoffSpot,
            claimedAtMillis = now,
        )
        dao.insertAlert(
            CampusAlertEntity(
                relatedItemId = item.id,
                title = "Pending Owner Review: ${item.name}",
                body = "Your blind match note was submitted privately. Suggested handoff: $handoffSpot.",
                scopeLabel = formatAlertScope(item.isCampusWide, item.campusZone, item.radiusMeters),
                type = AlertType.CLAIM_SUBMITTED.name,
                isHighPriority = item.urgencyEnum == UrgencyLevel.HIGH,
                createdAtMillis = now,
                isRead = false,
            )
        )
    }

    suspend fun markAllAlertsRead() = dao.markAllAlertsRead()
    suspend fun markAlertRead(alertId: Long) = dao.markAlertRead(alertId)
}
