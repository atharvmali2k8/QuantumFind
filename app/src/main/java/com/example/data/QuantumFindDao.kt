package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuantumFindDao {
    @Query("SELECT * FROM lost_items ORDER BY postedAtMillis DESC, id DESC")
    fun observeLostItems(): Flow<List<LostItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLostItem(item: LostItemEntity): Long

    @Query(
        """
        UPDATE lost_items
        SET claimStatus = :claimStatus,
            activeClaimNote = :claimNote,
            activeClaimHandoff = :handoffSpot,
            activeClaimAtMillis = :claimedAtMillis
        WHERE id = :itemId
        """
    )
    suspend fun updateItemClaim(
        itemId: Long,
        claimStatus: String,
        claimNote: String,
        handoffSpot: String,
        claimedAtMillis: Long,
    )

    @Query("SELECT * FROM campus_alerts ORDER BY createdAtMillis DESC, id DESC")
    fun observeAlerts(): Flow<List<CampusAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlert(alert: CampusAlertEntity): Long

    @Query("UPDATE campus_alerts SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllAlertsRead()

    @Query("UPDATE campus_alerts SET isRead = 1 WHERE id = :alertId")
    suspend fun markAlertRead(alertId: Long)
}
