package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiIntakeService
import com.example.ai.ExtractionSource
import com.example.data.CampusAlertEntity
import com.example.data.LostItemEntity
import com.example.data.QuantumFindDatabase
import com.example.data.QuantumFindRepository
import com.example.data.ResolvedLogEntity
import com.example.model.AlertTab
import com.example.model.AlertType
import com.example.model.CampusZones
import com.example.model.ClaimStatus
import com.example.model.FeedFilter
import com.example.model.ItemCategory
import com.example.model.UrgencyLevel
import com.example.util.ImageCompressionUtil
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    FEED,
    REPORT,
    ALERTS,
    PROFILE,
}

data class ReportFormState(
    val itemName: String = "",
    val category: ItemCategory = ItemCategory.PHONES_TABLETS,
    val primaryColor: String = "Black",
    val shapeSize: String = "",
    val identifiableTrait: String = "",
    val hiddenVerificationDetail: String = "",
    val knowsArea: Boolean = true,
    val selectedZone: String = CampusZones.zones.first(),
    val exactSubLocation: String = "",
    val radiusMeters: Int = 200,
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
    // AI Guided Intake state
    val aiPrompt: String = "",
    val isAnalyzingAi: Boolean = false,
    val aiFollowUpMessage: String? = null,
    val aiMissingFields: List<String> = emptyList(),
    val aiSource: ExtractionSource? = null,
    val aiErrorMessage: String? = null,
    val highlightedFields: Set<String> = emptySet(),
)

data class ClaimModalState(
    val targetItem: LostItemEntity? = null,
    val finderNote: String = "",
    val selectedHandoff: String = CampusZones.handoffSpots.first(),
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false,
    val submittedSuccessfully: Boolean = false,
    val isViewOnlyStatus: Boolean = false,
)

data class ResolveModalState(
    val targetItem: LostItemEntity? = null,
    val finderName: String = "",
    val finderId: String = "",
    val errorMessage: String? = null,
    val isResolving: Boolean = false,
)

data class ProfileFormState(
    val fullName: String = "",
    val dobIso: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = CampusZones.userRoles.first(),
    val institution: String = CampusZones.institutions.first(),
    val avatarUrl: String? = null,
    val localAvatarPath: String? = null,
    val avatarSizeKb: Int? = null,
    val isCompressingAvatar: Boolean = false,
    val isSaving: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    // Supabase Auth fields
    val isCloudConfigured: Boolean = false,
    val authUserId: String? = null,
    val authEmail: String? = null,
    val authPasswordInput: String = "",
    val authEmailInput: String = "",
    val isAuthLoading: Boolean = false,
    val isSignUpMode: Boolean = false,
)

data class QuantumFindUiState(
    val currentTab: AppDestination = AppDestination.FEED,
    val searchQuery: String = "",
    val selectedFilter: FeedFilter = FeedFilter.ALL,
    val selectedAlertTab: AlertTab = AlertTab.ALL,
    val allItems: List<LostItemEntity> = emptyList(),
    val filteredItems: List<LostItemEntity> = emptyList(),
    val allAlerts: List<CampusAlertEntity> = emptyList(),
    val filteredAlerts: List<CampusAlertEntity> = emptyList(),
    val resolvedLogs: List<ResolvedLogEntity> = emptyList(),
    val currentUserId: String? = null,
    val currentUserDisplayName: String = "",
    val unreadAlertCount: Int = 0,
    val highPriorityCount: Int = 0,
    val campusWideCount: Int = 0,
    val pendingReviewCount: Int = 0,
    val isLoading: Boolean = true,
)

class QuantumFindViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: QuantumFindRepository = QuantumFindRepository(
        dao = QuantumFindDatabase.getInstance(application).quantumFindDao(),
        appContext = application.applicationContext,
    )

    private val _currentTab = MutableStateFlow(AppDestination.FEED)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(FeedFilter.ALL)
    private val _selectedAlertTab = MutableStateFlow(AlertTab.ALL)

    private val _reportForm = MutableStateFlow(ReportFormState())
    val reportForm: StateFlow<ReportFormState> = _reportForm.asStateFlow()

    private val _claimModal = MutableStateFlow(ClaimModalState())
    val claimModal: StateFlow<ClaimModalState> = _claimModal.asStateFlow()

    private val _resolveModal = MutableStateFlow(ResolveModalState())
    val resolveModal: StateFlow<ResolveModalState> = _resolveModal.asStateFlow()

    private val _profileForm = MutableStateFlow(
        ProfileFormState(
            isCloudConfigured = repository.isCloudConfigured,
            authUserId = repository.currentAuthUserId(),
            authEmail = repository.currentAuthEmail(),
            authEmailInput = repository.currentAuthEmail().orEmpty(),
        )
    )
    val profileForm: StateFlow<ProfileFormState> = _profileForm.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var highlightFadeJob: Job? = null
    private var hasHydratedProfile = false

    init {
        viewModelScope.launch {
            repository.activeProfile.collect { cached ->
                if (cached != null && !hasHydratedProfile) {
                    hasHydratedProfile = true
                    _profileForm.update { current ->
                        current.copy(
                            fullName = cached.fullName,
                            dobIso = cached.dobIso.orEmpty(),
                            email = cached.email.ifBlank { current.authEmail.orEmpty() },
                            phone = cached.phone,
                            role = cached.role.ifBlank { CampusZones.userRoles.first() },
                            institution = cached.institution.ifBlank { CampusZones.institutions.first() },
                            avatarUrl = cached.avatarUrl,
                            localAvatarPath = cached.localAvatarPath,
                            avatarSizeKb = cached.avatarSizeKb,
                            authEmailInput = current.authEmailInput.ifBlank { cached.email },
                        )
                    }
                }
            }
        }
        if (repository.isCloudConfigured) {
            refreshCloudSync(silent = true)
        }
    }

    val uiState: StateFlow<QuantumFindUiState> = combine(
        repository.lostItems,
        repository.alerts,
        repository.resolvedLogs,
        repository.activeProfile,
        _currentTab,
        _searchQuery,
        _selectedFilter,
        _selectedAlertTab,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val items = values[0] as List<LostItemEntity>
        @Suppress("UNCHECKED_CAST")
        val alerts = values[1] as List<CampusAlertEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[2] as List<ResolvedLogEntity>
        val profile = values[3] as com.example.data.UserProfileEntity?
        val tab = values[4] as AppDestination
        val query = values[5] as String
        val filter = values[6] as FeedFilter
        val alertTab = values[7] as AlertTab

        val filteredItems = items.filter { item ->
            val matchesFilter = when (filter) {
                FeedFilter.ALL -> true
                FeedFilter.HIGH_PRIORITY -> item.urgencyEnum == UrgencyLevel.HIGH
                FeedFilter.CAMPUS_WIDE -> item.isCampusWide
                FeedFilter.ELECTRONICS -> item.categoryEnum in listOf(
                    ItemCategory.PHONES_TABLETS,
                    ItemCategory.LAPTOPS_CHARGERS,
                    ItemCategory.EARBUDS_AUDIO,
                    ItemCategory.CALCULATORS_LAB_GEAR,
                )
                FeedFilter.WALLETS_IDS -> item.categoryEnum in listOf(
                    ItemCategory.WALLETS_CASH,
                    ItemCategory.ID_CARDS_DOCUMENTS,
                )
                FeedFilter.OTHER -> item.categoryEnum !in listOf(
                    ItemCategory.PHONES_TABLETS,
                    ItemCategory.LAPTOPS_CHARGERS,
                    ItemCategory.EARBUDS_AUDIO,
                    ItemCategory.CALCULATORS_LAB_GEAR,
                    ItemCategory.WALLETS_CASH,
                    ItemCategory.ID_CARDS_DOCUMENTS,
                )
            }
            val trimmed = query.trim().lowercase()
            val matchesQuery = trimmed.isEmpty() ||
                item.name.lowercase().contains(trimmed) ||
                item.primaryColor.lowercase().contains(trimmed) ||
                item.identifiableTrait.lowercase().contains(trimmed) ||
                item.shapeSize.lowercase().contains(trimmed) ||
                item.categoryEnum.displayName.lowercase().contains(trimmed) ||
                (item.campusZone?.lowercase()?.contains(trimmed) == true) ||
                (item.exactSubLocation?.lowercase()?.contains(trimmed) == true) ||
                (item.isCampusWide && "campus".contains(trimmed))

            matchesFilter && matchesQuery
        }

        val filteredAlerts = alerts.filter { alert ->
            when (alertTab) {
                AlertTab.ALL -> true
                AlertTab.CLAIMS -> alert.typeEnum == AlertType.CLAIM_SUBMITTED
                AlertTab.DISPATCHED -> alert.typeEnum != AlertType.CLAIM_SUBMITTED
            }
        }

        val firstName = profile?.fullName
            ?.trim()
            ?.substringBefore(" ")
            ?.takeIf { it.isNotBlank() }
            .orEmpty()

        QuantumFindUiState(
            currentTab = tab,
            searchQuery = query,
            selectedFilter = filter,
            selectedAlertTab = alertTab,
            allItems = items,
            filteredItems = filteredItems,
            allAlerts = alerts,
            filteredAlerts = filteredAlerts,
            resolvedLogs = logs,
            currentUserId = repository.currentAuthUserId(),
            currentUserDisplayName = firstName,
            unreadAlertCount = alerts.count { !it.isRead },
            highPriorityCount = items.count { it.urgencyEnum == UrgencyLevel.HIGH },
            campusWideCount = items.count { it.isCampusWide },
            pendingReviewCount = items.count { it.claimStatusEnum == ClaimStatus.PENDING_REVIEW },
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuantumFindUiState(),
    )

    fun selectTab(tab: AppDestination) {
        _currentTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: FeedFilter) {
        _selectedFilter.value = filter
    }

    fun selectAlertTab(tab: AlertTab) {
        _selectedAlertTab.value = tab
    }

    // --- AI Guided Intake Mutations ---

    fun updateAiPrompt(value: String) {
        _reportForm.update { it.copy(aiPrompt = value, aiErrorMessage = null) }
    }

    fun runAiIntake(promptOverride: String? = null) {
        val text = (promptOverride ?: _reportForm.value.aiPrompt).trim()
        if (text.length < 4) {
            _reportForm.update {
                it.copy(aiErrorMessage = "Write a quick sentence about what you lost (e.g., item, color, or spot).")
            }
            return
        }

        viewModelScope.launch {
            _reportForm.update {
                it.copy(
                    aiPrompt = text,
                    isAnalyzingAi = true,
                    aiErrorMessage = null,
                    errorMessage = null,
                )
            }

            val result = AiIntakeService.extractLostItem(text)

            _reportForm.update { current ->
                current.copy(
                    itemName = result.itemName.ifBlank { current.itemName },
                    category = result.category,
                    primaryColor = result.primaryColor,
                    shapeSize = result.shapeSize,
                    identifiableTrait = result.identifiableTrait,
                    knowsArea = result.knowsArea,
                    selectedZone = result.campusZone ?: current.selectedZone,
                    exactSubLocation = if (result.exactSubLocation.isNotBlank()) result.exactSubLocation else current.exactSubLocation,
                    radiusMeters = result.radiusMeters,
                    isAnalyzingAi = false,
                    aiFollowUpMessage = result.followUpMessage,
                    aiMissingFields = result.missingFields,
                    aiSource = result.source,
                    highlightedFields = result.filledFieldKeys,
                )
            }

            highlightFadeJob?.cancel()
            highlightFadeJob = viewModelScope.launch {
                delay(4500L)
                _reportForm.update { it.copy(highlightedFields = emptySet()) }
            }
        }
    }

    // --- Report Form Mutations ---

    fun updateItemName(value: String) = _reportForm.update {
        it.copy(itemName = value, errorMessage = null, highlightedFields = it.highlightedFields - "itemName")
    }

    fun updateCategory(value: ItemCategory) = _reportForm.update {
        it.copy(category = value, errorMessage = null, highlightedFields = it.highlightedFields - "category")
    }

    fun updatePrimaryColor(value: String) = _reportForm.update {
        it.copy(primaryColor = value, errorMessage = null, highlightedFields = it.highlightedFields - "primaryColor")
    }

    fun updateShapeSize(value: String) = _reportForm.update {
        it.copy(shapeSize = value, errorMessage = null, highlightedFields = it.highlightedFields - "shapeSize")
    }

    fun updateIdentifiableTrait(value: String) = _reportForm.update {
        it.copy(identifiableTrait = value, errorMessage = null, highlightedFields = it.highlightedFields - "identifiableTrait")
    }

    fun updateHiddenDetail(value: String) = _reportForm.update {
        it.copy(hiddenVerificationDetail = value, errorMessage = null)
    }

    fun updateKnowsArea(value: Boolean) = _reportForm.update {
        it.copy(knowsArea = value, highlightedFields = it.highlightedFields - "location")
    }

    fun updateSelectedZone(value: String) = _reportForm.update {
        it.copy(selectedZone = value, highlightedFields = it.highlightedFields - "location")
    }

    fun updateExactSubLocation(value: String) = _reportForm.update {
        it.copy(exactSubLocation = value, errorMessage = null, highlightedFields = it.highlightedFields - "exactSubLocation")
    }

    fun updateRadiusMeters(value: Int) = _reportForm.update {
        it.copy(radiusMeters = value.coerceIn(50, 500))
    }

    fun submitReport() {
        val state = _reportForm.value
        val error = when {
            state.itemName.trim().length < 2 -> "Enter a short item name (e.g., Black Moto Phone)."
            state.primaryColor.trim().isEmpty() -> "Specify the primary color of the item."
            state.shapeSize.trim().isEmpty() -> "Add shape or size details to help spot it."
            state.identifiableTrait.trim().length < 5 -> "Add a visible trait (scratch, sticker, dent, etc.)."
            state.hiddenVerificationDetail.trim().length < 5 -> "Add a private verification detail for blind matching."
            else -> null
        }
        if (error != null) {
            _reportForm.update { it.copy(errorMessage = error) }
            return
        }

        viewModelScope.launch {
            _reportForm.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.submitLostItem(
                name = state.itemName,
                category = state.category,
                primaryColor = state.primaryColor,
                shapeSize = state.shapeSize,
                identifiableTrait = state.identifiableTrait,
                hiddenVerificationDetail = state.hiddenVerificationDetail,
                isCampusWide = !state.knowsArea,
                campusZone = if (state.knowsArea) state.selectedZone else null,
                exactSubLocation = if (state.knowsArea) state.exactSubLocation else null,
                radiusMeters = if (state.knowsArea) state.radiusMeters else null,
            )
            highlightFadeJob?.cancel()
            _reportForm.value = ReportFormState()
            _selectedFilter.value = FeedFilter.ALL
            _searchQuery.value = ""
            _currentTab.value = AppDestination.FEED
            _toastEvents.tryEmit("Alert dispatched to verified users in range.")
        }
    }

    // --- Blind Claim Verification Modal ---

    fun openClaimModal(item: LostItemEntity) {
        val alreadyPending = item.claimStatusEnum == ClaimStatus.PENDING_REVIEW
        _claimModal.value = ClaimModalState(
            targetItem = item,
            finderNote = if (alreadyPending) item.activeClaimNote.orEmpty() else "",
            selectedHandoff = if (alreadyPending) {
                item.activeClaimHandoff ?: CampusZones.handoffSpots.first()
            } else {
                CampusZones.handoffSpots.first()
            },
            isViewOnlyStatus = alreadyPending,
            submittedSuccessfully = false,
        )
    }

    fun closeClaimModal() {
        _claimModal.value = ClaimModalState()
    }

    fun updateClaimNote(value: String) {
        _claimModal.update { it.copy(finderNote = value, errorMessage = null) }
    }

    fun updateClaimHandoff(value: String) {
        _claimModal.update { it.copy(selectedHandoff = value) }
    }

    fun submitClaim() {
        val modal = _claimModal.value
        val target = modal.targetItem ?: return
        if (modal.finderNote.trim().length < 6) {
            _claimModal.update {
                it.copy(errorMessage = "Describe a specific detail you saw on the item (at least 6 characters).")
            }
            return
        }

        viewModelScope.launch {
            _claimModal.update { it.copy(isSubmitting = true, errorMessage = null) }
            repository.submitBlindClaim(
                item = target,
                finderNote = modal.finderNote,
                handoffSpot = modal.selectedHandoff,
            )
            _claimModal.update {
                it.copy(
                    isSubmitting = false,
                    submittedSuccessfully = true,
                )
            }
        }
    }

    // --- Auto-Purge Resolution Workflow ---

    fun openResolveModal(item: LostItemEntity) {
        _claimModal.value = ClaimModalState()
        _resolveModal.value = ResolveModalState(
            targetItem = item,
            finderName = "",
            finderId = "",
        )
    }

    fun closeResolveModal() {
        _resolveModal.value = ResolveModalState()
    }

    fun updateResolveFinderName(value: String) {
        _resolveModal.update { it.copy(finderName = value, errorMessage = null) }
    }

    fun updateResolveFinderId(value: String) {
        _resolveModal.update { it.copy(finderId = value, errorMessage = null) }
    }

    fun confirmResolveAndPurge() {
        val modal = _resolveModal.value
        val target = modal.targetItem ?: return
        if (modal.finderName.trim().length < 2) {
            _resolveModal.update {
                it.copy(errorMessage = "Enter the finder's name (at least 2 characters).")
            }
            return
        }

        viewModelScope.launch {
            _resolveModal.update { it.copy(isResolving = true, errorMessage = null) }
            val result = repository.resolveAndPurgeItem(
                item = target,
                finderName = modal.finderName,
                finderId = modal.finderId.takeIf { it.isNotBlank() },
            )
            result.onSuccess { message ->
                _resolveModal.value = ResolveModalState()
                _toastEvents.tryEmit(message)
            }.onFailure { err ->
                _resolveModal.update {
                    it.copy(
                        isResolving = false,
                        errorMessage = err.message ?: "Could not complete handover right now.",
                    )
                }
            }
        }
    }

    // --- Profile, Photo Picker Compression & Supabase Auth ---

    fun updateProfileFullName(value: String) = _profileForm.update {
        it.copy(fullName = value, errorMessage = null, statusMessage = null)
    }

    fun updateProfileDobIso(isoDate: String) = _profileForm.update {
        it.copy(dobIso = isoDate, errorMessage = null, statusMessage = null)
    }

    fun updateProfileEmail(value: String) = _profileForm.update {
        it.copy(email = value, errorMessage = null, statusMessage = null)
    }

    fun updateProfilePhone(value: String) = _profileForm.update {
        it.copy(phone = value, errorMessage = null, statusMessage = null)
    }

    fun updateProfileRole(value: String) = _profileForm.update {
        it.copy(role = value, errorMessage = null, statusMessage = null)
    }

    fun updateProfileInstitution(value: String) = _profileForm.update {
        it.copy(institution = value, errorMessage = null, statusMessage = null)
    }

    fun updateAuthEmailInput(value: String) = _profileForm.update {
        it.copy(authEmailInput = value, errorMessage = null, statusMessage = null)
    }

    fun updateAuthPasswordInput(value: String) = _profileForm.update {
        it.copy(authPasswordInput = value, errorMessage = null, statusMessage = null)
    }

    fun toggleAuthMode() = _profileForm.update {
        it.copy(isSignUpMode = !it.isSignUpMode, errorMessage = null, statusMessage = null)
    }

    fun onAvatarPicked(uri: Uri) {
        viewModelScope.launch {
            _profileForm.update { it.copy(isCompressingAvatar = true, errorMessage = null, statusMessage = null) }
            runCatching {
                val compressed = ImageCompressionUtil.compressAvatarToUnder100Kb(getApplication(), uri)
                val kb = ((compressed.size + 512) / 1024).coerceAtLeast(1)
                val uploadResult = repository.saveAndUploadAvatar(compressed).getOrThrow()
                kb to uploadResult
            }.onSuccess { (kb, paths) ->
                val (localPath, remoteUrl) = paths
                val message = if (remoteUrl != null) {
                    "Avatar compressed to ${kb} KB and uploaded to Supabase."
                } else {
                    "Avatar compressed to ${kb} KB locally (sign in to upload to Supabase)."
                }
                _profileForm.update { current ->
                    current.copy(
                        localAvatarPath = localPath,
                        avatarUrl = remoteUrl ?: current.avatarUrl,
                        avatarSizeKb = kb,
                        isCompressingAvatar = false,
                        statusMessage = message,
                    )
                }
                _toastEvents.tryEmit(message)
            }.onFailure { err ->
                val exactError = err.message?.takeIf { it.isNotBlank() }
                    ?: "Avatar upload failed (${err::class.simpleName})."
                _profileForm.update {
                    it.copy(
                        isCompressingAvatar = false,
                        errorMessage = exactError,
                    )
                }
                _toastEvents.tryEmit(exactError)
            }
        }
    }

    fun saveProfile() {
        val form = _profileForm.value
        val error = when {
            form.fullName.trim().length < 2 -> "Enter your full name."
            form.email.trim().isEmpty() || !form.email.contains("@") -> "Enter a valid email address."
            else -> null
        }
        if (error != null) {
            _profileForm.update { it.copy(errorMessage = error, statusMessage = null) }
            return
        }

        viewModelScope.launch {
            _profileForm.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            val result = repository.saveProfile(
                fullName = form.fullName,
                dobIso = form.dobIso.takeIf { it.isNotBlank() },
                email = form.email,
                phone = form.phone,
                institution = form.institution,
                role = form.role,
                avatarUrl = form.avatarUrl,
                localAvatarPath = form.localAvatarPath,
                avatarSizeKb = form.avatarSizeKb,
            )
            result.onSuccess {
                hasHydratedProfile = true
                val synced = repository.isCloudConfigured && repository.currentAuthUserId() != null
                _profileForm.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = if (synced) "Profile saved and synced to Supabase." else "Profile saved locally.",
                    )
                }
                _toastEvents.tryEmit(if (synced) "Profile synced to Supabase." else "Profile saved on device.")
            }.onFailure { err ->
                _profileForm.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = "Saved locally; cloud sync error: ${err.message}",
                    )
                }
            }
        }
    }

    fun submitEmailAuth() {
        val form = _profileForm.value
        val email = form.authEmailInput.trim()
        val password = form.authPasswordInput
        if (!email.contains("@") || password.length < 6) {
            _profileForm.update {
                it.copy(errorMessage = "Enter a valid email and password (at least 6 characters).")
            }
            return
        }

        viewModelScope.launch {
            _profileForm.update { it.copy(isAuthLoading = true, errorMessage = null, statusMessage = null) }
            val result = if (form.isSignUpMode) {
                repository.signUpWithEmail(email, password)
            } else {
                repository.signInWithEmail(email, password)
            }
            result.onSuccess { idOrToken ->
                if (idOrToken == "CONFIRM_EMAIL") {
                    _profileForm.update {
                        it.copy(
                            isAuthLoading = false,
                            statusMessage = "Account created — check your email to confirm, then sign in.",
                        )
                    }
                } else {
                    hasHydratedProfile = false
                    _profileForm.update {
                        it.copy(
                            isAuthLoading = false,
                            authUserId = repository.currentAuthUserId(),
                            authEmail = repository.currentAuthEmail() ?: email,
                            email = it.email.ifBlank { email },
                            authPasswordInput = "",
                            statusMessage = "Signed in and synced with Supabase.",
                        )
                    }
                    _toastEvents.tryEmit("Signed in to QuantumFind Cloud.")
                }
            }.onFailure { err ->
                _profileForm.update {
                    it.copy(
                        isAuthLoading = false,
                        errorMessage = err.message ?: "Authentication failed.",
                    )
                }
            }
        }
    }

    fun sendMagicLink() {
        val email = _profileForm.value.authEmailInput.trim()
        if (!email.contains("@")) {
            _profileForm.update { it.copy(errorMessage = "Enter your email address to receive a magic link.") }
            return
        }
        viewModelScope.launch {
            _profileForm.update { it.copy(isAuthLoading = true, errorMessage = null, statusMessage = null) }
            repository.sendMagicLink(email).onSuccess {
                _profileForm.update {
                    it.copy(
                        isAuthLoading = false,
                        statusMessage = "Magic link sent to $email. Check your inbox.",
                    )
                }
            }.onFailure { err ->
                _profileForm.update {
                    it.copy(
                        isAuthLoading = false,
                        errorMessage = err.message ?: "Could not send magic link.",
                    )
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _profileForm.update {
                it.copy(
                    authUserId = null,
                    authEmail = null,
                    authPasswordInput = "",
                    statusMessage = "Signed out.",
                    errorMessage = null,
                )
            }
        }
    }

    fun refreshCloudSync(silent: Boolean = false) {
        viewModelScope.launch {
            _profileForm.update { it.copy(isSyncing = true) }
            val result = repository.syncFromCloud()
            _profileForm.update {
                it.copy(
                    isSyncing = false,
                    authUserId = repository.currentAuthUserId(),
                    authEmail = repository.currentAuthEmail(),
                    statusMessage = if (silent || result.isError) it.statusMessage else result.message,
                    errorMessage = if (silent || !result.isError) it.errorMessage else result.message,
                )
            }
            if (!silent) {
                _toastEvents.tryEmit(result.message)
            }
        }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch {
            repository.markAllAlertsRead()
        }
    }

    fun markAlertRead(alertId: Long) {
        viewModelScope.launch {
            repository.markAlertRead(alertId)
        }
    }
}
