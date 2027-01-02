package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BarcodeItem
import com.example.data.BarcodeRepository
import com.example.data.CategoryEntity
import com.example.data.DailyDateCount
import com.example.data.RecentlyDeletedItem
import com.example.mesh.AdminMaintenanceCommand
import com.example.mesh.MaintenanceSyncBadgeState
import com.example.mesh.CatalogSyncCategoryPayload
import com.example.mesh.CatalogSyncKeywordGroupPayload
import com.example.mesh.CatalogSyncProgress
import com.example.mesh.IncomingSyncTransferProgress
import com.example.mesh.KnownMeshPeer
import com.example.mesh.NearbyMeshManager
import com.example.mesh.SharedBarcodePayload
import com.example.mesh.UnifiedSyncAppliedItemChange
import com.example.mesh.UnifiedSyncFieldSelection
import com.example.mesh.UnifiedSyncOffer
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.isolateLtr
import com.example.ui.managers.BeamTrayState
import com.example.ui.managers.PosAnalyticsManager
import com.example.ui.managers.PosBackupManager
import com.example.ui.managers.PosSyncCoordinator
import com.example.ui.theme.AppThemePreset
import com.example.util.CatalogSearchResult
import com.example.util.FuzzySearchEngine
import com.example.util.KeywordGroup
import com.example.util.NearbyPermissionsHelper
import com.example.util.NeuralImageEmbedder
import com.example.util.ScanSoundPlayer
import com.example.util.VisualFeatureExtractor
import com.example.util.VisualMatchKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.UUID

enum class SortOrder {
    MOST_USED,
    NEWEST,
    OLDEST,
    NAME_ASC
}

enum class ActiveModal {
    NONE,
    ITEM_DETAIL,
    CREATE_OR_EDIT,
    BARCODE_SCANNER,
    VISUAL_IMAGE_SEARCH,
    THEME_SETTINGS,
    CATEGORY_MANAGER,
    HIDDEN_BARCODE,
    CONNECTED_PEERS_MODAL,
    RECEIVED_BEAM_HISTORY,
    BEAM_ITEM_MODAL,
    RENAME_DEVICE_MODAL,
    EXPERIMENTAL_FEATURES,
    BEAM_UNIFIED_SYNC,
    ANALYTICS_DASHBOARD,
    MESH_ROOM_SETUP
}

data class VisualSearchState(
    val isActive: Boolean = false,
    val isProcessing: Boolean = false,
    val queryBitmap: Bitmap? = null,
    val querySourceBitmap: Bitmap? = null,
    val queryVector: FloatArray = FloatArray(0),
    val queryEnsemble: List<FloatArray> = emptyList(),
    val queryDualProbes: List<VisualFeatureExtractor.DualEmbedding> = emptyList(),
    val showAllVisualMatches: Boolean = false
)

data class SelectionState(
    val isSelectionMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val showDeleteConfirmation: Boolean = false,
    val showMoveToCategoryDialog: Boolean = false
)

data class CreateDraftState(
    val editingId: Long? = null,
    val itemName: String = "",
    val barcodeNumber: String = "",
    val price: String = "",
    val notes: String = "",
    val selectedCategory: String = "",
    val showNewCategoryInput: Boolean = false,
    val newCategoryName: String = "",
    val selectedBitmap: Bitmap? = null,
    val isPhotoModified: Boolean = false,
    val restrictSavingAndScreenshots: Boolean = false
)

data class CategorySearchShortcut(
    val category: CategoryEntity,
    val itemCount: Int
)

data class RootUiState(
    val themePreset: AppThemePreset = AppThemePreset.GRAPHITE,
    val isLightMode: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH
)

data class PosUiState(
    val results: List<CatalogSearchResult> = emptyList(),
    val matchedCategoryShortcuts: List<CategorySearchShortcut> = emptyList(),
    val otherCategorySearchMatchesCount: Int = 0,
    val totalMatchingResultsCount: Int = 0,
    val visibleCatalogLimit: Int = PosViewModel.CATALOG_PAGE_SIZE,
    val hasMoreCatalogItems: Boolean = false,
    val remainingCatalogItemsCount: Int = 0,
    val allItems: List<BarcodeItem> = emptyList(),
    val totalItemsCount: Int = 0,
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategory: String = "", // "" means 'All' category (default)
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val visualSearchState: VisualSearchState = VisualSearchState(),
    val activeModal: ActiveModal = ActiveModal.NONE,
    val selectedItem: BarcodeItem? = null,
    val editingItem: BarcodeItem? = null,
    val prefilledBarcode: String = "",
    val createDraft: CreateDraftState = CreateDraftState(),
    val themePreset: AppThemePreset = AppThemePreset.GRAPHITE,
    val isLightMode: Boolean = false,
    val selectionState: SelectionState = SelectionState(),
    val pendingBackup: BarcodeRepository.ParsedBackup? = null,
    val duplicateDeleteFeedback: String? = null,
    val showDuplicateConfirmDialog: Boolean = false,
    val initialCategoryForManager: CategoryEntity? = null,
    val typoMaxChars: Int = 1,
    val priceEnabled: Boolean = false,
    val notesEnabled: Boolean = false,
    val hiddenBarcodeEnabled: Boolean = false,
    val hiddenBarcodeNumber: String = "",
    val scanScheduleEnabled: Boolean = true,
    val scanScheduleStartMinutes: Int = 15 * 60 + 30,
    val scanScheduleEndMinutes: Int = 23 * 60 + 30,
    val vibrationEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val isMeshEnabled: Boolean = false,
    val customDeviceName: String = "",
    val isMeshAdvertising: Boolean = false,
    val isMeshDiscovering: Boolean = false,
    val connectedPeers: Map<String, String> = emptyMap(),
    val incomingSharedItem: SharedBarcodePayload? = null,
    val incomingSharedItems: List<SharedBarcodePayload> = emptyList(),
    val incomingPayloadQueueCount: Int = 0,
    val receivedBeamHistory: List<SharedBarcodePayload> = emptyList(),
    val itemToBeam: BarcodeItem? = null,
    val beamFeedbackMessage: String? = null,
    val selectedCurrency: String = "IQD",
    val isAdminMode: Boolean = false,
    val meshAutoOffMinutes: Int = PosViewModel.DEFAULT_MESH_AUTO_OFF_MINUTES,
    val smartPhotoLoadingEnabled: Boolean = true,
    val keywordGroups: List<KeywordGroup> = emptyList(),
    val recentlyDeletedItems: List<RecentlyDeletedItem> = emptyList(),
    val catalogSyncProgress: CatalogSyncProgress = CatalogSyncProgress(),
    val incomingUnifiedSyncOffer: UnifiedSyncOffer? = null,
    val isApplyingUnifiedSyncOffer: Boolean = false,
    val incomingSyncTransferProgress: IncomingSyncTransferProgress = IncomingSyncTransferProgress(),
    val knownMeshPeers: List<KnownMeshPeer> = emptyList(),
    val roomConfig: com.example.mesh.MeshRoomConfig = com.example.mesh.MeshRoomConfig(),
    val analyticsTopItems: List<BarcodeItem> = emptyList(),
    val analyticsWeeklyChart: List<DailyDateCount> = emptyList(),
    val analyticsWeekRangeLabel: String = "",
    val analyticsCurrentWeekOffset: Int = 0,
    val selectedAnalyticsDate: String = "",
    val analyticsDailySummary: BarcodeRepository.DailyAnalyticsBreakdown? = null,
    val adminMaintenanceCommands: List<AdminMaintenanceCommand> = emptyList(),
    val maintenanceSyncBadgeState: MaintenanceSyncBadgeState = MaintenanceSyncBadgeState(),
    val showCategorySearchShortcuts: Boolean = false,
    val beamTrayState: BeamTrayState = BeamTrayState()
)

class PosViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("pos_prefs", Context.MODE_PRIVATE)
    private val repository: BarcodeRepository =
        BarcodeRepository(AppDatabase.getInstance(application).barcodeDao(), application)
    private val nearbyMeshManager: NearbyMeshManager = NearbyMeshManager.getInstance(application)

    val localDeviceId: String = prefs.getString("pos_local_device_id", null) ?: run {
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("pos_local_device_id", id).apply()
        id
    }

    // Direct synchronous StateFlow for search input so Arabic & English typing never rearranges letters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Persistent recent search history terms (most recent first)
    private val _searchHistory = MutableStateFlow(loadSearchHistoryFromPrefs())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val selectedCategoryFlow = MutableStateFlow("") // "" = 'All' default category
    private val categoryCustomOrderFlow = MutableStateFlow(loadCategoryCustomOrderFromPrefs())
    private val sortOrderFlow = MutableStateFlow(
        try {
            val savedSort = prefs.getString("catalog_sort_order_v1", null)
            if (savedSort != null) SortOrder.valueOf(savedSort) else SortOrder.NEWEST
        } catch (_: Exception) {
            SortOrder.NEWEST
        }
    )
    private val visibleCatalogLimitFlow = MutableStateFlow(CATALOG_PAGE_SIZE)
    private val visualSearchFlow = MutableStateFlow(VisualSearchState())
    private val activeModalFlow = MutableStateFlow(ActiveModal.NONE)
    private val selectedItemFlow = MutableStateFlow<BarcodeItem?>(null)
    private val editingItemFlow = MutableStateFlow<BarcodeItem?>(null)
    private val prefilledBarcodeFlow = MutableStateFlow("")
    private val createDraftFlow = MutableStateFlow(CreateDraftState())
    private val scannerForCreateFlow = MutableStateFlow(false)
    private val selectionStateFlow = MutableStateFlow(SelectionState())
    private val pendingBackupFlow = MutableStateFlow<BarcodeRepository.ParsedBackup?>(null)
    private val duplicateFeedbackFlow = MutableStateFlow<String?>(null)
    private val showDuplicateConfirmFlow = MutableStateFlow(false)
    private val initialCategoryForManagerFlow = MutableStateFlow<CategoryEntity?>(null)

    private val _unlockedSecretThemes = MutableStateFlow(loadUnlockedSecretThemes())
    val unlockedSecretThemes: StateFlow<Set<AppThemePreset>> = _unlockedSecretThemes.asStateFlow()

    private val themePresetFlow = MutableStateFlow(
        run {
            val savedId = prefs.getString("theme_preset_v2", AppThemePreset.GRAPHITE.id)
            val resolved = AppThemePreset.fromId(savedId)
            if (savedId != null && savedId != resolved.id) {
                prefs.edit().putString("theme_preset_v2", resolved.id).apply()
            }
            resolved
        }
    )

    private val effectiveThemePresetFlow = MutableStateFlow(
        if (themePresetFlow.value == AppThemePreset.RANDOM) {
            AppThemePreset.availableConcretePresets(_unlockedSecretThemes.value)
                .randomOrNull() ?: AppThemePreset.GRAPHITE
        } else {
            themePresetFlow.value
        }
    )

    private fun loadUnlockedSecretThemes(): Set<AppThemePreset> {
        val raw = prefs.getStringSet("unlocked_secret_themes_v1", emptySet()).orEmpty()
        return raw.mapNotNull { id ->
            AppThemePreset.entries.firstOrNull { it.id == id && it.isSecret }
        }.toSet()
    }

    private fun unlockSecretTheme(preset: AppThemePreset): Boolean {
        if (!preset.isSecret) return false
        val current = _unlockedSecretThemes.value
        if (preset in current) return false
        val updated = current + preset
        _unlockedSecretThemes.value = updated
        prefs.edit()
            .putStringSet("unlocked_secret_themes_v1", updated.map { it.id }.toSet())
            .apply()
        return true
    }

    fun unlockRandomTheme(): Boolean = unlockSecretTheme(AppThemePreset.RANDOM)
    private val isLightModeFlow = MutableStateFlow(prefs.getBoolean("is_light_mode", false))
    private val typoMaxCharsFlow = MutableStateFlow(prefs.getInt("search_typo_max_chars", 1).coerceIn(0, 5))
    private val priceEnabledFlow = MutableStateFlow(prefs.getBoolean("price_enabled", false))
    private val selectedCurrencyFlow = MutableStateFlow(prefs.getString("selected_currency", "IQD") ?: "IQD")
    private val notesEnabledFlow = MutableStateFlow(prefs.getBoolean("notes_enabled", false))
    private val hiddenBarcodeEnabledFlow = MutableStateFlow(prefs.getBoolean("hidden_barcode_enabled", false))
    private val hiddenBarcodeNumberFlow = MutableStateFlow(prefs.getString("hidden_barcode_number", "") ?: "")
    private val scanScheduleEnabledFlow = MutableStateFlow(prefs.getBoolean("scan_schedule_enabled", true))
    private val scanScheduleStartMinutesFlow = MutableStateFlow(
        prefs.getInt("scan_schedule_start_minutes", DEFAULT_SCAN_SCHEDULE_START_MINUTES).coerceIn(0, 24 * 60 - 1)
    )
    private val scanScheduleEndMinutesFlow = MutableStateFlow(
        prefs.getInt("scan_schedule_end_minutes", DEFAULT_SCAN_SCHEDULE_END_MINUTES).coerceIn(0, 24 * 60 - 1)
    )
    private val isAdminModeFlow = MutableStateFlow(nearbyMeshManager.isLocalAdminMode.value)
    private val vibrationEnabledFlow = MutableStateFlow(prefs.getBoolean("vibration_enabled", true))
    private val soundEffectsEnabledFlow = MutableStateFlow(prefs.getBoolean("sound_effects_enabled", true))
    private val smartPhotoLoadingEnabledFlow = MutableStateFlow(prefs.getBoolean("smart_photo_loading_enabled", true))
    private val showCategorySearchShortcutsFlow = MutableStateFlow(prefs.getBoolean("show_category_search_shortcuts", false))
    private val isMeshEnabledFlow = MutableStateFlow(prefs.getBoolean("mesh_enabled", false))
    private val meshAutoOffMinutesFlow = MutableStateFlow(
        prefs.getInt("mesh_auto_off_minutes_v2", DEFAULT_MESH_AUTO_OFF_MINUTES).coerceIn(0, 120)
    )
    private val keywordGroupsFlow = MutableStateFlow(loadKeywordGroupsFromPrefs())
    val keywordGroups: StateFlow<List<KeywordGroup>> = keywordGroupsFlow.asStateFlow()

    private val autoCheckUpdatesFlow = MutableStateFlow(prefs.getBoolean("auto_check_updates_v1", true))
    val autoCheckUpdates: StateFlow<Boolean> = autoCheckUpdatesFlow.asStateFlow()

    private val appLanguageFlow = MutableStateFlow(
        prefs.getString("app_language_v1", null)?.let { AppLanguage.fromCode(it) }
            ?: if (java.util.Locale.getDefault().language.equals("ar", ignoreCase = true)) {
                AppLanguage.ARABIC
            } else {
                AppLanguage.ENGLISH
            }
    )
    val appLanguage: StateFlow<AppLanguage> = appLanguageFlow.asStateFlow()

    fun setAppLanguage(language: AppLanguage) {
        appLanguageFlow.value = language
        prefs.edit().putString("app_language_v1", language.code).apply()
    }

    // --- Lightweight Easter Eggs & Local-Only Personal Scan Milestones ---
    private val _easterEggEvent = MutableStateFlow<com.example.ui.components.EasterEggTrigger?>(null)
    val easterEggEvent: StateFlow<com.example.ui.components.EasterEggTrigger?> = _easterEggEvent.asStateFlow()

    fun consumeEasterEggEvent() {
        _easterEggEvent.value = null
    }

    private fun computePendingMilestone(): Int? {
        val localCount = prefs.getInt("local_personal_scan_count_v1", 0)
        val lastCelebrated = prefs.getInt("last_celebrated_milestone_v1", 0)
        return com.example.ui.components.PERSONAL_SCAN_MILESTONES
            .map { it.threshold }
            .filter { it in (lastCelebrated + 1)..localCount }
            .maxOrNull()
    }

    private val _pendingMilestone = MutableStateFlow(computePendingMilestone())
    val pendingMilestone: StateFlow<Int?> = _pendingMilestone.asStateFlow()

    private fun recordLocalPersonalScan() {
        val nextCount = prefs.getInt("local_personal_scan_count_v1", 0) + 1
        prefs.edit().putInt("local_personal_scan_count_v1", nextCount).apply()
        val lastCelebrated = prefs.getInt("last_celebrated_milestone_v1", 0)
        val crossed = com.example.ui.components.PERSONAL_SCAN_MILESTONES
            .map { it.threshold }
            .filter { it in (lastCelebrated + 1)..nextCount }
            .maxOrNull()
        if (crossed != null) {
            _pendingMilestone.value = crossed
        }
    }

    fun acknowledgeMilestone() {
        val pending = _pendingMilestone.value ?: return
        val currentLast = prefs.getInt("last_celebrated_milestone_v1", 0)
        if (pending > currentLast) {
            prefs.edit().putInt("last_celebrated_milestone_v1", pending).apply()
        }
        _pendingMilestone.value = null
    }

    fun checkNightShiftGreetingEligible(): Boolean {
        val cal = java.util.Calendar.getInstance()
        val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
        if (hour !in 0..4) return false
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
        val lastShown = prefs.getString("last_night_shift_greeting_date_v1", null)
        if (lastShown == today) return false
        prefs.edit().putString("last_night_shift_greeting_date_v1", today).apply()
        return true
    }

    private fun tryTriggerSecretCode(raw: String): Boolean {
        return when (raw.trim()) {
            "07" -> {
                val newly = unlockSecretTheme(AppThemePreset.MADRID)
                if (newly) setThemePreset(AppThemePreset.MADRID)
                _easterEggEvent.value = com.example.ui.components.EasterEggTrigger(
                    event = com.example.ui.components.EasterEggEvent.REAL_MADRID,
                    unlockedTheme = if (newly) AppThemePreset.MADRID else null
                )
                true
            }
            "10" -> {
                val newly = unlockSecretTheme(AppThemePreset.BARCA)
                if (newly) setThemePreset(AppThemePreset.BARCA)
                _easterEggEvent.value = com.example.ui.components.EasterEggTrigger(
                    event = com.example.ui.components.EasterEggEvent.BARCELONA,
                    unlockedTheme = if (newly) AppThemePreset.BARCA else null
                )
                true
            }
            "2077" -> {
                val newly = unlockSecretTheme(AppThemePreset.CYBERPUNK)
                if (newly) setThemePreset(AppThemePreset.CYBERPUNK)
                _easterEggEvent.value = com.example.ui.components.EasterEggTrigger(
                    event = com.example.ui.components.EasterEggEvent.NEON_ARCADE,
                    unlockedTheme = if (newly) AppThemePreset.CYBERPUNK else null
                )
                true
            }
            "0000000000" -> {
                ScanSoundPlayer.playCashRegisterChaChing()
                val newly = unlockSecretTheme(AppThemePreset.RECEIPT)
                if (newly) setThemePreset(AppThemePreset.RECEIPT)
                _easterEggEvent.value = com.example.ui.components.EasterEggTrigger(
                    event = com.example.ui.components.EasterEggEvent.CHA_CHING,
                    unlockedTheme = if (newly) AppThemePreset.RECEIPT else null
                )
                true
            }
            "404" -> {
                ScanSoundPlayer.playActionError()
                _easterEggEvent.value = com.example.ui.components.EasterEggTrigger(
                    event = com.example.ui.components.EasterEggEvent.ERROR_404
                )
                true
            }
            else -> false
        }
    }

    private val _appUpdateState = MutableStateFlow(com.example.util.AppUpdateUiState())
    val appUpdateState: StateFlow<com.example.util.AppUpdateUiState> = _appUpdateState.asStateFlow()

    // Separate flow for one-time background v5 indexing progress (does not re-trigger filteredResultsFlow)
    private val _visualIndexingProgress = MutableStateFlow<Pair<Int, Int>?>(null)
    val visualIndexingProgress: StateFlow<Pair<Int, Int>?> = _visualIndexingProgress.asStateFlow()

    private val isAutoUpdateCheckInFlight = java.util.concurrent.atomic.AtomicBoolean(false)
    private var indicatorUpdateErrorResetJob: Job? = null

    private fun savePendingUpdateRelease(release: com.example.util.GitHubReleaseInfo?) {
        if (release == null) {
            prefs.edit().remove("pending_app_update_json_v1").apply()
        } else {
            prefs.edit()
                .putString("pending_app_update_json_v1", com.example.util.GitHubAppUpdater.serializeReleaseInfo(release))
                .apply()
        }
    }

    private fun loadPendingUpdateRelease(): com.example.util.GitHubReleaseInfo? =
        com.example.util.GitHubAppUpdater.deserializeReleaseInfo(
            prefs.getString("pending_app_update_json_v1", null)
        )

    private fun saveCachedLatestRelease(release: com.example.util.GitHubReleaseInfo?) {
        if (release == null) {
            prefs.edit().remove("cached_latest_release_json_v1").apply()
        } else {
            prefs.edit()
                .putString("cached_latest_release_json_v1", com.example.util.GitHubAppUpdater.serializeReleaseInfo(release))
                .apply()
        }
    }

    private fun loadCachedLatestRelease(): com.example.util.GitHubReleaseInfo? =
        com.example.util.GitHubAppUpdater.deserializeReleaseInfo(
            prefs.getString("cached_latest_release_json_v1", null)
        )

    private var lastSeenReleaseNotesTag: String?
        get() = prefs.getString("last_seen_release_notes_tag_v1", null)
        set(value) {
            if (value.isNullOrBlank()) {
                prefs.edit().remove("last_seen_release_notes_tag_v1").apply()
            } else {
                prefs.edit().putString("last_seen_release_notes_tag_v1", value).apply()
            }
        }

    private fun computeHasUnseenNotes(release: com.example.util.GitHubReleaseInfo?): Boolean {
        if (release == null || release.releaseNotes.isBlank()) return false
        val releaseNorm = com.example.util.GitHubAppUpdater.normalizeVersionString(release.tagName)
        val seenNorm = com.example.util.GitHubAppUpdater.normalizeVersionString(lastSeenReleaseNotesTag.orEmpty())
        return releaseNorm.isNotEmpty() && releaseNorm != seenNorm
    }

    private fun markReleaseNotesSeen(release: com.example.util.GitHubReleaseInfo?) {
        if (release != null && release.releaseNotes.isNotBlank()) {
            lastSeenReleaseNotesTag = com.example.util.GitHubAppUpdater.normalizeVersionString(release.tagName)
        }
        if (_appUpdateState.value.hasUnseenNotes) {
            _appUpdateState.value = _appUpdateState.value.copy(hasUnseenNotes = false)
        }
    }

    private var lastAutoUpdateCheckMs: Long
        get() = prefs.getLong("last_auto_update_check_ms_v1", 0L)
        set(value) { prefs.edit().putLong("last_auto_update_check_ms_v1", value).apply() }

    private var cachedUpdateEtag: String?
        get() = prefs.getString("github_update_etag_v1", null)
        set(value) { prefs.edit().putString("github_update_etag_v1", value).apply() }

    private val customDeviceNameFlow = MutableStateFlow(
        NearbyMeshManager.sanitizeDeviceName(
            prefs.getString("custom_device_name", null) ?: NearbyMeshManager.getDefaultDeviceName()
        )
    )
    private val itemToBeamFlow = MutableStateFlow<BarcodeItem?>(null)
    private val beamFeedbackFlow = MutableStateFlow<String?>(null)

    @Volatile
    private var lastUserActivityMs: Long = System.currentTimeMillis()
    private var isScreenOn: Boolean = true
    private var screenOffTimestampMs: Long = 0L

    private val _openSettingsInAdvancedPage = MutableStateFlow(false)
    val openSettingsInAdvancedPage: StateFlow<Boolean> = _openSettingsInAdvancedPage.asStateFlow()

    private val _openSettingsInItemMaintenance = MutableStateFlow(false)
    val openSettingsInItemMaintenance: StateFlow<Boolean> = _openSettingsInItemMaintenance.asStateFlow()

    private val _initialMaintenanceBarcode = MutableStateFlow<String?>(null)
    val initialMaintenanceBarcode: StateFlow<String?> = _initialMaintenanceBarcode.asStateFlow()

    private val _isAnalyticsOpen = MutableStateFlow(false)
    val isAnalyticsOpen: StateFlow<Boolean> = _isAnalyticsOpen.asStateFlow()

    // Dedicated Domain Managers
    private val analyticsManager = PosAnalyticsManager(
        repository = repository,
        scope = viewModelScope
    )

    private val syncCoordinator = PosSyncCoordinator(
        nearbyMeshManager = nearbyMeshManager,
        repository = repository,
        scope = viewModelScope,
        localDeviceId = localDeviceId,
        isMeshEnabledFlow = isMeshEnabledFlow,
        customDeviceNameFlow = customDeviceNameFlow,
        itemToBeamFlow = itemToBeamFlow,
        beamFeedbackFlow = beamFeedbackFlow,
        onUserActivity = ::recordUserActivity,
        onAnalyticsUpdated = { analyticsManager.refreshCurrentAnalytics() }
    )

    private val swipedDetailItemIds = mutableSetOf<Long>()
    private val deletedHistoryTermsInSession = mutableSetOf<String>()

    companion object {
        const val CATALOG_PAGE_SIZE = 50
        const val DEFAULT_MESH_AUTO_OFF_MINUTES = 5
        const val DEFAULT_SCAN_SCHEDULE_START_MINUTES = PosAnalyticsManager.DEFAULT_SCAN_SCHEDULE_START_MINUTES
        const val DEFAULT_SCAN_SCHEDULE_END_MINUTES = PosAnalyticsManager.DEFAULT_SCAN_SCHEDULE_END_MINUTES
        const val STATS_DELTA_BATCH_SIZE = PosSyncCoordinator.STATS_DELTA_BATCH_SIZE
        const val STATS_DELTA_INTER_BATCH_DELAY_MS = PosSyncCoordinator.STATS_DELTA_INTER_BATCH_DELAY_MS

        fun isTimeWithinScheduleWindow(
            currentMinutes: Int,
            startMinutes: Int,
            endMinutes: Int
        ): Boolean = PosAnalyticsManager.isTimeWithinScheduleWindow(
            currentMinutes = currentMinutes,
            startMinutes = startMinutes,
            endMinutes = endMinutes
        )

        fun shouldAutoTurnOffMesh(
            isMeshEnabled: Boolean,
            timeoutMinutes: Int,
            isScreenOn: Boolean,
            screenOffElapsedMs: Long,
            idleElapsedMs: Long,
            connectedPeersCount: Int,
            isBackgroundSyncActive: Boolean = false
        ): Boolean {
            if (!isMeshEnabled || timeoutMinutes <= 0 || isBackgroundSyncActive) return false
            val timeoutMs = timeoutMinutes * 60 * 1000L
            val screenOffExpired = !isScreenOn && screenOffElapsedMs >= timeoutMs
            val idleWithZeroPeersExpired = connectedPeersCount == 0 && idleElapsedMs >= timeoutMs
            return screenOffExpired || idleWithZeroPeersExpired
        }
    }

    // --- Streamlined Reactive StateFlow Slices ---

    private data class SearchFilterInputs(
        val query: String,
        val selectedCategory: String,
        val sortOrder: SortOrder,
        val visualState: VisualSearchState,
        val typoMaxChars: Int,
        val keywordGroups: List<KeywordGroup>
    )

    private data class CatalogSlice(
        val results: List<CatalogSearchResult>,
        val matchedCategoryShortcuts: List<CategorySearchShortcut>,
        val otherCategorySearchMatchesCount: Int,
        val totalMatchingResultsCount: Int,
        val visibleCatalogLimit: Int,
        val allItems: List<BarcodeItem>,
        val categories: List<CategoryEntity>,
        val recentlyDeletedItems: List<RecentlyDeletedItem>,
        val selectedCategory: String,
        val sortOrder: SortOrder
    )

    private data class ModalSelectionSlice(
        val visualState: VisualSearchState,
        val activeModal: ActiveModal,
        val selectionState: SelectionState,
        val selectedItem: BarcodeItem?,
        val editingItem: BarcodeItem?,
        val prefilledBarcode: String,
        val createDraft: CreateDraftState,
        val pendingBackup: BarcodeRepository.ParsedBackup?,
        val duplicateDeleteFeedback: String?,
        val showDuplicateConfirmDialog: Boolean,
        val initialCategoryForManager: CategoryEntity?
    )

    private data class PreferencesSlice(
        val themePreset: AppThemePreset,
        val isLightMode: Boolean,
        val typoMaxChars: Int,
        val priceEnabled: Boolean,
        val selectedCurrency: String,
        val notesEnabled: Boolean,
        val hiddenBarcodeEnabled: Boolean,
        val hiddenBarcodeNumber: String,
        val scanScheduleEnabled: Boolean,
        val scanScheduleStartMinutes: Int,
        val scanScheduleEndMinutes: Int,
        val vibrationEnabled: Boolean,
        val soundEffectsEnabled: Boolean,
        val isAdminMode: Boolean,
        val meshAutoOffMinutes: Int,
        val smartPhotoLoadingEnabled: Boolean,
        val showCategorySearchShortcuts: Boolean,
        val keywordGroups: List<KeywordGroup>
    )

    private val allItemsStateFlow = repository.allItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    private val allCategoriesStateFlow = combine(
        repository.allCategories,
        categoryCustomOrderFlow
    ) { rawCategories, customOrder ->
        sortCategoriesByCustomOrder(rawCategories, customOrder)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    private val searchAndFilterInputFlow = combine(
        _searchQuery,
        selectedCategoryFlow,
        sortOrderFlow,
        visualSearchFlow,
        combine(typoMaxCharsFlow, keywordGroupsFlow) { typoMaxChars, kwGroups -> typoMaxChars to kwGroups }
    ) { query, selectedCategory, sortOrder, visualState, (typoMaxChars, kwGroups) ->
        SearchFilterInputs(query, selectedCategory, sortOrder, visualState, typoMaxChars, kwGroups)
    }

    private val filteredResultsFlow = combine(
        allItemsStateFlow,
        searchAndFilterInputFlow
    ) { items, inputs ->
        computeFilteredCatalogResults(items, inputs)
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    private val catalogSliceFlow = combine(
        combine(filteredResultsFlow, visibleCatalogLimitFlow, _searchQuery) { allMatching, limit, query ->
            Triple(allMatching, limit, query)
        },
        allItemsStateFlow,
        allCategoriesStateFlow,
        repository.recentlyDeletedItems,
        combine(selectedCategoryFlow, sortOrderFlow, showCategorySearchShortcutsFlow) { selCat, sort, showShortcuts ->
            Triple(selCat, sort, showShortcuts)
        }
    ) { (allMatching, visibleLimit, query), allItems, categories, recentlyDeleted, (selectedCategory, sortOrder, showShortcuts) ->
        val safeLimit = visibleLimit.coerceAtLeast(CATALOG_PAGE_SIZE)
        val paginatedResults = if (allMatching.size > safeLimit) {
            allMatching.take(safeLimit)
        } else {
            allMatching
        }
        val shortcuts = if (showShortcuts) {
            computeMatchedCategoryShortcuts(
                rawQuery = query,
                categories = categories,
                allItems = allItems
            )
        } else {
            emptyList()
        }
        val otherCategoryMatchesCount = if (query.isNotBlank() && selectedCategory.isNotBlank()) {
            allMatching.count { !it.item.category.equals(selectedCategory, ignoreCase = true) }
        } else {
            0
        }
        CatalogSlice(
            results = paginatedResults,
            matchedCategoryShortcuts = shortcuts,
            otherCategorySearchMatchesCount = otherCategoryMatchesCount,
            totalMatchingResultsCount = allMatching.size,
            visibleCatalogLimit = safeLimit,
            allItems = allItems,
            categories = categories,
            recentlyDeletedItems = recentlyDeleted,
            selectedCategory = selectedCategory,
            sortOrder = sortOrder
        )
    }

    private val modalSelectionSliceFlow = combine(
        combine(visualSearchFlow, activeModalFlow, selectionStateFlow) { v, m, s -> Triple(v, m, s) },
        combine(selectedItemFlow, editingItemFlow) { sel, edit -> sel to edit },
        combine(prefilledBarcodeFlow, createDraftFlow, pendingBackupFlow) { p, d, b -> Triple(p, d, b) },
        combine(duplicateFeedbackFlow, showDuplicateConfirmFlow, initialCategoryForManagerFlow) { msg, conf, cat ->
            Triple(msg, conf, cat)
        }
    ) { (visualState, activeModal, selState), (selectedItem, editingItem), (prefill, draft, backup), (dupMsg, dupConf, initCat) ->
        ModalSelectionSlice(
            visualState = visualState,
            activeModal = activeModal,
            selectionState = selState,
            selectedItem = selectedItem,
            editingItem = editingItem,
            prefilledBarcode = prefill,
            createDraft = draft,
            pendingBackup = backup,
            duplicateDeleteFeedback = dupMsg,
            showDuplicateConfirmDialog = dupConf,
            initialCategoryForManager = initCat
        )
    }

    private val preferencesSliceFlow = combine(
        combine(themePresetFlow, isLightModeFlow, typoMaxCharsFlow) { t, l, typo -> Triple(t, l, typo) },
        combine(priceEnabledFlow, selectedCurrencyFlow, notesEnabledFlow) { p, c, n -> Triple(p, c, n) },
        combine(hiddenBarcodeEnabledFlow, hiddenBarcodeNumberFlow) { hEn, hNum -> hEn to hNum },
        combine(scanScheduleEnabledFlow, scanScheduleStartMinutesFlow, scanScheduleEndMinutesFlow) { sEn, sStart, sEnd ->
            Triple(sEn, sStart, sEnd)
        },
        combine(
            vibrationEnabledFlow,
            soundEffectsEnabledFlow,
            isAdminModeFlow,
            meshAutoOffMinutesFlow,
            combine(smartPhotoLoadingEnabledFlow, showCategorySearchShortcutsFlow, keywordGroupsFlow) { sp, showCat, kw ->
                Triple(sp, showCat, kw)
            }
        ) { vib, snd, admin, autoOff, (smartPhoto, showCat, kwGroups) ->
            PreferencesTail(vib, snd, admin, autoOff, smartPhoto, showCat, kwGroups)
        }
    ) { (theme, lightMode, typo), (priceEn, currency, notesEn), (hidEn, hidNum), (schEn, schStart, schEnd), tail ->
        PreferencesSlice(
            themePreset = theme,
            isLightMode = lightMode,
            typoMaxChars = typo,
            priceEnabled = priceEn,
            selectedCurrency = currency,
            notesEnabled = notesEn,
            hiddenBarcodeEnabled = hidEn,
            hiddenBarcodeNumber = hidNum,
            scanScheduleEnabled = schEn,
            scanScheduleStartMinutes = schStart,
            scanScheduleEndMinutes = schEnd,
            vibrationEnabled = tail.vibrationEnabled,
            soundEffectsEnabled = tail.soundEffectsEnabled,
            isAdminMode = tail.isAdminMode,
            meshAutoOffMinutes = tail.meshAutoOffMinutes,
            smartPhotoLoadingEnabled = tail.smartPhotoLoadingEnabled,
            showCategorySearchShortcuts = tail.showCategorySearchShortcuts,
            keywordGroups = tail.keywordGroups
        )
    }

    private data class PreferencesTail(
        val vibrationEnabled: Boolean,
        val soundEffectsEnabled: Boolean,
        val isAdminMode: Boolean,
        val meshAutoOffMinutes: Int,
        val smartPhotoLoadingEnabled: Boolean,
        val showCategorySearchShortcuts: Boolean,
        val keywordGroups: List<KeywordGroup>
    )

    // Focused slice flows so callers (like MainActivity or individual modals) only recompose when their slice changes
    val meshState: StateFlow<com.example.ui.managers.MeshUiSlice> get() = syncCoordinator.meshStateFlow
    val analyticsState: StateFlow<com.example.ui.managers.AnalyticsUiSlice> get() = analyticsManager.analyticsStateFlow

    val rootState: StateFlow<RootUiState> = combine(
        effectiveThemePresetFlow,
        isLightModeFlow,
        appLanguageFlow
    ) { themePreset, isLightMode, appLanguage ->
        RootUiState(
            themePreset = themePreset,
            isLightMode = isLightMode,
            appLanguage = appLanguage
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = RootUiState(
                themePreset = effectiveThemePresetFlow.value,
                isLightMode = isLightModeFlow.value,
                appLanguage = appLanguageFlow.value
            )
        )

    // Eagerly kept active so switching to another app to copy product info never resets UI state
    val uiState: StateFlow<PosUiState> = combine(
        catalogSliceFlow,
        modalSelectionSliceFlow,
        preferencesSliceFlow,
        analyticsManager.analyticsStateFlow,
        syncCoordinator.meshStateFlow
    ) { catalog, modalSel, prefsSlice, analytics, meshState ->
        val validCategory = if (
            catalog.selectedCategory.isNotBlank() &&
            catalog.categories.none { it.name.equals(catalog.selectedCategory, ignoreCase = true) }
        ) {
            ""
        } else {
            catalog.selectedCategory
        }

        val remainingCatalogCount = (catalog.totalMatchingResultsCount - catalog.results.size).coerceAtLeast(0)

        PosUiState(
            results = catalog.results,
            matchedCategoryShortcuts = catalog.matchedCategoryShortcuts,
            otherCategorySearchMatchesCount = catalog.otherCategorySearchMatchesCount,
            totalMatchingResultsCount = catalog.totalMatchingResultsCount,
            visibleCatalogLimit = catalog.visibleCatalogLimit,
            hasMoreCatalogItems = remainingCatalogCount > 0,
            remainingCatalogItemsCount = remainingCatalogCount,
            allItems = catalog.allItems,
            totalItemsCount = catalog.allItems.size,
            categories = catalog.categories,
            selectedCategory = validCategory,
            sortOrder = catalog.sortOrder,
            visualSearchState = modalSel.visualState,
            activeModal = modalSel.activeModal,
            selectedItem = modalSel.selectedItem?.let { s ->
                catalog.allItems.find { it.id == s.id } ?: s
            },
            editingItem = modalSel.editingItem,
            prefilledBarcode = modalSel.prefilledBarcode,
            createDraft = modalSel.createDraft,
            themePreset = prefsSlice.themePreset,
            isLightMode = prefsSlice.isLightMode,
            selectionState = modalSel.selectionState,
            pendingBackup = modalSel.pendingBackup,
            duplicateDeleteFeedback = modalSel.duplicateDeleteFeedback,
            showDuplicateConfirmDialog = modalSel.showDuplicateConfirmDialog,
            initialCategoryForManager = modalSel.initialCategoryForManager,
            typoMaxChars = prefsSlice.typoMaxChars,
            priceEnabled = prefsSlice.priceEnabled,
            selectedCurrency = prefsSlice.selectedCurrency,
            notesEnabled = prefsSlice.notesEnabled,
            hiddenBarcodeEnabled = prefsSlice.hiddenBarcodeEnabled,
            hiddenBarcodeNumber = prefsSlice.hiddenBarcodeNumber,
            scanScheduleEnabled = prefsSlice.scanScheduleEnabled,
            scanScheduleStartMinutes = prefsSlice.scanScheduleStartMinutes,
            scanScheduleEndMinutes = prefsSlice.scanScheduleEndMinutes,
            vibrationEnabled = prefsSlice.vibrationEnabled,
            soundEffectsEnabled = prefsSlice.soundEffectsEnabled,
            isAdminMode = prefsSlice.isAdminMode,
            meshAutoOffMinutes = prefsSlice.meshAutoOffMinutes,
            smartPhotoLoadingEnabled = prefsSlice.smartPhotoLoadingEnabled,
            keywordGroups = prefsSlice.keywordGroups,
            recentlyDeletedItems = catalog.recentlyDeletedItems,
            isMeshEnabled = meshState.isMeshEnabled,
            customDeviceName = meshState.customDeviceName,
            isMeshAdvertising = meshState.isMeshAdvertising,
            isMeshDiscovering = meshState.isMeshDiscovering,
            connectedPeers = meshState.connectedPeers,
            incomingSharedItem = meshState.incomingSharedItem,
            incomingSharedItems = meshState.incomingSharedItems,
            incomingPayloadQueueCount = meshState.incomingPayloadQueueCount,
            receivedBeamHistory = meshState.receivedBeamHistory,
            itemToBeam = meshState.itemToBeam,
            beamFeedbackMessage = meshState.beamFeedbackMessage,
            catalogSyncProgress = meshState.catalogSyncProgress,
            incomingUnifiedSyncOffer = meshState.incomingUnifiedSyncOffer,
            isApplyingUnifiedSyncOffer = meshState.isApplyingUnifiedSyncOffer,
            incomingSyncTransferProgress = meshState.incomingSyncTransferProgress,
            knownMeshPeers = meshState.knownMeshPeers,
            roomConfig = meshState.roomConfig,
            analyticsTopItems = analytics.topItems,
            analyticsWeeklyChart = analytics.weeklyChart,
            analyticsWeekRangeLabel = analytics.weekRangeLabel,
            analyticsCurrentWeekOffset = analytics.weekOffset,
            selectedAnalyticsDate = analytics.selectedDate,
            analyticsDailySummary = analytics.dailySummary,
            adminMaintenanceCommands = meshState.maintenanceCommands,
            maintenanceSyncBadgeState = meshState.maintenanceSyncBadgeState,
            showCategorySearchShortcuts = prefsSlice.showCategorySearchShortcuts,
            beamTrayState = meshState.beamTrayState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PosUiState(
            themePreset = themePresetFlow.value,
            isLightMode = isLightModeFlow.value,
            typoMaxChars = typoMaxCharsFlow.value,
            priceEnabled = priceEnabledFlow.value,
            selectedCurrency = selectedCurrencyFlow.value,
            notesEnabled = notesEnabledFlow.value,
            hiddenBarcodeEnabled = hiddenBarcodeEnabledFlow.value,
            hiddenBarcodeNumber = hiddenBarcodeNumberFlow.value,
            scanScheduleEnabled = scanScheduleEnabledFlow.value,
            scanScheduleStartMinutes = scanScheduleStartMinutesFlow.value,
            scanScheduleEndMinutes = scanScheduleEndMinutesFlow.value,
            vibrationEnabled = vibrationEnabledFlow.value,
            soundEffectsEnabled = soundEffectsEnabledFlow.value,
            isAdminMode = isAdminModeFlow.value,
            meshAutoOffMinutes = meshAutoOffMinutesFlow.value,
            smartPhotoLoadingEnabled = smartPhotoLoadingEnabledFlow.value,
            showCategorySearchShortcuts = showCategorySearchShortcutsFlow.value,
            keywordGroups = keywordGroupsFlow.value,
            recentlyDeletedItems = repository.recentlyDeletedItems.value,
            isMeshEnabled = isMeshEnabledFlow.value,
            customDeviceName = customDeviceNameFlow.value,
            incomingSharedItem = nearbyMeshManager.pendingIncomingQueue.value.firstOrNull(),
            incomingSharedItems = nearbyMeshManager.pendingIncomingQueue.value,
            incomingPayloadQueueCount = nearbyMeshManager.pendingIncomingQueue.value.size,
            receivedBeamHistory = nearbyMeshManager.receivedBeamHistory.value,
            beamTrayState = syncCoordinator.beamTrayStateFlow.value,
            knownMeshPeers = nearbyMeshManager.knownMeshPeers.value,
            roomConfig = nearbyMeshManager.roomConfig.value,
            selectedAnalyticsDate = analyticsManager.selectedAnalyticsDateFlow.value
        )
    )

    init {
        VisualFeatureExtractor.initialize(application)
        FuzzySearchEngine.setKeywordGroups(keywordGroupsFlow.value)
        ScanSoundPlayer.initialize(
            context = application,
            soundEnabled = soundEffectsEnabledFlow.value,
            vibrateEnabled = vibrationEnabledFlow.value
        )
        viewModelScope.launch {
            nearbyMeshManager.isLocalAdminMode.collect { isAdmin ->
                isAdminModeFlow.value = isAdmin
            }
        }
        if (!prefs.getBoolean("legacy_thumbs_cleaned_v1", false)) {
            viewModelScope.launch {
                repository.cleanupLegacyGeneratedThumbnails()
                prefs.edit().putBoolean("legacy_thumbs_cleaned_v1", true).apply()
            }
        }
        viewModelScope.launch {
            repository.purgeExpiredRecentlyDeletedItems()
        }
        val savedRelease = loadPendingUpdateRelease()
        val cachedLatest = loadCachedLatestRelease()
        if (savedRelease != null && com.example.util.GitHubAppUpdater.isNewerVersion(savedRelease.tagName, com.example.BuildConfig.VERSION_NAME)) {
            _appUpdateState.value = com.example.util.AppUpdateUiState(
                phase = com.example.util.AppUpdatePhase.AVAILABLE,
                release = savedRelease,
                showDialog = false,
                hasUnseenNotes = computeHasUnseenNotes(savedRelease)
            )
        } else {
            if (savedRelease != null) {
                saveCachedLatestRelease(savedRelease)
                savePendingUpdateRelease(null)
                com.example.util.GitHubAppUpdater.clearCachedUpdateApks(getApplication())
            }
            val currentRelease = savedRelease ?: cachedLatest
            if (currentRelease != null) {
                _appUpdateState.value = com.example.util.AppUpdateUiState(
                    phase = com.example.util.AppUpdatePhase.IDLE,
                    release = currentRelease,
                    showDialog = false,
                    hasUnseenNotes = computeHasUnseenNotes(currentRelease)
                )
            }
        }
        checkForUpdatesIfDue()
        // Pre-load existing v8 embeddings into RAM and reactively index newly synced/imported photos
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val attemptedKeys = HashSet<String>()
            repository.allItems.collect { allItems ->
                VisualFeatureExtractor.prewarmDualEmbeddings(allItems)
                if (!NeuralImageEmbedder.isAvailable(app)) return@collect
                val itemsToUpgrade = allItems.filter { item ->
                    item.imagePath.isNotBlank() &&
                        !item.featureVectorCsv.startsWith(VisualFeatureExtractor.VERSION_V8_PREFIX) &&
                        attemptedKeys.add("${item.id}:${item.imagePath}")
                }
                if (itemsToUpgrade.isEmpty()) return@collect
                val total = itemsToUpgrade.size
                _visualIndexingProgress.value = 0 to total
                try {
                    itemsToUpgrade.forEachIndexed { index, item ->
                        runCatching {
                            val bmp = VisualFeatureExtractor.loadBitmapFromPath(item.imagePath, app) ?: return@runCatching
                            val dual = VisualFeatureExtractor.extractDualEmbedding(bmp, app)
                            if (dual.isNeural) {
                                // Cache immediately so it is searchable in RAM right away
                                VisualFeatureExtractor.putCachedDualEmbedding(item, dual)
                                val encoded = VisualFeatureExtractor.dualEmbeddingToStoredString(dual)
                                if (encoded.startsWith(VisualFeatureExtractor.VERSION_V8_PREFIX)) {
                                    repository.updateItem(item.copy(featureVectorCsv = encoded))
                                }
                            }
                        }
                        val done = index + 1
                        if (done % 4 == 0 || done == total) {
                            _visualIndexingProgress.value = done to total
                        }
                        kotlinx.coroutines.yield()
                    }
                } finally {
                    _visualIndexingProgress.value = null
                }
            }
        }
        viewModelScope.launch(Dispatchers.Default) {
            var lastPrewarmedFingerprint: Int? = null
            combine(repository.allItems, smartPhotoLoadingEnabledFlow) { items, smartPhotoLoading ->
                items to smartPhotoLoading
            }.collectLatest { (items, smartPhotoLoading) ->
                if (!smartPhotoLoading || items.size < 30) {
                    val initialItemsToPrewarm = items.take(CATALOG_PAGE_SIZE)
                    val photoFingerprint = initialItemsToPrewarm.fold(if (smartPhotoLoading) 1 else 0) { acc, item ->
                        31 * (31 * acc + item.id.hashCode()) + item.imagePath.hashCode()
                    }
                    if (photoFingerprint != lastPrewarmedFingerprint) {
                        lastPrewarmedFingerprint = photoFingerprint
                        VisualFeatureExtractor.prewarmThumbnails(initialItemsToPrewarm)
                    }
                } else {
                    lastPrewarmedFingerprint = null
                }
            }
        }
        // Automatically save meaningful search queries after a brief typing pause
        viewModelScope.launch {
            _searchQuery.collectLatest { raw ->
                val trimmed = raw.trim()
                if (trimmed.length >= 2) {
                    delay(1400)
                    if (_searchQuery.value.trim() == trimmed && uiState.value.results.isNotEmpty()) {
                        recordSearchHistory(trimmed)
                    }
                }
            }
        }
        syncCoordinator.attachCallbacks(
            localItemsProvider = { uiState.value.allItems },
            localCategoriesProvider = { uiState.value.categories },
            localKeywordGroupsProvider = { keywordGroupsFlow.value },
            onExecuteLocalDelete = ::executeLocalDeleteByBarcode,
            onExecuteLocalOverwrite = ::executeLocalOverwriteCommand
        )
        if (isMeshEnabledFlow.value &&
            NearbyPermissionsHelper.hasRequiredNearbyPermissions(application) &&
            NearbyPermissionsHelper.isBluetoothEnabled(application) &&
            NearbyPermissionsHelper.isWifiEnabled(application)
        ) {
            viewModelScope.launch {
                delay(600L)
                if (isMeshEnabledFlow.value &&
                    NearbyPermissionsHelper.hasRequiredNearbyPermissions(application) &&
                    NearbyPermissionsHelper.isBluetoothEnabled(application) &&
                    NearbyPermissionsHelper.isWifiEnabled(application)
                ) {
                    nearbyMeshManager.startMesh(customDeviceNameFlow.value)
                }
            }
        } else if (isMeshEnabledFlow.value) {
            isMeshEnabledFlow.value = false
        }
        // Background Battery-Saver Inactivity & Screen-Off Auto-Off Watchdog for Offline Beam
        viewModelScope.launch {
            while (true) {
                delay(10_000L)
                val timeoutMin = meshAutoOffMinutesFlow.value
                val now = System.currentTimeMillis()
                val isBackgroundSyncActive = syncCoordinator.isAnyTransferOrSyncActive
                if (isMeshEnabledFlow.value && isBackgroundSyncActive) {
                    // Defer auto-turn-off while sync/transfer is active and give a fresh timeout window afterward
                    lastUserActivityMs = now
                    if (!isScreenOn) {
                        screenOffTimestampMs = now
                    }
                    continue
                }
                val idleMs = (now - lastUserActivityMs).coerceAtLeast(0L)
                val screenOffElapsedMs = if (!isScreenOn && screenOffTimestampMs > 0L) {
                    (now - screenOffTimestampMs).coerceAtLeast(0L)
                } else {
                    0L
                }
                val connectedPeersCount = nearbyMeshManager.connectedPeers.value.size
                if (shouldAutoTurnOffMesh(
                        isMeshEnabled = isMeshEnabledFlow.value,
                        timeoutMinutes = timeoutMin,
                        isScreenOn = isScreenOn,
                        screenOffElapsedMs = screenOffElapsedMs,
                        idleElapsedMs = idleMs,
                        connectedPeersCount = connectedPeersCount,
                        isBackgroundSyncActive = false
                    )
                ) {
                    toggleMesh(false)
                    val msg = if (isArabicUi()) {
                        val arReason = if (!isScreenOn) "الشاشة مغلقة" else "بدون اتصال"
                        "تم إيقاف الاتصال القريب لتوفير البطارية (${isolateLtr("$timeoutMin")} د — $arReason)"
                    } else {
                        val reason = if (!isScreenOn) "screen off" else "inactivity with 0 connected peers"
                        "Offline Beam turned off to save battery ($timeoutMin min $reason)"
                    }
                    syncCoordinator.showTemporaryBeamFeedback(
                        message = msg,
                        durationMs = 3500L,
                        matchPrefix = beamTurnedOffPrefix()
                    )
                }
            }
        }
        analyticsManager.loadDailyAnalytics()
        analyticsManager.loadWeeklyChart(0)
    }

    override fun onCleared() {
        super.onCleared()
        syncCoordinator.detachCallbacks()
        if (!isMeshEnabledFlow.value) {
            nearbyMeshManager.stopMesh()
        }
    }

    private fun computeFilteredCatalogResults(
        items: List<BarcodeItem>,
        inputs: SearchFilterInputs
    ): List<CatalogSearchResult> {
        val query = inputs.query
        val selectedCategory = inputs.selectedCategory
        val sortOrder = inputs.sortOrder
        val visualState = inputs.visualState
        val typoMaxChars = inputs.typoMaxChars

        val categoryFiltered = if (selectedCategory.isBlank()) {
            items
        } else {
            items.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }

        return when {
            visualState.isActive && (
                visualState.queryDualProbes.isNotEmpty() ||
                    visualState.queryVector.isNotEmpty()
                ) -> {
                computeVisualSearchResults(
                    items = items,
                    categoryFiltered = categoryFiltered,
                    selectedCategory = selectedCategory,
                    visualState = visualState
                )
            }
            query.isNotBlank() -> {
                val allMatches = FuzzySearchEngine.search(
                    items = items,
                    rawQuery = query,
                    maxTypoChars = typoMaxChars
                )
                if (selectedCategory.isBlank()) {
                    allMatches
                } else {
                    val (inCategoryMatches, otherCategoryMatches) = allMatches.partition {
                        it.item.category.equals(selectedCategory, ignoreCase = true)
                    }
                    inCategoryMatches + otherCategoryMatches
                }
            }
            else -> {
                val sorted = when (sortOrder) {
                    SortOrder.MOST_USED -> categoryFiltered.sortedWith(
                        compareByDescending<BarcodeItem> { it.usageCount }
                            .thenByDescending { it.lastUsedAt }
                            .thenByDescending { it.createdAt }
                    )
                    SortOrder.NEWEST -> categoryFiltered.sortedByDescending { it.createdAt }
                    SortOrder.OLDEST -> categoryFiltered.sortedBy { it.createdAt }
                    SortOrder.NAME_ASC -> categoryFiltered.sortedBy { it.name.lowercase() }
                }
                sorted.map { CatalogSearchResult(it, fuzzyScore = 1f) }
            }
        }
    }

    // --- Analytics & Scan Schedule Delegation ---

    fun isWithinScheduledHours(nowMs: Long = System.currentTimeMillis()): Boolean {
        return analyticsManager.isWithinScheduledHours(
            nowMs = nowMs,
            scheduleEnabled = scanScheduleEnabledFlow.value,
            startMinutes = scanScheduleStartMinutesFlow.value,
            endMinutes = scanScheduleEndMinutesFlow.value
        )
    }

    private fun scheduleScanCountingThreshold(item: BarcodeItem, delayMs: Long) {
        analyticsManager.scheduleScanCountingThreshold(
            item = item,
            delayMs = delayMs,
            localDeviceId = localDeviceId,
            isWithinSchedule = ::isWithinScheduledHours,
            onItemRefreshed = { refreshedItem ->
                if (selectedItemFlow.value?.id == item.id) {
                    selectedItemFlow.value = refreshedItem
                }
            },
            onStatsChanged = {}
        )
    }

    private fun cancelScanCountingThreshold() {
        analyticsManager.cancelScanCountingThreshold()
    }

    fun loadDailyAnalytics(dateStr: String) {
        analyticsManager.loadDailyAnalytics(dateStr)
    }

    fun loadWeeklyChart(weekOffset: Int) {
        analyticsManager.loadWeeklyChart(weekOffset)
    }

    suspend fun getTopItemsForDateRange(startDate: String, endDate: String): List<BarcodeItem> {
        return analyticsManager.getTopItemsForDateRange(startDate, endDate)
    }

    fun selectAnalyticsDate(dateStr: String) {
        analyticsManager.selectAnalyticsDate(dateStr)
    }

    fun setAnalyticsWeekOffset(offset: Int) {
        analyticsManager.setAnalyticsWeekOffset(offset)
    }

    fun openAnalyticsDashboard() {
        analyticsManager.refreshCurrentAnalytics()
        if (activeModalFlow.value != ActiveModal.THEME_SETTINGS) {
            _openSettingsInAdvancedPage.value = true
            _isAnalyticsOpen.value = true
            activeModalFlow.value = ActiveModal.THEME_SETTINGS
        }
    }

    fun closeAnalyticsDashboard() {
        _isAnalyticsOpen.value = false
    }

    // --- P2P Sync & Mesh Delegation ---

    fun triggerManualStatsSync() {
        syncCoordinator.triggerManualStatsSync()
    }

    internal suspend fun sendStatsDeltaBatches(
        endpointId: String,
        targetPeerId: String,
        events: List<com.example.data.ScanEventEntity>,
        overallMaxSeq: Long
    ) {
        syncCoordinator.sendStatsDeltaBatches(
            endpointId = endpointId,
            targetPeerId = targetPeerId,
            events = events,
            overallMaxSeq = overallMaxSeq
        )
    }

    fun syncStatsWithConnectedPeer(endpointId: String, persistentPeerId: String) {
        syncCoordinator.syncStatsWithConnectedPeer(endpointId, persistentPeerId)
    }

    internal fun handleIncomingStatsSyncPayload(endpointId: String, payloadStr: String) {
        syncCoordinator.handleIncomingStatsSyncPayload(endpointId, payloadStr)
    }

    fun onScreenOff() {
        isScreenOn = false
        screenOffTimestampMs = System.currentTimeMillis()
    }

    fun onScreenOn() {
        isScreenOn = true
        recordUserActivity()
    }

    fun recordUserActivity() {
        lastUserActivityMs = System.currentTimeMillis()
    }

    // --- Preferences & Feature Toggles ---

    fun setThemePreset(preset: AppThemePreset) {
        themePresetFlow.value = preset
        prefs.edit().putString("theme_preset_v2", preset.id).apply()
        effectiveThemePresetFlow.value = if (preset == AppThemePreset.RANDOM) {
            val candidates = AppThemePreset.availableConcretePresets(_unlockedSecretThemes.value)
            val currentEffective = effectiveThemePresetFlow.value
            val filtered = if (candidates.size > 1) candidates.filter { it != currentEffective } else candidates
            filtered.randomOrNull() ?: AppThemePreset.GRAPHITE
        } else {
            preset
        }
        ScanSoundPlayer.playSoftClick()
    }

    fun setLightMode(enabled: Boolean) {
        isLightModeFlow.value = enabled
        prefs.edit().putBoolean("is_light_mode", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setTypoMaxChars(count: Int) {
        val clamped = count.coerceIn(0, 5)
        typoMaxCharsFlow.value = clamped
        prefs.edit().putInt("search_typo_max_chars", clamped).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setPriceEnabled(enabled: Boolean) {
        priceEnabledFlow.value = enabled
        prefs.edit().putBoolean("price_enabled", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setSelectedCurrency(currency: String) {
        val clean = currency.trim().uppercase()
        selectedCurrencyFlow.value = clean
        prefs.edit().putString("selected_currency", clean).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setNotesEnabled(enabled: Boolean) {
        notesEnabledFlow.value = enabled
        prefs.edit().putBoolean("notes_enabled", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setHiddenBarcodeEnabled(enabled: Boolean) {
        hiddenBarcodeEnabledFlow.value = enabled
        prefs.edit().putBoolean("hidden_barcode_enabled", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setHiddenBarcodeNumber(number: String) {
        val clean = number.trim()
        hiddenBarcodeNumberFlow.value = clean
        prefs.edit().putString("hidden_barcode_number", clean).apply()
    }

    fun setScanScheduleEnabled(enabled: Boolean) {
        scanScheduleEnabledFlow.value = enabled
        prefs.edit().putBoolean("scan_schedule_enabled", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setScanScheduleStartMinutes(minutesFromMidnight: Int) {
        val clamped = minutesFromMidnight.coerceIn(0, 24 * 60 - 1)
        scanScheduleStartMinutesFlow.value = clamped
        prefs.edit().putInt("scan_schedule_start_minutes", clamped).apply()
    }

    fun setScanScheduleEndMinutes(minutesFromMidnight: Int) {
        val clamped = minutesFromMidnight.coerceIn(0, 24 * 60 - 1)
        scanScheduleEndMinutesFlow.value = clamped
        prefs.edit().putInt("scan_schedule_end_minutes", clamped).apply()
    }

    fun openMeshRoomSetupModal() {
        recordUserActivity()
        activeModalFlow.value = ActiveModal.MESH_ROOM_SETUP
    }

    fun createPeerRoom(deviceName: String): Boolean {
        if (!setCustomDeviceName(deviceName)) return false
        nearbyMeshManager.createPeerRoom()
        isAdminModeFlow.value = nearbyMeshManager.isLocalAdminMode.value
        ScanSoundPlayer.playSoftClick()
        syncCoordinator.showTemporaryBeamFeedback("Peer Room created. Share QR or code to connect.", 3000L)
        return true
    }

    fun createManagedStore(deviceName: String, localPin: String): Result<Unit> {
        if (!setCustomDeviceName(deviceName)) {
            return Result.failure(IllegalArgumentException("Register name must be 3 to 12 characters."))
        }
        return nearbyMeshManager.createManagedStore(localPin).map {
            isAdminModeFlow.value = nearbyMeshManager.isLocalAdminMode.value
            ScanSoundPlayer.playSoftClick()
            syncCoordinator.showTemporaryBeamFeedback("Managed Store created.", 3000L)
        }
    }

    fun joinRoomOrStoreFromQr(deviceName: String, rawQr: String): Result<com.example.mesh.MeshRoomMode> {
        if (!setCustomDeviceName(deviceName)) {
            return Result.failure(IllegalArgumentException("Register name must be 3 to 12 characters."))
        }
        return nearbyMeshManager.joinRoomOrStoreFromQr(rawQr).also { result ->
            if (result.isSuccess) {
                isAdminModeFlow.value = nearbyMeshManager.isLocalAdminMode.value
                ScanSoundPlayer.playSoftClick()
                val label = if (result.getOrNull() == com.example.mesh.MeshRoomMode.MANAGED_STORE_CASHIER) {
                    "Joined Managed Store."
                } else {
                    "Joined Peer Room."
                }
                syncCoordinator.showTemporaryBeamFeedback(label, 3000L)
            }
        }
    }

    fun joinRoomByTypedCode(deviceName: String, rawCode: String): Result<com.example.mesh.MeshRoomMode> {
        if (!setCustomDeviceName(deviceName)) {
            return Result.failure(IllegalArgumentException("Register name must be 3 to 12 characters."))
        }
        return nearbyMeshManager.joinRoomByTypedCode(rawCode).also { result ->
            if (result.isSuccess) {
                isAdminModeFlow.value = nearbyMeshManager.isLocalAdminMode.value
                ScanSoundPlayer.playSoftClick()
                syncCoordinator.showTemporaryBeamFeedback("Room code saved. Enable Mesh to connect.", 3200L)
            }
        }
    }

    fun cloneAdminFromQr(deviceName: String, rawQr: String, newLocalPin: String): Result<Unit> {
        if (!setCustomDeviceName(deviceName)) {
            return Result.failure(IllegalArgumentException("Register name must be 3 to 12 characters."))
        }
        return nearbyMeshManager.cloneAdminFromQr(rawQr, newLocalPin).map {
            isAdminModeFlow.value = nearbyMeshManager.isLocalAdminMode.value
            ScanSoundPlayer.playSoftClick()
            syncCoordinator.showTemporaryBeamFeedback("Admin role cloned to this device.", 3200L)
        }
    }

    fun verifyLocalAdminPin(pin: String): Boolean = nearbyMeshManager.verifyLocalAdminPin(pin)

    fun updateLocalAdminPin(currentPin: String, newPin: String): Boolean =
        nearbyMeshManager.updateLocalAdminPin(currentPin, newPin)

    fun getCashierJoinQrPayload(): String = nearbyMeshManager.getCashierJoinQrPayload()

    fun getPeerRoomQrPayload(): String = nearbyMeshManager.getPeerRoomQrPayload()

    fun getAdminCloneQrPayload(): String = nearbyMeshManager.getAdminCloneQrPayload()

    fun rotateStoreCode(): Boolean {
        recordUserActivity()
        val ok = nearbyMeshManager.rotateStoreCode()
        if (ok) ScanSoundPlayer.playSoftClick() else ScanSoundPlayer.playActionError()
        return ok
    }

    fun leaveCurrentRoom() {
        recordUserActivity()
        nearbyMeshManager.leaveCurrentRoom()
        isAdminModeFlow.value = false
        if (isMeshEnabledFlow.value) {
            isMeshEnabledFlow.value = false
            prefs.edit().putBoolean("mesh_enabled", false).apply()
        }
        ScanSoundPlayer.playSoftClick()
        syncCoordinator.showTemporaryBeamFeedback("Left room. Local catalog & stats kept.", 3000L)
    }

    fun setAutoCheckUpdatesEnabled(enabled: Boolean) {
        autoCheckUpdatesFlow.value = enabled
        prefs.edit().putBoolean("auto_check_updates_v1", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun checkForUpdatesIfDue() {
        if (!autoCheckUpdatesFlow.value) return
        val currentPhase = _appUpdateState.value.phase
        if (currentPhase == com.example.util.AppUpdatePhase.CHECKING ||
            currentPhase == com.example.util.AppUpdatePhase.DOWNLOADING ||
            currentPhase == com.example.util.AppUpdatePhase.AVAILABLE ||
            currentPhase == com.example.util.AppUpdatePhase.READY_TO_INSTALL ||
            currentPhase == com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION
        ) return
        val now = System.currentTimeMillis()
        if (now - lastAutoUpdateCheckMs < com.example.util.GitHubAppUpdater.AUTO_CHECK_INTERVAL_MS) return
        if (!isAutoUpdateCheckInFlight.compareAndSet(false, true)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                runUpdateCheck(isManual = false)
            } finally {
                isAutoUpdateCheckInFlight.set(false)
            }
        }
    }

    private fun isArabicUi(): Boolean = appLanguageFlow.value == AppLanguage.ARABIC

    private fun upToDateMessage(version: String): String =
        if (isArabicUi()) "التطبيق محدّث (${isolateLtr("v$version")})" else "Up to date (v$version)"

    private fun checkingUpdatesMessage(): String =
        if (isArabicUi()) "جاري التحقق من التحديثات…" else "Checking GitHub…"

    private fun beamTurnedOffPrefix(): String =
        if (isArabicUi()) "تم إيقاف الاتصال القريب" else "Offline Beam turned off"

    fun quickCheckForUpdatesInPlace() {
        val current = _appUpdateState.value
        if (current.phase == com.example.util.AppUpdatePhase.CHECKING ||
            current.phase == com.example.util.AppUpdatePhase.DOWNLOADING ||
            current.isCheckingInDialog
        ) return
        _appUpdateState.value = current.copy(
            phase = com.example.util.AppUpdatePhase.CHECKING,
            statusMessage = checkingUpdatesMessage(),
            showDialog = false,
            isCheckingInDialog = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            runUpdateCheck(
                isManual = true,
                keepNotesVisible = false,
                openDialogOnlyIfAvailable = true
            )
        }
    }

    fun checkForUpdatesManual(keepNotesVisible: Boolean = false) {
        val current = _appUpdateState.value
        if (current.phase == com.example.util.AppUpdatePhase.CHECKING ||
            current.phase == com.example.util.AppUpdatePhase.DOWNLOADING ||
            current.isCheckingInDialog
        ) return
        if (keepNotesVisible && current.release != null) {
            _appUpdateState.value = current.copy(
                phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                showDialog = true,
                isCheckingInDialog = true
            )
        } else {
            _appUpdateState.value = current.copy(
                phase = com.example.util.AppUpdatePhase.CHECKING,
                statusMessage = checkingUpdatesMessage(),
                isCheckingInDialog = false
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            runUpdateCheck(isManual = true, keepNotesVisible = keepNotesVisible)
        }
    }

    private fun runUpdateCheck(
        isManual: Boolean,
        keepNotesVisible: Boolean = false,
        openDialogOnlyIfAvailable: Boolean = false
    ) {
        val currentVersion = com.example.BuildConfig.VERSION_NAME
        val etagToSend = if (isManual) null else cachedUpdateEtag
        val (result, newEtag) = try {
            com.example.util.GitHubAppUpdater.checkLatestRelease(
                currentVersion = currentVersion,
                cachedEtag = etagToSend
            )
        } catch (t: Throwable) {
            com.example.util.UpdateCheckResult.Error(t.message ?: "Unable to check for updates.") to cachedUpdateEtag
        }
        when (result) {
            is com.example.util.UpdateCheckResult.UpdateAvailable -> {
                lastAutoUpdateCheckMs = System.currentTimeMillis()
                if (!newEtag.isNullOrBlank()) {
                    cachedUpdateEtag = newEtag
                }
                savePendingUpdateRelease(result.release)
                saveCachedLatestRelease(result.release)
                val dialogOpen = isManual || _appUpdateState.value.showDialog
                val unseen = if (dialogOpen) {
                    markReleaseNotesSeen(result.release)
                    false
                } else {
                    computeHasUnseenNotes(result.release)
                }
                _appUpdateState.value = com.example.util.AppUpdateUiState(
                    phase = com.example.util.AppUpdatePhase.AVAILABLE,
                    release = result.release,
                    showDialog = dialogOpen,
                    hasUnseenNotes = unseen,
                    isCheckingInDialog = false
                )
            }
            is com.example.util.UpdateCheckResult.UpToDate -> {
                lastAutoUpdateCheckMs = System.currentTimeMillis()
                if (!newEtag.isNullOrBlank()) {
                    cachedUpdateEtag = newEtag
                }
                val resolvedRelease = result.release ?: loadCachedLatestRelease()
                if (result.release != null) {
                    saveCachedLatestRelease(result.release)
                }
                savePendingUpdateRelease(null)
                if (openDialogOnlyIfAvailable) {
                    _appUpdateState.value = com.example.util.AppUpdateUiState(
                        phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                        release = resolvedRelease,
                        statusMessage = upToDateMessage(currentVersion),
                        showDialog = false,
                        hasUnseenNotes = computeHasUnseenNotes(resolvedRelease),
                        isCheckingInDialog = false
                    )
                } else if (isManual) {
                    markReleaseNotesSeen(resolvedRelease)
                    _appUpdateState.value = com.example.util.AppUpdateUiState(
                        phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                        release = resolvedRelease,
                        statusMessage = upToDateMessage(currentVersion),
                        showDialog = true,
                        hasUnseenNotes = false,
                        isCheckingInDialog = false
                    )
                } else if (_appUpdateState.value.phase != com.example.util.AppUpdatePhase.DOWNLOADING) {
                    _appUpdateState.value = com.example.util.AppUpdateUiState(
                        phase = com.example.util.AppUpdatePhase.IDLE,
                        release = resolvedRelease,
                        hasUnseenNotes = computeHasUnseenNotes(resolvedRelease),
                        isCheckingInDialog = false
                    )
                }
            }
            com.example.util.UpdateCheckResult.NotModified -> {
                lastAutoUpdateCheckMs = System.currentTimeMillis()
                if (!newEtag.isNullOrBlank()) {
                    cachedUpdateEtag = newEtag
                }
                val current = _appUpdateState.value
                val resolvedRelease = current.release ?: loadCachedLatestRelease()
                if (openDialogOnlyIfAvailable &&
                    current.phase != com.example.util.AppUpdatePhase.AVAILABLE &&
                    current.phase != com.example.util.AppUpdatePhase.READY_TO_INSTALL &&
                    current.phase != com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION
                ) {
                    _appUpdateState.value = com.example.util.AppUpdateUiState(
                        phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                        release = resolvedRelease,
                        statusMessage = upToDateMessage(currentVersion),
                        showDialog = false,
                        hasUnseenNotes = computeHasUnseenNotes(resolvedRelease),
                        isCheckingInDialog = false
                    )
                } else if (isManual &&
                    current.phase != com.example.util.AppUpdatePhase.AVAILABLE &&
                    current.phase != com.example.util.AppUpdatePhase.READY_TO_INSTALL &&
                    current.phase != com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION
                ) {
                    markReleaseNotesSeen(resolvedRelease)
                    _appUpdateState.value = com.example.util.AppUpdateUiState(
                        phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                        release = resolvedRelease,
                        statusMessage = upToDateMessage(currentVersion),
                        showDialog = true,
                        hasUnseenNotes = false,
                        isCheckingInDialog = false
                    )
                } else if (current.isCheckingInDialog) {
                    _appUpdateState.value = current.copy(isCheckingInDialog = false)
                }
            }
            is com.example.util.UpdateCheckResult.Error -> {
                if (keepNotesVisible) {
                    val current = _appUpdateState.value
                    _appUpdateState.value = current.copy(
                        phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                        showDialog = true,
                        isCheckingInDialog = false
                    )
                } else if (openDialogOnlyIfAvailable) {
                    val cached = _appUpdateState.value.release ?: loadCachedLatestRelease()
                    _appUpdateState.value = com.example.util.AppUpdateUiState(
                        phase = com.example.util.AppUpdatePhase.ERROR,
                        release = cached,
                        statusMessage = result.message,
                        showDialog = false,
                        hasUnseenNotes = _appUpdateState.value.hasUnseenNotes,
                        isCheckingInDialog = false
                    )
                } else if (isManual) {
                    val cached = _appUpdateState.value.release ?: loadCachedLatestRelease()
                    if (cached != null && cached.releaseNotes.isNotBlank()) {
                        markReleaseNotesSeen(cached)
                        _appUpdateState.value = com.example.util.AppUpdateUiState(
                            phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                            release = cached,
                            statusMessage = upToDateMessage(currentVersion),
                            showDialog = true,
                            hasUnseenNotes = false,
                            isCheckingInDialog = false
                        )
                    } else {
                        _appUpdateState.value = com.example.util.AppUpdateUiState(
                            phase = com.example.util.AppUpdatePhase.ERROR,
                            release = cached,
                            statusMessage = result.message,
                            showDialog = true,
                            hasUnseenNotes = _appUpdateState.value.hasUnseenNotes,
                            isCheckingInDialog = false
                        )
                    }
                }
            }
        }
    }

    fun openAvailableUpdateDialog() {
        val current = _appUpdateState.value
        if (current.release != null) {
            markReleaseNotesSeen(current.release)
            _appUpdateState.value = current.copy(showDialog = true, hasUnseenNotes = false)
        }
    }

    fun openUpdateNotesOrCheck() {
        val current = _appUpdateState.value
        val cached = current.release ?: loadCachedLatestRelease()
        if (current.release != null &&
            (current.phase == com.example.util.AppUpdatePhase.AVAILABLE ||
                current.phase == com.example.util.AppUpdatePhase.READY_TO_INSTALL ||
                current.phase == com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION)
        ) {
            openAvailableUpdateDialog()
        } else if (cached != null) {
            markReleaseNotesSeen(cached)
            _appUpdateState.value = current.copy(
                phase = com.example.util.AppUpdatePhase.UP_TO_DATE,
                release = cached,
                statusMessage = upToDateMessage(com.example.BuildConfig.VERSION_NAME),
                showDialog = true,
                hasUnseenNotes = false,
                isCheckingInDialog = false
            )
            checkForUpdatesManual(keepNotesVisible = true)
        } else {
            checkForUpdatesManual(keepNotesVisible = false)
        }
    }

    fun dismissUpdateDialog() {
        val current = _appUpdateState.value
        if (current.phase == com.example.util.AppUpdatePhase.DOWNLOADING) return
        val nextPhase = if (current.phase == com.example.util.AppUpdatePhase.ERROR && current.release == null) {
            com.example.util.AppUpdatePhase.IDLE
        } else {
            current.phase
        }
        _appUpdateState.value = current.copy(phase = nextPhase, showDialog = false)
    }

    fun consumePendingAutoInstall(context: Context) {
        if (!_appUpdateState.value.pendingAutoInstall) return
        _appUpdateState.value = _appUpdateState.value.copy(pendingAutoInstall = false)
        installDownloadedUpdate(context)
    }

    fun onUpdateIndicatorTapped(context: Context) {
        val current = _appUpdateState.value
        when (current.phase) {
            com.example.util.AppUpdatePhase.AVAILABLE -> {
                ScanSoundPlayer.playSoftClick()
                startDownloadUpdate(fromIndicator = true)
            }
            com.example.util.AppUpdatePhase.READY_TO_INSTALL -> {
                ScanSoundPlayer.playSoftClick()
                installDownloadedUpdate(context)
            }
            com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> {
                ScanSoundPlayer.playSoftClick()
                if (com.example.util.GitHubAppUpdater.canInstallPackages(context)) {
                    installDownloadedUpdate(context)
                } else {
                    _appUpdateState.value = current.copy(showDialog = true)
                }
            }
            else -> Unit
        }
    }

    fun onAppResumedForPendingInstall(context: Context) {
        val current = _appUpdateState.value
        if (current.phase == com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION &&
            !current.downloadedApkPath.isNullOrBlank() &&
            com.example.util.GitHubAppUpdater.canInstallPackages(context)
        ) {
            _appUpdateState.value = current.copy(
                phase = com.example.util.AppUpdatePhase.READY_TO_INSTALL,
                showDialog = false,
                pendingAutoInstall = true
            )
        }
    }

    fun startDownloadUpdate(fromIndicator: Boolean = false) {
        val release = _appUpdateState.value.release ?: return
        indicatorUpdateErrorResetJob?.cancel()
        val downloadUrl = release.apkDownloadUrl
        if (downloadUrl.isNullOrBlank()) {
            _appUpdateState.value = _appUpdateState.value.copy(
                phase = com.example.util.AppUpdatePhase.AVAILABLE,
                showDialog = true,
                startedFromIndicator = false,
                pendingAutoInstall = false
            )
            return
        }
        if (_appUpdateState.value.phase == com.example.util.AppUpdatePhase.DOWNLOADING) return
        _appUpdateState.value = _appUpdateState.value.copy(
            phase = com.example.util.AppUpdatePhase.DOWNLOADING,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes,
            statusMessage = if (isArabicUi()) "جاري تحميل ${isolateLtr(release.tagName)}…" else "Downloading ${release.tagName}…",
            showDialog = !fromIndicator,
            startedFromIndicator = fromIndicator,
            pendingAutoInstall = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val apkFile = com.example.util.GitHubAppUpdater.downloadApk(
                    context = getApplication(),
                    downloadUrl = downloadUrl,
                    fileName = release.apkFileName,
                    expectedBytes = release.apkSizeBytes
                ) { downloaded, total ->
                    _appUpdateState.value = _appUpdateState.value.copy(
                        phase = com.example.util.AppUpdatePhase.DOWNLOADING,
                        downloadedBytes = downloaded,
                        totalBytes = total
                    )
                }
                val needsPermission = !com.example.util.GitHubAppUpdater.canInstallPackages(getApplication())
                _appUpdateState.value = if (needsPermission) {
                    _appUpdateState.value.copy(
                        phase = com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION,
                        downloadedApkPath = apkFile.absolutePath,
                        showDialog = true,
                        pendingAutoInstall = false
                    )
                } else {
                    _appUpdateState.value.copy(
                        phase = com.example.util.AppUpdatePhase.READY_TO_INSTALL,
                        downloadedApkPath = apkFile.absolutePath,
                        showDialog = false,
                        pendingAutoInstall = true,
                        statusMessage = if (isArabicUi()) {
                            "التحديث ${isolateLtr(release.tagName)} جاهز — اضغط للتثبيت"
                        } else {
                            "Update ${release.tagName} ready — tap to install"
                        }
                    )
                }
            } catch (t: Throwable) {
                val errMsg = t.message?.takeIf { it.isNotBlank() } ?: "Download failed."
                if (fromIndicator) {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        phase = com.example.util.AppUpdatePhase.ERROR,
                        statusMessage = errMsg,
                        showDialog = false,
                        pendingAutoInstall = false
                    )
                    indicatorUpdateErrorResetJob = viewModelScope.launch {
                        delay(2600L)
                        val latest = _appUpdateState.value
                        if (latest.phase == com.example.util.AppUpdatePhase.ERROR &&
                            latest.release != null &&
                            !latest.showDialog
                        ) {
                            _appUpdateState.value = latest.copy(
                                phase = com.example.util.AppUpdatePhase.AVAILABLE,
                                statusMessage = null
                            )
                        }
                    }
                } else {
                    _appUpdateState.value = _appUpdateState.value.copy(
                        phase = com.example.util.AppUpdatePhase.ERROR,
                        statusMessage = errMsg,
                        showDialog = true,
                        pendingAutoInstall = false
                    )
                }
            }
        }
    }

    fun installDownloadedUpdate(context: Context) {
        val apkPath = _appUpdateState.value.downloadedApkPath ?: return
        val apkFile = java.io.File(apkPath)
        if (!apkFile.exists()) {
            startDownloadUpdate(fromIndicator = _appUpdateState.value.startedFromIndicator)
            return
        }
        if (!com.example.util.GitHubAppUpdater.canInstallPackages(context)) {
            _appUpdateState.value = _appUpdateState.value.copy(
                phase = com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION,
                showDialog = true,
                pendingAutoInstall = false
            )
            try {
                context.startActivity(com.example.util.GitHubAppUpdater.createInstallPermissionIntent(context))
            } catch (_: Throwable) {
            }
            return
        }
        try {
            context.startActivity(com.example.util.GitHubAppUpdater.createInstallApkIntent(context, apkFile))
            _appUpdateState.value = _appUpdateState.value.copy(
                phase = com.example.util.AppUpdatePhase.READY_TO_INSTALL,
                showDialog = false,
                pendingAutoInstall = false
            )
        } catch (t: Throwable) {
            _appUpdateState.value = _appUpdateState.value.copy(
                phase = com.example.util.AppUpdatePhase.ERROR,
                statusMessage = t.message?.takeIf { it.isNotBlank() } ?: "Could not open installer.",
                showDialog = true,
                pendingAutoInstall = false
            )
        }
    }

    fun setPeerBanned(peerKey: String, banned: Boolean) {
        recordUserActivity()
        nearbyMeshManager.setPeerBanned(peerKey, banned)
        if (banned) ScanSoundPlayer.playActionError() else ScanSoundPlayer.playSoftClick()
        val peerName = nearbyMeshManager.knownMeshPeers.value
            .find { it.peerKey.equals(peerKey, ignoreCase = true) }?.displayName ?: "Register"
        val msg = if (banned) "Banned $peerName from store network" else "Unbanned $peerName"
        syncCoordinator.showTemporaryBeamFeedback(msg, 2800L)
    }

    fun removeKnownMeshPeer(peerKey: String) {
        recordUserActivity()
        nearbyMeshManager.removeKnownMeshPeer(peerKey)
        ScanSoundPlayer.playItemDeleted()
    }

    fun openHiddenBarcodeModal() {
        if (hiddenBarcodeEnabledFlow.value && hiddenBarcodeNumberFlow.value.isNotBlank()) {
            ScanSoundPlayer.playSoftClick()
            activeModalFlow.value = ActiveModal.HIDDEN_BARCODE
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        vibrationEnabledFlow.value = enabled
        ScanSoundPlayer.vibrationEnabled = enabled
        prefs.edit().putBoolean("vibration_enabled", enabled).apply()
        if (enabled) {
            ScanSoundPlayer.playSoftClick()
        }
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        soundEffectsEnabledFlow.value = enabled
        ScanSoundPlayer.soundEffectsEnabled = enabled
        prefs.edit().putBoolean("sound_effects_enabled", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setSmartPhotoLoadingEnabled(enabled: Boolean) {
        smartPhotoLoadingEnabledFlow.value = enabled
        prefs.edit().putBoolean("smart_photo_loading_enabled", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setShowCategorySearchShortcuts(enabled: Boolean) {
        showCategorySearchShortcutsFlow.value = enabled
        prefs.edit().putBoolean("show_category_search_shortcuts", enabled).apply()
        ScanSoundPlayer.playSoftClick()
    }

    fun setMeshAutoOffMinutes(minutes: Int) {
        val valid = minutes.coerceIn(0, 120)
        meshAutoOffMinutesFlow.value = valid
        prefs.edit()
            .putInt("mesh_auto_off_minutes_v2", valid)
            .putInt("mesh_auto_off_minutes", valid)
            .apply()
        recordUserActivity()
    }

    // --- Search Keyword Equivalence Groups Management (delegated to PosBackupManager) ---

    private fun loadKeywordGroupsFromPrefs(): List<KeywordGroup> {
        return PosBackupManager.parseKeywordGroupsJson(prefs.getString("search_keyword_groups_v1", null))
    }

    private fun saveKeywordGroupsToPrefs(groups: List<KeywordGroup>) {
        val serialized = PosBackupManager.serializeKeywordGroupsJson(groups)
        prefs.edit().putString("search_keyword_groups_v1", serialized).apply()
    }

    private fun updateKeywordGroupsState(updated: List<KeywordGroup>) {
        FuzzySearchEngine.setKeywordGroups(updated)
        keywordGroupsFlow.value = updated
        saveKeywordGroupsToPrefs(updated)
    }

    fun createKeywordGroup(rawWords: List<String>) {
        val cleaned = PosBackupManager.normalizeKeywordInputWords(rawWords)
        if (cleaned.isEmpty()) return
        val newGroup = KeywordGroup(words = cleaned)
        val updated = listOf(newGroup) + keywordGroupsFlow.value
        updateKeywordGroupsState(updated)
    }

    fun addWordsToKeywordGroup(groupId: String, rawWords: List<String>) {
        val incoming = PosBackupManager.normalizeKeywordInputWords(rawWords)
        if (incoming.isEmpty()) return
        val updated = keywordGroupsFlow.value.map { group ->
            if (group.id == groupId) {
                val merged = group.words.toMutableList()
                for (w in incoming) {
                    if (merged.none { it.equals(w, ignoreCase = true) }) {
                        merged.add(w)
                    }
                }
                group.copy(words = merged)
            } else {
                group
            }
        }
        updateKeywordGroupsState(updated)
    }

    fun removeWordFromKeywordGroup(groupId: String, wordToRemove: String) {
        val updated = keywordGroupsFlow.value.mapNotNull { group ->
            if (group.id == groupId) {
                val remaining = group.words.filterNot { it.equals(wordToRemove, ignoreCase = true) }
                if (remaining.isEmpty()) null else group.copy(words = remaining)
            } else {
                group
            }
        }
        updateKeywordGroupsState(updated)
        ScanSoundPlayer.playItemDeleted()
    }

    fun deleteKeywordGroup(groupId: String) {
        val updated = keywordGroupsFlow.value.filterNot { it.id == groupId }
        updateKeywordGroupsState(updated)
        ScanSoundPlayer.playItemDeleted()
    }

    fun updateKeywordGroup(groupId: String, rawWords: List<String>) {
        val cleaned = PosBackupManager.normalizeKeywordInputWords(rawWords)
        if (cleaned.isEmpty()) return
        val current = keywordGroupsFlow.value
        val updated = current.map { group ->
            if (group.id == groupId) group.copy(words = cleaned) else group
        }
        if (updated != current) {
            updateKeywordGroupsState(updated)
        }
    }

    fun deleteKeywordGroups(groupIds: Set<String>) {
        if (groupIds.isEmpty()) return
        val current = keywordGroupsFlow.value
        val updated = current.filterNot { it.id in groupIds }
        if (updated.size != current.size) {
            updateKeywordGroupsState(updated)
            ScanSoundPlayer.playItemDeleted()
        }
    }

    // --- Bluetooth / Wi-Fi / Mesh Lifecycle ---

    private var pendingEnableMeshOnBluetooth: Boolean = false
    private var pendingEnableMeshOnWifi: Boolean = false

    fun setPendingEnableMeshOnBluetooth(pending: Boolean) {
        pendingEnableMeshOnBluetooth = pending
    }

    fun setPendingEnableMeshOnWifi(pending: Boolean) {
        pendingEnableMeshOnWifi = pending
    }

    fun onBluetoothDisabled() {
        pendingEnableMeshOnBluetooth = false
        if (isMeshEnabledFlow.value) {
            isMeshEnabledFlow.value = false
            prefs.edit().putBoolean("mesh_enabled", false).apply()
            nearbyMeshManager.stopMesh()
            syncCoordinator.showTemporaryBeamFeedback(
                message = if (isArabicUi()) "تم إيقاف الاتصال القريب (تم إيقاف البلوتوث)" else "Offline Beam turned off (Bluetooth disabled)",
                durationMs = 3000L,
                matchPrefix = beamTurnedOffPrefix()
            )
        }
    }

    fun onBluetoothEnabled() {
        if (pendingEnableMeshOnBluetooth) {
            pendingEnableMeshOnBluetooth = false
            toggleMesh(true)
            if (isMeshEnabledFlow.value) {
                syncCoordinator.showTemporaryBeamFeedback(
                    message = if (isArabicUi()) "تم تفعيل البلوتوث — الاتصال القريب نشط" else "Bluetooth enabled — Offline Beam active",
                    durationMs = 3000L,
                    matchPrefix = if (isArabicUi()) "تم تفعيل البلوتوث" else "Bluetooth enabled"
                )
            }
        }
    }

    fun onBluetoothPanelDismissedWithoutEnabling() {
        if (pendingEnableMeshOnBluetooth && !NearbyPermissionsHelper.isBluetoothEnabled(getApplication())) {
            pendingEnableMeshOnBluetooth = false
        }
    }

    fun onWifiDisabled() {
        pendingEnableMeshOnWifi = false
        if (isMeshEnabledFlow.value) {
            isMeshEnabledFlow.value = false
            prefs.edit().putBoolean("mesh_enabled", false).apply()
            nearbyMeshManager.stopMesh()
            syncCoordinator.showTemporaryBeamFeedback(
                message = if (isArabicUi()) "تم إيقاف الاتصال القريب (تم إيقاف الواي فاي)" else "Offline Beam turned off (Wi-Fi disabled)",
                durationMs = 3000L,
                matchPrefix = beamTurnedOffPrefix()
            )
        }
    }

    fun onWifiEnabled() {
        if (pendingEnableMeshOnWifi) {
            pendingEnableMeshOnWifi = false
            toggleMesh(true)
            if (isMeshEnabledFlow.value) {
                syncCoordinator.showTemporaryBeamFeedback(
                    message = if (isArabicUi()) "تم تفعيل الواي فاي — الاتصال القريب نشط" else "Wi-Fi enabled — Offline Beam active",
                    durationMs = 3000L,
                    matchPrefix = if (isArabicUi()) "تم تفعيل الواي فاي" else "Wi-Fi enabled"
                )
            }
        }
    }

    fun onWifiPanelDismissedWithoutEnabling() {
        if (pendingEnableMeshOnWifi && !NearbyPermissionsHelper.isWifiEnabled(getApplication())) {
            pendingEnableMeshOnWifi = false
        }
    }

    fun toggleMesh(enabled: Boolean) {
        recordUserActivity()
        val app = getApplication<Application>()
        if (enabled && !NearbyPermissionsHelper.hasRequiredNearbyPermissions(app)) {
            ScanSoundPlayer.playActionError()
            isMeshEnabledFlow.value = false
            prefs.edit().putBoolean("mesh_enabled", false).apply()
            return
        }
        if (enabled) {
            val btEnabled = NearbyPermissionsHelper.isBluetoothEnabled(app)
            val wifiEnabled = NearbyPermissionsHelper.isWifiEnabled(app)
            if (!btEnabled || !wifiEnabled) {
                ScanSoundPlayer.playSoftClick()
                if (!btEnabled) {
                    pendingEnableMeshOnBluetooth = true
                    NearbyPermissionsHelper.enableBluetoothDirectly(app)
                }
                if (!wifiEnabled) {
                    pendingEnableMeshOnWifi = true
                    NearbyPermissionsHelper.enableWifiDirectly(app)
                }
                if (!NearbyPermissionsHelper.isBluetoothEnabled(app) || !NearbyPermissionsHelper.isWifiEnabled(app)) {
                    return
                }
            }
            pendingEnableMeshOnBluetooth = false
            pendingEnableMeshOnWifi = false
        } else {
            pendingEnableMeshOnBluetooth = false
            pendingEnableMeshOnWifi = false
        }
        val stateChanged = isMeshEnabledFlow.value != enabled
        isMeshEnabledFlow.value = enabled
        prefs.edit().putBoolean("mesh_enabled", enabled).apply()
        if (stateChanged) {
            ScanSoundPlayer.playMeshToggleSound(enabled)
        } else {
            ScanSoundPlayer.playSoftClick()
        }
        if (enabled) {
            nearbyMeshManager.startMesh(customDeviceNameFlow.value)
        } else {
            nearbyMeshManager.stopMesh()
        }
    }

    fun setCustomDeviceName(name: String): Boolean {
        val valid = NearbyMeshManager.validateDeviceName(name) ?: return false
        customDeviceNameFlow.value = valid
        prefs.edit().putString("custom_device_name", valid).apply()
        nearbyMeshManager.setDeviceName(valid)
        return true
    }

    fun openConnectedPeersModal() {
        recordUserActivity()
        nearbyMeshManager.wakeAndBoostConnections()
        activeModalFlow.value = ActiveModal.CONNECTED_PEERS_MODAL
    }

    fun openReceivedBeamHistoryModal() {
        recordUserActivity()
        activeModalFlow.value = ActiveModal.RECEIVED_BEAM_HISTORY
    }

    fun openRenameDeviceModal() {
        activeModalFlow.value = ActiveModal.RENAME_DEVICE_MODAL
    }

    // --- Admin Maintenance Commands ---

    private suspend fun executeLocalDeleteByBarcode(targetBarcode: String): Boolean {
        val clean = targetBarcode.trim()
        if (clean.isEmpty()) return false
        val deleted = repository.deleteItemByBarcode(clean)
        if (deleted) {
            val currentSelected = selectedItemFlow.value
            if (currentSelected != null && currentSelected.barcode.trim().equals(clean, ignoreCase = true)) {
                selectedItemFlow.value = null
                if (activeModalFlow.value == ActiveModal.ITEM_DETAIL) {
                    activeModalFlow.value = ActiveModal.NONE
                }
            }
            analyticsManager.refreshCurrentAnalytics()
        }
        return deleted
    }

    private suspend fun executeLocalOverwriteCommand(command: AdminMaintenanceCommand): Boolean {
        val cleanOld = command.targetBarcode.trim()
        if (cleanOld.isEmpty() || !command.hasAnyOverwriteField()) return false
        val cleanNew = command.newBarcode?.trim()?.takeIf { it.isNotEmpty() && it != cleanOld }
        val overwritten = repository.overwriteItemFields(
            targetBarcode = cleanOld,
            newBarcode = cleanNew,
            newName = command.newName,
            newCategory = command.newCategory,
            newPrice = command.newPrice,
            newNotes = command.newNotes
        )
        if (overwritten) {
            val lookupBarcode = cleanNew ?: cleanOld
            val currentSelected = selectedItemFlow.value
            if (currentSelected != null &&
                (currentSelected.barcode.trim().equals(cleanOld, ignoreCase = true) ||
                    (cleanNew != null && currentSelected.barcode.trim().equals(cleanNew, ignoreCase = true)))
            ) {
                val updatedKeeper = repository.getItemByBarcode(lookupBarcode)
                if (updatedKeeper != null) {
                    selectedItemFlow.value = updatedKeeper
                }
            }
            analyticsManager.refreshCurrentAnalytics()
        }
        return overwritten
    }

    fun issueMaintenanceDeleteCommand(targetBarcode: String, applyLocally: Boolean = false) {
        if (applyLocally) {
            viewModelScope.launch {
                executeLocalDeleteByBarcode(targetBarcode)
            }
        }
        nearbyMeshManager.queueMaintenanceDelete(targetBarcode)
    }

    fun issueMaintenanceOverwriteCommand(
        oldBarcode: String,
        newBarcode: String? = null,
        newName: String? = null,
        newCategory: String? = null,
        newPrice: String? = null,
        newNotes: String? = null,
        applyLocally: Boolean = false
    ) {
        if (applyLocally) {
            val localCommand = AdminMaintenanceCommand(
                type = com.example.mesh.MaintenanceCommandType.OVERWRITE,
                targetBarcode = oldBarcode.trim(),
                newBarcode = newBarcode?.trim()?.takeIf { it.isNotEmpty() && it != oldBarcode.trim() },
                newName = newName?.trim()?.takeIf { it.isNotEmpty() },
                newCategory = newCategory?.trim(),
                newPrice = newPrice?.trim(),
                newNotes = newNotes?.trim(),
                senderAdminName = "Local Admin"
            )
            viewModelScope.launch {
                executeLocalOverwriteCommand(localCommand)
            }
        }
        nearbyMeshManager.queueMaintenanceOverwrite(
            oldBarcode = oldBarcode,
            newBarcode = newBarcode,
            newName = newName,
            newCategory = newCategory,
            newPrice = newPrice,
            newNotes = newNotes
        )
    }

    fun cancelMaintenanceCommand(commandId: String) {
        nearbyMeshManager.cancelMaintenanceCommand(commandId)
    }

    // --- Beaming & Shared Payloads ---

    fun openBeamItemModal(item: BarcodeItem) {
        cancelScanCountingThreshold()
        recordUserActivity()
        nearbyMeshManager.wakeAndBoostConnections()
        itemToBeamFlow.value = item
        activeModalFlow.value = ActiveModal.BEAM_ITEM_MODAL
    }

    fun reopenHistoryPayload(payload: SharedBarcodePayload) {
        nearbyMeshManager.reopenHistoryPayload(payload)
    }

    fun deleteReceivedHistoryItem(payload: SharedBarcodePayload) {
        nearbyMeshManager.deleteReceivedHistoryItem(payload)
        ScanSoundPlayer.playItemDeleted()
    }

    fun clearReceivedBeamHistory() {
        nearbyMeshManager.clearReceivedBeamHistory()
        ScanSoundPlayer.playItemDeleted()
    }

    fun dismissIncomingSharedItem() {
        nearbyMeshManager.clearPendingIncomingQueue()
    }

    fun acceptIncomingSharedItem(targetPayload: SharedBarcodePayload? = null) {
        val item = if (targetPayload != null) {
            nearbyMeshManager.removePendingIncomingPayload(targetPayload) ?: targetPayload
        } else {
            nearbyMeshManager.popPendingIncomingPayload()
        } ?: return
        if (item.restrictSavingAndScreenshots || item.barcode.isBlank()) {
            ScanSoundPlayer.playActionError()
            return
        }
        viewModelScope.launch {
            val cleanBarcode = item.barcode.trim()
            val cleanName = item.name.trim().ifBlank { cleanBarcode }
            val existing = repository.getItemByBarcode(cleanBarcode)
            if (existing != null) {
                ScanSoundPlayer.triggerSelectionHaptic()
                syncCoordinator.showTemporaryBeamFeedback(
                    message = if (isArabicUi()) {
                        "\"$cleanName\" موجود مسبقاً في قائمة المواد"
                    } else {
                        "\"$cleanName\" already exists in catalog"
                    },
                    durationMs = 2400L,
                    matchPrefix = if (isArabicUi()) "\"$cleanName\" موجود مسبقاً" else "\"$cleanName\" already exists"
                )
                return@launch
            }
            val allCats = repository.allCategories.firstOrNull() ?: emptyList()
            val matchedCategory = allCats.firstOrNull { it.name.equals(item.categoryName, ignoreCase = true) }?.name
                ?: item.categoryName.ifBlank { "" }

            repository.insertItem(
                BarcodeItem(
                    barcode = cleanBarcode,
                    name = cleanName,
                    category = matchedCategory,
                    price = item.price.trim(),
                    notes = item.notes.trim(),
                    imagePath = "",
                    featureVectorCsv = "",
                    createdAt = System.currentTimeMillis()
                )
            )
            ScanSoundPlayer.playItemSaved()
            syncCoordinator.showTemporaryBeamFeedback(
                message = if (isArabicUi()) {
                    "تم حفظ \"$cleanName\" في قائمة المواد"
                } else {
                    "Saved \"$cleanName\" to catalog"
                },
                durationMs = 2800L,
                matchPrefix = if (isArabicUi()) "تم حفظ \"$cleanName\"" else "Saved \"$cleanName\""
            )
        }
    }

    /**
     * Saves only non-existing, non-restricted barcodes from an incoming beam/tray batch.
     * Existing barcodes are never overwritten.
     */
    fun saveNewIncomingSharedItems(payloads: List<SharedBarcodePayload>) {
        if (payloads.isEmpty()) return
        val pendingSnapshot = uiState.value.incomingSharedItems
        nearbyMeshManager.clearPendingIncomingQueue()

        viewModelScope.launch {
            val allCats = repository.allCategories.firstOrNull() ?: emptyList()
            val seenBarcodes = HashSet<String>()
            var addedCount = 0
            var skippedCount = 0

            val candidateList = payloads.ifEmpty { pendingSnapshot }
            for (item in candidateList) {
                val cleanBarcode = item.barcode.trim()
                if (item.restrictSavingAndScreenshots || cleanBarcode.isEmpty()) continue
                if (!seenBarcodes.add(cleanBarcode)) continue
                val existing = repository.getItemByBarcode(cleanBarcode)
                if (existing != null) {
                    skippedCount++
                    continue
                }
                val matchedCategory = allCats.firstOrNull { it.name.equals(item.categoryName, ignoreCase = true) }?.name
                    ?: item.categoryName.ifBlank { "" }
                val cleanName = item.name.trim().ifBlank { cleanBarcode }
                repository.insertItem(
                    BarcodeItem(
                        barcode = cleanBarcode,
                        name = cleanName,
                        category = matchedCategory,
                        price = item.price.trim(),
                        notes = item.notes.trim(),
                        imagePath = "",
                        featureVectorCsv = "",
                        createdAt = System.currentTimeMillis()
                    )
                )
                addedCount++
            }

            if (addedCount > 0) {
                ScanSoundPlayer.playItemSaved()
                val msg = if (skippedCount > 0) {
                    if (isArabicUi()) {
                        "تم حفظ ${isolateLtr("$addedCount")} جديد • ${isolateLtr("$skippedCount")} موجود مسبقاً"
                    } else {
                        "Saved $addedCount new • $skippedCount already in catalog"
                    }
                } else {
                    if (isArabicUi()) {
                        "تم حفظ ${isolateLtr("$addedCount")} مادة جديدة في قائمة المواد"
                    } else {
                        "Saved $addedCount new item(s) to catalog"
                    }
                }
                syncCoordinator.showTemporaryBeamFeedback(message = msg, durationMs = 3000L)
            } else {
                ScanSoundPlayer.triggerSelectionHaptic()
                syncCoordinator.showTemporaryBeamFeedback(
                    message = if (isArabicUi()) "جميع المواد موجودة مسبقاً في قائمة المواد" else "All items already exist in catalog",
                    durationMs = 2600L
                )
            }
        }
    }

    fun beamCustomPayload(
        barcode: String,
        text: String,
        targetEndpointIds: Set<String>? = null,
        targetDeviceName: String? = null,
        restrictSavingAndScreenshots: Boolean = false
    ) {
        syncCoordinator.beamCustomPayload(
            barcode = barcode,
            text = text,
            targetEndpointIds = targetEndpointIds,
            targetDeviceName = targetDeviceName,
            restrictSavingAndScreenshots = restrictSavingAndScreenshots,
            isAdminMode = isAdminModeFlow.value
        )
    }

    fun beamCustomPayload(
        barcode: String,
        text: String,
        targetEndpointId: String?,
        targetDeviceName: String?,
        restrictSavingAndScreenshots: Boolean
    ) {
        beamCustomPayload(
            barcode = barcode,
            text = text,
            targetEndpointIds = targetEndpointId?.let { setOf(it) },
            targetDeviceName = targetDeviceName,
            restrictSavingAndScreenshots = restrictSavingAndScreenshots
        )
    }

    fun beamItemToPeer(
        targetEndpointId: String?,
        targetDeviceName: String?,
        restrictSavingAndScreenshots: Boolean = false
    ) {
        val item = itemToBeamFlow.value ?: return
        syncCoordinator.beamItemToPeer(
            item = item,
            targetEndpointId = targetEndpointId,
            targetDeviceName = targetDeviceName,
            restrictSavingAndScreenshots = restrictSavingAndScreenshots,
            isAdminMode = isAdminModeFlow.value
        )
        activeModalFlow.value = ActiveModal.NONE
        itemToBeamFlow.value = null
    }

    fun clearBeamFeedback() {
        beamFeedbackFlow.value = null
    }

    // --- Catalog Item & Search Operations ---

    fun updateCreateDraft(transform: (CreateDraftState) -> CreateDraftState) {
        createDraftFlow.value = transform(createDraftFlow.value)
    }

    fun removeItemImage(item: BarcodeItem) {
        viewModelScope.launch {
            val updated = item.copy(
                imagePath = "",
                featureVectorCsv = ""
            )
            repository.updateItem(updated)
            if (selectedItemFlow.value?.id == item.id) {
                selectedItemFlow.value = updated
            }
            if (editingItemFlow.value?.id == item.id) {
                editingItemFlow.value = updated
            }
            ScanSoundPlayer.playItemDeleted()
        }
    }

    fun loadMoreCatalogItems() {
        val totalMatching = maxOf(filteredResultsFlow.value.size, uiState.value.totalMatchingResultsCount)
        val currentLimit = visibleCatalogLimitFlow.value
        if (totalMatching == 0 || currentLimit < totalMatching) {
            visibleCatalogLimitFlow.value = currentLimit + CATALOG_PAGE_SIZE
        }
    }

    fun resetCatalogPagination() {
        visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
    }

    fun selectCategory(categoryName: String) {
        visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
        selectedCategoryFlow.value = categoryName
    }

    fun selectCategoryFromSearchShortcut(categoryName: String) {
        ScanSoundPlayer.playSoftClick()
        visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
        _searchQuery.value = ""
        deletedHistoryTermsInSession.clear()
        if (visualSearchFlow.value.isActive) {
            visualSearchFlow.value = VisualSearchState(isActive = false)
        }
        selectedCategoryFlow.value = categoryName
    }

    fun onSearchQueryChange(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            deletedHistoryTermsInSession.clear()
        }
        if (_searchQuery.value != query) {
            visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
        }
        _searchQuery.value = query
        if (query.isNotBlank() && visualSearchFlow.value.isActive) {
            visualSearchFlow.value = VisualSearchState(isActive = false)
        }
    }

    fun onSubmitSearch() {
        val current = _searchQuery.value.trim()
        if (tryTriggerSecretCode(current)) {
            return
        }
        if (current.length >= 2) {
            recordSearchHistory(current)
        }
    }

    fun selectSearchHistoryTerm(term: String) {
        val clean = term.trim()
        if (clean.isEmpty()) return
        deletedHistoryTermsInSession.remove(clean.lowercase())
        visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
        _searchQuery.value = clean
        if (visualSearchFlow.value.isActive) {
            visualSearchFlow.value = VisualSearchState(isActive = false)
        }
        recordSearchHistory(clean)
    }

    fun removeSearchHistoryTerm(term: String) {
        val cleanTerm = term.trim()
        if (cleanTerm.isNotEmpty()) {
            deletedHistoryTermsInSession.add(cleanTerm.lowercase())
        }
        val activeQuery = _searchQuery.value.trim()
        if (activeQuery.isNotEmpty() &&
            (cleanTerm.equals(activeQuery, ignoreCase = true) ||
                cleanTerm.startsWith(activeQuery, ignoreCase = true) ||
                activeQuery.startsWith(cleanTerm, ignoreCase = true))
        ) {
            deletedHistoryTermsInSession.add(activeQuery.lowercase())
        }
        val updated = _searchHistory.value.filterNot { it.equals(cleanTerm, ignoreCase = true) }
        _searchHistory.value = updated
        saveSearchHistoryToPrefs(updated)
        ScanSoundPlayer.playItemDeleted()
    }

    fun recordSearchHistory(rawQuery: String) {
        val clean = rawQuery.trim()
        if (clean.length < 2) return
        if (deletedHistoryTermsInSession.contains(clean.lowercase())) return

        val current = _searchHistory.value.toMutableList()
        val top = current.firstOrNull()
        if (top != null && clean.length > top.length && clean.startsWith(top, ignoreCase = true)) {
            current.removeAt(0)
        }
        current.removeAll { it.equals(clean, ignoreCase = true) }
        current.add(0, clean)

        val capped = current.take(5)
        _searchHistory.value = capped
        saveSearchHistoryToPrefs(capped)
    }

    private fun loadSearchHistoryFromPrefs(): List<String> {
        return try {
            val raw = prefs.getString("search_history_v1", null) ?: return emptyList()
            val arr = JSONArray(raw)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty() && list.none { it.equals(item, ignoreCase = true) }) {
                    list.add(item)
                }
            }
            list.take(5)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveSearchHistoryToPrefs(history: List<String>) {
        try {
            val arr = JSONArray()
            history.forEach { arr.put(it) }
            prefs.edit().putString("search_history_v1", arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    fun clearSearchAndVisualFilter() {
        val previous = _searchQuery.value.trim()
        if (previous.length >= 2 &&
            uiState.value.results.isNotEmpty() &&
            !deletedHistoryTermsInSession.contains(previous.lowercase())
        ) {
            recordSearchHistory(previous)
        }
        visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
        _searchQuery.value = ""
        deletedHistoryTermsInSession.clear()
        visualSearchFlow.value = VisualSearchState(isActive = false)
    }

    fun setSortOrder(order: SortOrder) {
        sortOrderFlow.value = order
        prefs.edit().putString("catalog_sort_order_v1", order.name).apply()
    }

    fun openItemDetail(item: BarcodeItem) {
        val activeQuery = _searchQuery.value.trim()
        if (activeQuery.length >= 2) {
            recordSearchHistory(activeQuery)
        }
        analyticsManager.refreshActiveItemCooldownOnLeave()
        selectedItemFlow.value = item
        swipedDetailItemIds.clear()
        swipedDetailItemIds.add(item.id)
        scheduleScanCountingThreshold(item, delayMs = PosAnalyticsManager.SCAN_INITIAL_OPEN_DELAY_MS)
        activeModalFlow.value = ActiveModal.ITEM_DETAIL
    }

    fun onFocusedDetailItemChanged(item: BarcodeItem) {
        if (selectedItemFlow.value?.id == item.id && analyticsManager.isCurrentThresholdItem(item.id)) {
            return
        }
        analyticsManager.refreshActiveItemCooldownOnLeave()
        selectedItemFlow.value = item
        swipedDetailItemIds.add(item.id)
        scheduleScanCountingThreshold(item, delayMs = PosAnalyticsManager.SCAN_SWIPE_DELAY_MS)
    }

    fun openCreateModal(prefillBarcode: String = "") {
        editingItemFlow.value = null
        prefilledBarcodeFlow.value = prefillBarcode
        createDraftFlow.value = CreateDraftState(
            editingId = null,
            itemName = "",
            barcodeNumber = prefillBarcode,
            price = "",
            notes = "",
            selectedCategory = selectedCategoryFlow.value,
            showNewCategoryInput = false,
            newCategoryName = "",
            selectedBitmap = null
        )
        activeModalFlow.value = ActiveModal.CREATE_OR_EDIT
    }

    fun openEditModal(item: BarcodeItem) {
        cancelScanCountingThreshold()
        editingItemFlow.value = item
        prefilledBarcodeFlow.value = item.barcode
        val existingBmp = item.imagePath.takeIf { it.isNotBlank() }?.let { path ->
            val bmp = VisualFeatureExtractor.loadBitmapFromPath(path, getApplication())
            if (bmp != null && !VisualFeatureExtractor.isLegacyGeneratedArtwork(bmp)) bmp else null
        }
        createDraftFlow.value = CreateDraftState(
            editingId = item.id,
            itemName = item.name,
            barcodeNumber = item.barcode,
            price = item.price,
            notes = item.notes,
            selectedCategory = item.category,
            showNewCategoryInput = false,
            newCategoryName = "",
            selectedBitmap = existingBmp,
            restrictSavingAndScreenshots = item.restrictSavingAndScreenshots
        )
        activeModalFlow.value = ActiveModal.CREATE_OR_EDIT
    }

    fun openEditModalFromBarcodeLongPress(item: BarcodeItem) {
        cancelScanCountingThreshold()
        ScanSoundPlayer.triggerHapticFeedback(durationMs = 42L, amplitude = 200)
        openEditModal(item)
    }

    fun openBarcodeScanner(forCreateModal: Boolean = false) {
        scannerForCreateFlow.value = forCreateModal
        activeModalFlow.value = ActiveModal.BARCODE_SCANNER
    }

    fun openVisualImageSearchModal() {
        activeModalFlow.value = ActiveModal.VISUAL_IMAGE_SEARCH
    }

    fun openThemeSettings() {
        _isAnalyticsOpen.value = false
        _openSettingsInAdvancedPage.value = false
        _openSettingsInItemMaintenance.value = false
        _initialMaintenanceBarcode.value = null
        activeModalFlow.value = ActiveModal.THEME_SETTINGS
    }

    fun openItemMaintenanceForBarcode(barcode: String) {
        if (!isAdminModeFlow.value) return
        cancelScanCountingThreshold()
        swipedDetailItemIds.clear()
        _isAnalyticsOpen.value = false
        _openSettingsInAdvancedPage.value = true
        _openSettingsInItemMaintenance.value = true
        _initialMaintenanceBarcode.value = barcode.trim().takeIf { it.isNotEmpty() }
        activeModalFlow.value = ActiveModal.THEME_SETTINGS
    }

    fun openExperimentalFeatures() {
        activeModalFlow.value = ActiveModal.EXPERIMENTAL_FEATURES
    }

    fun openCategoryManager(initialCategory: CategoryEntity? = null) {
        initialCategoryForManagerFlow.value = initialCategory
        activeModalFlow.value = ActiveModal.CATEGORY_MANAGER
    }

    fun closeModal() {
        if (activeModalFlow.value == ActiveModal.BARCODE_SCANNER && scannerForCreateFlow.value) {
            scannerForCreateFlow.value = false
            activeModalFlow.value = ActiveModal.CREATE_OR_EDIT
        } else if (_isAnalyticsOpen.value) {
            _isAnalyticsOpen.value = false
        } else if (activeModalFlow.value == ActiveModal.ANALYTICS_DASHBOARD) {
            _openSettingsInAdvancedPage.value = true
            _isAnalyticsOpen.value = false
            activeModalFlow.value = ActiveModal.THEME_SETTINGS
        } else {
            val wasDetail = activeModalFlow.value == ActiveModal.ITEM_DETAIL
            if (wasDetail) {
                cancelScanCountingThreshold()
            }
            swipedDetailItemIds.clear()
            initialCategoryForManagerFlow.value = null
            _openSettingsInAdvancedPage.value = false
            _openSettingsInItemMaintenance.value = false
            _initialMaintenanceBarcode.value = null
            _isAnalyticsOpen.value = false
            activeModalFlow.value = ActiveModal.NONE
        }
    }

    // --- Category Operations & Custom Ordering ---

    private fun loadCategoryCustomOrderFromPrefs(): List<String> {
        val raw = prefs.getString("categories_custom_order_v1", null)?.trim() ?: return emptyList()
        if (raw.isEmpty()) return emptyList()
        return try {
            if (raw.startsWith("[")) {
                val arr = JSONArray(raw)
                val list = mutableListOf<String>()
                for (i in 0 until arr.length()) {
                    val name = arr.optString(i).trim()
                    if (name.isNotEmpty() && list.none { it.equals(name, ignoreCase = true) }) {
                        list.add(name)
                    }
                }
                list
            } else {
                raw.split("\n", "|", ",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase() }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCategoryCustomOrderToPrefs(orderedNames: List<String>) {
        try {
            val cleaned = orderedNames
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            val arr = JSONArray()
            cleaned.forEach { arr.put(it) }
            prefs.edit().putString("categories_custom_order_v1", arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun sortCategoriesByCustomOrder(
        categories: List<CategoryEntity>,
        customOrder: List<String>
    ): List<CategoryEntity> {
        if (categories.size <= 1 || customOrder.isEmpty()) return categories
        val orderIndexMap = HashMap<String, Int>(customOrder.size)
        customOrder.forEachIndexed { index, name ->
            val key = name.trim().lowercase()
            if (key.isNotEmpty() && !orderIndexMap.containsKey(key)) {
                orderIndexMap[key] = index
            }
        }
        return categories.sortedWith(
            compareBy<CategoryEntity> { cat ->
                orderIndexMap[cat.name.trim().lowercase()] ?: Int.MAX_VALUE
            }.thenBy { it.createdAt }
        )
    }

    private fun computeMatchedCategoryShortcuts(
        rawQuery: String,
        categories: List<CategoryEntity>,
        allItems: List<BarcodeItem>
    ): List<CategorySearchShortcut> {
        val cleanQuery = rawQuery.trim()
        if (cleanQuery.isEmpty() || categories.isEmpty()) return emptyList()

        val matchingCategories = categories
            .mapNotNull { cat ->
                val catName = cat.name.trim()
                if (catName.isEmpty()) return@mapNotNull null
                val rank = when {
                    catName.equals(cleanQuery, ignoreCase = true) -> 0
                    catName.startsWith(cleanQuery, ignoreCase = true) -> 1
                    catName.contains(cleanQuery, ignoreCase = true) -> 2
                    else -> return@mapNotNull null
                }
                rank to cat
            }
            .sortedBy { it.first }
            .map { it.second }

        if (matchingCategories.isEmpty()) return emptyList()

        val countsByCat = HashMap<String, Int>(categories.size.coerceAtLeast(8))
        for (item in allItems) {
            val key = item.category.trim().lowercase()
            if (key.isNotEmpty()) {
                countsByCat[key] = (countsByCat[key] ?: 0) + 1
            }
        }

        return matchingCategories.map { cat ->
            val count = countsByCat[cat.name.trim().lowercase()] ?: 0
            CategorySearchShortcut(category = cat, itemCount = count)
        }
    }

    fun moveCategoryUp(category: CategoryEntity) {
        moveCategoryByOffset(category, -1)
    }

    fun moveCategoryDown(category: CategoryEntity) {
        moveCategoryByOffset(category, 1)
    }

    private fun moveCategoryByOffset(category: CategoryEntity, offset: Int) {
        val currentOrdered = allCategoriesStateFlow.value.ifEmpty { uiState.value.categories }
        if (currentOrdered.size <= 1) return
        val currentNames = currentOrdered.map { it.name.trim() }.toMutableList()
        val index = currentNames.indexOfFirst { it.equals(category.name.trim(), ignoreCase = true) }
        if (index == -1) return
        val targetIndex = (index + offset).coerceIn(0, currentNames.lastIndex)
        if (targetIndex == index) return
        val moved = currentNames.removeAt(index)
        currentNames.add(targetIndex, moved)
        ScanSoundPlayer.playSoftClick()
        categoryCustomOrderFlow.value = currentNames
        saveCategoryCustomOrderToPrefs(currentNames)
    }

    fun reorderCategories(orderedNames: List<String>) {
        val cleaned = orderedNames.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        categoryCustomOrderFlow.value = cleaned
        saveCategoryCustomOrderToPrefs(cleaned)
    }

    fun createCategory(name: String, iconKey: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repository.createCategory(cleanName, iconKey)
            val currentOrder = categoryCustomOrderFlow.value
            if (currentOrder.isNotEmpty() && currentOrder.none { it.equals(cleanName, ignoreCase = true) }) {
                val updatedOrder = currentOrder + cleanName
                categoryCustomOrderFlow.value = updatedOrder
                saveCategoryCustomOrderToPrefs(updatedOrder)
            }
        }
    }

    fun updateCategory(category: CategoryEntity, newName: String, newIconKey: String) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            val wasSelected = selectedCategoryFlow.value.equals(category.name, ignoreCase = true)
            val currentOrder = categoryCustomOrderFlow.value
            if (currentOrder.isNotEmpty()) {
                val updatedOrder = currentOrder.map { existing ->
                    if (existing.equals(category.name.trim(), ignoreCase = true)) cleanName else existing
                }.distinctBy { it.lowercase() }
                categoryCustomOrderFlow.value = updatedOrder
                saveCategoryCustomOrderToPrefs(updatedOrder)
            }
            repository.updateCategory(category, cleanName, newIconKey)
            if (wasSelected) {
                selectedCategoryFlow.value = cleanName
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            if (selectedCategoryFlow.value.equals(category.name, ignoreCase = true)) {
                visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
                selectedCategoryFlow.value = ""
            }
            val currentOrder = categoryCustomOrderFlow.value
            if (currentOrder.isNotEmpty()) {
                val updatedOrder = currentOrder.filterNot { it.equals(category.name.trim(), ignoreCase = true) }
                categoryCustomOrderFlow.value = updatedOrder
                saveCategoryCustomOrderToPrefs(updatedOrder)
            }
            repository.deleteCategory(category)
            ScanSoundPlayer.playItemDeleted()
        }
    }

    // --- Multi-Select Actions ---

    fun enterSelectionMode(initialId: Long? = null) {
        ScanSoundPlayer.triggerSelectionHaptic()
        selectionStateFlow.value = SelectionState(
            isSelectionMode = true,
            selectedIds = if (initialId != null) setOf(initialId) else emptySet(),
            showDeleteConfirmation = false
        )
    }

    fun toggleItemSelection(id: Long) {
        val current = selectionStateFlow.value
        val nextIds = if (current.selectedIds.contains(id)) {
            current.selectedIds - id
        } else {
            current.selectedIds + id
        }
        ScanSoundPlayer.triggerSelectionHaptic()
        selectionStateFlow.value = current.copy(
            isSelectionMode = nextIds.isNotEmpty(),
            selectedIds = nextIds,
            showDeleteConfirmation = if (nextIds.isEmpty()) false else current.showDeleteConfirmation
        )
    }

    fun selectAllVisibleItems() {
        val allIds = uiState.value.results.map { it.item.id }.toSet()
        selectionStateFlow.value = selectionStateFlow.value.copy(
            isSelectionMode = true,
            selectedIds = allIds
        )
    }

    fun exitSelectionMode() {
        selectionStateFlow.value = SelectionState()
    }

    fun requestDeleteSelected() {
        if (selectionStateFlow.value.selectedIds.isNotEmpty()) {
            selectionStateFlow.value = selectionStateFlow.value.copy(showDeleteConfirmation = true)
        }
    }

    fun dismissDeleteSelectedConfirmation() {
        selectionStateFlow.value = selectionStateFlow.value.copy(showDeleteConfirmation = false)
    }

    fun confirmDeleteSelected() {
        val ids = selectionStateFlow.value.selectedIds.toList()
        selectionStateFlow.value = SelectionState()
        viewModelScope.launch {
            repository.softDeleteByIds(ids)
            if (ids.isNotEmpty()) {
                ScanSoundPlayer.playItemDeleted()
            }
        }
    }

    fun requestMoveSelectedToCategory() {
        if (selectionStateFlow.value.selectedIds.isNotEmpty()) {
            selectionStateFlow.value = selectionStateFlow.value.copy(showMoveToCategoryDialog = true)
        }
    }

    fun dismissMoveSelectedToCategory() {
        selectionStateFlow.value = selectionStateFlow.value.copy(showMoveToCategoryDialog = false)
    }

    fun confirmMoveSelectedToCategory(categoryName: String) {
        val ids = selectionStateFlow.value.selectedIds.toList()
        selectionStateFlow.value = SelectionState()
        viewModelScope.launch {
            repository.moveSelectedItemsToCategory(ids, categoryName)
            ScanSoundPlayer.playSoftClick()
        }
    }

    fun addSelectedItemsToBeamTray() {
        val selectedIds = selectionStateFlow.value.selectedIds
        if (selectedIds.isEmpty()) return
        val allCatalogItems = allItemsStateFlow.value.ifEmpty { uiState.value.allItems }
        val selectedItems = allCatalogItems.filter { it.id in selectedIds }
        selectionStateFlow.value = SelectionState()
        if (selectedItems.isNotEmpty()) {
            syncCoordinator.addItemsToBeamTray(selectedItems)
        }
    }

    fun removeItemFromBeamTray(barcode: String) {
        syncCoordinator.removeItemFromBeamTray(barcode)
    }

    fun clearBeamTray() {
        syncCoordinator.clearBeamTray()
    }

    fun beamTrayNow(
        targetEndpointIds: Set<String>? = null,
        restrictSavingAndScreenshots: Boolean = false
    ) {
        syncCoordinator.beamTrayNow(
            targetEndpointIds = targetEndpointIds,
            restrictSavingAndScreenshots = isAdminModeFlow.value && restrictSavingAndScreenshots,
            onAllConfirmedCloseModal = ::closeModal
        )
    }

    // --- Duplicate Barcodes Cleanup ---

    fun requestDeleteDuplicateBarcodes() {
        duplicateFeedbackFlow.value = null
        showDuplicateConfirmFlow.value = true
    }

    fun dismissDeleteDuplicateConfirm() {
        showDuplicateConfirmFlow.value = false
    }

    fun clearDuplicateFeedback() {
        duplicateFeedbackFlow.value = null
    }

    fun confirmDeleteDuplicateBarcodes() {
        showDuplicateConfirmFlow.value = false
        viewModelScope.launch {
            val removedCount = repository.deleteDuplicateBarcodes()
            if (removedCount > 0) {
                ScanSoundPlayer.playItemDeleted()
            } else {
                ScanSoundPlayer.playSoftClick()
            }
            duplicateFeedbackFlow.value = if (removedCount > 0) {
                "Deleted $removedCount duplicate barcode(s)"
            } else {
                "No duplicate barcodes found"
            }
        }
    }

    // --- Backup Export & Import (delegated to PosBackupManager) ---

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = repository.exportBackupJson(
                    keywordGroups = keywordGroupsFlow.value,
                    exportedByDeviceId = localDeviceId
                )
                val wroteOk = PosBackupManager.writeBackupToUri(
                    context = getApplication(),
                    uri = uri,
                    jsonString = json
                )
                if (wroteOk) {
                    ScanSoundPlayer.playBatchSyncComplete()
                } else {
                    ScanSoundPlayer.playActionError()
                }
                val msg = if (wroteOk) {
                    "Backup exported successfully"
                } else {
                    if (isArabicUi()) "فشل تصدير ملف النسخة الاحتياطية" else "Failed to export backup file"
                }
                syncCoordinator.showTemporaryBeamFeedback(message = msg, durationMs = 3000L)
            } catch (_: Exception) {
                ScanSoundPlayer.playActionError()
                syncCoordinator.showTemporaryBeamFeedback(
                    message = if (isArabicUi()) "فشل تصدير ملف النسخة الاحتياطية" else "Failed to export backup file",
                    durationMs = 3000L
                )
            }
        }
    }

    fun readBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val json = PosBackupManager.readBackupTextFromUri(getApplication(), uri)
                if (!json.isNullOrBlank()) {
                    val parsed = repository.parseBackupJson(json)
                    if (PosBackupManager.isValidParsedBackup(parsed)) {
                        pendingBackupFlow.value = parsed
                        ScanSoundPlayer.playSoftClick()
                    } else {
                        ScanSoundPlayer.playActionError()
                        syncCoordinator.showTemporaryBeamFeedback(
                            message = if (isArabicUi()) "ملف النسخة الاحتياطية المختار فارغ أو غير صالح" else "Selected backup file is empty or invalid",
                            durationMs = 3000L
                        )
                    }
                } else {
                    ScanSoundPlayer.playActionError()
                    syncCoordinator.showTemporaryBeamFeedback(
                        message = if (isArabicUi()) "ملف النسخة الاحتياطية المختار فارغ" else "Selected backup file is empty",
                        durationMs = 3000L
                    )
                }
            } catch (_: Exception) {
                ScanSoundPlayer.playActionError()
                syncCoordinator.showTemporaryBeamFeedback(
                    message = if (isArabicUi()) "فشل قراءة ملف النسخة الاحتياطية" else "Failed to read backup file",
                    durationMs = 3000L
                )
            }
        }
    }

    fun confirmImportBackup(
        overrideExisting: Boolean,
        includeStatistics: Boolean = true
    ) {
        val backup = pendingBackupFlow.value ?: return
        pendingBackupFlow.value = null
        viewModelScope.launch {
            val applyResult = repository.applyBackup(
                backup = backup,
                overrideExisting = overrideExisting,
                includeStatistics = includeStatistics
            )
            if (overrideExisting || backup.keywordGroups.isNotEmpty()) {
                val mergedGroups = PosBackupManager.mergeKeywordGroupsOnBackupImport(
                    existingGroups = keywordGroupsFlow.value,
                    importedGroups = backup.keywordGroups,
                    overrideExisting = overrideExisting
                )
                updateKeywordGroupsState(mergedGroups)
            }
            analyticsManager.refreshCurrentAnalytics()
            ScanSoundPlayer.playBatchSyncComplete()
            val statsSuffix = if (applyResult.restoredScanEventsCount > 0) {
                " & ${applyResult.restoredScanEventsCount} scan event(s)"
            } else {
                ""
            }
            val msg = if (overrideExisting) {
                "Restored ${applyResult.addedItemsCount} item(s)$statsSuffix from backup"
            } else if (applyResult.skippedItemsCount > 0) {
                "Imported ${applyResult.addedItemsCount} new item(s)$statsSuffix (${applyResult.skippedItemsCount} existing skipped)"
            } else {
                "Imported ${applyResult.addedItemsCount} new item(s)$statsSuffix"
            }
            syncCoordinator.showTemporaryBeamFeedback(message = msg, durationMs = 3200L)
        }
    }

    fun dismissBackupImportDialog() {
        pendingBackupFlow.value = null
    }

    // --- Unified Sync Modal & P2P Sync Actions ---

    fun openUnifiedSyncModal() {
        recordUserActivity()
        nearbyMeshManager.wakeAndBoostConnections()
        val currentPhase = uiState.value.catalogSyncProgress.phase
        val isActiveSync = currentPhase == com.example.mesh.CatalogSyncPhase.COMPARING_CATALOGS ||
            currentPhase == com.example.mesh.CatalogSyncPhase.SENDING_CHUNKS ||
            currentPhase == com.example.mesh.CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION
        if (!isActiveSync) {
            nearbyMeshManager.resetCatalogSyncProgress()
        }
        activeModalFlow.value = ActiveModal.BEAM_UNIFIED_SYNC
    }

    fun minimizeUnifiedSyncModal() {
        activeModalFlow.value = ActiveModal.NONE
    }

    fun startUnifiedSyncToPeers(
        targetEndpointId: String?,
        fieldSelection: UnifiedSyncFieldSelection
    ) {
        val currentState = uiState.value
        val kwPayloads = keywordGroupsFlow.value.map { group ->
            CatalogSyncKeywordGroupPayload(
                id = group.id,
                words = group.words
            )
        }
        nearbyMeshManager.startUnifiedSyncToPeers(
            targetEndpointId = targetEndpointId,
            items = currentState.allItems,
            categories = currentState.categories,
            keywordGroups = kwPayloads,
            fieldSelection = fieldSelection
        )
    }

    fun dismissIncomingUnifiedSyncOffer() {
        val offer = uiState.value.incomingUnifiedSyncOffer ?: return
        nearbyMeshManager.dismissUnifiedSyncOffer(offer.sessionId)
    }

    fun acceptIncomingUnifiedSyncOffer(
        itemChanges: List<UnifiedSyncAppliedItemChange>,
        selectedCategories: List<CatalogSyncCategoryPayload>,
        selectedKeywordGroups: List<CatalogSyncKeywordGroupPayload>
    ) {
        val offer = uiState.value.incomingUnifiedSyncOffer ?: return
        syncCoordinator.acceptIncomingUnifiedSyncOffer(
            offer = offer,
            itemChanges = itemChanges,
            selectedCategories = selectedCategories,
            selectedKeywordGroups = selectedKeywordGroups,
            currentKeywordGroups = keywordGroupsFlow.value,
            onUpdateKeywordGroups = ::updateKeywordGroupsState
        )
    }

    fun cancelCatalogSync() {
        nearbyMeshManager.resetCatalogSyncProgress()
    }

    // --- Scanner, Visual Search, and Save/Delete Item ---

    fun onBarcodeScanned(scannedCode: String) {
        val cleanCode = scannedCode.trim()
        if (cleanCode.isEmpty()) {
            ScanSoundPlayer.playActionError()
            return
        }

        if (!scannerForCreateFlow.value && tryTriggerSecretCode(cleanCode)) {
            activeModalFlow.value = ActiveModal.NONE
            return
        }

        ScanSoundPlayer.playScanSuccess()

        if (scannerForCreateFlow.value) {
            scannerForCreateFlow.value = false
            prefilledBarcodeFlow.value = cleanCode
            createDraftFlow.value = createDraftFlow.value.copy(barcodeNumber = cleanCode)
            activeModalFlow.value = ActiveModal.CREATE_OR_EDIT
            return
        }

        recordLocalPersonalScan()

        val existing = uiState.value.allItems.find { it.barcode == cleanCode }
        if (existing != null) {
            openItemDetail(existing)
        } else {
            openCreateModal(cleanCode)
        }
    }

    fun runVisualSimilaritySearch(capturedBitmap: Bitmap) {
        viewModelScope.launch {
            visualSearchFlow.value = visualSearchFlow.value.copy(isProcessing = true)
            val app = getApplication<Application>()
            val cachedItems = allItemsStateFlow.value
            val (previewThumb, sourceForRecrop, finalProbes) = withContext(Dispatchers.Default) {
                val sq = VisualFeatureExtractor.centerCropSquare(capturedBitmap, 220)
                val maxRecropSide = minOf(640, minOf(capturedBitmap.width, capturedBitmap.height)).coerceAtLeast(220)
                val recropBmp = VisualFeatureExtractor.centerCropSquare(capturedBitmap, maxRecropSide)
                val primaryProbes = VisualFeatureExtractor.extractQueryDualProbes(capturedBitmap, app)

                // Adaptive retry: only run tighter crop, zoomed-out pad & 90/180/270 rotations when top score is weak (< 0.62)
                var probes = primaryProbes
                if (primaryProbes.any { it.isNeural } && cachedItems.isNotEmpty()) {
                    var bestPrimary = 0f
                    for (item in cachedItems) {
                        if (item.imagePath.isBlank()) continue
                        val emb = VisualFeatureExtractor.getCachedOrStoredDualEmbedding(item, app) ?: continue
                        val sim = VisualFeatureExtractor.computeDualSimilarity(primaryProbes, emb).score
                        if (sim > bestPrimary) {
                            bestPrimary = sim
                            if (bestPrimary >= 0.62f) break
                        }
                    }
                    if (bestPrimary < 0.62f) {
                        val fallbackProbes = VisualFeatureExtractor.extractAdaptiveFallbackProbes(capturedBitmap, app)
                        if (fallbackProbes.isNotEmpty()) {
                            probes = primaryProbes + fallbackProbes
                        }
                    }
                }
                Triple(sq, recropBmp, probes)
            }
            val primaryDual = finalProbes.firstOrNull()
            val legacyProbes = finalProbes.filter { !it.isNeural }.map { it.rgb }
            visibleCatalogLimitFlow.value = CATALOG_PAGE_SIZE
            _searchQuery.value = ""
            visualSearchFlow.value = VisualSearchState(
                isActive = true,
                isProcessing = false,
                queryBitmap = previewThumb,
                querySourceBitmap = sourceForRecrop,
                queryVector = primaryDual?.rgb ?: FloatArray(0),
                queryEnsemble = legacyProbes,
                queryDualProbes = finalProbes,
                showAllVisualMatches = false
            )
            activeModalFlow.value = ActiveModal.NONE
        }
    }

    fun expandVisualSearchResults() {
        if (!visualSearchFlow.value.isActive) return
        visualSearchFlow.value = visualSearchFlow.value.copy(showAllVisualMatches = true)
    }

    private fun computeVisualSearchResults(
        items: List<BarcodeItem>,
        categoryFiltered: List<BarcodeItem>,
        selectedCategory: String,
        visualState: VisualSearchState
    ): List<CatalogSearchResult> {
        val hasNeuralProbe = visualState.queryDualProbes.any { it.isNeural }
        val minThreshold = when {
            visualState.showAllVisualMatches && hasNeuralProbe -> 0.26f
            visualState.showAllVisualMatches -> 0.36f
            hasNeuralProbe -> 0.36f
            else -> 0.52f
        }
        val relativeDelta = if (hasNeuralProbe) 0.12f else 0.095f
        val maxVisualResults = when {
            visualState.showAllVisualMatches -> 30
            hasNeuralProbe -> 12
            else -> 8
        }

        var visualScored = scoreVisualPool(categoryFiltered, visualState)
        if ((visualScored.firstOrNull()?.visualSimilarity ?: 0f) < minThreshold && selectedCategory.isNotBlank()) {
            visualScored = scoreVisualPool(items, visualState)
        }
        val topVisualScore = visualScored.firstOrNull()?.visualSimilarity ?: 0f
        if (topVisualScore < minThreshold) {
            return emptyList()
        }
        val selected = if (visualState.showAllVisualMatches) {
            visualScored.filter { (it.visualSimilarity ?: 0f) >= minThreshold }.take(maxVisualResults)
        } else {
            val relativeCutoff = (topVisualScore - relativeDelta).coerceAtLeast(minThreshold)
            visualScored.filter { (it.visualSimilarity ?: 0f) >= relativeCutoff }.take(maxVisualResults)
        }

        if (!hasNeuralProbe || visualScored.size < 5) {
            return selected
        }

        // Calibrate displayed confidence against the catalog's background score distribution so a clear
        // match at raw 0.55 vs. 0.18 background displays as ~80%+ instead of a misleading 55%.
        var sum = 0.0
        for (entry in visualScored) {
            sum += entry.fuzzyScore
        }
        val mean = (sum / visualScored.size).toFloat()
        var varSum = 0.0
        for (entry in visualScored) {
            val d = entry.fuzzyScore - mean
            varSum += d * d
        }
        val stdDev = kotlin.math.sqrt(varSum / visualScored.size).toFloat()

        return selected.map { entry ->
            val raw = entry.fuzzyScore
            val rawMapped = ((raw - 0.24f) / 0.56f).coerceIn(0f, 1f)
            val zMapped = if (stdDev > 0.02f) {
                (((raw - mean) / stdDev) / 4.8f).coerceIn(0f, 1f)
            } else {
                rawMapped
            }
            val displayConf = (0.55f * rawMapped + 0.45f * zMapped).coerceIn(0.35f, 0.99f)
            entry.copy(visualSimilarity = displayConf)
        }
    }

    private fun scoreVisualPool(
        pool: List<BarcodeItem>,
        visualState: VisualSearchState
    ): List<CatalogSearchResult> {
        val probes = visualState.queryDualProbes.ifEmpty {
            visualState.queryEnsemble.ifEmpty {
                if (visualState.queryVector.isNotEmpty()) listOf(visualState.queryVector) else emptyList()
            }.map { vec -> VisualFeatureExtractor.DualEmbedding(rgb = vec, gray = vec, isNeural = false) }
        }
        if (probes.isEmpty()) return emptyList()
        val app = getApplication<Application>()

        return pool
            .filter { it.imagePath.isNotBlank() }
            .mapNotNull { item ->
                val itemEmb = VisualFeatureExtractor.getCachedOrStoredDualEmbedding(item, app) ?: return@mapNotNull null
                val match = VisualFeatureExtractor.computeDualSimilarity(probes, itemEmb)
                val kind = if (match.isColorVariant) {
                    VisualMatchKind.VISUAL_COLOR_VARIANT
                } else {
                    VisualMatchKind.VISUAL_EXACT
                }
                CatalogSearchResult(
                    item = item,
                    fuzzyScore = match.score,
                    visualSimilarity = match.score,
                    visualMatchKind = kind
                )
            }
            .sortedByDescending { it.visualSimilarity ?: 0f }
    }

    fun saveCatalogItem(
        existingId: Long?,
        name: String,
        barcode: String,
        price: String = "",
        notes: String = "",
        category: String,
        bitmap: Bitmap?,
        existingImagePath: String?,
        existingVectorCsv: String?,
        restrictSavingAndScreenshots: Boolean = false
    ) {
        val cleanName = name.trim()
        val cleanBarcode = barcode.trim()
        val cleanPrice = price.trim()
        val cleanNotes = notes.trim()
        val cleanCategory = category.trim()
        if (cleanName.isEmpty() || cleanBarcode.isEmpty()) {
            ScanSoundPlayer.playActionError()
            return
        }

        viewModelScope.launch {
            if (cleanCategory.isNotEmpty()) {
                repository.createCategory(cleanCategory, "GENERAL")
            }

            val app = getApplication<Application>()
            val (savedImagePath, vecCsv) = withContext(Dispatchers.IO) {
                if (bitmap != null) {
                    val path = VisualFeatureExtractor.saveBitmapToDisk(bitmap, app)
                    val dual = VisualFeatureExtractor.extractDualEmbedding(bitmap, app)
                    path to VisualFeatureExtractor.dualEmbeddingToStoredString(dual)
                } else if (!existingImagePath.isNullOrBlank()) {
                    val vec = if (!existingVectorCsv.isNullOrBlank() &&
                        (existingVectorCsv.startsWith(VisualFeatureExtractor.VERSION_V8_PREFIX) || !NeuralImageEmbedder.isAvailable(app))
                    ) {
                        existingVectorCsv
                    } else {
                        val existingBmp = VisualFeatureExtractor.loadBitmapFromPath(existingImagePath, app)
                        if (existingBmp != null) {
                            val dual = VisualFeatureExtractor.extractDualEmbedding(existingBmp, app)
                            VisualFeatureExtractor.dualEmbeddingToStoredString(dual)
                        } else {
                            existingVectorCsv.orEmpty()
                        }
                    }
                    existingImagePath to vec
                } else {
                    "" to ""
                }
            }

            val existingItem = editingItemFlow.value
            val entity = BarcodeItem(
                id = existingId ?: 0L,
                barcode = cleanBarcode,
                name = cleanName,
                category = cleanCategory,
                price = cleanPrice,
                notes = cleanNotes,
                imagePath = savedImagePath,
                featureVectorCsv = vecCsv,
                createdAt = existingItem?.createdAt ?: System.currentTimeMillis(),
                usageCount = existingItem?.usageCount ?: 0,
                lastUsedAt = existingItem?.lastUsedAt ?: 0L,
                restrictSavingAndScreenshots = restrictSavingAndScreenshots
            )

            if (existingId != null && existingId > 0L) {
                val savedEntity = repository.updateItemWithAnalyticsSync(existingItem, entity)
                selectedItemFlow.value = savedEntity
                analyticsManager.refreshCurrentAnalytics()
            } else {
                repository.insertItem(entity)
                analyticsManager.refreshCurrentAnalytics()
            }
            ScanSoundPlayer.playSoftClick()
            activeModalFlow.value = ActiveModal.NONE
        }
    }

    fun deleteItem(item: BarcodeItem) {
        cancelScanCountingThreshold()
        viewModelScope.launch {
            repository.softDeleteItem(item)
            swipedDetailItemIds.remove(item.id)
            if (selectedItemFlow.value?.id == item.id) {
                selectedItemFlow.value = null
            }
            ScanSoundPlayer.playItemDeleted()
            activeModalFlow.value = ActiveModal.NONE
        }
    }

    // --- Recently Deleted Recycle Bin (24-Hour Local Store) ---

    fun purgeExpiredRecentlyDeletedItems() {
        viewModelScope.launch {
            repository.purgeExpiredRecentlyDeletedItems()
        }
    }

    fun restoreRecentlyDeletedItem(item: RecentlyDeletedItem) {
        viewModelScope.launch {
            val restored = repository.restoreRecentlyDeletedItem(item.entryId)
            if (restored != null) {
                ScanSoundPlayer.playItemSaved()
                analyticsManager.refreshCurrentAnalytics()
            }
        }
    }

    fun restoreRecentlyDeletedItems(entryIds: Set<String>) {
        if (entryIds.isEmpty()) return
        viewModelScope.launch {
            val restoredCount = repository.restoreRecentlyDeletedItems(entryIds)
            if (restoredCount > 0) {
                ScanSoundPlayer.playItemSaved()
                analyticsManager.refreshCurrentAnalytics()
            }
        }
    }

    fun restoreAllRecentlyDeletedItems() {
        val allIds = uiState.value.recentlyDeletedItems.map { it.entryId }.toSet()
        restoreRecentlyDeletedItems(allIds)
    }

    fun permanentlyDeleteRecentlyDeletedItem(item: RecentlyDeletedItem) {
        viewModelScope.launch {
            val removed = repository.permanentlyDeleteRecentlyDeletedItem(item.entryId)
            if (removed) {
                ScanSoundPlayer.playItemDeleted()
            }
        }
    }

    fun permanentlyDeleteRecentlyDeletedItems(entryIds: Set<String>) {
        if (entryIds.isEmpty()) return
        viewModelScope.launch {
            val removedCount = repository.permanentlyDeleteRecentlyDeletedItems(entryIds)
            if (removedCount > 0) {
                ScanSoundPlayer.playItemDeleted()
            }
        }
    }

    fun permanentlyDeleteAllRecentlyDeletedItems() {
        val allIds = uiState.value.recentlyDeletedItems.map { it.entryId }.toSet()
        permanentlyDeleteRecentlyDeletedItems(allIds)
    }
}
