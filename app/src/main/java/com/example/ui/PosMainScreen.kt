package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CategoryEntity
import com.example.mesh.MaintenanceSyncBadgePhase
import com.example.mesh.MaintenanceSyncBadgeState
import com.example.mesh.NearbyMeshManager
import com.example.util.AppUpdatePhase
import com.example.util.AppUpdateUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.InWindowOverlayHost
import com.example.ui.components.InWindowOverlayHostRenderer
import com.example.ui.components.LocalInWindowOverlayHost
import com.example.ui.components.AnalyticsDashboardModal
import com.example.ui.components.AnimatedBeamLogo
import com.example.ui.components.BackupImportModeDialog
import com.example.ui.components.BarcodeScannerModal
import com.example.ui.components.BeamItemModal
import com.example.ui.components.BeamUnifiedSyncModal
import com.example.ui.components.CatalogListItemCard
import com.example.ui.components.BarcodeScannerIcon
import com.example.ui.components.CategoryIconOption
import com.example.ui.components.ChaChingOverlayPill
import com.example.ui.components.EasterEggEvent
import com.example.ui.components.Error404OverlayPill
import com.example.ui.components.MilestoneCelebrationCard
import com.example.ui.components.NeonArcadeOverlay
import com.example.ui.components.NightShiftGreetingPill
import com.example.ui.components.SpinningFootballCrestOverlay
import com.example.ui.components.milestoneInfoFor
import com.example.ui.i18n.formatThemePresetLabel
import com.example.ui.components.CategoryManagerModal
import com.example.ui.components.ConfirmDeleteDuplicatesDialog
import com.example.ui.components.ConfirmDeleteSelectedDialog
import com.example.ui.components.ConnectedPeersModal
import com.example.ui.components.CreateEditItemModal
import com.example.ui.components.CropAndRotateImageDialog
import com.example.ui.components.HiddenBarcodeModal
import com.example.ui.components.IncomingBarcodeReviewDialog
import com.example.ui.components.IncomingUnifiedSyncDialog
import com.example.ui.components.ItemDetailModal
import com.example.ui.components.MoveSelectedToCategoryDialog
import com.example.ui.components.ReceivedBeamHistoryModal
import com.example.ui.components.RenameDeviceDialog
import com.example.ui.components.ThemeSettingsModal
import com.example.ui.components.AppUpdateModal
import com.example.ui.components.ExperimentalFeaturesModal
import com.example.ui.components.MeshRoomSetupModal
import com.example.ui.components.VisualImageSearchModal
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatItemsCount
import com.example.ui.i18n.formatVisualResultsBanner
import com.example.ui.i18n.formatProgressOf
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.NearbyPermissionsHelper
import com.example.util.ScanSoundPlayer
import com.example.util.normalizeToWesternDigits
import com.example.util.resolveContentIsRtl
import android.app.Activity
import android.content.Intent
import android.widget.Toast
import kotlinx.coroutines.delay

