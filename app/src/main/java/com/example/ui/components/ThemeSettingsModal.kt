package com.example.ui.components

import android.Manifest
import com.example.BuildConfig
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.EnergySavingsLeaf
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.BarcodeItem
import com.example.data.BarcodeRepository
import com.example.data.CategoryEntity
import com.example.data.DailyDateCount
import com.example.data.RecentlyDeletedItem
import com.example.mesh.AdminMaintenanceCommand
import com.example.mesh.KnownMeshPeer
import com.example.mesh.MeshRoomConfig
import com.example.mesh.MeshRoomMode
import com.example.mesh.NearbyMeshManager
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.BarcodeDecoderUtil
import com.example.util.FuzzySearchEngine
import com.example.util.HighContrastBarcodeCard
import com.example.util.KeywordGroup
import com.example.util.ScanSoundPlayer
import com.example.util.VisualFeatureExtractor
import com.example.util.normalizeToWesternDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsModal(
    currentPreset: AppThemePreset,
    isLightMode: Boolean = false,
    typoMaxChars: Int = 1,
    priceEnabled: Boolean = false,
    selectedCurrency: String = "IQD",
    notesEnabled: Boolean = false,
    vibrationEnabled: Boolean = true,
    soundEffectsEnabled: Boolean = true,
    isMeshEnabled: Boolean = false,
    roomConfig: MeshRoomConfig = MeshRoomConfig(),
    customDeviceName: String = "",
    connectedPeersCount: Int = 0,
    meshAutoOffMinutes: Int = 5,
    smartPhotoLoadingEnabled: Boolean = true,
    scanScheduleEnabled: Boolean = true,
    scanScheduleStartMinutes: Int = 15 * 60 + 30,
    scanScheduleEndMinutes: Int = 23 * 60 + 30,
    keywordGroups: List<KeywordGroup> = emptyList(),
    recentlyDeletedItems: List<RecentlyDeletedItem> = emptyList(),
    initialShowAdvancedSettings: Boolean = false,
    initialShowAnalytics: Boolean = false,
    initialShowItemMaintenance: Boolean = false,
    initialMaintenanceBarcode: String? = null,
    analyticsTopItems: List<BarcodeItem> = emptyList(),
    analyticsWeeklyChart: List<DailyDateCount> = emptyList(),
    analyticsWeekRangeLabel: String = "",
    analyticsCurrentWeekOffset: Int = 0,
    selectedAnalyticsDate: String = "",
    analyticsDailySummary: BarcodeRepository.DailyAnalyticsBreakdown? = null,
    onSelectPreset: (AppThemePreset) -> Unit,
    onSetLightMode: (Boolean) -> Unit = {},
    onSetTypoMaxChars: (Int) -> Unit = {},
    showCategorySearchShortcuts: Boolean = false,
    onSetShowCategorySearchShortcuts: (Boolean) -> Unit = {},
    onSetPriceEnabled: (Boolean) -> Unit = {},
    onSetSelectedCurrency: (String) -> Unit = {},
    onSetNotesEnabled: (Boolean) -> Unit = {},
    onSetVibrationEnabled: (Boolean) -> Unit = {},
    onSetSoundEffectsEnabled: (Boolean) -> Unit = {},
    onSetMeshEnabled: (Boolean) -> Unit = {},
    onSetMeshAutoOffMinutes: (Int) -> Unit = {},
    onSetSmartPhotoLoadingEnabled: (Boolean) -> Unit = {},
    onSetScanScheduleEnabled: (Boolean) -> Unit = {},
    onSetScanScheduleStartMinutes: (Int) -> Unit = {},
    onSetScanScheduleEndMinutes: (Int) -> Unit = {},
    onCreateKeywordGroup: (List<String>) -> Unit = {},
    onAddWordsToKeywordGroup: (String, List<String>) -> Unit = { _, _ -> },
    onRemoveWordFromKeywordGroup: (String, String) -> Unit = { _, _ -> },
    onUpdateKeywordGroup: (String, List<String>) -> Unit = { _, _ -> },
    onDeleteKeywordGroup: (String) -> Unit = {},
    onDeleteKeywordGroups: (Set<String>) -> Unit = {},
    onOpenRecentlyDeleted: () -> Unit = {},
    onRestoreRecentlyDeletedItem: (RecentlyDeletedItem) -> Unit = {},
    onPermanentlyDeleteRecentlyDeletedItem: (RecentlyDeletedItem) -> Unit = {},
    onRestoreRecentlyDeletedItems: (Set<String>) -> Unit = {},
    onPermanentlyDeleteRecentlyDeletedItems: (Set<String>) -> Unit = {},
    onRequestRenameDevice: () -> Unit = {},
    onOpenMeshRoomSetup: () -> Unit = {},
    onOpenExperimentalFeatures: () -> Unit = {},
    autoCheckUpdates: Boolean = true,
    appUpdateState: com.example.util.AppUpdateUiState = com.example.util.AppUpdateUiState(),
    isGuideArabic: Boolean = false,
    onSetGuideArabic: (Boolean) -> Unit = {},
    onSetAutoCheckUpdates: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onQuickCheckForUpdates: () -> Unit = onCheckForUpdates,
    onOpenAvailableUpdate: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onCloseAnalytics: () -> Unit = {},
    onNavigateWeek: (Int) -> Unit = {},
    onSelectAnalyticsDate: (String) -> Unit = {},
    onTriggerPeerSync: () -> Unit = {},
    onFetchTopItemsForRange: (suspend (String, String) -> List<BarcodeItem>)? = null,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onBeamUnifiedSync: () -> Unit = {},
    allItems: List<BarcodeItem> = emptyList(),
    categories: List<CategoryEntity> = emptyList(),
    isAdminMode: Boolean = false,
    knownMeshPeers: List<KnownMeshPeer> = emptyList(),
    maintenanceCommands: List<AdminMaintenanceCommand> = emptyList(),
    onIssueDeleteCommand: (String, Boolean) -> Unit = { _, _ -> },
    onIssueOverwriteCommand: (
        oldBarcode: String,
        newBarcode: String?,
        newName: String?,
        newCategory: String?,
        newPrice: String?,
        newNotes: String?,
        applyLocally: Boolean
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onCancelMaintenanceCommand: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    var showAnalyticsPanel by remember(initialShowAnalytics) {
        mutableStateOf(initialShowAnalytics)
    }
    var showAdvancedSettings by remember(initialShowAdvancedSettings, initialShowAnalytics, initialShowItemMaintenance) {
        mutableStateOf(initialShowAdvancedSettings || initialShowAnalytics || initialShowItemMaintenance)
    }
    var showKeywordsPanel by remember { mutableStateOf(false) }
    var showItemMaintenancePanel by remember(initialShowItemMaintenance) {
        mutableStateOf(initialShowItemMaintenance)
    }
    var showRecentlyDeletedPanel by remember { mutableStateOf(false) }
    var showGuidePanel by remember { mutableStateOf(false) }

    LaunchedEffect(showAdvancedSettings, showAnalyticsPanel) {
        if (showAdvancedSettings || showAnalyticsPanel) {
            onOpenAnalytics()
        }
    }

    LaunchedEffect(showRecentlyDeletedPanel) {
        if (showRecentlyDeletedPanel) {
            onOpenRecentlyDeleted()
        }
    }

    var secretTapCount by remember { mutableStateOf(0) }
    var firstTapTimeMs by remember { mutableStateOf(0L) }

    // Compact floating dropdown states
    var themeDropdownExpanded by remember { mutableStateOf(false) }
    var currencyDropdownExpanded by remember { mutableStateOf(false) }
    var typoDropdownExpanded by remember { mutableStateOf(false) }
    var meshTimeoutDropdownExpanded by remember { mutableStateOf(false) }
    var editingScheduleTimeTarget by remember { mutableStateOf<String?>(null) }

    val currencyOptions = remember {
        listOf("USD", "EUR", "JPY", "IQD", "TRY", "AUD", "HKD")
    }
    val timeoutOptions = remember {
        listOf(1, 2, 3, 5, 10, 15, 30, 0)
    }

    val settingCardHeight = 44.dp
    val settingCardShape = RoundedCornerShape(10.dp)

    InWindowModalOverlay(
        onDismiss = onDismiss,
        handleBackPress = false,
        horizontalPadding = 12.dp,
        verticalPadding = 10.dp,
        contentAlignment = Alignment.TopCenter
    ) {
        val overlayFocusManager = LocalFocusManager.current
        val overlayKeyboardController = LocalSoftwareKeyboardController.current

        BackHandler {
            overlayFocusManager.clearFocus(force = true)
            overlayKeyboardController?.hide()
            when {
                showRecentlyDeletedPanel -> {
                    showRecentlyDeletedPanel = false
                    showAdvancedSettings = true
                }
                showAnalyticsPanel -> {
                    showAnalyticsPanel = false
                    showAdvancedSettings = true
                    onCloseAnalytics()
                }
                showKeywordsPanel -> {
                    showKeywordsPanel = false
                    showAdvancedSettings = true
                }
                showItemMaintenancePanel -> {
                    showItemMaintenancePanel = false
                    showAdvancedSettings = true
                }
                showGuidePanel -> {
                    showGuidePanel = false
                }
                showAdvancedSettings -> showAdvancedSettings = false
                else -> onDismiss()
            }
        }

        val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
        val isFullHeightSubPanel = showRecentlyDeletedPanel || showKeywordsPanel || showAnalyticsPanel || showGuidePanel
        val maxCardHeight = if (isFullHeightSubPanel) {
            maxHeight.coerceAtMost(screenHeightDp * 0.94f).coerceAtLeast(180.dp)
        } else {
            maxHeight.coerceAtMost(screenHeightDp * 0.88f).coerceAtLeast(180.dp)
        }
        val analyticsBodyHeight = (maxCardHeight - 52.dp).coerceAtLeast(180.dp)
        val keywordsBodyHeight = (maxCardHeight - 54.dp).coerceAtLeast(180.dp)
        val mainScrollState = rememberScrollState()
        val advancedScrollState = rememberScrollState()
        val maintenanceScrollState = rememberScrollState()
        val keywordsLazyListState = rememberLazyListState()

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .heightIn(max = maxCardHeight)
                .animateModalSurfaceEntrance(onDragDismiss = {
                    overlayFocusManager.clearFocus(force = true)
                    overlayKeyboardController?.hide()
                    onDismiss()
                })
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxCardHeight)
            ) {
                    // Pinned Compact Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (showRecentlyDeletedPanel) {
                                IconButton(
                                    onClick = {
                                        showRecentlyDeletedPanel = false
                                        showAdvancedSettings = true
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("recently_deleted_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Advanced Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else if (showItemMaintenancePanel) {
                                IconButton(
                                    onClick = {
                                        showItemMaintenancePanel = false
                                        showAdvancedSettings = true
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("item_maintenance_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Advanced Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else if (showAnalyticsPanel) {
                                IconButton(
                                    onClick = {
                                        showAnalyticsPanel = false
                                        showAdvancedSettings = true
                                        onCloseAnalytics()
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("analytics_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Advanced Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else if (showKeywordsPanel) {
                                IconButton(
                                    onClick = {
                                        showKeywordsPanel = false
                                        showAdvancedSettings = true
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("keywords_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Advanced Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else if (showGuidePanel) {
                                IconButton(
                                    onClick = {
                                        showGuidePanel = false
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("guide_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else if (showAdvancedSettings) {
                                IconButton(
                                    onClick = { showAdvancedSettings = false },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("advanced_settings_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    showRecentlyDeletedPanel -> "Recently Deleted"
                                    showItemMaintenancePanel -> "Item Maintenance"
                                    showAnalyticsPanel -> "Statistics"
                                    showKeywordsPanel -> "Keywords"
                                    showGuidePanel -> if (isGuideArabic) "الدليل" else "Guide"
                                    showAdvancedSettings -> "Advanced Settings"
                                    else -> "Settings"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (showGuidePanel) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.testTag("guide_language_switch")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (!isGuideArabic) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onSetGuideArabic(false) }
                                                .testTag("guide_lang_en")
                                        ) {
                                            Text(
                                                text = "EN",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (!isGuideArabic) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isGuideArabic) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onSetGuideArabic(true) }
                                                .testTag("guide_lang_ar")
                                        ) {
                                            Text(
                                                text = "عربي",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isGuideArabic) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("close_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    val settingsPageDepth = when {
                        showGuidePanel -> 6
                        showRecentlyDeletedPanel -> 5
                        showItemMaintenancePanel -> 4
                        showAnalyticsPanel -> 3
                        showKeywordsPanel -> 2
                        showAdvancedSettings -> 1
                        else -> 0
                    }

                    AnimatedContent(
                        targetState = settingsPageDepth,
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        transitionSpec = {
                            val isForward = targetState > initialState
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> if (isForward) fullWidth / 4 else -fullWidth / 4 }
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                            )).togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                    targetOffsetX = { fullWidth -> if (isForward) -fullWidth / 4 else fullWidth / 4 }
                                ) + fadeOut(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                )
                            ).using(
                                SizeTransform(
                                    clip = true,
                                    sizeAnimationSpec = { _, _ ->
                                        tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                    }
                                )
                            )
                        },
                        label = "settings_subscreen_shared_axis"
                    ) { pageDepth ->
                    if (pageDepth == 0) {
                        // Main Settings Scrollable Body: 3 grouped elevated surface card sections with subtle headers
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(mainScrollState)
                                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Section a) Appearance: Theme Color dropdown, Light/Dark Mode toggle
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Appearance",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    tonalElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // 1. Theme Color
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { themeDropdownExpanded = !themeDropdownExpanded }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_theme_expand_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Palette,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Theme Color",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Surface(
                                                onClick = { themeDropdownExpanded = !themeDropdownExpanded },
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier.testTag("theme_selector_toggle_button")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    modifier = Modifier.padding(start = 8.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isLightMode) currentPreset.lightPrimary else currentPreset.primary)
                                                    )
                                                    Text(
                                                        text = currentPreset.label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        maxLines = 1
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Default.ArrowDropDown,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }

                                        AnimatedVisibility(visible = themeDropdownExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                AppThemePreset.entries.forEach { preset ->
                                                    val selected = preset == currentPreset
                                                    val swatchColor = if (isLightMode) preset.lightPrimary else preset.primary
                                                    val swatchContainer = if (isLightMode) preset.lightPrimaryContainer else preset.primaryContainer
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                if (selected) swatchContainer
                                                                else Color.Transparent
                                                            )
                                                            .clickable {
                                                                onSelectPreset(preset)
                                                                themeDropdownExpanded = false
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                                            .testTag("theme_option_${preset.id}"),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(18.dp)
                                                                    .clip(CircleShape)
                                                                    .background(swatchContainer)
                                                                    .border(
                                                                        width = 1.dp,
                                                                        color = swatchColor,
                                                                        shape = CircleShape
                                                                    ),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(10.dp)
                                                                        .clip(CircleShape)
                                                                        .background(swatchColor)
                                                                )
                                                            }
                                                            Text(
                                                                text = preset.label,
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                                color = if (selected) swatchColor else MaterialTheme.colorScheme.onSurface
                                                            )
                                                        }
                                                        if (selected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Selected",
                                                                tint = swatchColor,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // 2. Light Mode
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onSetLightMode(!isLightMode) }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_light_mode_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = if (isLightMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Light Mode",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    border = BorderStroke(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant
                                                    )
                                                ) {
                                                    Text(
                                                        text = if (isLightMode) "Light" else "Dark",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier.height(28.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Switch(
                                                        checked = isLightMode,
                                                        onCheckedChange = onSetLightMode,
                                                        colors = highContrastSwitchColors(),
                                                        modifier = Modifier
                                                            .scale(0.80f)
                                                            .testTag("settings_light_mode_toggle")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Section b) Catalog Settings: Price toggle, Item Notes toggle
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Catalog Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    tonalElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Price Toggle + Compact Currency Dropdown
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onSetPriceEnabled(!priceEnabled) }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_price_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Sell,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Price",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (priceEnabled) {
                                                    Surface(
                                                        onClick = { currencyDropdownExpanded = !currencyDropdownExpanded },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        border = BorderStroke(
                                                            width = 1.dp,
                                                            color = MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        modifier = Modifier.testTag("currency_dropdown_button")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            modifier = Modifier.padding(start = 8.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
                                                        ) {
                                                            Text(
                                                                text = selectedCurrency,
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                                            )
                                                            Icon(
                                                                imageVector = Icons.Default.ArrowDropDown,
                                                                contentDescription = "Select Currency",
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(15.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                Box(
                                                    modifier = Modifier.height(28.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Switch(
                                                        checked = priceEnabled,
                                                        onCheckedChange = onSetPriceEnabled,
                                                        colors = highContrastSwitchColors(),
                                                        modifier = Modifier
                                                            .scale(0.80f)
                                                            .testTag("settings_price_toggle")
                                                    )
                                                }
                                            }
                                        }

                                        AnimatedVisibility(visible = priceEnabled && currencyDropdownExpanded) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .border(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant,
                                                        shape = RoundedCornerShape(10.dp)
                                                    )
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                currencyOptions.forEach { curr ->
                                                    val isSelected = curr.equals(selectedCurrency, ignoreCase = true)
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
                                                                else Color.Transparent
                                                            )
                                                            .clickable {
                                                                onSetSelectedCurrency(curr)
                                                                currencyDropdownExpanded = false
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                                            .testTag("currency_option_$curr"),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = curr,
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = "Selected",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Item Notes Toggle
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onSetNotesEnabled(!notesEnabled) }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_notes_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Item Notes",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier.height(28.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Switch(
                                                    checked = notesEnabled,
                                                    onCheckedChange = onSetNotesEnabled,
                                                    colors = highContrastSwitchColors(),
                                                    modifier = Modifier
                                                        .scale(0.80f)
                                                        .testTag("settings_notes_toggle")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Section c) Device & Hardware: Register Name, Mesh Status, Vibrations, Sound Effects
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Device & Hardware",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    tonalElevation = 2.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        // Register Name
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onRequestRenameDevice() }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_device_name_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Devices,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Register Name",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    border = BorderStroke(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant
                                                    )
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = customDeviceName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.widthIn(max = 120.dp)
                                                        )
                                                        Icon(
                                                            imageVector = Icons.Default.Edit,
                                                            contentDescription = "Rename",
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Mesh Room / Store Setup Row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onOpenMeshRoomSetup() }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_mesh_room_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.QrCode,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Mesh Room / Store",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (roomConfig.isConfigured) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant
                                                )
                                            ) {
                                                Text(
                                                    text = when (roomConfig.mode) {
                                                        MeshRoomMode.NONE -> "Not Set Up"
                                                        MeshRoomMode.PEER_GROUP -> "Peer Room"
                                                        MeshRoomMode.MANAGED_STORE_ADMIN -> "Store Admin"
                                                        MeshRoomMode.MANAGED_STORE_CASHIER -> "Store Register"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (roomConfig.isConfigured) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Mesh Status Toggle
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onSetMeshEnabled(!isMeshEnabled) }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_mesh_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Hub,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Mesh Status",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    border = BorderStroke(
                                                        width = 1.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant
                                                    )
                                                ) {
                                                    Text(
                                                        text = if (isMeshEnabled) "Online ($connectedPeersCount)" else "Offline",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier.height(28.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Switch(
                                                        checked = isMeshEnabled,
                                                        onCheckedChange = onSetMeshEnabled,
                                                        colors = highContrastSwitchColors(),
                                                        modifier = Modifier
                                                            .scale(0.80f)
                                                            .testTag("settings_mesh_toggle")
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Vibrations Toggle
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onSetVibrationEnabled(!vibrationEnabled) }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_vibrations_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Vibration,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Vibrations",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier.height(28.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Switch(
                                                    checked = vibrationEnabled,
                                                    onCheckedChange = onSetVibrationEnabled,
                                                    colors = highContrastSwitchColors(),
                                                    modifier = Modifier
                                                        .scale(0.80f)
                                                        .testTag("settings_vibrations_toggle")
                                                )
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Sound Effects Toggle
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(settingCardHeight)
                                                .clickable { onSetSoundEffectsEnabled(!soundEffectsEnabled) }
                                                .padding(horizontal = 12.dp)
                                                .testTag("settings_sound_effects_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "Sound Effects",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier.height(28.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Switch(
                                                    checked = soundEffectsEnabled,
                                                    onCheckedChange = onSetSoundEffectsEnabled,
                                                    colors = highContrastSwitchColors(),
                                                    modifier = Modifier
                                                        .scale(0.80f)
                                                        .testTag("settings_sound_effects_toggle")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Guide Navigation Card (above Advanced Settings)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(settingCardHeight)
                                        .clickable {
                                            showGuidePanel = true
                                        }
                                        .padding(horizontal = 12.dp)
                                        .testTag("settings_guide_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Guide",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open Guide",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Advanced Settings Navigation Card
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(settingCardHeight)
                                        .clickable { showAdvancedSettings = true }
                                        .padding(horizontal = 12.dp)
                                        .testTag("settings_advanced_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Advanced Settings",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open Advanced Settings",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // App Updates Card (GitHub Releases: Mohaimen00/CashierPos)
                            val hasUnseenUpdateNotes = appUpdateState.hasUnseenNotes
                            val unseenDotBlue = Color(0xFF3B82F6)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    1.dp,
                                    if (hasUnseenUpdateNotes) unseenDotBlue.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(settingCardHeight)
                                            .clickable {
                                                onCheckForUpdates()
                                            }
                                            .padding(horizontal = 12.dp)
                                            .testTag("settings_check_updates_row"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Sync,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Check for Updates",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (hasUnseenUpdateNotes) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(unseenDotBlue)
                                                        .testTag("settings_updates_unseen_dot")
                                                )
                                            }
                                        }
                                        val isUpdateReady = appUpdateState.phase == com.example.util.AppUpdatePhase.AVAILABLE ||
                                            appUpdateState.phase == com.example.util.AppUpdatePhase.READY_TO_INSTALL ||
                                            appUpdateState.phase == com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION
                                        val badgeLabel = when (appUpdateState.phase) {
                                            com.example.util.AppUpdatePhase.CHECKING -> "Checking…"
                                            com.example.util.AppUpdatePhase.UP_TO_DATE ->
                                                if (hasUnseenUpdateNotes) "What's New" else "Up to date"
                                            com.example.util.AppUpdatePhase.AVAILABLE,
                                            com.example.util.AppUpdatePhase.READY_TO_INSTALL,
                                            com.example.util.AppUpdatePhase.NEEDS_INSTALL_PERMISSION ->
                                                "Update ${appUpdateState.release?.tagName.orEmpty()}"
                                            com.example.util.AppUpdatePhase.DOWNLOADING -> "Downloading…"
                                            com.example.util.AppUpdatePhase.ERROR -> "Retry"
                                            else -> if (hasUnseenUpdateNotes) "What's New" else "v${com.example.BuildConfig.VERSION_NAME}"
                                        }
                                        val isChecking = appUpdateState.phase == com.example.util.AppUpdatePhase.CHECKING
                                        val isDownloading = appUpdateState.phase == com.example.util.AppUpdatePhase.DOWNLOADING
                                        val isError = appUpdateState.phase == com.example.util.AppUpdatePhase.ERROR
                                        Surface(
                                            onClick = {
                                                if (isUpdateReady || hasUnseenUpdateNotes) {
                                                    onCheckForUpdates()
                                                } else {
                                                    onQuickCheckForUpdates()
                                                }
                                            },
                                            enabled = !isChecking && !isDownloading,
                                            shape = RoundedCornerShape(6.dp),
                                            color = when {
                                                isUpdateReady -> MaterialTheme.colorScheme.primaryContainer
                                                hasUnseenUpdateNotes -> unseenDotBlue.copy(alpha = 0.14f)
                                                isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                when {
                                                    isUpdateReady -> MaterialTheme.colorScheme.primary
                                                    hasUnseenUpdateNotes -> unseenDotBlue.copy(alpha = 0.55f)
                                                    isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                                    else -> MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            modifier = Modifier.testTag("settings_updates_status_badge")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                if (isChecking) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(11.dp),
                                                        strokeWidth = 1.5.dp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = badgeLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = when {
                                                        isUpdateReady -> MaterialTheme.colorScheme.onPrimaryContainer
                                                        hasUnseenUpdateNotes -> unseenDotBlue
                                                        isError -> MaterialTheme.colorScheme.onErrorContainer
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Anchored Export, Import & Sync Section at the bottom
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                tonalElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onExportBackup,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("settings_export_backup_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FileUpload,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Export", maxLines = 1, style = MaterialTheme.typography.labelLarge)
                                        }

                                        OutlinedButton(
                                            onClick = onImportBackup,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(40.dp)
                                                .testTag("settings_import_backup_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.FileDownload,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text("Import", maxLines = 1, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }

                                    Button(
                                        onClick = onBeamUnifiedSync,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .testTag("settings_beam_sync_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Hub,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Sync",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            // Discreet Secret About Section at bottom (7 taps within 3s opens Experimental Features)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        val now = System.currentTimeMillis()
                                        val (burstStart, nextCount) = if (firstTapTimeMs == 0L || now - firstTapTimeMs > 3000L) {
                                            now to 1
                                        } else {
                                            firstTapTimeMs to (secretTapCount + 1)
                                        }
                                        firstTapTimeMs = burstStart
                                        if (nextCount >= 7) {
                                            secretTapCount = 0
                                            firstTapTimeMs = 0L
                                            onOpenExperimentalFeatures()
                                        } else {
                                            secretTapCount = nextCount
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("settings_about_button"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "About",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "developed by Mohaimen0",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (pageDepth == 1) {
                        // Advanced Settings Panel (Uniform Single-Line Cards)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(advancedScrollState)
                                .navigationBarsPadding()
                                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 48.dp)
                                .testTag("advanced_settings_panel"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // 0. Advanced Analytics & Statistics (Full-Screen Command Center)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable {
                                        showAnalyticsPanel = true
                                    }
                                    .padding(horizontal = 10.dp)
                                    .testTag("settings_open_analytics_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BarChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Scan Analytics & Statistics",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open Analytics",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // 1. Search Typo Character Count (Uniform Single-Line Card)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = if (typoDropdownExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable { typoDropdownExpanded = !typoDropdownExpanded }
                                    .padding(horizontal = 10.dp)
                                    .testTag("settings_typo_count_expand_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Spellcheck,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Search Typo Character Count",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    onClick = { typoDropdownExpanded = !typoDropdownExpanded },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.testTag("settings_typo_count_badge")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(start = 8.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        Text(
                                            text = "$typoMaxChars",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = typoDropdownExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(vertical = 4.dp)
                                ) {
                                    (0..4).forEach { count ->
                                        val isSelected = typoMaxChars == count
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    onSetTypoMaxChars(count)
                                                    typoDropdownExpanded = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                                .testTag("typo_char_count_option_$count"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (count == 0) "0 (Exact match)" else "$count char(s)",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Keywords Equivalence Groups Row (Uniform Single-Line Card)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable { showKeywordsPanel = true }
                                    .padding(horizontal = 10.dp)
                                    .testTag("advanced_keywords_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Sell,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Keywords",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Text(
                                            text = "${keywordGroups.size} group(s)",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open Keywords",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // 2b. Show Category Search Shortcuts Toggle (Default OFF)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable {
                                        ScanSoundPlayer.playSoftClick()
                                        onSetShowCategorySearchShortcuts(!showCategorySearchShortcuts)
                                    }
                                    .padding(horizontal = 10.dp)
                                    .testTag("settings_category_shortcuts_toggle_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Show Category Search Shortcuts",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier.height(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Switch(
                                        checked = showCategorySearchShortcuts,
                                        onCheckedChange = {
                                            ScanSoundPlayer.playSoftClick()
                                            onSetShowCategorySearchShortcuts(it)
                                        },
                                        colors = highContrastSwitchColors(),
                                        modifier = Modifier
                                            .scale(0.80f)
                                            .testTag("settings_category_shortcuts_switch")
                                    )
                                }
                            }

                            // 3. Offline Beam Auto-Turn Off Timer (Uniform Single-Line Card)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = if (meshTimeoutDropdownExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable { meshTimeoutDropdownExpanded = !meshTimeoutDropdownExpanded }
                                    .padding(horizontal = 10.dp)
                                    .testTag("settings_mesh_timeout_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Hub,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Beam Auto-Turn Off",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    onClick = { meshTimeoutDropdownExpanded = !meshTimeoutDropdownExpanded },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.testTag("settings_mesh_timeout_dropdown_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(start = 8.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        Text(
                                            text = if (meshAutoOffMinutes == 0) "Never" else "${meshAutoOffMinutes}m",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = meshTimeoutDropdownExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(vertical = 4.dp)
                                ) {
                                    timeoutOptions.forEach { minutes ->
                                        val isSelected = meshAutoOffMinutes == minutes
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                    else Color.Transparent
                                                )
                                                .clickable {
                                                    onSetMeshAutoOffMinutes(minutes)
                                                    meshTimeoutDropdownExpanded = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp)
                                                .testTag("settings_mesh_timeout_${minutes}m"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (minutes == 0) "Never (Stay On)" else "$minutes min",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. Smart Photo Loading (Uniform Single-Line Card, No Background Tint When ON)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable { onSetSmartPhotoLoadingEnabled(!smartPhotoLoadingEnabled) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("settings_smart_photo_loading_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Smart Photo Loading",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier.height(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Switch(
                                        checked = smartPhotoLoadingEnabled,
                                        onCheckedChange = onSetSmartPhotoLoadingEnabled,
                                        colors = highContrastSwitchColors(),
                                        modifier = Modifier
                                            .scale(0.80f)
                                            .testTag("settings_smart_photo_loading_toggle")
                                    )
                                }
                            }

                            // 5. Scan Count Schedule (Configurable Time Window with On/Off Switch & TimePicker Chips)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .testTag("settings_scan_schedule_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(settingCardHeight)
                                        .clickable { onSetScanScheduleEnabled(!scanScheduleEnabled) }
                                        .padding(horizontal = 10.dp)
                                        .testTag("settings_scan_schedule_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Scan Count Schedule",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier.height(28.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Switch(
                                            checked = scanScheduleEnabled,
                                            onCheckedChange = onSetScanScheduleEnabled,
                                            colors = highContrastSwitchColors(),
                                            modifier = Modifier
                                                .scale(0.80f)
                                                .testTag("settings_scan_schedule_toggle")
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = scanScheduleEnabled,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp, top = 2.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Active Shift Window",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .padding(end = 6.dp)
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    onClick = { editingScheduleTimeTarget = "START" },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                                    ),
                                                    modifier = Modifier.testTag("settings_scan_schedule_start_chip")
                                                ) {
                                                    Text(
                                                        text = formatScheduleTime12h(scanScheduleStartMinutes),
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "–",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Surface(
                                                    onClick = { editingScheduleTimeTarget = "END" },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                                    ),
                                                    modifier = Modifier.testTag("settings_scan_schedule_end_chip")
                                                ) {
                                                    Text(
                                                        text = formatScheduleTime12h(scanScheduleEndMinutes),
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 6. Recently Deleted (24-Hour Local Recycle Bin)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable {
                                        onOpenRecentlyDeleted()
                                        showRecentlyDeletedPanel = true
                                    }
                                    .padding(horizontal = 10.dp)
                                    .testTag("settings_open_recently_deleted_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Recently Deleted",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Text(
                                            text = "${recentlyDeletedItems.size} item(s)",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Open Recently Deleted",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // 6b. Auto-Check Updates (GitHub Releases)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(settingCardHeight)
                                    .clip(settingCardShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = settingCardShape
                                    )
                                    .clickable { onSetAutoCheckUpdates(!autoCheckUpdates) }
                                    .padding(horizontal = 10.dp)
                                    .testTag("settings_auto_check_updates_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Auto-Check Updates",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier.height(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Switch(
                                        checked = autoCheckUpdates,
                                        onCheckedChange = onSetAutoCheckUpdates,
                                        colors = highContrastSwitchColors(),
                                        modifier = Modifier
                                            .scale(0.80f)
                                            .testTag("settings_auto_check_updates_toggle")
                                    )
                                }
                            }

                            // 7. Item Maintenance Navigation Row (Uniform Single-Line Card)
                            if (isAdminMode) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(settingCardHeight)
                                        .clip(settingCardShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline,
                                            shape = settingCardShape
                                        )
                                        .clickable {
                                            showAdvancedSettings = false
                                            showItemMaintenancePanel = true
                                        }
                                        .padding(horizontal = 10.dp)
                                        .testTag("settings_open_item_maintenance_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Build,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Item Maintenance",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (maintenanceCommands.isNotEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                                )
                                            ) {
                                                Text(
                                                    text = "${maintenanceCommands.size} call(s)",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Open Item Maintenance",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (pageDepth == 2) {
                        KeywordsManagementSubPanel(
                            keywordGroups = keywordGroups,
                            keywordsLazyListState = keywordsLazyListState,
                            maxBodyHeight = keywordsBodyHeight,
                            onCreateKeywordGroup = onCreateKeywordGroup,
                            onUpdateKeywordGroup = onUpdateKeywordGroup,
                            onDeleteKeywordGroup = onDeleteKeywordGroup,
                            onDeleteKeywordGroups = onDeleteKeywordGroups
                        )
                    } else if (pageDepth == 3) {
                        AnalyticsDashboardContent(
                            topItems = analyticsTopItems,
                            weeklyChart = analyticsWeeklyChart,
                            weekRangeLabel = analyticsWeekRangeLabel,
                            currentWeekOffset = analyticsCurrentWeekOffset,
                            selectedDate = selectedAnalyticsDate,
                            dailySummary = analyticsDailySummary,
                            connectedPeersCount = connectedPeersCount,
                            onNavigateWeek = onNavigateWeek,
                            onSelectDate = onSelectAnalyticsDate,
                            onTriggerPeerSync = onTriggerPeerSync,
                            onFetchTopItemsForRange = onFetchTopItemsForRange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(analyticsBodyHeight)
                                .graphicsLayer()
                        )
                    } else if (pageDepth == 4) {
                        // Dedicated Item Maintenance Panel (Full-Screen Scrollable View)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(maintenanceScrollState)
                                .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp)
                                .testTag("item_maintenance_panel"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminItemMaintenanceSection(
                                maintenanceCommands = maintenanceCommands,
                                allItems = allItems,
                                categories = categories,
                                knownMeshPeers = knownMeshPeers,
                                initialTargetBarcode = initialMaintenanceBarcode,
                                onIssueDeleteCommand = onIssueDeleteCommand,
                                onIssueOverwriteCommand = onIssueOverwriteCommand,
                                onCancelMaintenanceCommand = onCancelMaintenanceCommand
                            )
                        }
                    } else if (pageDepth == 5) {
                        RecentlyDeletedSubPanel(
                            recentlyDeletedItems = recentlyDeletedItems,
                            selectedCurrency = selectedCurrency,
                            maxBodyHeight = keywordsBodyHeight,
                            onRestoreItem = onRestoreRecentlyDeletedItem,
                            onPermanentlyDeleteItem = onPermanentlyDeleteRecentlyDeletedItem,
                            onRestoreItems = onRestoreRecentlyDeletedItems,
                            onPermanentlyDeleteItems = onPermanentlyDeleteRecentlyDeletedItems
                        )
                    } else if (pageDepth == 6) {
                        AppGuideContent(
                            isAdminMode = isAdminMode,
                            isArabic = isGuideArabic,
                            modifier = Modifier.height(keywordsBodyHeight)
                        )
                    }
                }
            }
        }
    }

    val activeScheduleTarget = editingScheduleTimeTarget
    if (activeScheduleTarget != null) {
        val isStart = activeScheduleTarget == "START"
        val initialMinutes = if (isStart) scanScheduleStartMinutes else scanScheduleEndMinutes
        val normalizedInit = ((initialMinutes % 1440) + 1440) % 1440
        val timePickerState = rememberTimePickerState(
            initialHour = normalizedInit / 60,
            initialMinute = normalizedInit % 60,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { editingScheduleTimeTarget = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth(0.92f),
            title = {
                Text(
                    text = if (isStart) "Select Shift Start Time" else "Select Shift End Time",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(
                            if (isStart) "scan_schedule_start_time_dialog"
                            else "scan_schedule_end_time_dialog"
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val currentDensity = LocalDensity.current
                    val singleLineTimePickerTypography = MaterialTheme.typography.copy(
                        displayLarge = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 38.sp,
                            lineHeight = 42.sp
                        ),
                        displayMedium = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 34.sp,
                            lineHeight = 38.sp
                        )
                    )
                    CompositionLocalProvider(
                        LocalDensity provides Density(currentDensity.density, fontScale = 1f)
                    ) {
                        MaterialTheme(typography = singleLineTimePickerTypography) {
                            TimePicker(state = timePickerState)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedMinutes = timePickerState.hour * 60 + timePickerState.minute
                        if (isStart) {
                            onSetScanScheduleStartMinutes(updatedMinutes)
                        } else {
                            onSetScanScheduleEndMinutes(updatedMinutes)
                        }
                        editingScheduleTimeTarget = null
                    },
                    modifier = Modifier.testTag("scan_schedule_time_confirm_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingScheduleTimeTarget = null },
                    modifier = Modifier.testTag("scan_schedule_time_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentlyDeletedSubPanel(
    recentlyDeletedItems: List<RecentlyDeletedItem>,
    selectedCurrency: String,
    maxBodyHeight: androidx.compose.ui.unit.Dp,
    onRestoreItem: (RecentlyDeletedItem) -> Unit,
    onPermanentlyDeleteItem: (RecentlyDeletedItem) -> Unit,
    onRestoreItems: (Set<String>) -> Unit = {},
    onPermanentlyDeleteItems: (Set<String>) -> Unit = {}
) {
    val nowMs = System.currentTimeMillis()
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedEntryIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingDeleteConfirmIds by remember { mutableStateOf<Set<String>?>(null) }

    LaunchedEffect(recentlyDeletedItems) {
        val validIds = recentlyDeletedItems.map { it.entryId }.toSet()
        val pruned = selectedEntryIds.intersect(validIds)
        if (pruned != selectedEntryIds) {
            selectedEntryIds = pruned
        }
        if (recentlyDeletedItems.isEmpty()) {
            isSelectionMode = false
            selectedEntryIds = emptySet()
            pendingDeleteConfirmIds = null
        }
    }

    val allSelected = recentlyDeletedItems.isNotEmpty() && selectedEntryIds.size == recentlyDeletedItems.size

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(maxBodyHeight)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("recently_deleted_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (recentlyDeletedItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recently_deleted_empty_state")
                ) {
                    Text(
                        text = "No recently deleted items.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            // Compact Bulk Action Bar (Normal mode: Select / Restore All / Delete All; Selection mode: Cancel / All / Restore (n) / Delete (n))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isSelectionMode) {
                    OutlinedButton(
                        onClick = {
                            ScanSoundPlayer.triggerSelectionHaptic()
                            isSelectionMode = true
                            selectedEntryIds = emptySet()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("recently_deleted_select_mode_button")
                    ) {
                        Text(
                            text = "Select",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onRestoreItems(recentlyDeletedItems.map { it.entryId }.toSet())
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .testTag("recently_deleted_restore_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Restore All",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            pendingDeleteConfirmIds = recentlyDeletedItems.map { it.entryId }.toSet()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .testTag("recently_deleted_delete_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Delete All",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    TextButton(
                        onClick = {
                            ScanSoundPlayer.triggerSelectionHaptic()
                            isSelectionMode = false
                            selectedEntryIds = emptySet()
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                    TextButton(
                        onClick = {
                            ScanSoundPlayer.triggerSelectionHaptic()
                            selectedEntryIds = if (allSelected) {
                                emptySet()
                            } else {
                                recentlyDeletedItems.map { it.entryId }.toSet()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("recently_deleted_select_all_button")
                    ) {
                        Text(
                            text = if (allSelected) "None" else "All",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val ids = selectedEntryIds
                            if (ids.isNotEmpty()) {
                                onRestoreItems(ids)
                                isSelectionMode = false
                                selectedEntryIds = emptySet()
                            }
                        },
                        enabled = selectedEntryIds.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .testTag("recently_deleted_restore_selected_button")
                    ) {
                        Text(
                            text = "Restore (${selectedEntryIds.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = {
                            if (selectedEntryIds.isNotEmpty()) {
                                pendingDeleteConfirmIds = selectedEntryIds
                            }
                        },
                        enabled = selectedEntryIds.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .testTag("recently_deleted_delete_selected_button")
                    ) {
                        Text(
                            text = "Delete (${selectedEntryIds.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("recently_deleted_list"),
                contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = recentlyDeletedItems,
                    key = { it.entryId },
                    contentType = { "recently_deleted_item" }
                ) { item ->
                    val remainingMs = item.remainingTimeBeforePurgeMs(nowMs)
                    val remainingHours = (remainingMs / (60L * 60L * 1000L)).toInt()
                    val remainingMinutes = ((remainingMs / (60L * 1000L)) % 60L).toInt().coerceAtLeast(1)
                    val countdownLabel = when {
                        remainingHours >= 2 -> "${remainingHours}h left"
                        remainingHours == 1 -> "1h left"
                        else -> "${remainingMinutes}m left"
                    }
                    val isSelected = item.entryId in selectedEntryIds

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .combinedClickable(
                                onClick = {
                                    if (isSelectionMode) {
                                        ScanSoundPlayer.triggerSelectionHaptic()
                                        val next = if (isSelected) {
                                            selectedEntryIds - item.entryId
                                        } else {
                                            selectedEntryIds + item.entryId
                                        }
                                        selectedEntryIds = next
                                        if (next.isEmpty()) isSelectionMode = false
                                    }
                                },
                                onLongClick = {
                                    ScanSoundPlayer.triggerSelectionHaptic()
                                    if (!isSelectionMode) {
                                        isSelectionMode = true
                                        selectedEntryIds = setOf(item.entryId)
                                    } else {
                                        val next = if (isSelected) {
                                            selectedEntryIds - item.entryId
                                        } else {
                                            selectedEntryIds + item.entryId
                                        }
                                        selectedEntryIds = next
                                        if (next.isEmpty()) isSelectionMode = false
                                    }
                                }
                            )
                            .testTag("recently_deleted_item_card_${item.barcode}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSelectionMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            ScanSoundPlayer.triggerSelectionHaptic()
                                            val next = if (checked) {
                                                selectedEntryIds + item.entryId
                                            } else {
                                                selectedEntryIds - item.entryId
                                            }
                                            selectedEntryIds = next
                                            if (next.isEmpty()) isSelectionMode = false
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .padding(end = 4.dp)
                                            .testTag("recently_deleted_checkbox_${item.barcode}")
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.name.ifBlank { item.barcode },
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDirection = TextDirection.ContentOrRtl
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(item.barcode)
                                            if (item.category.isNotBlank()) {
                                                append(" • ")
                                                append(item.category)
                                            }
                                            if (item.price.isNotBlank()) {
                                                append(" • ")
                                                append(item.price)
                                                append(" ")
                                                append(selectedCurrency)
                                            }
                                        },
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                    )
                                ) {
                                    Text(
                                        text = countdownLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (!isSelectionMode) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onRestoreItem(item) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("restore_deleted_item_${item.barcode}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Restore",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Button(
                                        onClick = { onPermanentlyDeleteItem(item) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("permanent_delete_item_${item.barcode}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Delete",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmIds = pendingDeleteConfirmIds
    if (confirmIds != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteConfirmIds = null },
            title = { Text("Delete Permanently?") },
            text = {
                Text("Permanently delete ${confirmIds.size} item(s)? This cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPermanentlyDeleteItems(confirmIds)
                        pendingDeleteConfirmIds = null
                        isSelectionMode = false
                        selectedEntryIds = emptySet()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete (${confirmIds.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteConfirmIds = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Immutable
private data class KeywordGroupDisplayEntry(
    val id: String,
    val words: List<String>,
    val normalizedWords: List<String>
)

private sealed interface KeywordEditorTarget {
    data class Create(val initialWords: List<String> = emptyList()) : KeywordEditorTarget
    data class Edit(val group: KeywordGroup) : KeywordEditorTarget
}

private fun splitKeywordDraftInput(raw: String): List<String> {
    return raw.split(',', '،', ';', '؛', '\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun KeywordsManagementSubPanel(
    keywordGroups: List<KeywordGroup>,
    keywordsLazyListState: androidx.compose.foundation.lazy.LazyListState,
    maxBodyHeight: androidx.compose.ui.unit.Dp,
    onCreateKeywordGroup: (List<String>) -> Unit,
    onUpdateKeywordGroup: (String, List<String>) -> Unit,
    onDeleteKeywordGroup: (String) -> Unit,
    onDeleteKeywordGroups: (Set<String>) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var searchQuery by remember { mutableStateOf("") }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedGroupIds by remember { mutableStateOf(emptySet<String>()) }
    var pendingDeleteIds by remember { mutableStateOf<Set<String>?>(null) }
    var editorTarget by remember { mutableStateOf<KeywordEditorTarget?>(null) }

    BackHandler(enabled = isSelectionMode && editorTarget == null) {
        isSelectionMode = false
        selectedGroupIds = emptySet()
    }

    LaunchedEffect(keywordGroups) {
        val validIds = keywordGroups.mapTo(HashSet(keywordGroups.size)) { it.id }
        val pruned = selectedGroupIds.intersect(validIds)
        if (pruned != selectedGroupIds) {
            selectedGroupIds = pruned
        }
        if (keywordGroups.isEmpty() || (isSelectionMode && pruned.isEmpty())) {
            isSelectionMode = false
            selectedGroupIds = emptySet()
        }
    }

    val displayEntries = remember(keywordGroups) {
        keywordGroups.map { group ->
            KeywordGroupDisplayEntry(
                id = group.id,
                words = group.words,
                normalizedWords = group.words.map { FuzzySearchEngine.normalizeText(it) }
            )
        }
    }

    val groupById = remember(keywordGroups) {
        keywordGroups.associateBy { it.id }
    }

    val normalizedQuery = remember(searchQuery) {
        FuzzySearchEngine.normalizeText(searchQuery)
    }

    val filteredEntries = remember(displayEntries, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            displayEntries
        } else {
            displayEntries.filter { entry ->
                entry.normalizedWords.any { it.contains(normalizedQuery) }
            }
        }
    }

    val allVisibleSelected = remember(filteredEntries, selectedGroupIds) {
        filteredEntries.isNotEmpty() && filteredEntries.all { it.id in selectedGroupIds }
    }

    val onCardClick: (String) -> Unit = remember {
        { groupId ->
            if (isSelectionMode) {
                ScanSoundPlayer.triggerSelectionHaptic()
                val next = if (groupId in selectedGroupIds) {
                    selectedGroupIds - groupId
                } else {
                    selectedGroupIds + groupId
                }
                selectedGroupIds = next
                if (next.isEmpty()) {
                    isSelectionMode = false
                }
            }
        }
    }

    val onCardLongClick: (String) -> Unit = remember {
        { groupId ->
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            ScanSoundPlayer.triggerSelectionHaptic()
            if (!isSelectionMode) {
                isSelectionMode = true
                selectedGroupIds = setOf(groupId)
            } else {
                val next = if (groupId in selectedGroupIds) {
                    selectedGroupIds - groupId
                } else {
                    selectedGroupIds + groupId
                }
                selectedGroupIds = next
                if (next.isEmpty()) {
                    isSelectionMode = false
                }
            }
        }
    }

    val onEditClick: (String) -> Unit = remember(groupById) {
        { groupId ->
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            groupById[groupId]?.let { group ->
                editorTarget = KeywordEditorTarget.Edit(group)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(maxBodyHeight)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("keywords_sub_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sleek Top Bar: Search + New (Normal) OR Cancel / All / Delete (Selection Mode)
        if (!isSelectionMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KeywordSearchInputBox(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    onClear = { searchQuery = "" },
                    onDone = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("keywords_search_input")
                )

                Button(
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        editorTarget = KeywordEditorTarget.Create()
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("keywords_new_group_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (normalizedQuery.isNotEmpty() && filteredEntries.isNotEmpty()) {
                Text(
                    text = "Found in ${filteredEntries.size} of ${keywordGroups.size} group(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TextButton(
                    onClick = {
                        ScanSoundPlayer.triggerSelectionHaptic()
                        isSelectionMode = false
                        selectedGroupIds = emptySet()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                TextButton(
                    onClick = {
                        ScanSoundPlayer.triggerSelectionHaptic()
                        val visibleIds = filteredEntries.mapTo(LinkedHashSet()) { it.id }
                        selectedGroupIds = if (allVisibleSelected) {
                            selectedGroupIds - visibleIds
                        } else {
                            selectedGroupIds + visibleIds
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("keywords_select_all_button")
                ) {
                    Text(
                        text = if (allVisibleSelected) "None" else "All",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        if (selectedGroupIds.isNotEmpty()) {
                            pendingDeleteIds = selectedGroupIds
                        }
                    },
                    enabled = selectedGroupIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("keywords_delete_selected_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Delete (${selectedGroupIds.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (keywordGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("keywords_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "No keyword groups yet. Link equivalent words so search finds all of them.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { editorTarget = KeywordEditorTarget.Create() },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New Keyword Group",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else if (filteredEntries.isEmpty()) {
            val trimmedQuery = searchQuery.trim()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("keywords_search_empty_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "\"$trimmedQuery\" was not found in any group.",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                editorTarget = KeywordEditorTarget.Create(
                                    initialWords = splitKeywordDraftInput(trimmedQuery)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("keywords_create_from_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Create group with \"$trimmedQuery\"",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    textDirection = TextDirection.ContentOrRtl
                                ),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = keywordsLazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("keywords_groups_scroll_list"),
                contentPadding = PaddingValues(top = 2.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = filteredEntries,
                    key = { it.id },
                    contentType = { "keyword_group" }
                ) { entry ->
                    KeywordGroupListItemCard(
                        entry = entry,
                        normalizedQuery = normalizedQuery,
                        isSelectionMode = isSelectionMode,
                        isSelected = entry.id in selectedGroupIds,
                        onCardClick = onCardClick,
                        onCardLongClick = onCardLongClick,
                        onEditClick = onEditClick
                    )
                }
            }
        }
    }

    pendingDeleteIds?.let { idsToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteIds = null },
            title = {
                Text(
                    text = if (idsToDelete.size == 1) "Delete Keyword Group?" else "Delete Keyword Groups?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Permanently delete ${idsToDelete.size} selected keyword group(s)? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteKeywordGroups(idsToDelete)
                        pendingDeleteIds = null
                        isSelectionMode = false
                        selectedGroupIds = emptySet()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_keyword_groups_button")
                ) {
                    Text("Delete (${idsToDelete.size})", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteIds = null },
                    modifier = Modifier.testTag("cancel_delete_keyword_groups_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    editorTarget?.let { target ->
        KeywordGroupEditorModal(
            target = target,
            allGroups = keywordGroups,
            onSaveCreate = { words ->
                onCreateKeywordGroup(words)
                editorTarget = null
                coroutineScope.launch {
                    keywordsLazyListState.scrollToItem(0)
                }
            },
            onSaveEdit = { groupId, words ->
                onUpdateKeywordGroup(groupId, words)
                editorTarget = null
            },
            onDeleteGroup = { groupId ->
                onDeleteKeywordGroup(groupId)
                editorTarget = null
            },
            onDismiss = { editorTarget = null }
        )
    }
}

@Composable
private fun KeywordSearchInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRtlText = remember(value) { detectStrongTextDirectionIsRtl(value) ?: false }
    val targetLayoutDir = if (isRtlText) LayoutDirection.Rtl else LayoutDirection.Ltr
    val targetTextDir = if (isRtlText) TextDirection.Rtl else TextDirection.Ltr

    Row(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )

        CompositionLocalProvider(LocalLayoutDirection provides targetLayoutDir) {
            BasicTextField(
                value = value,
                onValueChange = { raw -> onValueChange(normalizeToWesternDigits(raw)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                    textDirection = targetTextDir
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onDone() }, onDone = { onDone() }),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = "Search keywords…",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Ltr
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        innerTextField()
                    }
                }
            )
        }

        if (value.isNotEmpty()) {
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("keywords_search_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun KeywordGroupListItemCard(
    entry: KeywordGroupDisplayEntry,
    normalizedQuery: String,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onCardClick: (String) -> Unit,
    onCardLongClick: (String) -> Unit,
    onEditClick: (String) -> Unit
) {
    val cardShape = RoundedCornerShape(12.dp)
    val wordShape = RoundedCornerShape(8.dp)
    val cardBackground = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val cardBorderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val defaultWordBg = MaterialTheme.colorScheme.surface
    val defaultWordBorder = MaterialTheme.colorScheme.outlineVariant
    val defaultWordText = MaterialTheme.colorScheme.onSurface
    val matchWordBg = MaterialTheme.colorScheme.primary
    val matchWordText = MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBackground)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = cardBorderColor,
                shape = cardShape
            )
            .combinedClickable(
                onClick = { onCardClick(entry.id) },
                onLongClick = { onCardLongClick(entry.id) }
            )
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
            .testTag("keyword_group_card_${entry.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isSelectionMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = null,
                modifier = Modifier
                    .size(26.dp)
                    .padding(end = 2.dp)
                    .testTag("keyword_group_checkbox_${entry.id}")
            )
        }

        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            entry.words.forEachIndexed { idx, word ->
                val isMatch = normalizedQuery.isNotEmpty() &&
                    entry.normalizedWords.getOrNull(idx)?.contains(normalizedQuery) == true
                Text(
                    text = word,
                    style = MaterialTheme.typography.labelMedium.copy(
                        textDirection = TextDirection.ContentOrRtl
                    ),
                    fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                    color = if (isMatch) matchWordText else defaultWordText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(wordShape)
                        .background(if (isMatch) matchWordBg else defaultWordBg)
                        .border(
                            width = 1.dp,
                            color = if (isMatch) matchWordBg else defaultWordBorder,
                            shape = wordShape
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        if (!isSelectionMode) {
            IconButton(
                onClick = { onEditClick(entry.id) },
                modifier = Modifier
                    .size(32.dp)
                    .testTag("edit_keyword_group_${entry.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit keyword group",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeywordGroupEditorModal(
    target: KeywordEditorTarget,
    allGroups: List<KeywordGroup>,
    onSaveCreate: (List<String>) -> Unit,
    onSaveEdit: (String, List<String>) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val existingGroup = (target as? KeywordEditorTarget.Edit)?.group
    val isEditMode = existingGroup != null

    var draftWords by remember(target) {
        mutableStateOf(
            when (target) {
                is KeywordEditorTarget.Create -> target.initialWords.distinctBy { it.lowercase() }
                is KeywordEditorTarget.Edit -> target.group.words
            }
        )
    }
    var wordInput by remember(target) { mutableStateOf("") }
    var editingWordIndex by remember(target) { mutableStateOf<Int?>(null) }
    var inlineNotice by remember(target) { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember(target) { mutableStateOf(false) }

    val otherGroupNormWords = remember(allGroups, existingGroup?.id) {
        val set = HashSet<String>()
        for (group in allGroups) {
            if (group.id == existingGroup?.id) continue
            for (word in group.words) {
                val norm = FuzzySearchEngine.normalizeText(word)
                if (norm.isNotEmpty()) set.add(norm)
            }
        }
        set
    }

    val overlappingWords = remember(draftWords, otherGroupNormWords) {
        if (otherGroupNormWords.isEmpty()) {
            emptyList()
        } else {
            draftWords.filter { word ->
                val norm = FuzzySearchEngine.normalizeText(word)
                norm.isNotEmpty() && norm in otherGroupNormWords
            }
        }
    }

    val computeEffectiveWords: () -> List<String> = {
        val result = draftWords.toMutableList()
        val editIdx = editingWordIndex
        if (editIdx != null && editIdx in result.indices) {
            val trimmed = wordInput.trim()
            if (trimmed.isNotEmpty()) {
                val isDuplicate = result.indices.any { i ->
                    i != editIdx && result[i].equals(trimmed, ignoreCase = true)
                }
                if (!isDuplicate) {
                    result[editIdx] = trimmed
                }
            }
        } else if (wordInput.isNotBlank()) {
            for (part in splitKeywordDraftInput(wordInput)) {
                if (result.none { it.equals(part, ignoreCase = true) }) {
                    result.add(part)
                }
            }
        }
        result
    }

    val canSave = remember(draftWords, wordInput, editingWordIndex) {
        computeEffectiveWords().isNotEmpty()
    }

    val submitAddOrUpdate: () -> Unit = {
        inlineNotice = null
        val editIdx = editingWordIndex
        if (editIdx != null && editIdx in draftWords.indices) {
            val trimmed = wordInput.trim()
            if (trimmed.isEmpty()) {
                inlineNotice = "Enter a word or tap × to remove it."
            } else {
                val duplicateElsewhere = draftWords.indices.any { i ->
                    i != editIdx && draftWords[i].equals(trimmed, ignoreCase = true)
                }
                if (duplicateElsewhere) {
                    inlineNotice = "\"$trimmed\" is already in this group."
                } else {
                    val updated = draftWords.toMutableList()
                    updated[editIdx] = trimmed
                    draftWords = updated
                    editingWordIndex = null
                    wordInput = ""
                }
            }
        } else {
            val parts = splitKeywordDraftInput(wordInput)
            if (parts.isNotEmpty()) {
                val updated = draftWords.toMutableList()
                var addedCount = 0
                for (part in parts) {
                    if (updated.none { it.equals(part, ignoreCase = true) }) {
                        updated.add(part)
                        addedCount++
                    }
                }
                if (addedCount == 0) {
                    inlineNotice = if (parts.size == 1) {
                        "\"${parts.first()}\" is already in this group."
                    } else {
                        "All entered words are already in this group."
                    }
                } else if (addedCount < parts.size) {
                    inlineNotice = "Skipped duplicate word(s)."
                }
                draftWords = updated
                wordInput = ""
            }
        }
    }

    InWindowModalOverlay(
        onDismiss = onDismiss,
        horizontalPadding = 16.dp,
        verticalPadding = 14.dp,
        contentAlignment = Alignment.Center
    ) {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .animateModalSurfaceEntrance(onDragDismiss = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onDismiss()
                })
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("keyword_editor_modal"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 8.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditMode) "Edit Keyword Group" else "New Keyword Group",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onDismiss()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Main Input Row (Add or Update selected word)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompactKeywordInputBox(
                        value = wordInput,
                        onValueChange = {
                            wordInput = it
                            if (inlineNotice != null) inlineNotice = null
                        },
                        placeholder = if (editingWordIndex != null) {
                            "Edit word…"
                        } else {
                            "Add words (comma separated)"
                        },
                        onDone = submitAddOrUpdate,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("keyword_editor_input")
                    )

                    if (editingWordIndex != null) {
                        Button(
                            onClick = submitAddOrUpdate,
                            enabled = wordInput.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("keyword_editor_update_word_button")
                        ) {
                            Text(
                                text = "Update",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                softWrap = false
                            )
                        }
                        IconButton(
                            onClick = {
                                editingWordIndex = null
                                wordInput = ""
                                inlineNotice = null
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel word edit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = submitAddOrUpdate,
                            enabled = wordInput.isNotBlank(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("keyword_editor_add_word_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Add",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                softWrap = false
                            )
                        }
                    }
                }

                if (inlineNotice != null) {
                    Text(
                        text = inlineNotice!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (draftWords.isNotEmpty() && editingWordIndex == null) {
                    Text(
                        text = "Tap a word to edit it in the box above.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Draft Word Mini-Cards Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp, max = 220.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    if (draftWords.isEmpty()) {
                        Text(
                            text = "Add at least one word to save this group.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(vertical = 8.dp)
                        )
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            draftWords.forEachIndexed { index, word ->
                                val isEditingThis = editingWordIndex == index
                                val chipShape = RoundedCornerShape(8.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(chipShape)
                                        .background(
                                            if (isEditingThis) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            }
                                        )
                                        .border(
                                            width = if (isEditingThis) 1.5.dp else 1.dp,
                                            color = if (isEditingThis) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            },
                                            shape = chipShape
                                        )
                                        .clickable {
                                            inlineNotice = null
                                            if (isEditingThis) {
                                                editingWordIndex = null
                                                wordInput = ""
                                            } else {
                                                editingWordIndex = index
                                                wordInput = word
                                            }
                                        }
                                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                                        .testTag("keyword_editor_chip_$index")
                                ) {
                                    Text(
                                        text = word,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            textDirection = TextDirection.ContentOrRtl
                                        ),
                                        fontWeight = if (isEditingThis) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isEditingThis) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove $word",
                                        tint = if (isEditingThis) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                inlineNotice = null
                                                val updated = draftWords.toMutableList()
                                                updated.removeAt(index)
                                                draftWords = updated
                                                val currentEdit = editingWordIndex
                                                when {
                                                    currentEdit == index -> {
                                                        editingWordIndex = null
                                                        wordInput = ""
                                                    }
                                                    currentEdit != null && currentEdit > index -> {
                                                        editingWordIndex = currentEdit - 1
                                                    }
                                                }
                                            }
                                            .testTag("keyword_editor_remove_chip_$index")
                                    )
                                }
                            }
                        }
                    }
                }

                if (overlappingWords.isNotEmpty()) {
                    Text(
                        text = "Also in another group: ${overlappingWords.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Footer Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isEditMode) {
                        TextButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("keyword_editor_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onDismiss()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = {
                                val finalWords = computeEffectiveWords()
                                if (finalWords.isNotEmpty()) {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    if (existingGroup != null) {
                                        onSaveEdit(existingGroup.id, finalWords)
                                    } else {
                                        onSaveCreate(finalWords)
                                    }
                                }
                            },
                            enabled = canSave,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("keyword_editor_save_button")
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && existingGroup != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    text = "Delete Keyword Group?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete this keyword group (${existingGroup.words.joinToString(", ")})?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteGroup(existingGroup.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_keyword_group_button")
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirm = false },
                    modifier = Modifier.testTag("cancel_delete_keyword_group_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

private var lastKnownKeywordKeyboardRtl: Boolean? = null

private fun detectStrongTextDirectionIsRtl(text: String): Boolean? {
    for (i in text.indices) {
        val ch = text[i]
        val code = ch.code
        if (code in 0x0590..0x08FF || code in 0xFB1D..0xFDFF || code in 0xFE70..0xFEFF) {
            return true
        }
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_EMBEDDING,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_OVERRIDE -> return true
            Character.DIRECTIONALITY_LEFT_TO_RIGHT,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_EMBEDDING,
            Character.DIRECTIONALITY_LEFT_TO_RIGHT_OVERRIDE -> return false
        }
    }
    return null
}

private fun isRtlLanguageTag(rawTag: String?): Boolean? {
    val clean = rawTag?.trim()?.replace('_', '-')?.lowercase() ?: return null
    if (clean.isEmpty() || clean == "zz") return null
    val rtlPrefixes = listOf("ar", "fa", "ur", "he", "iw", "yi", "ji", "ckb", "ku", "sd", "ps", "ug", "dv", "syr")
    if (rtlPrefixes.any { clean == it || clean.startsWith("$it-") }) {
        return true
    }
    val locale = java.util.Locale.forLanguageTag(clean)
    if (locale.language.isNotEmpty()) {
        return android.text.TextUtils.getLayoutDirectionFromLocale(locale) == android.view.View.LAYOUT_DIRECTION_RTL
    }
    return null
}

private fun detectActiveKeyboardIsRtl(context: Context): Boolean? {
    return try {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
        val subtype = imm?.currentInputMethodSubtype ?: imm?.lastInputMethodSubtype
        if (subtype != null) {
            val tag = subtype.languageTag.ifBlank {
                @Suppress("DEPRECATION")
                subtype.locale
            }
            isRtlLanguageTag(tag)
        } else {
            null
        }
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun CompactKeywordInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onDone: () -> Unit,
    onFocusChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    var isFocused by remember { mutableStateOf(false) }

    val defaultLocaleIsRtl = remember(configuration) {
        val locale = configuration.locales[0]
        android.text.TextUtils.getLayoutDirectionFromLocale(locale) == android.view.View.LAYOUT_DIRECTION_RTL
    }

    var detectedImeRtl by remember {
        mutableStateOf(
            lastKnownKeywordKeyboardRtl ?: defaultLocaleIsRtl
        )
    }

    LaunchedEffect(isFocused) {
        if (isFocused) {
            while (true) {
                val imeRtl = detectActiveKeyboardIsRtl(context)
                if (imeRtl != null && imeRtl != detectedImeRtl) {
                    detectedImeRtl = imeRtl
                    lastKnownKeywordKeyboardRtl = imeRtl
                }
                delay(180L)
            }
        }
    }

    val textDirRtl = remember(value) { detectStrongTextDirectionIsRtl(value) }
    LaunchedEffect(textDirRtl) {
        if (textDirRtl != null) {
            detectedImeRtl = textDirRtl
            lastKnownKeywordKeyboardRtl = textDirRtl
        }
    }

    val isRtlInput = textDirRtl ?: detectedImeRtl
    val targetLayoutDirection = if (isRtlInput) LayoutDirection.Rtl else LayoutDirection.Ltr
    val targetTextDirection = if (isRtlInput) TextDirection.Rtl else TextDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides targetLayoutDirection) {
        BasicTextField(
            value = value,
            onValueChange = { raw ->
                val normalized = normalizeToWesternDigits(raw)
                detectStrongTextDirectionIsRtl(normalized)?.let { rtl ->
                    detectedImeRtl = rtl
                    lastKnownKeywordKeyboardRtl = rtl
                }
                onValueChange(normalized)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Start,
                textDirection = targetTextDirection
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = modifier
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) {
                        detectActiveKeyboardIsRtl(context)?.let { rtl ->
                            detectedImeRtl = rtl
                            lastKnownKeywordKeyboardRtl = rtl
                        }
                    }
                    onFocusChanged(focusState.isFocused)
                }
                .heightIn(min = 32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 9.dp, vertical = 6.dp),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty()) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textAlign = TextAlign.Left,
                                    textDirection = TextDirection.Ltr
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.CenterStart)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isRtlInput) Alignment.CenterEnd else Alignment.CenterStart,
                        propagateMinConstraints = true
                    ) {
                        innerTextField()
                    }
                }
            }
        )
    }
}

