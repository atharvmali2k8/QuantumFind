package com.example.data

import android.content.Context
import android.util.Log
import com.example.data.supabase.ItemSecretDto
import com.example.data.supabase.LostItemDto
import com.example.data.supabase.ProfileDto
import com.example.data.supabase.ResolvedLogDto
import com.example.data.supabase.SupabaseProvider
import com.example.data.supabase.packColorShape
import com.example.data.supabase.parseSupabaseTimestampMillis
import com.example.data.supabase.toValidUuidOrNull
import com.example.data.supabase.unpackColorShape
import com.example.model.AlertType
import com.example.model.ClaimStatus
import com.example.model.ItemCategory
import com.example.model.UrgencyLevel
import com.example.model.determineUrgency
import com.example.model.formatAlertScope
import com.example.model.formatZoneWithSubLocation
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

private const val TAG = "QuantumFindRepo"
private const val LOCAL_PROFILE_ID = "local-profile"
private val PUBLIC_LOST_ITEM_COLUMNS = Columns.list(
    "id",
    "owner_id",
    "created_at",
    "item_name",
    "category",
    "color_shape",
    "identifiable_trait",
    "urgency",
    "alert_scope",
    "campus_zone",
    "exact_sub_location",
    "radius_meters",
    "photo_path",
    "status",
)

data class CloudSyncResult(
    val syncedReports: Int = 0,
    val syncedLogs: Int = 0,
    val message: String,
    val isError: Boolean = false,
)

