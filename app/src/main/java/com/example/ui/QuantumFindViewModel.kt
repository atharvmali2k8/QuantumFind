package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiIntakeService
import com.example.ai.ExtractionSource
import com.example.data.CampusAlertEntity
import com.example.data.LostItemEntity
import com.example.data.QuantumFindDatabase
import com.example.data.QuantumFindRepository
import com.example.model.AlertTab
import com.example.model.AlertType
import com.example.model.CampusZones
import com.example.model.ClaimStatus
import com.example.model.FeedFilter
import com.example.model.ItemCategory
import com.example.model.UrgencyLevel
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

data class QuantumFindUiState(
    val currentTab: AppDestination = AppDestination.FEED,
    val searchQuery: String = "",
    val selectedFilter: FeedFilter = FeedFilter.ALL,
    val selectedAlertTab: AlertTab = AlertTab.ALL,
    val allItems: List<LostItemEntity> = emptyList(),
    val filteredItems: List<LostItemEntity> = emptyList(),
    val allAlerts: List<CampusAlertEntity> = emptyList(),
    val filteredAlerts: List<CampusAlertEntity> = emptyList(),
    val unreadAlertCount: Int = 0,
    val highPriorityCount: Int = 0,
    val campusWideCount: Int = 0,
    val pendingReviewCount: Int = 0,
    val isLoading: Boolean = true,
)

class QuantumFindViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: QuantumFindRepository = QuantumFindRepository(
        QuantumFindDatabase.getInstance(application).quantumFindDao()
    )

    private val _currentTab = MutableStateFlow(AppDestination.FEED)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(FeedFilter.ALL)
    private val _selectedAlertTab = MutableStateFlow(AlertTab.ALL)

    private val _reportForm = MutableStateFlow(ReportFormState())
    val reportForm: StateFlow<ReportFormState> = _reportForm.asStateFlow()

    private val _claimModal = MutableStateFlow(ClaimModalState())
    val claimModal: StateFlow<ClaimModalState> = _claimModal.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var highlightFadeJob: Job? = null

    val uiState: StateFlow<QuantumFindUiState> = combine(
        repository.lostItems,
        repository.alerts,
        _currentTab,
        _searchQuery,
        _selectedFilter,
        _selectedAlertTab,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val items = values[0] as List<LostItemEntity>
        @Suppress("UNCHECKED_CAST")
        val alerts = values[1] as List<CampusAlertEntity>
        val tab = values[2] as AppDestination
        val query = values[3] as String
        val filter = values[4] as FeedFilter
        val alertTab = values[5] as AlertTab
        val loaded = true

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

        QuantumFindUiState(
            currentTab = tab,
            searchQuery = query,
            selectedFilter = filter,
            selectedAlertTab = alertTab,
            allItems = items,
            filteredItems = filteredItems,
            allAlerts = alerts,
            filteredAlerts = filteredAlerts,
            unreadAlertCount = alerts.count { !it.isRead },
            highPriorityCount = items.count { it.urgencyEnum == UrgencyLevel.HIGH },
            campusWideCount = items.count { it.isCampusWide },
            pendingReviewCount = items.count { it.claimStatusEnum == ClaimStatus.PENDING_REVIEW },
            isLoading = !loaded,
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
