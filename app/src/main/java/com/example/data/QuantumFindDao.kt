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

    @Query("SELECT * FROM lost_items WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findLostItemByRemoteId(remoteId: String): LostItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLostItem(item: LostItemEntity): Long

    @Query("UPDATE lost_items SET remoteId = :remoteId, ownerId = :ownerId, photoPath = :photoPath WHERE id = :localId")
    suspend fun attachRemoteMetadata(
        localId: Long,
        remoteId: String,
        ownerId: String?,
        photoPath: String?,
    )

    @Query("DELETE FROM lost_items WHERE id = :itemId")
    suspend fun deleteLostItemById(itemId: Long)

    @Query("DELETE FROM lost_items WHERE remoteId IS NOT NULL")
    suspend fun deleteSyncedLostItems()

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

    @Query("SELECT * FROM user_profiles ORDER BY updatedAtMillis DESC LIMIT 1")
    fun observeActiveProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM resolved_logs ORDER BY resolvedAtMillis DESC, id DESC")
    fun observeResolvedLogs(): Flow<List<ResolvedLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResolvedLog(log: ResolvedLogEntity): Long

    @Query("DELETE FROM resolved_logs WHERE remoteId IS NOT NULL")
    suspend fun deleteSyncedResolvedLogs()
}