@Composable
fun PosMainScreen(
    viewModel: PosViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val openSettingsInAdvancedPage by viewModel.openSettingsInAdvancedPage.collectAsStateWithLifecycle()
    val openSettingsInItemMaintenance by viewModel.openSettingsInItemMaintenance.collectAsStateWithLifecycle()
    val initialMaintenanceBarcode by viewModel.initialMaintenanceBarcode.collectAsStateWithLifecycle()
    val isAnalyticsOpen by viewModel.isAnalyticsOpen.collectAsStateWithLifecycle()
    val autoCheckUpdates by viewModel.autoCheckUpdates.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val visualIndexingProgress by viewModel.visualIndexingProgress.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val easterEggTrigger by viewModel.easterEggEvent.collectAsStateWithLifecycle()
    val unlockedSecretThemes by viewModel.unlockedSecretThemes.collectAsStateWithLifecycle()
    val pendingMilestone by viewModel.pendingMilestone.collectAsStateWithLifecycle()
    var showNightShiftGreeting by remember { mutableStateOf(false) }
    var activeMilestonePopup by remember { mutableStateOf<Int?>(null) }
    var lastClubWasRealMadrid by remember { mutableStateOf(true) }
    var lastClubUnlockedTheme by remember { mutableStateOf<com.example.ui.theme.AppThemePreset?>(null) }
    var lastChaChingUnlockedTheme by remember { mutableStateOf<com.example.ui.theme.AppThemePreset?>(null) }
    var lastNeonUnlockedTheme by remember { mutableStateOf<com.example.ui.theme.AppThemePreset?>(null) }
    LaunchedEffect(easterEggTrigger) {
        val trigger = easterEggTrigger ?: return@LaunchedEffect
        when (trigger.event) {
            EasterEggEvent.REAL_MADRID -> {
                lastClubWasRealMadrid = true
                lastClubUnlockedTheme = trigger.unlockedTheme
            }
            EasterEggEvent.BARCELONA -> {
                lastClubWasRealMadrid = false
                lastClubUnlockedTheme = trigger.unlockedTheme
            }
            EasterEggEvent.CHA_CHING -> {
                lastChaChingUnlockedTheme = trigger.unlockedTheme
            }
            EasterEggEvent.NEON_ARCADE -> {
                lastNeonUnlockedTheme = trigger.unlockedTheme
            }
            EasterEggEvent.ERROR_404 -> Unit
        }
    }
    LaunchedEffect(Unit) {
        if (viewModel.checkNightShiftGreetingEligible()) {
            showNightShiftGreeting = true
        }
    }
    LaunchedEffect(activeMilestonePopup) {
        if (activeMilestonePopup != null) {
            delay(4000L)
            activeMilestonePopup = null
        }
    }
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    val effectiveTopLeftBadgeState = remember(uiState.maintenanceSyncBadgeState, appUpdateState, strings, isArabic) {
        resolveTopLeftBadgeState(uiState.maintenanceSyncBadgeState, appUpdateState, strings, isArabic)
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    var overflowExpanded by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var showRecropVisualQueryDialog by remember { mutableStateOf(false) }
    val recropSource = uiState.visualSearchState.querySourceBitmap ?: uiState.visualSearchState.queryBitmap
    if (showRecropVisualQueryDialog && recropSource != null) {
        CropAndRotateImageDialog(
            initialBitmap = recropSource,
            onDismiss = { showRecropVisualQueryDialog = false },
            onApply = { croppedBmp ->
                showRecropVisualQueryDialog = false
                viewModel.runVisualSimilaritySearch(croppedBmp)
            }
        )
    }
    var pendingOpenMeshModal by remember { mutableStateOf(false) }
    var activeBadgeTooltip by remember { mutableStateOf<MaintenanceSyncBadgeState?>(null) }

    LaunchedEffect(appUpdateState.pendingAutoInstall) {
        if (appUpdateState.pendingAutoInstall) {
            viewModel.consumePendingAutoInstall(context)
        }
    }

    LaunchedEffect(activeBadgeTooltip) {
        if (activeBadgeTooltip != null) {
            delay(2600L)
            activeBadgeTooltip = null
        }
    }

    LaunchedEffect(effectiveTopLeftBadgeState) {
        val currentTip = activeBadgeTooltip ?: return@LaunchedEffect
        val live = effectiveTopLeftBadgeState
        // Keep error tooltip visible for the full 2.6s even after the 2s red badge clears
        if (currentTip.phase == MaintenanceSyncBadgePhase.ERROR) return@LaunchedEffect
        if (live.phase == MaintenanceSyncBadgePhase.IDLE) {
            activeBadgeTooltip = null
        } else if (live.phase == currentTip.phase) {
            activeBadgeTooltip = live
        }
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK || NearbyPermissionsHelper.isBluetoothEnabled(context)) {
            viewModel.onBluetoothEnabled()
        }
    }

    val nearbyPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val hasCoreNearbyPermissions = NearbyPermissionsHelper.hasRequiredNearbyPermissions(context)
        if (hasCoreNearbyPermissions) {
            val btEnabled = NearbyPermissionsHelper.isBluetoothEnabled(context)
            val wifiEnabled = NearbyPermissionsHelper.isWifiEnabled(context)
            if (!btEnabled || !wifiEnabled) {
                if (!btEnabled) {
                    viewModel.setPendingEnableMeshOnBluetooth(true)
                    val directStarted = NearbyPermissionsHelper.enableBluetoothDirectly(context)
                    if (!directStarted) {
                        try {
                            val enableBtIntent = Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE)
                            enableBluetoothLauncher.launch(enableBtIntent)
                        } catch (_: Exception) {
                        }
                    }
                }
                if (!wifiEnabled) {
                    viewModel.setPendingEnableMeshOnWifi(true)
                    NearbyPermissionsHelper.enableWifiDirectly(context)
                }
                if (NearbyPermissionsHelper.isBluetoothEnabled(context) && NearbyPermissionsHelper.isWifiEnabled(context)) {
                    viewModel.toggleMesh(true)
                }
            } else {
                viewModel.toggleMesh(true)
            }
            if (pendingOpenMeshModal) {
                viewModel.openConnectedPeersModal()
            }
        } else {
            Toast.makeText(
                context,
                "Bluetooth and Nearby permissions are required for offline P2P mesh.",
                Toast.LENGTH_LONG
            ).show()
        }
        pendingOpenMeshModal = false
    }

    val requestEnableBluetoothAndMesh: (andOpenModal: Boolean) -> Unit = { andOpenModal ->
        if (!uiState.roomConfig.isConfigured) {
            viewModel.openMeshRoomSetupModal()
        } else if (!NearbyPermissionsHelper.hasRequiredNearbyPermissions(context)) {
            pendingOpenMeshModal = andOpenModal
            nearbyPermissionsLauncher.launch(NearbyPermissionsHelper.getCoreRadioPermissions())
        } else {
            val btEnabled = NearbyPermissionsHelper.isBluetoothEnabled(context)
            val wifiEnabled = NearbyPermissionsHelper.isWifiEnabled(context)
            if (!btEnabled || !wifiEnabled) {
                if (!btEnabled) {
                    viewModel.setPendingEnableMeshOnBluetooth(true)
                    val directStarted = NearbyPermissionsHelper.enableBluetoothDirectly(context)
                    if (!directStarted) {
                        try {
                            val enableBtIntent = Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE)
                            enableBluetoothLauncher.launch(enableBtIntent)
                        } catch (_: Exception) {
                        }
                    }
                }
                if (!wifiEnabled) {
                    viewModel.setPendingEnableMeshOnWifi(true)
                    NearbyPermissionsHelper.enableWifiDirectly(context)
                }
                if (NearbyPermissionsHelper.isBluetoothEnabled(context) && NearbyPermissionsHelper.isWifiEnabled(context)) {
                    viewModel.toggleMesh(true)
                }
                if (andOpenModal) {
                    viewModel.openConnectedPeersModal()
                }
            } else {
                viewModel.toggleMesh(true)
                if (andOpenModal) {
                    viewModel.openConnectedPeersModal()
                }
            }
        }
    }

    val selectionState = uiState.selectionState
    if (overflowExpanded) {
        BackHandler {
            overflowExpanded = false
        }
    } else if (selectionState.isSelectionMode) {
        BackHandler {
            viewModel.exitSelectionMode()
        }
    } else if (isSearchExpanded) {
        BackHandler {
            viewModel.clearSearchAndVisualFilter()
            isSearchExpanded = false
        }
    } else if (uiState.visualSearchState.isActive) {
        BackHandler {
            viewModel.clearSearchAndVisualFilter()
        }
    }

    // Auto-clear duplicate deletion feedback banner after 2.5 seconds
    LaunchedEffect(uiState.duplicateDeleteFeedback) {
        if (uiState.duplicateDeleteFeedback != null) {
            delay(2500)
            viewModel.clearDuplicateFeedback()
        }
    }

    // SAF Launcher to Save Backup JSON File to Phone (triggered from Settings)
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    // SAF Launcher to Load Backup JSON File from Phone (triggered from Settings)
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.readBackupFromUri(uri)
        }
    }

    val orderedVisibleItems = remember(uiState.results) {
        uiState.results.map { it.item }
    }

    val isSearchingActive = searchQuery.isNotBlank() || uiState.visualSearchState.isActive
    val catalogListState = rememberLazyListState()
    val topSearchResultId = if (isSearchingActive) {
        uiState.results.firstOrNull()?.item?.id
    } else {
        null
    }

    LaunchedEffect(
        searchQuery,
        topSearchResultId,
        uiState.selectedCategory,
        uiState.sortOrder,
        uiState.visualSearchState.isActive
    ) {
        catalogListState.scrollToItem(0)
    }

    val inWindowOverlayHost = remember { InWindowOverlayHost() }

    Box(modifier = modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalInWindowOverlayHost provides inWindowOverlayHost) {
            Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.systemBars,
            topBar = {
                PosTopBarWithCategoriesAndSearch(
                    searchQuery = searchQuery,
                    searchHistory = searchHistory,
                    isSearchExpanded = isSearchExpanded,
                    totalItemsCount = uiState.totalItemsCount,
                    maintenanceSyncBadgeState = effectiveTopLeftBadgeState,
                    categories = uiState.categories,
                    selectedCategory = uiState.selectedCategory,
                    visualSearchState = uiState.visualSearchState,
                    visualSearchResultsCount = uiState.results.size,
                    visualUsedAllCategoriesFallback = uiState.visualSearchState.isActive &&
                        uiState.selectedCategory.isNotBlank() &&
                        uiState.results.isNotEmpty() &&
                        uiState.results.none { it.item.category.equals(uiState.selectedCategory, ignoreCase = true) },
                    vibrationEnabled = uiState.vibrationEnabled,
                    onExpandSearch = { isSearchExpanded = true },
                    onCollapseSearch = {
                        viewModel.clearSearchAndVisualFilter()
                        isSearchExpanded = false
                    },
                    onQueryChange = viewModel::onSearchQueryChange,
                    onSubmitSearch = viewModel::onSubmitSearch,
                    onSelectHistoryTerm = { term ->
                        isSearchExpanded = true
                        viewModel.selectSearchHistoryTerm(term)
                    },
                    onRemoveHistoryTerm = viewModel::removeSearchHistoryTerm,
                    onClearQuery = viewModel::clearSearchAndVisualFilter,
                    onSelectCategory = viewModel::selectCategory,
                    onOpenCategoryManager = { cat -> viewModel.openCategoryManager(cat) },
                    onOpenVisualSearch = viewModel::openVisualImageSearchModal,
                    onTapRecropVisualQuery = { showRecropVisualQueryDialog = true },
                    onUnlockHiddenBarcode = viewModel::openHiddenBarcodeModal,
                    onReopenActiveSync = viewModel::openUnifiedSyncModal,
                    onTapUpdateIndicator = { viewModel.onUpdateIndicatorTapped(context) },
                    hasMilestoneBadge = pendingMilestone != null,
                    onTapMilestoneBadge = {
                        val ms = pendingMilestone
                        if (ms != null) {
                            activeMilestonePopup = ms
                            viewModel.acknowledgeMilestone()
                        }
                    },
                    onBadgeTapWhileActive = { badgeState ->
                        activeBadgeTooltip = if (activeBadgeTooltip?.phase == badgeState.phase &&
                            activeBadgeTooltip?.statusMessage == badgeState.statusMessage
                        ) {
                            null
                        } else {
                            badgeState
                        }
                    },
                    isMeshEnabled = uiState.isMeshEnabled,
                    connectedPeersCount = uiState.connectedPeers.size,
                    beamTrayCount = uiState.beamTrayState.items.size,
                    selectedItemsCount = if (selectionState.isSelectionMode) selectionState.selectedIds.size else 0,
                    onOpenMeshModal = {
                        if (selectionState.isSelectionMode && selectionState.selectedIds.isNotEmpty()) {
                            viewModel.addSelectedItemsToBeamTray()
                        } else {
                            viewModel.openConnectedPeersModal()
                        }
                    },
                    onToggleMeshHold = {
                        if (!uiState.isMeshEnabled) {
                            requestEnableBluetoothAndMesh(false)
                        } else {
                            viewModel.toggleMesh(false)
                        }
                    }
                )
            },
            bottomBar = {
                AnimatedContent(
                    targetState = selectionState.isSelectionMode,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 })
                            .togetherWith(fadeOut(tween(130)) + slideOutVertically(tween(130)) { it / 3 })
                    },
                    label = "bottomBarModeTransition"
                ) { inSelectionMode ->
                    if (inSelectionMode) {
                        MultiSelectBottomBar(
                            selectedCount = selectionState.selectedIds.size,
                            onSelectAll = viewModel::selectAllVisibleItems,
                            onCancel = viewModel::exitSelectionMode,
                            onMoveSelected = viewModel::requestMoveSelectedToCategory,
                            onDeleteSelected = viewModel::requestDeleteSelected
                        )
                    } else {
                        PosBottomNavBar(
                            hasUnseenUpdateNotes = appUpdateState.hasUnseenNotes,
                            isMoreMenuExpanded = overflowExpanded,
                            onScanClick = {
                                overflowExpanded = false
                                viewModel.openBarcodeScanner(forCreateModal = false)
                            },
                            onCreateClick = {
                                overflowExpanded = false
                                viewModel.openCreateModal()
                            },
                            onMoreClick = { overflowExpanded = !overflowExpanded }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                if (uiState.results.isEmpty() && uiState.matchedCategoryShortcuts.isEmpty()) {
                    EmptyCatalogState(
                        isSearching = searchQuery.isNotBlank() ||
                            uiState.visualSearchState.isActive ||
                            uiState.selectedCategory.isNotBlank(),
                        isVisualSearch = uiState.visualSearchState.isActive,
                        canShowMoreVisualMatches = uiState.visualSearchState.isActive && !uiState.visualSearchState.showAllVisualMatches,
                        onResetFilter = {
                            viewModel.clearSearchAndVisualFilter()
                            viewModel.selectCategory("")
                            isSearchExpanded = false
                        },
                        onRetakeVisualSearch = viewModel::openVisualImageSearchModal,
                        onShowMoreVisualMatches = viewModel::expandVisualSearchResults,
                        onCreateNew = { viewModel.openCreateModal(searchQuery) }
                    )
                } else {
                    val shouldShowCatalogPhotos = !uiState.smartPhotoLoadingEnabled ||
                        uiState.selectedCategory.isNotBlank() ||
                        searchQuery.trim().length >= 2 ||
                        uiState.visualSearchState.isActive ||
                        uiState.results.size < 30

                    val categoryIconByName = remember(uiState.categories) {
                        uiState.categories.associate { cat ->
                            cat.name.trim().lowercase() to CategoryIconOption.iconForKey(cat.iconKey)
                        }
                    }

                    val isCategoryScopedTextSearch = searchQuery.isNotBlank() && uiState.selectedCategory.isNotBlank()
                    val (inCategoryResults, otherCategoryResults) = remember(
                        uiState.results,
                        uiState.selectedCategory,
                        isCategoryScopedTextSearch
                    ) {
                        if (!isCategoryScopedTextSearch) {
                            uiState.results to emptyList()
                        } else {
                            uiState.results.partition {
                                it.item.category.equals(uiState.selectedCategory, ignoreCase = true)
                            }
                        }
                    }

                    LazyColumn(
                        state = catalogListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .testTag("catalog_lazy_column"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 10.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.matchedCategoryShortcuts.isNotEmpty()) {
                            items(
                                items = uiState.matchedCategoryShortcuts,
                                key = { "cat_shortcut_${it.category.id}_${it.category.name}" },
                                contentType = { "category_search_shortcut" }
                            ) { shortcut ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        isSearchExpanded = false
                                        viewModel.selectCategoryFromSearchShortcut(shortcut.category.name)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("category_search_shortcut_${shortcut.category.name}")
                                ) {
                                    RtlContentBlock(isArabic = isArabic) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = CategoryIconOption.iconForKey(shortcut.category.iconKey),
                                                        contentDescription = shortcut.category.name,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = "${strings.categoryPrefix} ${shortcut.category.name}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "${formatItemsCount(isArabic, shortcut.itemCount)} • ${strings.tapToBrowseCategory}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = strings.category,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        itemsIndexed(
                            items = inCategoryResults,
                            key = { _, it -> it.item.id },
                            contentType = { _, _ -> "barcode_item" }
                        ) { index, searchResult ->
                            val itemId = searchResult.item.id
                            val isSelected = selectionState.selectedIds.contains(itemId)
                            val itemCategoryKey = searchResult.item.category.trim().lowercase()
                            val itemCategoryIcon = if (itemCategoryKey.isNotEmpty()) {
                                categoryIconByName[itemCategoryKey] ?: CategoryIconOption.GENERAL.icon
                            } else {
                                Icons.Default.ShoppingBasket
                            }
                            CatalogListItemCard(
                                result = searchResult,
                                index = index,
                                searchQuery = searchQuery,
                                typoMaxChars = uiState.typoMaxChars,
                                shouldShowPhoto = shouldShowCatalogPhotos,
                                categoryIcon = itemCategoryIcon,
                                isSelectionMode = selectionState.isSelectionMode,
                                isSelected = isSelected,
                                onClick = {
                                    if (selectionState.isSelectionMode) {
                                        viewModel.toggleItemSelection(itemId)
                                    } else {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        viewModel.openItemDetail(searchResult.item)
                                    }
                                },
                                onLongClick = {
                                    if (!selectionState.isSelectionMode) {
                                        viewModel.enterSelectionMode(itemId)
                                    } else {
                                        ScanSoundPlayer.playSoftClick()
                                        viewModel.toggleItemSelection(itemId)
                                    }
                                },
                                onBarcodeLongClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    ScanSoundPlayer.playSoftClick()
                                    viewModel.openEditModalFromBarcodeLongPress(searchResult.item)
                                },
                                onBeamClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    viewModel.openBeamItemModal(searchResult.item)
                                }
                            )
                        }

                        if (isCategoryScopedTextSearch && otherCategoryResults.isNotEmpty()) {
                            item(
                                key = "other_categories_search_header",
                                contentType = "other_categories_search_header"
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            top = if (inCategoryResults.isEmpty()) 2.dp else 8.dp,
                                            bottom = 2.dp
                                        )
                                        .testTag("other_categories_search_header"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (inCategoryResults.isEmpty()) {
                                            "${strings.noMatchesInCategory} \"${uiState.selectedCategory}\" • ${strings.otherCategories} (${isolateLtr(uiState.otherCategorySearchMatchesCount.toString())})"
                                        } else {
                                            "${strings.otherCategories} (${isolateLtr(uiState.otherCategorySearchMatchesCount.toString())})"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            textDirection = TextDirection.ContentOrRtl
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = {
                                            ScanSoundPlayer.playSoftClick()
                                            viewModel.selectCategory("")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.testTag("other_categories_show_all_btn")
                                    ) {
                                        Text(
                                            text = strings.allCategory,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            itemsIndexed(
                                items = otherCategoryResults,
                                key = { _, it -> it.item.id },
                                contentType = { _, _ -> "barcode_item" }
                            ) { otherIdx, searchResult ->
                                val itemId = searchResult.item.id
                                val isSelected = selectionState.selectedIds.contains(itemId)
                                val itemCategoryKey = searchResult.item.category.trim().lowercase()
                                val itemCategoryIcon = if (itemCategoryKey.isNotEmpty()) {
                                    categoryIconByName[itemCategoryKey] ?: CategoryIconOption.GENERAL.icon
                                } else {
                                    Icons.Default.ShoppingBasket
                                }
                                CatalogListItemCard(
                                    result = searchResult,
                                    index = inCategoryResults.size + otherIdx,
                                    searchQuery = searchQuery,
                                    typoMaxChars = uiState.typoMaxChars,
                                    shouldShowPhoto = shouldShowCatalogPhotos,
                                    categoryIcon = itemCategoryIcon,
                                    isSelectionMode = selectionState.isSelectionMode,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (selectionState.isSelectionMode) {
                                            viewModel.toggleItemSelection(itemId)
                                        } else {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            viewModel.openItemDetail(searchResult.item)
                                        }
                                    },
                                    onLongClick = {
                                        if (!selectionState.isSelectionMode) {
                                            viewModel.enterSelectionMode(itemId)
                                        } else {
                                            ScanSoundPlayer.playSoftClick()
                                            viewModel.toggleItemSelection(itemId)
                                        }
                                    },
                                    onBarcodeLongClick = {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        ScanSoundPlayer.playSoftClick()
                                        viewModel.openEditModalFromBarcodeLongPress(searchResult.item)
                                    },
                                    onBeamClick = {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        viewModel.openBeamItemModal(searchResult.item)
                                    }
                                )
                            }
                        }

                        if (uiState.visualSearchState.isActive && !uiState.visualSearchState.showAllVisualMatches) {
                            item(
                                key = "visual_show_more_footer",
                                contentType = "visual_show_more_footer"
                            ) {
                                RtlContentBlock(isArabic = isArabic) {
                                    OutlinedButton(
                                        onClick = {
                                            ScanSoundPlayer.playSoftClick()
                                            viewModel.expandVisualSearchResults()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 8.dp)
                                            .testTag("visual_show_more_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.showMoreMatches,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                                            ),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.hasMoreCatalogItems) {
                            item(
                                key = "catalog_load_more_footer",
                                contentType = "load_more_footer"
                            ) {
                                RtlContentBlock(isArabic = isArabic) {
                                    OutlinedButton(
                                        onClick = {
                                            ScanSoundPlayer.playSoftClick()
                                            viewModel.loadMoreCatalogItems()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp, bottom = 8.dp)
                                            .testTag("catalog_load_more_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.loadMoreLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                                            ),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Tap-to-Peek floating status pill below the top-left indicator
                AnimatedVisibility(
                    visible = activeBadgeTooltip != null,
                    enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { -it / 3 }),
                    exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { -it / 3 }),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 8.dp, end = 12.dp)
                ) {
                    val tip = activeBadgeTooltip
                    if (tip != null) {
                        val isErrorTip = tip.phase == MaintenanceSyncBadgePhase.ERROR
                        val isSuccessTip = tip.phase == MaintenanceSyncBadgePhase.COMPLETED ||
                            tip.phase == MaintenanceSyncBadgePhase.COMPLETED_DOUBLE ||
                            tip.phase == MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL
                        val isUpdateAmberTip = tip.phase == MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE ||
                            tip.phase == MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING
                        val successGreen = Color(0xFF16A34A)
                        val updateAmber = Color(0xFFE58A00)
                        val tipAccent = when {
                            isErrorTip -> MaterialTheme.colorScheme.error
                            isSuccessTip -> successGreen
                            isUpdateAmberTip -> updateAmber
                            tip.phase == MaintenanceSyncBadgePhase.RECEIVING_SYNC ||
                                tip.phase == MaintenanceSyncBadgePhase.APPLYING_SYNC -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        }
                        val tipIcon = when (tip.phase) {
                            MaintenanceSyncBadgePhase.ERROR -> Icons.Default.PriorityHigh
                            MaintenanceSyncBadgePhase.COMPLETED -> Icons.Default.Check
                            MaintenanceSyncBadgePhase.COMPLETED_DOUBLE -> Icons.Default.DoneAll
                            MaintenanceSyncBadgePhase.RECEIVING_SYNC -> Icons.Default.ArrowDownward
                            MaintenanceSyncBadgePhase.SENDING_SYNC -> Icons.Default.ArrowUpward
                            MaintenanceSyncBadgePhase.AWAITING_CONFIRMATION -> Icons.Default.Schedule
                            MaintenanceSyncBadgePhase.STATS_SYNCING -> Icons.AutoMirrored.Filled.TrendingUp
                            MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE,
                            MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL -> Icons.Default.SystemUpdate
                            MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING -> Icons.Default.Download
                            else -> Icons.Default.Sync
                        }
                        val tipText = when {
                            tip.phase == MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING && tip.hasKnownTotalBytes -> {
                                val pct = (tip.progressFraction.coerceIn(0f, 1f) * 100).toInt()
                                val base = tip.statusMessage.ifBlank { "Downloading update…" }
                                if (base.contains("%")) base else "$base ($pct%)"
                            }
                            tip.phase == MaintenanceSyncBadgePhase.RECEIVING_SYNC && tip.hasKnownTotalBytes -> {
                                val pct = (tip.progressFraction.coerceIn(0f, 1f) * 100).toInt()
                                val base = tip.statusMessage.ifBlank { "Receiving sync…" }
                                if (base.contains("%")) base else "$base ($pct%)"
                            }
                            tip.phase == MaintenanceSyncBadgePhase.SENDING_SYNC && tip.hasKnownTotalBytes -> {
                                val pct = (tip.progressFraction.coerceIn(0f, 1f) * 100).toInt()
                                val base = tip.statusMessage.ifBlank { "Sending sync…" }
                                if (base.contains("%")) base else "$base ($pct%)"
                            }
                            tip.statusMessage.isNotBlank() -> tip.statusMessage
                            else -> "Sync in progress…"
                        }
                        Surface(
                            onClick = { activeBadgeTooltip = null },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            tonalElevation = 6.dp,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, tipAccent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .testTag("indicator_peek_tooltip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = tipIcon,
                                    contentDescription = null,
                                    tint = tipAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tipText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Floating feedback banner when duplicate barcodes are deleted
                AnimatedVisibility(
                    visible = !uiState.duplicateDeleteFeedback.isNullOrBlank(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp, start = 20.dp, end = 20.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 6.dp,
                        modifier = Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(14.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = uiState.duplicateDeleteFeedback.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Smooth Upward-Expanding 3-Dots Menu Overlay anchored at Bottom-End
        UpwardExpandingMoreMenu(
            expanded = overflowExpanded,
            currentSortOrder = uiState.sortOrder,
            hasUnseenUpdateNotes = appUpdateState.hasUnseenNotes,
            onDismiss = { overflowExpanded = false },
            onSortOrderChange = {
                overflowExpanded = false
                viewModel.setSortOrder(it)
            },
            onOpenCategories = {
                overflowExpanded = false
                viewModel.openCategoryManager(null)
            },
            onRequestDeleteDuplicates = {
                overflowExpanded = false
                viewModel.requestDeleteDuplicateBarcodes()
            },
            onOpenSettings = {
                overflowExpanded = false
                viewModel.openThemeSettings()
            }
        )

        // Confirmation Dialog for Delete Duplicate Barcodes (from 3-dots menu)
        if (uiState.showDuplicateConfirmDialog) {
            ConfirmDeleteDuplicatesDialog(
                allItems = uiState.allItems,
                onConfirmDeleteDuplicates = viewModel::confirmDeleteDuplicateBarcodes,
                onDismiss = viewModel::dismissDeleteDuplicateConfirm
            )
        }

        // Confirmation Dialog for Multi-Select Delete
        if (selectionState.showDeleteConfirmation) {
            ConfirmDeleteSelectedDialog(
                selectedCount = selectionState.selectedIds.size,
                onConfirmDelete = viewModel::confirmDeleteSelected,
                onDismiss = viewModel::dismissDeleteSelectedConfirmation
            )
        }

        // Move Selected Items to Category Dialog
        if (selectionState.showMoveToCategoryDialog) {
            MoveSelectedToCategoryDialog(
                selectedCount = selectionState.selectedIds.size,
                categories = uiState.categories,
                onMoveToCategory = viewModel::confirmMoveSelectedToCategory,
                onDismiss = viewModel::dismissMoveSelectedToCategory
            )
        }

        // Backup Import Mode Dialog (Add to Existing vs Override + optional Statistics restore)
        val pendingBackup = uiState.pendingBackup
        if (pendingBackup != null) {
            val isFromDifferentDevice = pendingBackup.exportedByDeviceId.isNotBlank() &&
                pendingBackup.exportedByDeviceId != viewModel.localDeviceId
            val defaultIncludeStats = !isFromDifferentDevice || uiState.totalItemsCount == 0
            BackupImportModeDialog(
                importedCount = pendingBackup.items.size,
                scanEventsCount = pendingBackup.scanEvents.size,
                isFromDifferentDevice = isFromDifferentDevice,
                defaultIncludeStatistics = defaultIncludeStats,
                onAddToExisting = { includeStats ->
                    viewModel.confirmImportBackup(overrideExisting = false, includeStatistics = includeStats)
                },
                onOverrideExisting = { includeStats ->
                    viewModel.confirmImportBackup(overrideExisting = true, includeStatistics = includeStats)
                },
                onDismiss = viewModel::dismissBackupImportDialog
            )
        }

        // Synchronous modal switching eliminates exit ghost card borders and overlapping dark scrims
        when (uiState.activeModal) {
            ActiveModal.ITEM_DETAIL -> {
                    val item = uiState.selectedItem
                    if (item != null) {
                        ItemDetailModal(
                            item = item,
                            orderedItems = orderedVisibleItems,
                            categories = uiState.categories,
                            priceEnabled = uiState.priceEnabled,
                            selectedCurrency = uiState.selectedCurrency,
                            notesEnabled = uiState.notesEnabled,
                            onFocusedItemChanged = viewModel::onFocusedDetailItemChanged,
                            onDismiss = viewModel::closeModal,
                            onEdit = { viewModel.openEditModal(it) },
                            onDelete = { viewModel.deleteItem(it) },
                            onRemoveImage = viewModel::removeItemImage,
                            onBeam = { viewModel.openBeamItemModal(it) },
                            isAdminMode = uiState.isAdminMode,
                            onOpenItemMaintenance = { targetItem ->
                                viewModel.openItemMaintenanceForBarcode(targetItem.barcode)
                            }
                        )
                    }
                }

            ActiveModal.CREATE_OR_EDIT -> {
                CreateEditItemModal(
                    editingItem = uiState.editingItem,
                    draft = uiState.createDraft,
                    categories = uiState.categories,
                    priceEnabled = uiState.priceEnabled,
                    selectedCurrency = uiState.selectedCurrency,
                    notesEnabled = uiState.notesEnabled,
                    onUpdateDraft = viewModel::updateCreateDraft,
                    onDismiss = viewModel::closeModal,
                    onRequestScanBarcode = { viewModel.openBarcodeScanner(forCreateModal = true) },
                    onSave = viewModel::saveCatalogItem
                )
            }

            ActiveModal.BARCODE_SCANNER -> {
                BarcodeScannerModal(
                    onDismiss = viewModel::closeModal,
                    onBarcodeDetected = viewModel::onBarcodeScanned
                )
            }

            ActiveModal.VISUAL_IMAGE_SEARCH -> {
                VisualImageSearchModal(
                    catalogItems = uiState.allItems,
                    isProcessing = uiState.visualSearchState.isProcessing,
                    indexingProgress = visualIndexingProgress,
                    onDismiss = viewModel::closeModal,
                    onBitmapCapturedForSearch = viewModel::runVisualSimilaritySearch
                )
            }

            ActiveModal.THEME_SETTINGS -> {
                ThemeSettingsModal(
                    currentPreset = uiState.themePreset,
                    isLightMode = uiState.isLightMode,
                    typoMaxChars = uiState.typoMaxChars,
                    priceEnabled = uiState.priceEnabled,
                    selectedCurrency = uiState.selectedCurrency,
                    notesEnabled = uiState.notesEnabled,
                    vibrationEnabled = uiState.vibrationEnabled,
                    soundEffectsEnabled = uiState.soundEffectsEnabled,
                    isMeshEnabled = uiState.isMeshEnabled,
                    roomConfig = uiState.roomConfig,
                    customDeviceName = uiState.customDeviceName,
                    connectedPeersCount = uiState.connectedPeers.size,
                    meshAutoOffMinutes = uiState.meshAutoOffMinutes,
                    smartPhotoLoadingEnabled = uiState.smartPhotoLoadingEnabled,
                    scanScheduleEnabled = uiState.scanScheduleEnabled,
                    scanScheduleStartMinutes = uiState.scanScheduleStartMinutes,
                    scanScheduleEndMinutes = uiState.scanScheduleEndMinutes,
                    keywordGroups = uiState.keywordGroups,
                    initialShowAdvancedSettings = openSettingsInAdvancedPage,
                    initialShowAnalytics = isAnalyticsOpen,
                    initialShowItemMaintenance = openSettingsInItemMaintenance,
                    initialMaintenanceBarcode = initialMaintenanceBarcode,
                    analyticsTopItems = uiState.analyticsTopItems,
                    analyticsWeeklyChart = uiState.analyticsWeeklyChart,
                    analyticsWeekRangeLabel = uiState.analyticsWeekRangeLabel,
                    analyticsCurrentWeekOffset = uiState.analyticsCurrentWeekOffset,
                    selectedAnalyticsDate = uiState.selectedAnalyticsDate,
                    analyticsDailySummary = uiState.analyticsDailySummary,
                    onSelectPreset = viewModel::setThemePreset,
                    unlockedSecretThemes = unlockedSecretThemes,
                    onUnlockRandomTheme = viewModel::unlockRandomTheme,
                    onSetLightMode = viewModel::setLightMode,
                    onSetTypoMaxChars = viewModel::setTypoMaxChars,
                    showCategorySearchShortcuts = uiState.showCategorySearchShortcuts,
                    onSetShowCategorySearchShortcuts = viewModel::setShowCategorySearchShortcuts,
                    onSetPriceEnabled = viewModel::setPriceEnabled,
                    onSetSelectedCurrency = viewModel::setSelectedCurrency,
                    onSetNotesEnabled = viewModel::setNotesEnabled,
                    onSetVibrationEnabled = viewModel::setVibrationEnabled,
                    onSetSoundEffectsEnabled = viewModel::setSoundEffectsEnabled,
                    onSetMeshEnabled = { enabled ->
                        if (enabled) {
                            requestEnableBluetoothAndMesh(false)
                        } else {
                            viewModel.toggleMesh(false)
                        }
                    },
                    onSetMeshAutoOffMinutes = viewModel::setMeshAutoOffMinutes,
                    onSetSmartPhotoLoadingEnabled = viewModel::setSmartPhotoLoadingEnabled,
                    onSetScanScheduleEnabled = viewModel::setScanScheduleEnabled,
                    onSetScanScheduleStartMinutes = viewModel::setScanScheduleStartMinutes,
                    onSetScanScheduleEndMinutes = viewModel::setScanScheduleEndMinutes,
                    onCreateKeywordGroup = viewModel::createKeywordGroup,
                    onAddWordsToKeywordGroup = viewModel::addWordsToKeywordGroup,
                    onRemoveWordFromKeywordGroup = viewModel::removeWordFromKeywordGroup,
                    onUpdateKeywordGroup = viewModel::updateKeywordGroup,
                    onDeleteKeywordGroup = viewModel::deleteKeywordGroup,
                    onDeleteKeywordGroups = viewModel::deleteKeywordGroups,
                    onRequestRenameDevice = viewModel::openRenameDeviceModal,
                    onOpenMeshRoomSetup = viewModel::openMeshRoomSetupModal,
                    onOpenExperimentalFeatures = viewModel::openExperimentalFeatures,
                    autoCheckUpdates = autoCheckUpdates,
                    appUpdateState = appUpdateState,
                    appLanguage = appLanguage,
                    onSetAppLanguage = viewModel::setAppLanguage,
                    onSetAutoCheckUpdates = viewModel::setAutoCheckUpdatesEnabled,
                    onCheckForUpdates = viewModel::openUpdateNotesOrCheck,
                    onQuickCheckForUpdates = viewModel::quickCheckForUpdatesInPlace,
                    onOpenAvailableUpdate = viewModel::openAvailableUpdateDialog,
                    onOpenAnalytics = viewModel::openAnalyticsDashboard,
                    onCloseAnalytics = viewModel::closeAnalyticsDashboard,
                    onNavigateWeek = viewModel::setAnalyticsWeekOffset,
                    onSelectAnalyticsDate = viewModel::selectAnalyticsDate,
                    onTriggerPeerSync = viewModel::triggerManualStatsSync,
                    onFetchTopItemsForRange = viewModel::getTopItemsForDateRange,
                    pendingMilestone = pendingMilestone,
                    onDismissMilestone = viewModel::acknowledgeMilestone,
                    onExportBackup = {
                        exportBackupLauncher.launch("barcodes_backup.json")
                    },
                    onImportBackup = {
                        importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onBeamUnifiedSync = viewModel::openUnifiedSyncModal,
                    allItems = uiState.allItems,
                    categories = uiState.categories,
                    isAdminMode = uiState.isAdminMode,
                    knownMeshPeers = uiState.knownMeshPeers,
                    maintenanceCommands = uiState.adminMaintenanceCommands,
                    onIssueDeleteCommand = viewModel::issueMaintenanceDeleteCommand,
                    onIssueOverwriteCommand = viewModel::issueMaintenanceOverwriteCommand,
                    onCancelMaintenanceCommand = viewModel::cancelMaintenanceCommand,
                    recentlyDeletedItems = uiState.recentlyDeletedItems,
                    onOpenRecentlyDeleted = viewModel::purgeExpiredRecentlyDeletedItems,
                    onRestoreRecentlyDeletedItem = viewModel::restoreRecentlyDeletedItem,
                    onPermanentlyDeleteRecentlyDeletedItem = viewModel::permanentlyDeleteRecentlyDeletedItem,
                    onRestoreRecentlyDeletedItems = viewModel::restoreRecentlyDeletedItems,
                    onPermanentlyDeleteRecentlyDeletedItems = viewModel::permanentlyDeleteRecentlyDeletedItems,
                    onDismiss = viewModel::closeModal
                )
            }

            ActiveModal.EXPERIMENTAL_FEATURES -> {
                ExperimentalFeaturesModal(
                    hiddenBarcodeEnabled = uiState.hiddenBarcodeEnabled,
                    hiddenBarcodeNumber = uiState.hiddenBarcodeNumber,
                    onSetHiddenBarcodeEnabled = viewModel::setHiddenBarcodeEnabled,
                    onSetHiddenBarcodeNumber = viewModel::setHiddenBarcodeNumber,
                    onDismiss = viewModel::closeModal
                )
            }

            ActiveModal.MESH_ROOM_SETUP -> {
                MeshRoomSetupModal(
                    roomConfig = uiState.roomConfig,
                    currentDeviceName = uiState.customDeviceName,
                    connectedPeersCount = uiState.connectedPeers.size,
                    knownMeshPeers = uiState.knownMeshPeers,
                    cashierJoinQrPayload = viewModel.getCashierJoinQrPayload(),
                    peerRoomQrPayload = viewModel.getPeerRoomQrPayload(),
                    adminCloneQrPayload = viewModel.getAdminCloneQrPayload(),
                    onCreatePeerRoom = viewModel::createPeerRoom,
                    onCreateManagedStore = viewModel::createManagedStore,
                    onJoinFromQr = viewModel::joinRoomOrStoreFromQr,
                    onJoinByTypedCode = viewModel::joinRoomByTypedCode,
                    onCloneAdminFromQr = viewModel::cloneAdminFromQr,
                    onVerifyLocalAdminPin = viewModel::verifyLocalAdminPin,
                    onUpdateLocalAdminPin = viewModel::updateLocalAdminPin,
                    onRotateStoreCode = viewModel::rotateStoreCode,
                    onLeaveCurrentRoom = viewModel::leaveCurrentRoom,
                    onSetPeerBanned = viewModel::setPeerBanned,
                    onRemoveKnownMeshPeer = viewModel::removeKnownMeshPeer,
                    onEnableMeshAfterSetup = { requestEnableBluetoothAndMesh(false) },
                    onDismiss = viewModel::closeModal
                )
            }

            ActiveModal.CATEGORY_MANAGER -> {
                CategoryManagerModal(
                    categories = uiState.categories,
                    allItems = uiState.allItems,
                    initialSelectedCategory = uiState.initialCategoryForManager,
                    onCreateCategory = viewModel::createCategory,
                    onUpdateCategory = viewModel::updateCategory,
                    onDeleteCategory = viewModel::deleteCategory,
                    onMoveCategoryUp = viewModel::moveCategoryUp,
                    onMoveCategoryDown = viewModel::moveCategoryDown,
                    onReorderCategories = viewModel::reorderCategories,
                    onDismiss = viewModel::closeModal
                )
            }

            ActiveModal.HIDDEN_BARCODE -> {
                if (uiState.hiddenBarcodeEnabled && uiState.hiddenBarcodeNumber.isNotBlank()) {
                    HiddenBarcodeModal(
                        barcodeNumber = uiState.hiddenBarcodeNumber,
                        onDismiss = viewModel::closeModal
                    )
                }
            }

            ActiveModal.CONNECTED_PEERS_MODAL -> {
                ConnectedPeersModal(
                    isMeshEnabled = uiState.isMeshEnabled,
                    connectedPeers = uiState.connectedPeers,
                    isAdvertising = uiState.isMeshAdvertising,
                    isDiscovering = uiState.isMeshDiscovering,
                    receivedHistoryCount = uiState.receivedBeamHistory.size,
                    isAdminMode = uiState.isAdminMode,
                    beamTrayState = uiState.beamTrayState,
                    selectedCurrency = uiState.selectedCurrency,
                    onRemoveBeamTrayItem = viewModel::removeItemFromBeamTray,
                    onClearBeamTray = viewModel::clearBeamTray,
                    onBeamTrayNow = { targets, restrict -> viewModel.beamTrayNow(targets, restrict) },
                    onOpenReceivedHistory = viewModel::openReceivedBeamHistoryModal,
                    onEnableMesh = { requestEnableBluetoothAndMesh(false) },
                    onToggleMesh = { enabled ->
                        if (enabled) {
                            requestEnableBluetoothAndMesh(false)
                        } else {
                            viewModel.toggleMesh(false)
                        }
                    },
                    onBeamCustomPayload = { barcode, text, targetEndpointIds, targetName, restrict ->
                        viewModel.beamCustomPayload(barcode, text, targetEndpointIds, targetName, restrict)
                    },
                    onDismiss = viewModel::closeModal
                )
            }

            ActiveModal.RECEIVED_BEAM_HISTORY -> {
                ReceivedBeamHistoryModal(
                    history = uiState.receivedBeamHistory,
                    selectedCurrency = uiState.selectedCurrency,
                    onSelectPayload = { payload ->
                        viewModel.reopenHistoryPayload(payload)
                    },
                    onDeletePayload = viewModel::deleteReceivedHistoryItem,
                    onClearAll = viewModel::clearReceivedBeamHistory,
                    onBack = viewModel::openConnectedPeersModal,
                    onDismiss = viewModel::closeModal
                )
            }

            ActiveModal.RENAME_DEVICE_MODAL -> {
                RenameDeviceDialog(
                    currentName = uiState.customDeviceName,
                    onConfirm = { newName ->
                        viewModel.setCustomDeviceName(newName)
                        viewModel.closeModal()
                    },
                    onDismiss = viewModel::closeModal
                )
            }

            ActiveModal.BEAM_ITEM_MODAL -> {
                val item = uiState.itemToBeam
                if (item != null) {
                    BeamItemModal(
                        item = item,
                        connectedPeers = uiState.connectedPeers,
                        isMeshEnabled = uiState.isMeshEnabled,
                        selectedCurrency = uiState.selectedCurrency,
                        isAdminMode = uiState.isAdminMode,
                        onBeamToPeer = { targetEndpointId, targetName, restrict ->
                            viewModel.beamItemToPeer(targetEndpointId, targetName, restrict)
                        },
                        onOpenMeshSettings = {
                            requestEnableBluetoothAndMesh(false)
                        },
                        onDismiss = viewModel::closeModal
                    )
                }
            }

            ActiveModal.BEAM_UNIFIED_SYNC -> {
                BeamUnifiedSyncModal(
                    totalLocalItems = uiState.allItems.size,
                    totalCategories = uiState.categories.size,
                    totalKeywordGroups = uiState.keywordGroups.size,
                    isMeshEnabled = uiState.isMeshEnabled,
                    connectedPeers = uiState.connectedPeers,
                    syncProgress = uiState.catalogSyncProgress,
                    onStartUnifiedSync = { targetEndpointId, fieldSelection ->
                        viewModel.startUnifiedSyncToPeers(targetEndpointId, fieldSelection)
                    },
                    onOpenMeshStatus = {
                        requestEnableBluetoothAndMesh(uiState.isMeshEnabled)
                    },
                    onMinimize = viewModel::minimizeUnifiedSyncModal,
                    onDismiss = {
                        viewModel.cancelCatalogSync()
                        viewModel.closeModal()
                    }
                )
            }

            ActiveModal.ANALYTICS_DASHBOARD -> {
                AnalyticsDashboardModal(
                    topItems = uiState.analyticsTopItems,
                    weeklyChart = uiState.analyticsWeeklyChart,
                    weekRangeLabel = uiState.analyticsWeekRangeLabel,
                    currentWeekOffset = uiState.analyticsCurrentWeekOffset,
                    selectedDate = uiState.selectedAnalyticsDate,
                    dailySummary = uiState.analyticsDailySummary,
                    connectedPeersCount = uiState.connectedPeers.size,
                    onNavigateWeek = viewModel::setAnalyticsWeekOffset,
                    onSelectDate = viewModel::selectAnalyticsDate,
                    onTriggerPeerSync = viewModel::triggerManualStatsSync,
                    onDismiss = viewModel::closeModal,
                    onFetchTopItemsForRange = viewModel::getTopItemsForDateRange,
                    pendingMilestone = pendingMilestone,
                    onDismissMilestone = viewModel::acknowledgeMilestone
                )
            }

            ActiveModal.NONE -> Unit
        }

        // Incoming Barcode Beamed Review Dialog (ordered by sent time, swipeable across all received items)
        val incomingItems = uiState.incomingSharedItems
        if (incomingItems.isNotEmpty()) {
            val existingBarcodes = remember(uiState.allItems) {
                uiState.allItems.map { it.barcode.trim() }.filter { it.isNotEmpty() }.toSet()
            }
            IncomingBarcodeReviewDialog(
                payloads = incomingItems,
                selectedCurrency = uiState.selectedCurrency,
                existingBarcodes = existingBarcodes,
                onSaveNewItems = viewModel::saveNewIncomingSharedItems,
                onAccept = { payload -> viewModel.acceptIncomingSharedItem(payload) },
                onDismiss = viewModel::dismissIncomingSharedItem
            )
        }

        // Incoming Unified Sync Review & Inline Edit Dialog
        val unifiedSyncOffer = uiState.incomingUnifiedSyncOffer
        if (unifiedSyncOffer != null) {
            IncomingUnifiedSyncDialog(
                offer = unifiedSyncOffer,
                selectedCurrency = uiState.selectedCurrency,
                isApplying = uiState.isApplyingUnifiedSyncOffer,
                onAccept = viewModel::acceptIncomingUnifiedSyncOffer,
                onDecline = viewModel::dismissIncomingUnifiedSyncOffer
            )
        }

        // Floating feedback banner for beam status
        AnimatedVisibility(
            visible = !uiState.beamFeedbackMessage.isNullOrBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 76.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 6.dp,
                modifier = Modifier.border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(14.dp)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = uiState.beamFeedbackMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Render all Activity-window modal overlays (Settings, Extra Settings, Scanner, Pickers, etc.)
        InWindowOverlayHostRenderer(host = inWindowOverlayHost)

        // Lightweight non-blocking easter egg overlays
        val milestonePopupThreshold = activeMilestonePopup
        AnimatedVisibility(
            visible = milestonePopupThreshold != null,
            enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 66.dp, start = 14.dp, end = 14.dp)
        ) {
            val info = milestonePopupThreshold?.let { milestoneInfoFor(it) }
            if (info != null) {
                MilestoneCelebrationCard(
                    milestone = info,
                    isArabic = isArabic,
                    onDismiss = { activeMilestonePopup = null }
                )
            }
        }

        AnimatedVisibility(
            visible = showNightShiftGreeting && milestonePopupThreshold == null,
            enter = fadeIn(tween(260)) + slideInVertically(initialOffsetY = { -it / 2 }),
            exit = fadeOut(tween(220)) + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 66.dp, start = 16.dp, end = 16.dp)
        ) {
            NightShiftGreetingPill(
                isArabic = isArabic,
                onDismiss = { showNightShiftGreeting = false }
            )
        }

        AnimatedVisibility(
            visible = easterEggTrigger?.event == EasterEggEvent.CHA_CHING,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        ) {
            ChaChingOverlayPill(
                isArabic = isArabic,
                unlockedThemeName = lastChaChingUnlockedTheme?.let { formatThemePresetLabel(isArabic, it) },
                onDismiss = viewModel::consumeEasterEggEvent
            )
        }

        AnimatedVisibility(
            visible = easterEggTrigger?.event == EasterEggEvent.ERROR_404,
            enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut(tween(180)) + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
        ) {
            Error404OverlayPill(
                isArabic = isArabic,
                onDismiss = viewModel::consumeEasterEggEvent
            )
        }

        AnimatedVisibility(
            visible = easterEggTrigger?.event == EasterEggEvent.REAL_MADRID ||
                easterEggTrigger?.event == EasterEggEvent.BARCELONA,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            SpinningFootballCrestOverlay(
                isRealMadrid = lastClubWasRealMadrid,
                isArabic = isArabic,
                unlockedThemeName = lastClubUnlockedTheme?.let { formatThemePresetLabel(isArabic, it) },
                onDismiss = viewModel::consumeEasterEggEvent
            )
        }

        AnimatedVisibility(
            visible = easterEggTrigger?.event == EasterEggEvent.NEON_ARCADE,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            NeonArcadeOverlay(
                isArabic = isArabic,
                unlockedThemeName = lastNeonUnlockedTheme?.let { formatThemePresetLabel(isArabic, it) },
                onDismiss = viewModel::consumeEasterEggEvent
            )
        }

        if (appUpdateState.showDialog) {
            AppUpdateModal(
                updateState = appUpdateState,
                isArabic = isArabic,
                onStartDownload = { viewModel.startDownloadUpdate(fromIndicator = false) },
                onInstallNow = { viewModel.installDownloadedUpdate(context) },
                onRetry = {
                    if (appUpdateState.phase == com.example.util.AppUpdatePhase.UP_TO_DATE) {
                        viewModel.checkForUpdatesManual(keepNotesVisible = true)
                    } else if (appUpdateState.release?.apkDownloadUrl != null) {
                        viewModel.startDownloadUpdate(fromIndicator = false)
                    } else {
                        viewModel.checkForUpdatesManual()
                    }
                },
                onDismiss = viewModel::dismissUpdateDialog
            )
        }
            }
        }
    }
}

@Composable
private fun UpwardExpandingMoreMenu(
    expanded: Boolean,
    currentSortOrder: SortOrder,
    hasUnseenUpdateNotes: Boolean = false,
    onDismiss: () -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onOpenCategories: () -> Unit,
    onRequestDeleteDuplicates: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var sortSectionExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (!expanded) {
            sortSectionExpanded = false
        }
    }

    if (expanded) {
        // Transparent click-outside catcher so tapping anywhere outside closes the menu smoothly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(end = 16.dp, bottom = 74.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
                scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                ),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                scaleOut(
                    targetScale = 0.92f,
                    transformOrigin = TransformOrigin(1f, 1f),
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )
        ) {
            val chevronRotation by animateFloatAsState(
                targetValue = if (sortSectionExpanded) 180f else 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "sort_chevron_rotation"
            )

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .width(260.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                // Upward-expanding Sort Options panel directly above the static 3-dots menu
                AnimatedVisibility(
                    visible = sortSectionExpanded,
                    enter = expandVertically(
                        expandFrom = Alignment.Bottom,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(spring(stiffness = Spring.StiffnessMedium)),
                    exit = shrinkVertically(
                        shrinkTowards = Alignment.Bottom,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeOut(spring(stiffness = Spring.StiffnessMedium))
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = 10.dp,
                            bottomEnd = 10.dp
                        ),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)),
                        tonalElevation = 0.dp,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    ) {
                        val menuStrings = LocalAppStrings.current
                        val menuIsArabic = LocalIsArabic.current
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .padding(vertical = 6.dp)
                        ) {
                            val sortOptions = listOf(
                                Triple(SortOrder.MOST_USED, menuStrings.sortMostUsed, Icons.AutoMirrored.Filled.TrendingUp),
                                Triple(SortOrder.NEWEST, menuStrings.sortNewest, Icons.Default.SortByAlpha),
                                Triple(SortOrder.OLDEST, menuStrings.sortOldest, Icons.Default.History),
                                Triple(SortOrder.NAME_ASC, menuStrings.sortName, Icons.Default.SortByAlpha)
                            )
                            sortOptions.forEach { (order, label, icon) ->
                                val isCurrent = currentSortOrder == order
                                RtlContentBlock(isArabic = menuIsArabic) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight()
                                            .clickable { onSortOrderChange(order) }
                                            .padding(horizontal = 16.dp, vertical = 11.dp)
                                            .testTag("menu_sort_option_${order.name}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (isCurrent) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isCurrent) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = menuStrings.selected,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Static 3-Dots Menu Surface (never moves or resizes when Sort expands upward)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                ) {
                    val staticMenuStrings = LocalAppStrings.current
                    val staticMenuIsArabic = LocalIsArabic.current
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(vertical = 6.dp)
                    ) {
                        // Single Sort Button showing current sort method (expands upward above this static menu)
                        RtlContentBlock(isArabic = staticMenuIsArabic) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .clickable { sortSectionExpanded = !sortSectionExpanded }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("menu_sort_expand_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SortByAlpha,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${staticMenuStrings.sortPrefix} ${sortOrderShortLabel(currentSortOrder)}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ExpandMore,
                                    contentDescription = staticMenuStrings.toggleSortOptionsDesc,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .rotate(chevronRotation)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        // Manage Categories
                        MoreMenuRowItem(
                            label = staticMenuStrings.manageCategories,
                            icon = Icons.Default.Category,
                            onClick = onOpenCategories,
                            testTag = "menu_manage_categories"
                        )

                        // Delete Duplicate Barcodes (moved to 3-dots menu)
                        MoreMenuRowItem(
                            label = staticMenuStrings.deleteDuplicateBarcodes,
                            icon = Icons.Default.DeleteSweep,
                            onClick = onRequestDeleteDuplicates,
                            testTag = "delete_duplicate_barcodes_button"
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                        // Settings
                        MoreMenuRowItem(
                            label = staticMenuStrings.settings,
                            icon = Icons.Default.Settings,
                            onClick = onOpenSettings,
                            testTag = "menu_theme_settings",
                            showUnseenDot = hasUnseenUpdateNotes
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoreMenuRowItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    showUnseenDot: Boolean = false
) {
    RtlContentBlock {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (showUnseenDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF3B82F6))
                        .testTag("${testTag}_unseen_dot")
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PosTopBarWithCategoriesAndSearch(
    searchQuery: String,
    searchHistory: List<String>,
    isSearchExpanded: Boolean,
    totalItemsCount: Int,
    maintenanceSyncBadgeState: MaintenanceSyncBadgeState = MaintenanceSyncBadgeState(),
    categories: List<CategoryEntity>,
    selectedCategory: String,
    visualSearchState: VisualSearchState,
    visualSearchResultsCount: Int = 0,
    visualUsedAllCategoriesFallback: Boolean = false,
    vibrationEnabled: Boolean = true,
    onExpandSearch: () -> Unit,
    onCollapseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectHistoryTerm: (String) -> Unit,
    onRemoveHistoryTerm: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenCategoryManager: (CategoryEntity?) -> Unit,
    onOpenVisualSearch: () -> Unit,
    onTapRecropVisualQuery: () -> Unit = {},
    onUnlockHiddenBarcode: () -> Unit = {},
    onReopenActiveSync: () -> Unit = {},
    onTapUpdateIndicator: () -> Unit = {},
    hasMilestoneBadge: Boolean = false,
    onTapMilestoneBadge: () -> Unit = {},
    onBadgeTapWhileActive: (MaintenanceSyncBadgeState) -> Unit = {},
    isMeshEnabled: Boolean = false,
    connectedPeersCount: Int = 0,
    beamTrayCount: Int = 0,
    selectedItemsCount: Int = 0,
    onOpenMeshModal: () -> Unit = {},
    onToggleMeshHold: () -> Unit = {}
) {
    val searchFocusRequester = remember { FocusRequester() }
    val categoryRowState = rememberLazyListState()
    var hasAnchoredCategoriesStart by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val hapticFeedback = LocalHapticFeedback.current

    LaunchedEffect(categories.isNotEmpty()) {
        if (categories.isNotEmpty() && !hasAnchoredCategoriesStart) {
            hasAnchoredCategoriesStart = true
            categoryRowState.scrollToItem(0)
        }
    }

    val displayedHistory = remember(searchHistory, searchQuery) {
        val cappedHistory = searchHistory.take(5)
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            cappedHistory
        } else {
            val matching = cappedHistory.filter { it.contains(q, ignoreCase = true) }
            val rest = cappedHistory.filterNot { it.contains(q, ignoreCase = true) }
            (matching + rest).take(5)
        }
    }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            delay(32)
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
            val showExpandedSearch = isSearchExpanded || searchQuery.isNotBlank()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Total saved items counter pinned on the far left
                TotalItemsSavedBadge(
                    totalCount = totalItemsCount,
                    maintenanceSyncBadgeState = maintenanceSyncBadgeState,
                    onUnlockHiddenBarcode = onUnlockHiddenBarcode,
                    onReopenActiveSync = onReopenActiveSync,
                    onTapUpdateIndicator = onTapUpdateIndicator,
                    hasMilestoneBadge = hasMilestoneBadge,
                    onTapMilestoneBadge = onTapMilestoneBadge,
                    onBadgeTapWhileActive = onBadgeTapWhileActive
                )

                AnimatedContent(
                    targetState = showExpandedSearch,
                    contentAlignment = Alignment.CenterEnd,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    transitionSpec = {
                        if (targetState) {
                            (fadeIn(tween(180)) + expandHorizontally(expandFrom = Alignment.End, animationSpec = tween(220, easing = FastOutSlowInEasing)))
                                .togetherWith(fadeOut(tween(130)))
                                .using(SizeTransform(clip = false))
                        } else {
                            fadeIn(tween(180))
                                .togetherWith(fadeOut(tween(150)) + shrinkHorizontally(shrinkTowards = Alignment.End, animationSpec = tween(200, easing = FastOutSlowInEasing)))
                                .using(SizeTransform(clip = false))
                        }
                    },
                    label = "topBarSearchExpand"
                ) { expanded ->
                    if (expanded) {
                        // Expanded Search Bar Mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                            onOpenVisualSearch()
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("image_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ImageSearch,
                                            contentDescription = LocalAppStrings.current.imageSearch,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    val searchIsArabic = LocalIsArabic.current
                                    val textFieldState = rememberTextFieldState(initialText = searchQuery)
                                    val latestSearchQuery by rememberUpdatedState(searchQuery)
                                    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

                                    LaunchedEffect(searchQuery) {
                                        if (textFieldState.text.toString() != searchQuery) {
                                            textFieldState.setTextAndPlaceCursorAtEnd(searchQuery)
                                        }
                                    }

                                    LaunchedEffect(textFieldState) {
                                        snapshotFlow { textFieldState.text.toString() }.collect { current ->
                                            if (current != latestSearchQuery) {
                                                latestOnQueryChange(current)
                                            }
                                        }
                                    }

                                    val liveText = textFieldState.text.toString()
                                    val effectiveIsRtl = remember(liveText, searchIsArabic) {
                                        resolveContentIsRtl(liveText, defaultIsRtl = searchIsArabic)
                                    }
                                    val digitNormalizer = remember {
                                        InputTransformation {
                                            val raw = asCharSequence().toString()
                                            val norm = normalizeToWesternDigits(raw)
                                            if (norm != raw) {
                                                replace(0, length, norm)
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        BasicTextField(
                                            state = textFieldState,
                                            lineLimits = TextFieldLineLimits.SingleLine,
                                            inputTransformation = digitNormalizer,
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            textStyle = LocalTextStyle.current.copy(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textDirection = if (effectiveIsRtl) {
                                                    TextDirection.Rtl
                                                } else {
                                                    TextDirection.Ltr
                                                },
                                                textAlign = if (effectiveIsRtl) {
                                                    TextAlign.Right
                                                } else {
                                                    TextAlign.Left
                                                }
                                            ),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            onKeyboardAction = {
                                                onSubmitSearch()
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 4.dp)
                                                .focusRequester(searchFocusRequester)
                                                .testTag("fuzzy_search_input"),
                                            decorator = { innerTextField ->
                                                Box(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentAlignment = Alignment.CenterStart,
                                                    propagateMinConstraints = true
                                                ) {
                                                    if (liveText.isEmpty()) {
                                                        Text(
                                                            text = LocalAppStrings.current.searchShortHint,
                                                            style = LocalTextStyle.current.copy(
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                                                textDirection = if (searchIsArabic) {
                                                                    TextDirection.Rtl
                                                                } else {
                                                                    TextDirection.Ltr
                                                                },
                                                                textAlign = if (searchIsArabic) {
                                                                    TextAlign.Right
                                                                } else {
                                                                    TextAlign.Left
                                                                }
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                    innerTextField()
                                                }
                                            }
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (searchQuery.isNotBlank()) {
                                                onClearQuery()
                                            } else {
                                                focusManager.clearFocus(force = true)
                                                keyboardController?.hide()
                                                onCollapseSearch()
                                            }
                                        },
                                        modifier = Modifier
                                            .size(38.dp)
                                            .testTag("collapse_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = LocalAppStrings.current.clearSearchDesc,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Mesh Network Quick Status Badge Button (Expanded Mode)
                            MeshQuickStatusBadge(
                                isMeshEnabled = isMeshEnabled,
                                connectedPeersCount = connectedPeersCount,
                                beamTrayCount = beamTrayCount,
                                selectedItemsCount = selectedItemsCount,
                                onClick = onOpenMeshModal,
                                onLongClick = onToggleMeshHold
                            )
                        }
                    } else {
                        // Default Mode: fixed 'All' category, scrollable category icons, Mesh button, and Search button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Fixed 'All' category pinned outside the scrollable row
                            SmallCategoryIconButton(
                                label = "All",
                                icon = Icons.Default.Apps,
                                selected = selectedCategory.isBlank(),
                                onClick = { onSelectCategory("") },
                                modifier = Modifier.testTag("category_chip_all")
                            )

                            // Scrollable user categories row
                            LazyRow(
                                state = categoryRowState,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("categories_icon_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                items(categories, key = { it.id }) { cat ->
                                    val isSelected = selectedCategory.equals(cat.name, ignoreCase = true)
                                    SmallCategoryIconButton(
                                        label = cat.name,
                                        icon = CategoryIconOption.iconForKey(cat.iconKey),
                                        selected = isSelected,
                                        onClick = {
                                            if (!isSelected) {
                                                onSelectCategory(cat.name)
                                            }
                                        },
                                        modifier = Modifier.testTag("category_chip_${cat.name}")
                                    )
                                }

                                item(key = "__ADD_CATEGORY__") {
                                    Surface(
                                        onClick = { onOpenCategoryManager(null) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .requiredSize(44.dp)
                                            .testTag("add_category_top_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Manage Categories",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Mesh Network Quick Status Badge Button (Default Collapsed Mode)
                            MeshQuickStatusBadge(
                                isMeshEnabled = isMeshEnabled,
                                connectedPeersCount = connectedPeersCount,
                                beamTrayCount = beamTrayCount,
                                selectedItemsCount = selectedItemsCount,
                                onClick = onOpenMeshModal,
                                onLongClick = onToggleMeshHold
                            )

                            // Compact Search Button (expands search bar when tapped)
                            Surface(
                                onClick = onExpandSearch,
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .requiredSize(44.dp)
                                    .testTag("expand_search_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search History Suggestions Bar (tap to apply, long-press to delete immediately)
            AnimatedVisibility(
                visible = showExpandedSearch && displayedHistory.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("search_history_row"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(
                        items = displayedHistory,
                        key = { _, term -> term }
                    ) { index, term ->
                        val isActiveTerm = searchQuery.trim().equals(term, ignoreCase = true)
                        val isMatchingPrefix = searchQuery.isNotBlank() &&
                            !isActiveTerm &&
                            term.contains(searchQuery.trim(), ignoreCase = true)

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isActiveTerm -> MaterialTheme.colorScheme.primaryContainer
                                isMatchingPrefix -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    isActiveTerm -> MaterialTheme.colorScheme.primary
                                    isMatchingPrefix -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .combinedClickable(
                                    onClick = {
                                        if (isActiveTerm) {
                                            onQueryChange("")
                                        } else {
                                            onSelectHistoryTerm(term)
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                        }
                                    },
                                    onLongClick = {
                                        onRemoveHistoryTerm(term)
                                    }
                                )
                                .testTag("search_history_chip_$index")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = if (isActiveTerm) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = term,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    fontWeight = if (isActiveTerm || isMatchingPrefix) {
                                        FontWeight.SemiBold
                                    } else {
                                        FontWeight.Medium
                                    },
                                    color = if (isActiveTerm) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = visualSearchState.isActive) {
                val bannerStrings = LocalAppStrings.current
                val bannerIsArabic = LocalIsArabic.current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val queryBmp = visualSearchState.queryBitmap
                        if (queryBmp != null) {
                            Image(
                                bitmap = queryBmp.asImageBitmap(),
                                contentDescription = bannerStrings.tapToRecropHint,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onTapRecropVisualQuery() }
                                    .testTag("visual_query_thumbnail_recrop")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formatVisualResultsBanner(
                                    isArabic = bannerIsArabic,
                                    count = visualSearchResultsCount
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDirection = if (bannerIsArabic) TextDirection.Rtl else TextDirection.Ltr
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (visualUsedAllCategoriesFallback) {
                                    bannerStrings.visualAllCategoriesHint
                                } else {
                                    bannerStrings.tapToRecropHint
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                                maxLines = 1
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenVisualSearch,
                            modifier = Modifier.testTag("retake_visual_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = bannerStrings.retakePhoto,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        IconButton(
                            onClick = onClearQuery,
                            modifier = Modifier.testTag("clear_visual_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear image filter",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun PixelArtSpinningGreenApple(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "pixelGreenAppleSpin")
    val angleRad by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "appleSpinAngle"
    )
    val bobPx by transition.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "appleBob"
    )

    // 12x12 pixel art green apple:
    // 0 = empty, 1 = stem (brown), 2 = leaf (bright green),
    // 3 = main body (green), 4 = shaded side (dark green),
    // 5 = outline/deep shadow, 6 = specular shine
    val sprite = remember {
        arrayOf(
            intArrayOf(0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0),
            intArrayOf(0, 0, 0, 0, 0, 1, 0, 2, 2, 0, 0, 0),
            intArrayOf(0, 0, 0, 0, 0, 1, 2, 2, 0, 0, 0, 0),
            intArrayOf(0, 0, 5, 5, 5, 1, 5, 5, 5, 0, 0, 0),
            intArrayOf(0, 5, 3, 6, 3, 3, 3, 3, 4, 5, 0, 0),
            intArrayOf(5, 3, 6, 3, 3, 3, 3, 3, 4, 4, 5, 0),
            intArrayOf(5, 3, 6, 3, 3, 3, 3, 3, 4, 4, 5, 0),
            intArrayOf(5, 3, 3, 3, 3, 3, 3, 3, 4, 4, 5, 0),
            intArrayOf(5, 3, 3, 3, 3, 3, 3, 4, 4, 4, 5, 0),
            intArrayOf(0, 5, 3, 3, 3, 3, 4, 4, 4, 5, 0, 0),
            intArrayOf(0, 0, 5, 4, 4, 5, 4, 4, 5, 0, 0, 0),
            intArrayOf(0, 0, 0, 5, 5, 0, 5, 5, 0, 0, 0, 0)
        )
    }

    val colorStem = Color(0xFF7C4A21)
    val colorLeaf = Color(0xFF4ADE80)
    val colorBody = Color(0xFF22C55E)
    val colorShade = Color(0xFF15803D)
    val colorOutline = Color(0xFF14532D)
    val colorShine = Color(0xFFDCFCE7)

    Canvas(modifier = modifier) {
        val grid = 12
        val cosVal = cos(angleRad.toDouble()).toFloat()
        val flipped = cosVal < 0f
        val scaleX = kotlin.math.abs(cosVal).coerceAtLeast(0.16f)
        val cellH = size.height / grid.toFloat()
        val cellW = (size.width / grid.toFloat()) * scaleX
        val totalW = cellW * grid
        val startX = (size.width - totalW) / 2f
        val startY = bobPx

        for (r in 0 until grid) {
            val row = sprite[r]
            for (c in 0 until grid) {
                val srcCol = if (flipped) (grid - 1 - c) else c
                val code = row[srcCol]
                if (code == 0) continue
                val color = when (code) {
                    1 -> colorStem
                    2 -> colorLeaf
                    3 -> colorBody
                    4 -> colorShade
                    5 -> colorOutline
                    6 -> if (flipped) colorBody else colorShine
                    else -> Color.Transparent
                }
                drawRect(
                    color = color,
                    topLeft = Offset(startX + c * cellW, startY + r * cellH),
                    size = Size(cellW + 0.5f, cellH + 0.5f)
                )
            }
        }
    }
}

private fun resolveTopLeftBadgeState(
    syncBadge: MaintenanceSyncBadgeState,
    updateState: AppUpdateUiState,
    strings: AppStrings,
    isArabic: Boolean
): MaintenanceSyncBadgeState {
    if (syncBadge.phase != MaintenanceSyncBadgePhase.IDLE) return syncBadge
    val release = updateState.release
    return when (updateState.phase) {
        AppUpdatePhase.DOWNLOADING -> {
            val done = updateState.downloadedBytes.coerceAtLeast(0L)
            val total = updateState.totalBytes.coerceAtLeast(0L)
            val hasTotal = total > 0L
            val fraction = if (hasTotal) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            val tagLabel = release?.tagName?.let { " ${if (isArabic) isolateLtr(it) else it}" }.orEmpty()
            val message = if (hasTotal) {
                val pct = (fraction * 100).toInt()
                val sizes = "${NearbyMeshManager.formatTransferBytes(done)} / ${NearbyMeshManager.formatTransferBytes(total)} ($pct%)"
                "${strings.updateDownloadingPrefix}$tagLabel… ${if (isArabic) isolateLtr(sizes) else sizes}"
            } else {
                val sizeStr = NearbyMeshManager.formatTransferBytes(done)
                "${strings.updateDownloadingPrefix}$tagLabel… ${if (isArabic) isolateLtr(sizeStr) else sizeStr}"
            }
            MaintenanceSyncBadgeState(
                phase = MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING,
                sessionId = (release?.tagName ?: "update").hashCode().toLong(),
                progressFraction = fraction,
                hasKnownTotalBytes = hasTotal,
                statusMessage = message
            )
        }
        AppUpdatePhase.ERROR -> {
            if (updateState.startedFromIndicator && release != null && !updateState.showDialog) {
                MaintenanceSyncBadgeState(
                    phase = MaintenanceSyncBadgePhase.ERROR,
                    sessionId = System.nanoTime(),
                    statusMessage = updateState.statusMessage ?: strings.updateFailed
                )
            } else {
                syncBadge
            }
        }
        AppUpdatePhase.READY_TO_INSTALL,
        AppUpdatePhase.NEEDS_INSTALL_PERMISSION -> {
            if (release != null) {
                val tag = if (isArabic) isolateLtr(release.tagName) else release.tagName
                MaintenanceSyncBadgeState(
                    phase = MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL,
                    statusMessage = if (isArabic) "التحديث $tag ${strings.updateReadyTapToInstall}" else "Update $tag ${strings.updateReadyTapToInstall}"
                )
            } else {
                syncBadge
            }
        }
        AppUpdatePhase.AVAILABLE -> {
            if (release != null) {
                val tag = if (isArabic) isolateLtr(release.tagName) else release.tagName
                MaintenanceSyncBadgeState(
                    phase = MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE,
                    statusMessage = if (isArabic) "التحديث $tag ${strings.updateAvailableTapToDownload}" else "Update $tag ${strings.updateAvailableTapToDownload}"
                )
            } else {
                syncBadge
            }
        }
        else -> syncBadge
    }
}

@Composable
private fun TotalItemsSavedBadge(
    totalCount: Int,
    maintenanceSyncBadgeState: MaintenanceSyncBadgeState = MaintenanceSyncBadgeState(),
    onUnlockHiddenBarcode: () -> Unit = {},
    onReopenActiveSync: () -> Unit = {},
    onTapUpdateIndicator: () -> Unit = {},
    hasMilestoneBadge: Boolean = false,
    onTapMilestoneBadge: () -> Unit = {},
    onBadgeTapWhileActive: (MaintenanceSyncBadgeState) -> Unit = {}
) {
    var swipeDownCount by remember { mutableStateOf(0) }
    var firstSwipeTimeMs by remember { mutableStateOf(0L) }
    var showSpinningApple by remember { mutableStateOf(false) }

    // Smooth phase gating & minimum dwell so fast Wi-Fi Direct transfers stay readable and never flicker
    var smoothedState by remember { mutableStateOf(maintenanceSyncBadgeState) }
    var circularEnteredAtMs by remember { mutableStateOf(0L) }

    LaunchedEffect(smoothedState.phase) {
        if (smoothedState.phase != MaintenanceSyncBadgePhase.IDLE) {
            showSpinningApple = false
        }
    }

    LaunchedEffect(showSpinningApple) {
        if (showSpinningApple) {
            delay(4200L)
            showSpinningApple = false
        }
    }

    LaunchedEffect(maintenanceSyncBadgeState) {
        val prev = smoothedState
        val next = maintenanceSyncBadgeState
        val isUpdateTransition = prev.phase == MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE ||
            prev.phase == MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING ||
            prev.phase == MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL ||
            next.phase == MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE ||
            next.phase == MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING ||
            next.phase == MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL
        val isPrevLoading = prev.phase == MaintenanceSyncBadgePhase.RECEIVING_SYNC ||
            prev.phase == MaintenanceSyncBadgePhase.SENDING_SYNC ||
            prev.phase == MaintenanceSyncBadgePhase.APPLYING_SYNC ||
            prev.phase == MaintenanceSyncBadgePhase.STATS_SYNCING ||
            prev.phase == MaintenanceSyncBadgePhase.SYNCING

        if (isUpdateTransition) {
            if (prev.phase == MaintenanceSyncBadgePhase.IDLE && next.phase != MaintenanceSyncBadgePhase.IDLE) {
                circularEnteredAtMs = System.currentTimeMillis()
            }
            smoothedState = next
        } else if (prev.phase == MaintenanceSyncBadgePhase.IDLE &&
            next.phase == MaintenanceSyncBadgePhase.RECEIVING_SYNC &&
            !next.hasKnownTotalBytes
        ) {
            // Debounce brief pre-byte frames so non-sync payloads never flash
            kotlinx.coroutines.delay(140L)
            circularEnteredAtMs = System.currentTimeMillis()
            smoothedState = next
        } else if (isPrevLoading && next.phase == MaintenanceSyncBadgePhase.IDLE) {
            val elapsed = System.currentTimeMillis() - circularEnteredAtMs
            if (elapsed < 560L) {
                kotlinx.coroutines.delay(560L - elapsed)
            }
            smoothedState = next
        } else if (prev.phase != next.phase &&
            (prev.phase == MaintenanceSyncBadgePhase.RECEIVING_SYNC || prev.phase == MaintenanceSyncBadgePhase.SENDING_SYNC) &&
            (next.phase == MaintenanceSyncBadgePhase.AWAITING_CONFIRMATION || next.phase == MaintenanceSyncBadgePhase.APPLYING_SYNC)
        ) {
            val elapsed = System.currentTimeMillis() - circularEnteredAtMs
            if (elapsed < 420L) {
                kotlinx.coroutines.delay(420L - elapsed)
            }
            circularEnteredAtMs = System.currentTimeMillis()
            smoothedState = next
        } else {
            if (prev.phase == MaintenanceSyncBadgePhase.IDLE && next.phase != MaintenanceSyncBadgePhase.IDLE) {
                circularEnteredAtMs = System.currentTimeMillis()
            }
            smoothedState = next
        }
    }

    val phase = smoothedState.phase
    val isCircular = phase != MaintenanceSyncBadgePhase.IDLE
    val isCompletedGroup = phase == MaintenanceSyncBadgePhase.COMPLETED || phase == MaintenanceSyncBadgePhase.COMPLETED_DOUBLE
    val isError = phase == MaintenanceSyncBadgePhase.ERROR
    val successGreen = Color(0xFF16A34A)
    val updateAccent = Color(0xFFE58A00)
    val errorColor = MaterialTheme.colorScheme.error
    val badgeSizeDp = 50.dp
    val cornerRadius by animateDpAsState(
        targetValue = if (isCircular) badgeSizeDp / 2 else 13.dp,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "badgeCornerRadius"
    )
    val surfaceBgColor by animateColorAsState(
        targetValue = when {
            isError -> errorColor.copy(alpha = 0.16f)
            isCompletedGroup || phase == MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL ->
                successGreen.copy(alpha = 0.16f)
            phase == MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE ||
                phase == MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING ->
                updateAccent.copy(alpha = 0.14f)
            phase == MaintenanceSyncBadgePhase.RECEIVING_SYNC ||
                phase == MaintenanceSyncBadgePhase.APPLYING_SYNC -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
            phase == MaintenanceSyncBadgePhase.SENDING_SYNC ||
                phase == MaintenanceSyncBadgePhase.AWAITING_CONFIRMATION -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "badgeBgColor"
    )
    val borderColor by animateColorAsState(
        targetValue = when (phase) {
            MaintenanceSyncBadgePhase.IDLE -> MaterialTheme.colorScheme.outline
            MaintenanceSyncBadgePhase.WAITING_TURN -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            MaintenanceSyncBadgePhase.SYNCING,
            MaintenanceSyncBadgePhase.STATS_SYNCING,
            MaintenanceSyncBadgePhase.RECEIVING_SYNC,
            MaintenanceSyncBadgePhase.SENDING_SYNC,
            MaintenanceSyncBadgePhase.AWAITING_CONFIRMATION,
            MaintenanceSyncBadgePhase.APPLYING_SYNC,
            MaintenanceSyncBadgePhase.COMPLETED,
            MaintenanceSyncBadgePhase.COMPLETED_DOUBLE,
            MaintenanceSyncBadgePhase.ERROR,
            MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE,
            MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING,
            MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "badgeBorderColor"
    )

    // Group COMPLETED and COMPLETED_DOUBLE together for the outer container so the green circle stays steady
    // while the inner icon subtly animates from single check (✓) to double check (✓✓).
    val outerVisualPhase = if (phase == MaintenanceSyncBadgePhase.COMPLETED_DOUBLE) {
        MaintenanceSyncBadgePhase.COMPLETED
    } else {
        phase
    }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = surfaceBgColor,
        border = BorderStroke(
            width = 1.dp,
            color = borderColor
        ),
        modifier = Modifier
            .height(badgeSizeDp)
            .widthIn(min = badgeSizeDp)
            .pointerInput(smoothedState, hasMilestoneBadge, onTapMilestoneBadge, onReopenActiveSync, onTapUpdateIndicator, onBadgeTapWhileActive) {
                detectTapGestures(
                    onTap = {
                        when {
                            smoothedState.phase == MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE ||
                                smoothedState.phase == MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL -> {
                                onTapUpdateIndicator()
                            }
                            smoothedState.phase != MaintenanceSyncBadgePhase.IDLE -> {
                                if (smoothedState.isReopenableSync) {
                                    onReopenActiveSync()
                                } else {
                                    onBadgeTapWhileActive(smoothedState)
                                }
                            }
                            showSpinningApple -> {
                                showSpinningApple = false
                            }
                            hasMilestoneBadge -> {
                                onTapMilestoneBadge()
                            }
                        }
                    },
                    onLongPress = {
                        if (smoothedState.phase == MaintenanceSyncBadgePhase.IDLE) {
                            ScanSoundPlayer.playSoftClick()
                            showSpinningApple = true
                        }
                    }
                )
            }
            .pointerInput(onUnlockHiddenBarcode) {
                var dragDy = 0f
                var countedCurrentSwipe = false
                detectVerticalDragGestures(
                    onDragStart = {
                        dragDy = 0f
                        countedCurrentSwipe = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        dragDy += dragAmount
                        if (!countedCurrentSwipe && dragDy >= 14f) {
                            countedCurrentSwipe = true
                            val now = System.currentTimeMillis()
                            // All 5 downward swipes must be performed within 3 seconds of the initial swipe
                            val (burstStart, nextCount) = if (firstSwipeTimeMs == 0L || now - firstSwipeTimeMs > 3000L) {
                                now to 1
                            } else {
                                firstSwipeTimeMs to (swipeDownCount + 1)
                            }
                            firstSwipeTimeMs = burstStart
                            if (nextCount >= 5) {
                                swipeDownCount = 0
                                firstSwipeTimeMs = 0L
                                onUnlockHiddenBarcode()
                            } else {
                                swipeDownCount = nextCount
                            }
                        }
                    }
                )
            }
            .testTag("total_items_badge")
    ) {
        AnimatedContent(
            targetState = outerVisualPhase,
            transitionSpec = {
                ((fadeIn(animationSpec = tween(320, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.88f, animationSpec = tween(320, easing = FastOutSlowInEasing))) togetherWith
                    (fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                        scaleOut(targetScale = 0.88f, animationSpec = tween(220, easing = FastOutSlowInEasing))))
                    .using(SizeTransform(clip = false) { _, _ -> tween(durationMillis = 360, easing = FastOutSlowInEasing) })
            },
            contentAlignment = Alignment.Center,
            label = "totalItemsBadgePhase"
        ) { targetPhase ->
            when (targetPhase) {
                MaintenanceSyncBadgePhase.IDLE -> {
                    AnimatedContent(
                        targetState = showSpinningApple,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.75f, animationSpec = tween(220))) togetherWith
                                (fadeOut(animationSpec = tween(180)) + scaleOut(targetScale = 0.75f, animationSpec = tween(180)))
                        },
                        contentAlignment = Alignment.Center,
                        label = "badgeIdleAppleSwap"
                    ) { showingApple ->
                        if (showingApple) {
                            Box(
                                modifier = Modifier
                                    .size(badgeSizeDp)
                                    .testTag("pixel_green_apple_easter_egg"),
                                contentAlignment = Alignment.Center
                            ) {
                                PixelArtSpinningGreenApple(modifier = Modifier.size(34.dp))
                            }
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = totalCount.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        lineHeight = 15.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = LocalTextStyle.current.copy(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = LocalAppStrings.current.itemsLabel,
                                        fontSize = 9.5.sp,
                                        lineHeight = 10.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = LocalTextStyle.current.copy(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (hasMilestoneBadge) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 4.dp, end = 4.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFC107))
                                    )
                                }
                            }
                        }
                    }
                }

                MaintenanceSyncBadgePhase.WAITING_TURN -> {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val dotTransition = rememberInfiniteTransition(label = "maintWaitingDots")
                    val rotationPhase by dotTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 8f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1200, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "dotRotationPhase"
                    )
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag("maintenance_sync_waiting_dots"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(34.dp)) {
                            val dotCount = 8
                            val orbitRadius = size.minDimension * 0.38f
                            val centerX = size.width / 2f
                            val centerY = size.height / 2f
                            for (i in 0 until dotCount) {
                                val angleRad = (i * (360f / dotCount) - 90f) * (PI / 180.0)
                                val dist = ((rotationPhase - i) % dotCount + dotCount) % dotCount
                                val intensity = (1f - (dist / dotCount)).coerceIn(0.18f, 1f)
                                val dotRadius = (1.5.dp.toPx()) + (1.2.dp.toPx() * intensity)
                                val x = centerX + (orbitRadius * cos(angleRad)).toFloat()
                                val y = centerY + (orbitRadius * sin(angleRad)).toFloat()
                                drawCircle(
                                    color = primaryColor.copy(alpha = intensity),
                                    radius = dotRadius,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                }

                MaintenanceSyncBadgePhase.STATS_SYNCING -> {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    val spinTransition = rememberInfiniteTransition(label = "statsSyncSpin")
                    val startAngle by spinTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1250, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "statsSpinAngle"
                    )
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag("stats_sync_loading_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 3.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = startAngle - 90f,
                                sweepAngle = 110f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = "Syncing scan statistics",
                            tint = primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                MaintenanceSyncBadgePhase.RECEIVING_SYNC -> {
                    val downloadAccent = MaterialTheme.colorScheme.tertiary
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    key(smoothedState.sessionId) {
                        val animatedProgress by animateFloatAsState(
                            targetValue = smoothedState.progressFraction.coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                            label = "incomingSyncProgressArc"
                        )
                        val determinateAlpha by animateFloatAsState(
                            targetValue = if (smoothedState.hasKnownTotalBytes) 1f else 0f,
                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                            label = "incomingSyncDeterminateAlpha"
                        )
                        val spinTransition = rememberInfiniteTransition(label = "incomingSyncSpin")
                        val startAngle by spinTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 1250, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "incomingSpinAngle"
                        )
                        Box(
                            modifier = Modifier
                                .size(badgeSizeDp)
                                .testTag("incoming_sync_progress_ring"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 3.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                val indetAlpha = (1f - determinateAlpha).coerceIn(0f, 1f)
                                if (indetAlpha > 0.01f) {
                                    drawArc(
                                        color = downloadAccent.copy(alpha = indetAlpha),
                                        startAngle = startAngle - 90f,
                                        sweepAngle = 110f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                                if (determinateAlpha > 0.01f && animatedProgress > 0f) {
                                    drawArc(
                                        color = downloadAccent.copy(alpha = determinateAlpha),
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = "Receiving sync",
                                    tint = downloadAccent,
                                    modifier = Modifier.size(if (smoothedState.hasKnownTotalBytes) 11.dp else 16.dp)
                                )
                                AnimatedVisibility(visible = smoothedState.hasKnownTotalBytes) {
                                    Text(
                                        text = "${(animatedProgress * 100).toInt()}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        lineHeight = 10.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = LocalTextStyle.current.copy(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = downloadAccent
                                    )
                                }
                            }
                        }
                    }
                }

                MaintenanceSyncBadgePhase.SENDING_SYNC -> {
                    val uploadAccent = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    key(smoothedState.sessionId) {
                        val animatedProgress by animateFloatAsState(
                            targetValue = smoothedState.progressFraction.coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
                            label = "outgoingSyncProgressArc"
                        )
                        val determinateAlpha by animateFloatAsState(
                            targetValue = if (smoothedState.hasKnownTotalBytes) 1f else 0f,
                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                            label = "outgoingSyncDeterminateAlpha"
                        )
                        val spinTransition = rememberInfiniteTransition(label = "outgoingSyncSpin")
                        val startAngle by spinTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 1250, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "outgoingSpinAngle"
                        )
                        Box(
                            modifier = Modifier
                                .size(badgeSizeDp)
                                .testTag("outgoing_sync_progress_ring"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 3.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                val indetAlpha = (1f - determinateAlpha).coerceIn(0f, 1f)
                                if (indetAlpha > 0.01f) {
                                    drawArc(
                                        color = uploadAccent.copy(alpha = indetAlpha),
                                        startAngle = startAngle - 90f,
                                        sweepAngle = 110f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                                if (determinateAlpha > 0.01f && animatedProgress > 0f) {
                                    drawArc(
                                        color = uploadAccent.copy(alpha = determinateAlpha),
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = "Sending sync",
                                    tint = uploadAccent,
                                    modifier = Modifier.size(if (smoothedState.hasKnownTotalBytes) 11.dp else 16.dp)
                                )
                                AnimatedVisibility(visible = smoothedState.hasKnownTotalBytes) {
                                    Text(
                                        text = "${(animatedProgress * 100).toInt()}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        lineHeight = 10.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = LocalTextStyle.current.copy(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = uploadAccent
                                    )
                                }
                            }
                        }
                    }
                }

                MaintenanceSyncBadgePhase.AWAITING_CONFIRMATION -> {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val pulseTransition = rememberInfiniteTransition(label = "awaitingConfirmPulse")
                    val ringAlpha by pulseTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "awaitingConfirmAlpha"
                    )
                    val iconScale by pulseTransition.animateFloat(
                        initialValue = 0.92f,
                        targetValue = 1.06f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "awaitingConfirmScale"
                    )
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag("sync_awaiting_confirmation_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 3.dp.toPx()
                            val inset = strokePx / 2f
                            drawArc(
                                color = primaryColor.copy(alpha = ringAlpha),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = "Waiting for receiver confirmation",
                            tint = primaryColor,
                            modifier = Modifier
                                .size(20.dp)
                                .scale(iconScale)
                        )
                    }
                }

                MaintenanceSyncBadgePhase.APPLYING_SYNC -> {
                    val applyAccent = MaterialTheme.colorScheme.tertiary
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    val spinTransition = rememberInfiniteTransition(label = "applyingSyncSpin")
                    val startAngle by spinTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1250, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "applyingSpinAngle"
                    )
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag("sync_applying_ring"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 3.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = applyAccent,
                                startAngle = startAngle - 90f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Applying sync changes",
                            tint = applyAccent,
                            modifier = Modifier
                                .size(19.dp)
                                .rotate(startAngle)
                        )
                    }
                }

                MaintenanceSyncBadgePhase.ERROR -> {
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag("sync_error_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 3.dp.toPx()
                            val inset = strokePx / 2f
                            drawArc(
                                color = errorColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PriorityHigh,
                            contentDescription = "Sync error or declined",
                            tint = errorColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                MaintenanceSyncBadgePhase.SYNCING -> {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    val safeTotal = smoothedState.totalCount.coerceAtLeast(1)
                    val targetFraction = (smoothedState.completedCount.toFloat() / safeTotal.toFloat())
                        .coerceIn(0f, 1f)
                    val progressText = "${smoothedState.completedCount}/$safeTotal"
                    val labelSizeSp = when {
                        progressText.length <= 3 -> 12.sp
                        progressText.length == 4 -> 10.5.sp
                        else -> 9.5.sp
                    }

                    key(smoothedState.sessionId) {
                        val animatedProgress by animateFloatAsState(
                            targetValue = targetFraction,
                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                            label = "maintSyncProgressArc"
                        )
                        Box(
                            modifier = Modifier
                                .size(badgeSizeDp)
                                .testTag("maintenance_sync_progress_ring"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 3.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                if (animatedProgress > 0f) {
                                    drawArc(
                                        color = primaryColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * animatedProgress,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = progressText,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = labelSizeSp,
                                lineHeight = labelSizeSp,
                                maxLines = 1,
                                softWrap = false,
                                style = LocalTextStyle.current.copy(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = primaryColor
                            )
                        }
                    }
                }

                MaintenanceSyncBadgePhase.APP_UPDATE_AVAILABLE -> {
                    val pulseTransition = rememberInfiniteTransition(label = "appUpdateAvailablePulse")
                    val ringAlpha by pulseTransition.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "appUpdateRingAlpha"
                    )
                    val iconScale by pulseTransition.animateFloat(
                        initialValue = 0.94f,
                        targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "appUpdateIconScale"
                    )
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag("app_update_available_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 3.dp.toPx()
                            val inset = strokePx / 2f
                            drawArc(
                                color = updateAccent.copy(alpha = ringAlpha),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "Update available — tap to download",
                            tint = updateAccent,
                            modifier = Modifier
                                .size(20.dp)
                                .scale(iconScale)
                        )
                    }
                }

                MaintenanceSyncBadgePhase.APP_UPDATE_DOWNLOADING -> {
                    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    key(smoothedState.sessionId) {
                        val animatedProgress by animateFloatAsState(
                            targetValue = smoothedState.progressFraction.coerceIn(0f, 1f),
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                            label = "appUpdateProgressArc"
                        )
                        val spinTransition = rememberInfiniteTransition(label = "appUpdateDownloadAnim")
                        val startAngle by spinTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 1200, easing = LinearEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "appUpdateSpinAngle"
                        )
                        val arrowBobDp by spinTransition.animateFloat(
                            initialValue = -1.5f,
                            targetValue = 1.5f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "appUpdateArrowBob"
                        )
                        Box(
                            modifier = Modifier
                                .size(badgeSizeDp)
                                .testTag("app_update_downloading_ring"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 3.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                if (smoothedState.hasKnownTotalBytes) {
                                    if (animatedProgress > 0f) {
                                        drawArc(
                                            color = updateAccent,
                                            startAngle = -90f,
                                            sweepAngle = 360f * animatedProgress,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        )
                                    }
                                } else {
                                    drawArc(
                                        color = updateAccent,
                                        startAngle = startAngle - 90f,
                                        sweepAngle = 115f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Downloading update",
                                    tint = updateAccent,
                                    modifier = Modifier
                                        .size(if (smoothedState.hasKnownTotalBytes) 11.dp else 18.dp)
                                        .offset(y = arrowBobDp.dp)
                                )
                                if (smoothedState.hasKnownTotalBytes) {
                                    Text(
                                        text = "${(animatedProgress * 100).toInt()}%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        lineHeight = 10.5.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = LocalTextStyle.current.copy(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        color = updateAccent
                                    )
                                }
                            }
                        }
                    }
                }

                MaintenanceSyncBadgePhase.APP_UPDATE_READY_TO_INSTALL -> {
                    val pulseTransition = rememberInfiniteTransition(label = "appUpdateReadyPulse")
                    val ringAlpha by pulseTransition.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "appUpdateReadyRingAlpha"
                    )
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag("app_update_ready_badge"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 3.dp.toPx()
                            val inset = strokePx / 2f
                            drawArc(
                                color = successGreen.copy(alpha = ringAlpha),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "Update ready — tap to install",
                            tint = successGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                MaintenanceSyncBadgePhase.COMPLETED,
                MaintenanceSyncBadgePhase.COMPLETED_DOUBLE -> {
                    val isDouble = phase == MaintenanceSyncBadgePhase.COMPLETED_DOUBLE
                    Box(
                        modifier = Modifier
                            .size(badgeSizeDp)
                            .testTag(if (isDouble) "maintenance_sync_completed_double_check" else "maintenance_sync_completed_check"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 3.dp.toPx()
                            val inset = strokePx / 2f
                            drawArc(
                                color = successGreen,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        AnimatedContent(
                            targetState = isDouble,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(200)) + scaleIn(
                                    initialScale = 0.80f,
                                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)
                                )) togetherWith (fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.88f, animationSpec = tween(140)))
                            },
                            contentAlignment = Alignment.Center,
                            label = "completedCheckIconTransition"
                        ) { showDoubleCheck ->
                            Icon(
                                imageVector = if (showDoubleCheck) Icons.Default.DoneAll else Icons.Default.Check,
                                contentDescription = if (showDoubleCheck) "Maintenance & Stats Sync Complete" else "Sync Complete",
                                tint = successGreen,
                                modifier = Modifier.size(if (showDoubleCheck) 24.dp else 23.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MeshQuickStatusBadge(
    isMeshEnabled: Boolean,
    connectedPeersCount: Int,
    beamTrayCount: Int = 0,
    selectedItemsCount: Int = 0,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "meshBeaconTransition")
    val beaconColor by infiniteTransition.animateColor(
        initialValue = Color(0xFF16A34A), // Deep vivid green
        targetValue = Color(0xFF4ADE80),  // Bright luminous emerald/green
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beaconColor"
    )
    val beaconScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beaconScale"
    )

    val isReadyToAddSelection = selectedItemsCount > 0
    val hasBeamTrayItems = beamTrayCount > 0
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "meshPressScale"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            isReadyToAddSelection -> MaterialTheme.colorScheme.primary
            hasBeamTrayItems -> MaterialTheme.colorScheme.primaryContainer
            isMeshEnabled && connectedPeersCount > 0 -> MaterialTheme.colorScheme.primaryContainer
            isMeshEnabled -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.78f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isReadyToAddSelection || hasBeamTrayItems || (isMeshEnabled && connectedPeersCount > 0) ->
                    MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline
            }
        ),
        modifier = Modifier
            .requiredSize(44.dp)
            .scale(pressScale)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("top_bar_mesh_button")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (isReadyToAddSelection) {
                Icon(
                    imageVector = Icons.Default.NearMe,
                    contentDescription = "Add selected items to Beam Tray",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.requiredSize(20.dp)
                )
            } else {
                AnimatedBeamLogo(
                    isConnected = isMeshEnabled,
                    tint = when {
                        hasBeamTrayItems || (isMeshEnabled && connectedPeersCount > 0) -> MaterialTheme.colorScheme.primary
                        isMeshEnabled -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.requiredSize(20.dp)
                )
            }
            val badgeCount = when {
                isReadyToAddSelection -> selectedItemsCount
                hasBeamTrayItems -> beamTrayCount
                isMeshEnabled && connectedPeersCount > 0 -> connectedPeersCount
                else -> 0
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 4.dp)
                        .requiredSize(16.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isReadyToAddSelection -> MaterialTheme.colorScheme.tertiary
                                hasBeamTrayItems -> MaterialTheme.colorScheme.primary
                                else -> beaconColor
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        lineHeight = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        style = LocalTextStyle.current.copy(
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            } else if (isMeshEnabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 5.dp)
                        .requiredSize(9.dp)
                        .scale(beaconScale)
                        .clip(CircleShape)
                        .background(beaconColor)
                )
            }
        }
    }
}

@Composable
private fun SmallCategoryIconButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = tween(durationMillis = 150),
        label = "categoryContainerColor"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outline,
        animationSpec = tween(durationMillis = 150),
        label = "categoryBorderColor"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        animationSpec = tween(durationMillis = 150),
        label = "categoryIconTint"
    )
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor
        ),
        modifier = modifier
            .height(44.dp)
            .widthIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.requiredSize(17.dp)
            )
            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                style = LocalTextStyle.current.copy(
                    textDirection = TextDirection.ContentOrRtl,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MultiSelectBottomBar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit,
    onMoveSelected: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("cancel_multi_select_button")
                ) {
                    Text(LocalAppStrings.current.cancel)
                }

                OutlinedButton(
                    onClick = onSelectAll,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("select_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SelectAll,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(LocalAppStrings.current.allCategory)
                }

                Button(
                    onClick = onMoveSelected,
                    enabled = selectedCount > 0,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("move_selected_category_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Category,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(LocalAppStrings.current.category, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = onDeleteSelected,
                    enabled = selectedCount > 0,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("delete_selected_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("${LocalAppStrings.current.delete} ($selectedCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun sortOrderShortLabel(sortOrder: SortOrder): String {
    val strings = LocalAppStrings.current
    return when (sortOrder) {
        SortOrder.MOST_USED -> strings.sortMostUsed
        SortOrder.NEWEST -> strings.sortNewest
        SortOrder.OLDEST -> strings.sortOldest
        SortOrder.NAME_ASC -> strings.sortName
    }
}

@Composable
private fun PosBottomNavBar(
    hasUnseenUpdateNotes: Boolean = false,
    isMoreMenuExpanded: Boolean = false,
    onScanClick: () -> Unit,
    onCreateClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val moreIconRotation by animateFloatAsState(
        targetValue = if (isMoreMenuExpanded) 90f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "moreIconRotation"
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onScanClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 3.dp,
                        pressedElevation = 1.dp
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_scan_button")
                ) {
                    Icon(
                        imageVector = BarcodeScannerIcon,
                        contentDescription = strings.scan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.scan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                Button(
                    onClick = onCreateClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("nav_create_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = strings.create,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.create,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                Surface(
                    onClick = onMoreClick,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("nav_more_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = strings.navMore,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.rotate(moreIconRotation)
                        )
                        if (hasUnseenUpdateNotes) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 7.dp, end = 7.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF3B82F6))
                                    .testTag("nav_more_unseen_dot")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogState(
    isSearching: Boolean,
    isVisualSearch: Boolean = false,
    canShowMoreVisualMatches: Boolean = false,
    onResetFilter: () -> Unit,
    onRetakeVisualSearch: () -> Unit = {},
    onShowMoreVisualMatches: () -> Unit = {},
    onCreateNew: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isVisualSearch) strings.noVisualMatchesTitle else strings.emptyCatalogTitle,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isVisualSearch) {
                Button(
                    onClick = onRetakeVisualSearch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("empty_visual_retake_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.retakePhoto)
                }
            }
            if (isSearching) {
                Button(
                    onClick = onResetFilter,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Text(strings.showAll)
                }
            }
            if (!isVisualSearch) {
                Button(
                    onClick = onCreateNew,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(strings.createItem)
                }
            }
        }
        if (canShowMoreVisualMatches) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onShowMoreVisualMatches,
                modifier = Modifier.testTag("empty_visual_show_more_button")
            ) {
                Text(strings.showMoreMatches)
            }
        }
    }
}