class QuantumFindRepository(
    private val dao: QuantumFindDao,
    private val appContext: Context,
) {
    val lostItems: Flow<List<LostItemEntity>> = dao.observeLostItems()
    val alerts: Flow<List<CampusAlertEntity>> = dao.observeAlerts()
    val activeProfile: Flow<UserProfileEntity?> = dao.observeActiveProfile()
    val resolvedLogs: Flow<List<ResolvedLogEntity>> = dao.observeResolvedLogs()

    val isCloudConfigured: Boolean
        get() = SupabaseProvider.isConfigured

    fun currentAuthUserId(): String? {
        if (!SupabaseProvider.isConfigured) return null
        return runCatching { SupabaseProvider.client.auth.currentUserOrNull()?.id }.getOrNull()
    }

    fun currentAuthEmail(): String? {
        if (!SupabaseProvider.isConfigured) return null
        return runCatching { SupabaseProvider.client.auth.currentUserOrNull()?.email }.getOrNull()
    }

    // --- Supabase Auth ---

    suspend fun signInWithEmail(emailInput: String, passwordInput: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!SupabaseProvider.isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("Add SUPABASE_URL and SUPABASE_ANON_KEY to local.properties first.")
                )
            }
            runCatching {
                SupabaseProvider.client.auth.signInWith(Email) {
                    email = emailInput.trim()
                    password = passwordInput
                }
                val userId = SupabaseProvider.client.auth.currentUserOrNull()?.id
                    ?: error("Signed in, but no user session was returned.")
                syncFromCloud()
                userId
            }
        }

    suspend fun signUpWithEmail(emailInput: String, passwordInput: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!SupabaseProvider.isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("Add SUPABASE_URL and SUPABASE_ANON_KEY to local.properties first.")
                )
            }
            runCatching {
                SupabaseProvider.client.auth.signUpWith(Email) {
                    email = emailInput.trim()
                    password = passwordInput
                }
                val user = SupabaseProvider.client.auth.currentUserOrNull()
                user?.id ?: "CONFIRM_EMAIL"
            }
        }

    suspend fun sendMagicLink(emailInput: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!SupabaseProvider.isConfigured) {
                return@withContext Result.failure(
                    IllegalStateException("Add SUPABASE_URL and SUPABASE_ANON_KEY to local.properties first.")
                )
            }
            runCatching {
                SupabaseProvider.client.auth.signInWith(OTP) {
                    email = emailInput.trim()
                }
            }
        }

    suspend fun signOut(): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!SupabaseProvider.isConfigured) return@withContext Result.success(Unit)
            runCatching {
                SupabaseProvider.client.auth.signOut()
                dao.deleteSyncedResolvedLogs()
            }
        }

    // --- Profile & Avatar Storage ---

    suspend fun saveProfile(
        fullName: String,
        dobIso: String?,
        email: String,
        phone: String,
        institution: String,
        role: String,
        avatarUrl: String?,
        localAvatarPath: String?,
        avatarSizeKb: Int?,
    ): Result<UserProfileEntity> = withContext(Dispatchers.IO) {
        val authId = currentAuthUserId()
        val effectiveId = authId ?: dao.observeActiveProfile().firstOrNull()?.id ?: LOCAL_PROFILE_ID
        val now = System.currentTimeMillis()
        val entity = UserProfileEntity(
            id = effectiveId,
            fullName = fullName.trim(),
            dobIso = dobIso?.trim()?.takeIf { it.isNotEmpty() },
            email = email.trim(),
            phone = phone.trim(),
            institution = institution,
            role = role,
            avatarUrl = avatarUrl,
            localAvatarPath = localAvatarPath,
            avatarSizeKb = avatarSizeKb,
            updatedAtMillis = now,
        )
        dao.upsertProfile(entity)

        if (SupabaseProvider.isConfigured && authId != null) {
            return@withContext runCatching {
                SupabaseProvider.client.postgrest
                    .from(SupabaseProvider.TABLE_PROFILES)
                    .upsert(
                        ProfileDto(
                            id = authId,
                            fullName = entity.fullName,
                            dob = entity.dobIso,
                            email = entity.email,
                            phone = entity.phone.ifBlank { null },
                            institution = entity.institution,
                            role = entity.role,
                            avatarUrl = entity.avatarUrl,
                        )
                    )
                entity
            }.onFailure { e ->
                Log.w(TAG, "Profile saved locally; Supabase upsert failed", e)
            }
        }
        Result.success(entity)
    }

    suspend fun saveAndUploadAvatar(jpegBytes: ByteArray): Result<Pair<String, String?>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val avatarsDir = File(appContext.filesDir, "avatars").apply { mkdirs() }
                val localFile = File(avatarsDir, "avatar_profile.jpg")
                localFile.writeBytes(jpegBytes)

                val userId = currentAuthUserId()?.trim()?.takeIf { it.isNotEmpty() }
                var remotePublicUrl: String? = null

                if (SupabaseProvider.isConfigured && userId != null) {
                    val path = "$userId/avatar.jpg"
                    val bucket = SupabaseProvider.client.storage.from(SupabaseProvider.BUCKET_AVATARS)
                    try {
                        bucket.upload(path = path, data = jpegBytes) {
                            contentType = ContentType.Image.JPEG
                            upsert = true
                        }
                        remotePublicUrl = bucket.publicUrl(path)
                    } catch (e: Exception) {
                        Log.e(TAG, "Avatar upload failed for path=$path", e)
                        throw IllegalStateException(
                            "Avatar upload failed (${e::class.simpleName}): ${e.message ?: "Unknown storage error"}",
                            e,
                        )
                    }
                }

                localFile.absolutePath to remotePublicUrl
            }
        }

    // --- Cloud Sync (Room offline cache + Supabase live storage) ---

    suspend fun syncFromCloud(): CloudSyncResult = withContext(Dispatchers.IO) {
        if (!SupabaseProvider.isConfigured) {
            return@withContext CloudSyncResult(
                message = "Offline mode — add SUPABASE_URL and SUPABASE_ANON_KEY to local.properties to enable cloud sync.",
            )
        }
        try {
            val postgrest = SupabaseProvider.client.postgrest
            val authId = currentAuthUserId()

            // 1. Sync current user's profile
            if (authId != null) {
                val remoteProfile = postgrest
                    .from(SupabaseProvider.TABLE_PROFILES)
                    .select {
                        filter { eq("id", authId) }
                    }
                    .decodeSingleOrNull<ProfileDto>()

                if (remoteProfile != null) {
                    val existing = dao.getProfileById(authId)
                    dao.upsertProfile(
                        UserProfileEntity(
                            id = remoteProfile.id,
                            fullName = remoteProfile.fullName,
                            dobIso = remoteProfile.dob,
                            email = remoteProfile.email,
                            phone = remoteProfile.phone.orEmpty(),
                            institution = remoteProfile.institution,
                            role = remoteProfile.role,
                            avatarUrl = remoteProfile.avatarUrl,
                            localAvatarPath = existing?.localAvatarPath,
                            avatarSizeKb = existing?.avatarSizeKb,
                            updatedAtMillis = parseSupabaseTimestampMillis(remoteProfile.updatedAt),
                        )
                    )
                }
            }

            // 2. Sync active lost_items (public columns only — never read lost_items.hidden_detail)
            val remoteItems = postgrest
                .from(SupabaseProvider.TABLE_LOST_ITEMS)
                .select(columns = PUBLIC_LOST_ITEM_COLUMNS) {
                    filter { eq("status", "Active") }
                }
                .decodeList<LostItemDto>()

            // 2b. Fetch signed-in owner's private verification details from item_secrets (RLS-scoped)
            val secretsByItemId: Map<String, String> = if (authId != null) {
                runCatching {
                    postgrest
                        .from(SupabaseProvider.TABLE_ITEM_SECRETS)
                        .select {
                            filter { eq("owner_id", authId) }
                        }
                        .decodeList<ItemSecretDto>()
                        .associate { it.itemId to it.hiddenDetail }
                }.onFailure { e ->
                    Log.w(TAG, "Failed to sync owner item_secrets", e)
                }.getOrDefault(emptyMap())
            } else {
                emptyMap()
            }

            dao.deleteSyncedLostItems()
            remoteItems.forEach { dto ->
                val (color, shape) = unpackColorShape(dto.colorShape)
                val isCampusWide = dto.alertScope.equals("Campus-Wide", ignoreCase = true) ||
                    dto.campusZone.isNullOrBlank()
                dao.insertLostItem(
                    LostItemEntity(
                        remoteId = dto.id,
                        ownerId = dto.ownerId,
                        photoPath = dto.photoPath,
                        name = dto.itemName,
                        category = dto.category,
                        primaryColor = color.ifBlank { "Unspecified" },
                        shapeSize = shape.ifBlank { "Standard size" },
                        identifiableTrait = dto.identifiableTrait.orEmpty(),
                        hiddenVerificationDetail = dto.id?.let { secretsByItemId[it] }.orEmpty(),
                        urgency = dto.urgency.uppercase(),
                        isCampusWide = isCampusWide,
                        campusZone = if (isCampusWide) null else dto.campusZone,
                        exactSubLocation = if (isCampusWide) null else dto.exactSubLocation,
                        radiusMeters = if (isCampusWide) null else dto.radiusMeters,
                        postedAtMillis = parseSupabaseTimestampMillis(dto.createdAt),
                        reporterName = if (dto.ownerId != null && dto.ownerId == authId) "You" else "SWVSM Member",
                        reporterVerified = true,
                        claimStatus = ClaimStatus.OPEN.name,
                    )
                )
            }

            // 3. Sync lightweight resolved_logs only for an authenticated user (never as anon)
            val remoteLogs: List<ResolvedLogDto> = if (authId != null) {
                postgrest
                    .from(SupabaseProvider.TABLE_RESOLVED_LOGS)
                    .select {
                        filter {
                            or {
                                eq("owner_id", authId)
                                eq("finder_id", authId)
                            }
                        }
                    }
                    .decodeList<ResolvedLogDto>()
            } else {
                emptyList()
            }

            dao.deleteSyncedResolvedLogs()
            remoteLogs.forEach { dto ->
                dao.insertResolvedLog(
                    ResolvedLogEntity(
                        remoteId = dto.id,
                        originalItemId = dto.originalItemId,
                        itemName = dto.itemName,
                        category = dto.category,
                        campusZone = dto.campusZone,
                        ownerId = dto.ownerId,
                        ownerName = dto.ownerName,
                        finderId = dto.finderId,
                        finderName = dto.finderName,
                        resolvedAtMillis = parseSupabaseTimestampMillis(dto.resolvedAt),
                    )
                )
            }

            CloudSyncResult(
                syncedReports = remoteItems.size,
                syncedLogs = remoteLogs.size,
                message = "Synced ${remoteItems.size} active report(s) and ${remoteLogs.size} recovery log(s).",
            )
        } catch (e: Exception) {
            Log.w(TAG, "Cloud sync failed", e)
            CloudSyncResult(
                message = "Cloud sync paused: ${e.message ?: "check your connection and Supabase policies."}",
                isError = true,
            )
        }
    }

    // --- Lost Item Reporting ---

    suspend fun submitLostItem(
        name: String,
        category: ItemCategory,
        primaryColor: String,
        shapeSize: String,
        identifiableTrait: String,
        hiddenVerificationDetail: String,
        isCampusWide: Boolean,
        campusZone: String?,
        exactSubLocation: String?,
        radiusMeters: Int?,
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val urgency = determineUrgency(category, name)
        val cleanZone = if (isCampusWide) null else campusZone
        val cleanSubLocation = if (isCampusWide) null else exactSubLocation?.trim()?.takeIf { it.isNotEmpty() }
        val scopeLabel = formatAlertScope(isCampusWide, cleanZone, radiusMeters, cleanSubLocation)
        val locationTitle = formatZoneWithSubLocation(cleanZone, cleanSubLocation)
        val profile = dao.observeActiveProfile().firstOrNull()
        val authId = currentAuthUserId()
        val reporterName = profile?.fullName?.trim()?.takeIf { it.isNotEmpty() } ?: "SWVSM Member"

        val localId = dao.insertLostItem(
            LostItemEntity(
                ownerId = authId,
                name = name.trim(),
                category = category.name,
                primaryColor = primaryColor.trim(),
                shapeSize = shapeSize.trim(),
                identifiableTrait = identifiableTrait.trim(),
                hiddenVerificationDetail = hiddenVerificationDetail.trim(),
                urgency = urgency.name,
                isCampusWide = isCampusWide,
                campusZone = cleanZone,
                exactSubLocation = cleanSubLocation,
                radiusMeters = if (isCampusWide) null else radiusMeters,
                postedAtMillis = now,
                reporterName = reporterName,
                reporterVerified = true,
                claimStatus = ClaimStatus.OPEN.name,
            )
        )

        val cleanHiddenDetail = hiddenVerificationDetail.trim()
        if (SupabaseProvider.isConfigured && authId != null) {
            runCatching {
                val created = SupabaseProvider.client.postgrest
                    .from(SupabaseProvider.TABLE_LOST_ITEMS)
                    .insert(
                        LostItemDto(
                            ownerId = authId,
                            itemName = name.trim(),
                            category = category.name,
                            colorShape = packColorShape(primaryColor, shapeSize),
                            identifiableTrait = identifiableTrait.trim(),
                            hiddenDetail = null,
                            urgency = urgency.name,
                            alertScope = if (isCampusWide) "Campus-Wide" else "Zone",
                            campusZone = cleanZone,
                            exactSubLocation = cleanSubLocation,
                            radiusMeters = if (isCampusWide) null else radiusMeters,
                            status = "Active",
                        )
                    ) {
                        select(columns = PUBLIC_LOST_ITEM_COLUMNS)
                    }
                    .decodeSingleOrNull<LostItemDto>()

                created?.id?.let { remoteUuid ->
                    dao.attachRemoteMetadata(
                        localId = localId,
                        remoteId = remoteUuid,
                        ownerId = created.ownerId ?: authId,
                        photoPath = created.photoPath,
                    )
                    if (cleanHiddenDetail.isNotBlank()) {
                        SupabaseProvider.client.postgrest
                            .from(SupabaseProvider.TABLE_ITEM_SECRETS)
                            .insert(
                                ItemSecretDto(
                                    itemId = remoteUuid,
                                    ownerId = authId,
                                    hiddenDetail = cleanHiddenDetail,
                                )
                            )
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "Report saved locally; Supabase insert failed", e)
            }
        }

        dao.insertAlert(
            CampusAlertEntity(
                relatedItemId = localId,
                title = if (isCampusWide) {
                    "Campus-Wide Alert Dispatched"
                } else {
                    "Alert Dispatched: $locationTitle"
                },
                body = "${name.trim()} (${urgency.label.lowercase().replaceFirstChar { it.uppercase() }}) broadcasted to verified SWVSM members.",
                scopeLabel = scopeLabel,
                type = if (isCampusWide) AlertType.CAMPUS_BROADCAST.name else AlertType.DISPATCHED.name,
                isHighPriority = urgency == UrgencyLevel.HIGH,
                createdAtMillis = now,
                isRead = false,
            )
        )
        localId
    }

    // --- Blind Claim Verification ---

    suspend fun submitBlindClaim(
        item: LostItemEntity,
        finderNote: String,
        handoffSpot: String,
    ) = withContext(Dispatchers.IO) {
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
                scopeLabel = formatAlertScope(
                    isCampusWide = item.isCampusWide,
                    campusZone = item.campusZone,
                    radiusMeters = item.radiusMeters,
                    exactSubLocation = item.exactSubLocation,
                ),
                type = AlertType.CLAIM_SUBMITTED.name,
                isHighPriority = item.urgencyEnum == UrgencyLevel.HIGH,
                createdAtMillis = now,
                isRead = false,
            )
        )
    }

    // --- Auto-Purge Resolution Workflow ---

    /**
     * Archives minimal recovery metadata into resolved_logs, purges heavy lost_items data,
     * and deletes any associated photo from Supabase Storage's `item-photos` bucket.
     */
    suspend fun resolveAndPurgeItem(
        item: LostItemEntity,
        finderName: String,
        finderId: String?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanFinderName = finderName.trim().ifEmpty { "SWVSM Member" }
        val validFinderUuid = finderId.toValidUuidOrNull()
        val now = System.currentTimeMillis()
        var photoDeleted = false
        var usedCloudRpc = false

        val remoteItemUuid = item.remoteId.toValidUuidOrNull()
        if (SupabaseProvider.isConfigured && remoteItemUuid != null) {
            val rpcResult = runCatching {
                val rpcParams = buildJsonObject {
                    put("p_item_id", remoteItemUuid)
                    if (validFinderUuid != null) {
                        put("p_finder_id", validFinderUuid)
                    } else {
                        put("p_finder_id", JsonNull)
                    }
                    put("p_finder_name", cleanFinderUuidSafe(cleanFinderName))
                }
                val response = SupabaseProvider.client.postgrest.rpc(
                    function = SupabaseProvider.RPC_RESOLVE_AND_PURGE,
                    parameters = rpcParams,
                )
                val rawBody = response.data.trim()
                val returnedPhotoPath = rawBody
                    .takeUnless { it.isEmpty() || it.equals("null", ignoreCase = true) }
                    ?.removeSurrounding("\"")
                    ?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                    ?: item.photoPath

                if (!returnedPhotoPath.isNullOrBlank()) {
                    runCatching {
                        SupabaseProvider.client.storage
                            .from(SupabaseProvider.BUCKET_ITEM_PHOTOS)
                            .delete(returnedPhotoPath)
                        photoDeleted = true
                    }.onFailure { storageError ->
                        Log.w(TAG, "Failed to delete photo '$returnedPhotoPath' from item-photos", storageError)
                    }
                }
                usedCloudRpc = true
            }
            if (rpcResult.isFailure) {
                return@withContext Result.failure(
                    rpcResult.exceptionOrNull() ?: IllegalStateException("Could not resolve report on Supabase.")
                )
            }
        }

        // Purge heavy local report record & archive lightweight recovery log
        dao.deleteLostItemById(item.id)
        dao.insertResolvedLog(
            ResolvedLogEntity(
                originalItemId = item.remoteId ?: item.id.toString(),
                itemName = item.name,
                category = item.category,
                campusZone = item.campusZone,
                ownerId = item.ownerId ?: currentAuthUserId(),
                ownerName = item.reporterName,
                finderId = validFinderUuid,
                finderName = cleanFinderName,
                resolvedAtMillis = now,
            )
        )
        dao.insertAlert(
            CampusAlertEntity(
                relatedItemId = null,
                title = "Resolved & Purged: ${item.name}",
                body = "Handed over via $cleanFinderName. Heavy report details were purged and archived to Recovery History.",
                scopeLabel = formatZoneWithSubLocation(item.campusZone, item.exactSubLocation),
                type = AlertType.CLAIM_SUBMITTED.name,
                isHighPriority = false,
                createdAtMillis = now,
                isRead = false,
            )
        )

        if (usedCloudRpc) {
            // Pull canonical resolved_logs row written by the RPC function.
            syncFromCloud()
        }

        val summary = when {
            usedCloudRpc && photoDeleted -> "Resolved, purged from Supabase, and item photo deleted."
            usedCloudRpc -> "Resolved and purged from Supabase. Archived to Recovery History."
            else -> "Resolved locally and archived to Recovery History."
        }
        Result.success(summary)
    }

    private fun cleanFinderUuidSafe(name: String): String = name.trim().ifBlank { "SWVSM Member" }

    suspend fun markAllAlertsRead() = dao.markAllAlertsRead()
    suspend fun markAlertRead(alertId: Long) = dao.markAlertRead(alertId)
}
