package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.mutableStateListOf
import com.example.data.BarcodeItem
import com.example.mesh.CatalogSyncKeywordGroupPayload
import com.example.mesh.CatalogSyncPhase
import com.example.mesh.CatalogSyncProgress
import com.example.mesh.NearbyMeshManager
import com.example.mesh.SharedBarcodePayload
import com.example.mesh.UnifiedSyncAppliedItemChange
import com.example.mesh.UnifiedSyncFieldSelection
import com.example.mesh.UnifiedSyncItemCandidate
import com.example.mesh.UnifiedSyncOffer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatIncomingSyncFrom
import com.example.ui.i18n.formatSentItemsBreakdown
import com.example.ui.i18n.formatSyncCatalogSummary
import com.example.ui.i18n.isolateLtr
import com.example.ui.managers.BeamTrayState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.HighContrastBarcodeCard
import com.example.util.ScanSoundPlayer
import com.example.util.normalizeToWesternDigits
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


private data class SyncFieldRowOption(
    val key: String,
    val label: String,
    val isSelected: Boolean,
    val isForce: Boolean,
    val onToggleSelected: (Boolean) -> Unit,
    val onToggleForce: (Boolean) -> Unit
)

@Composable
fun BeamUnifiedSyncModal(
    totalLocalItems: Int,
    totalCategories: Int,
    totalKeywordGroups: Int,
    isMeshEnabled: Boolean,
    connectedPeers: Map<String, String>,
    syncProgress: CatalogSyncProgress,
    onStartUnifiedSync: (String?, UnifiedSyncFieldSelection) -> Unit,
    onOpenMeshStatus: () -> Unit,
    onMinimize: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val isActiveSync = syncProgress.phase == CatalogSyncPhase.COMPARING_CATALOGS ||
        syncProgress.phase == CatalogSyncPhase.SENDING_CHUNKS ||
        syncProgress.phase == CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION

    val safeMinimizeOrDismiss: () -> Unit = if (isActiveSync) onMinimize else onDismiss

    BackHandler(onBack = safeMinimizeOrDismiss)

    var selectedTargetEndpointId by remember { mutableStateOf<String?>(null) }

    // 6 Data Attributes + Force Overwrite flags (Barcodes are always synced automatically)
    var syncNames by remember { mutableStateOf(true) }
    var forceNames by remember { mutableStateOf(false) }

    var syncPhotos by remember { mutableStateOf(true) }
    var forcePhotos by remember { mutableStateOf(false) }

    var syncKeywords by remember { mutableStateOf(true) }
    var forceKeywords by remember { mutableStateOf(false) }

    var syncCategories by remember { mutableStateOf(true) }
    var forceCategories by remember { mutableStateOf(false) }

    var syncPrices by remember { mutableStateOf(true) }
    var forcePrices by remember { mutableStateOf(false) }

    var syncNotes by remember { mutableStateOf(true) }
    var forceNotes by remember { mutableStateOf(false) }

    val directSyncPeers = remember(connectedPeers) {
        connectedPeers.filterKeys { !NearbyMeshManager.isRelayedEndpoint(it) }
    }

    LaunchedEffect(directSyncPeers) {
        val currentTarget = selectedTargetEndpointId
        if (currentTarget != null && !directSyncPeers.containsKey(currentTarget)) {
            selectedTargetEndpointId = null
        }
    }

    val currentSelection = UnifiedSyncFieldSelection(
        syncBarcodes = true,
        forceBarcodes = false,
        syncNames = syncNames,
        forceNames = forceNames,
        syncPhotos = syncPhotos,
        forcePhotos = forcePhotos,
        syncKeywords = syncKeywords,
        forceKeywords = forceKeywords,
        syncCategories = syncCategories,
        forceCategories = forceCategories,
        syncPrices = syncPrices,
        forcePrices = forcePrices,
        syncNotes = syncNotes,
        forceNotes = forceNotes
    )

    val isSetupPhase = syncProgress.phase == CatalogSyncPhase.IDLE

    InWindowModalOverlay(
        onDismiss = safeMinimizeOrDismiss,
        dismissOnScrimClick = true,
        horizontalPadding = 14.dp,
        topPadding = 72.dp,
        bottomPadding = 12.dp,
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .heightIn(max = (maxHeight - 8.dp).coerceAtLeast(220.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                // Docked Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (LocalIsArabic.current) 8.dp else 0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = if (LocalIsArabic.current) Alignment.End else Alignment.Start
                        ) {
                            Text(
                                text = if (isSetupPhase) LocalAppStrings.current.unifiedMeshSync else LocalAppStrings.current.syncTransmissionSummary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = if (LocalIsArabic.current) TextAlign.End else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = if (isSetupPhase) {
                                    if (LocalIsArabic.current) "مزامنة الفروقات للحقول المحددة" else "Differential sync of selected attributes"
                                } else {
                                    if (LocalIsArabic.current) "تأكيد الإرسال وحالة الأجهزة" else "Post-transmission confirmation & status"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = if (LocalIsArabic.current) TextAlign.End else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    if (isActiveSync) {
                        IconButton(
                            onClick = onMinimize,
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("minimize_unified_sync_modal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Minimize",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = LocalAppStrings.current.close)
                        }
                    }
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    RtlContentBlock {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    // Peer / Mesh Status Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val syncStrings = LocalAppStrings.current
                        val syncIsArabic = LocalIsArabic.current
                        RtlContentBlock(isArabic = syncIsArabic) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatSyncCatalogSummary(syncIsArabic, totalLocalItems, totalCategories, totalKeywordGroups),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isMeshEnabled) {
                                    Text(
                                        text = if (directSyncPeers.isEmpty()) {
                                            if (syncIsArabic) "جاري البحث عن أجهزة قريبة…" else "Searching for nearby devices..."
                                        } else {
                                            if (syncIsArabic) "${isolateLtr(directSyncPeers.size.toString())} جاهز" else "${directSyncPeers.size} peer(s) ready"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (directSyncPeers.isNotEmpty()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            if (!isMeshEnabled || directSyncPeers.isEmpty()) {
                                OutlinedButton(
                                    onClick = onOpenMeshStatus,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("sync_modal_enable_mesh_button")
                                ) {
                                    Text(
                                        text = if (!isMeshEnabled) syncStrings.turnOnAction else syncStrings.peersLabel,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                        }

                        if (isMeshEnabled && directSyncPeers.isNotEmpty() && isSetupPhase) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                            RtlContentBlock(isArabic = syncIsArabic) {
                                Text(
                                    text = syncStrings.targetDevice,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                val allSelected = selectedTargetEndpointId == null
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (allSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (allSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedTargetEndpointId = null }
                                        .testTag("sync_target_all_peers")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Hub,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "${LocalAppStrings.current.allConnectedPeers} (${isolateLtr(directSyncPeers.size.toString())})",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (allSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                directSyncPeers.entries.forEach { (endpointId, peerName) ->
                                    val isPeerSelected = selectedTargetEndpointId == endpointId
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isPeerSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isPeerSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedTargetEndpointId = endpointId }
                                            .testTag("sync_target_peer_$endpointId")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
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
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = peerName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isPeerSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isSetupPhase) {
                    // Setup Phase: 6 Data Attributes + Overwrite Toggles
                    val attrStrings = LocalAppStrings.current
                    val attrIsArabic = LocalIsArabic.current
                    RtlContentBlock(isArabic = attrIsArabic) {
                        Text(
                            text = attrStrings.selectDataAttributesToSync,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val attributeRows = listOf(
                        SyncFieldRowOption(
                            key = "names",
                            label = attrStrings.attrNames,
                            isSelected = syncNames,
                            isForce = forceNames,
                            onToggleSelected = { syncNames = it; if (!it) forceNames = false },
                            onToggleForce = { forceNames = it }
                        ),
                        SyncFieldRowOption(
                            key = "photos",
                            label = attrStrings.attrItemPhotos,
                            isSelected = syncPhotos,
                            isForce = forcePhotos,
                            onToggleSelected = { syncPhotos = it; if (!it) forcePhotos = false },
                            onToggleForce = { forcePhotos = it }
                        ),
                        SyncFieldRowOption(
                            key = "categories",
                            label = attrStrings.categories,
                            isSelected = syncCategories,
                            isForce = forceCategories,
                            onToggleSelected = { syncCategories = it; if (!it) forceCategories = false },
                            onToggleForce = { forceCategories = it }
                        ),
                        SyncFieldRowOption(
                            key = "prices",
                            label = attrStrings.attrPrices,
                            isSelected = syncPrices,
                            isForce = forcePrices,
                            onToggleSelected = { syncPrices = it; if (!it) forcePrices = false },
                            onToggleForce = { forcePrices = it }
                        ),
                        SyncFieldRowOption(
                            key = "notes",
                            label = attrStrings.notes,
                            isSelected = syncNotes,
                            isForce = forceNotes,
                            onToggleSelected = { syncNotes = it; if (!it) forceNotes = false },
                            onToggleForce = { forceNotes = it }
                        ),
                        SyncFieldRowOption(
                            key = "keywords",
                            label = attrStrings.keywords,
                            isSelected = syncKeywords,
                            isForce = forceKeywords,
                            onToggleSelected = { syncKeywords = it; if (!it) forceKeywords = false },
                            onToggleForce = { forceKeywords = it }
                        )
                    )

                    RtlContentBlock(isArabic = attrIsArabic) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        attributeRows.forEach { row ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (row.isSelected) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (row.isSelected) {
                                        MaterialTheme.colorScheme.outline
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        ScanSoundPlayer.playSoftClick()
                                        row.onToggleSelected(!row.isSelected)
                                    }
                                    .testTag("sync_attr_row_${row.key}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .padding(start = 4.dp, end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = row.isSelected,
                                            onCheckedChange = {
                                                ScanSoundPlayer.playSoftClick()
                                                row.onToggleSelected(it)
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("sync_attr_check_${row.key}")
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = row.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    // Compact Overwrite Toggle
                                    AnimatedVisibility(
                                        visible = row.isSelected,
                                        enter = fadeIn(tween(120)),
                                        exit = fadeOut(tween(100))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .clickable {
                                                    ScanSoundPlayer.playSoftClick()
                                                    row.onToggleForce(!row.isForce)
                                                }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                                .testTag("sync_attr_force_${row.key}")
                                        ) {
                                            Text(
                                                text = LocalAppStrings.current.overwriteLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 11.sp,
                                                fontWeight = if (row.isForce) FontWeight.Bold else FontWeight.Medium,
                                                color = if (row.isForce) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Switch(
                                                checked = row.isForce,
                                                onCheckedChange = {
                                                    ScanSoundPlayer.playSoftClick()
                                                    row.onToggleForce(it)
                                                },
                                                modifier = Modifier.scale(0.76f),
                                                colors = highContrastSwitchColors()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                } else {
                    // Sender Confirmation Summary View (Post-Transmission Summary)
                    val isBusy = syncProgress.phase == CatalogSyncPhase.COMPARING_CATALOGS ||
                        syncProgress.phase == CatalogSyncPhase.SENDING_CHUNKS

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sender_sync_confirmation_summary_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val sumStrings = LocalAppStrings.current
                            val sumIsArabic = LocalIsArabic.current
                            // Transmission Status Header
                            val statusLabel = when (syncProgress.phase) {
                                CatalogSyncPhase.COMPARING_CATALOGS -> if (sumIsArabic) "جاري مقارنة البيانات…" else "Calculating Differential Payload..."
                                CatalogSyncPhase.SENDING_CHUNKS -> if (sumIsArabic) "جاري إرسال البيانات…" else "Transmitting Differential Chunks..."
                                CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION -> if (sumIsArabic) "بانتظار موافقة المستلم" else "Pending Receiver Confirmation"
                                CatalogSyncPhase.COMPLETED -> if (sumIsArabic) "مكتمل" else "Completed"
                                CatalogSyncPhase.DECLINED -> if (sumIsArabic) "تم الرفض من المستلم" else "Declined by Receiver"
                                CatalogSyncPhase.UP_TO_DATE -> if (sumIsArabic) "محدّث (لا توجد فروقات)" else "Up to Date (No Differences)"
                                CatalogSyncPhase.FAILED_DISCONNECTED -> if (sumIsArabic) "انقطع الإرسال" else "Transmission Interrupted"
                                CatalogSyncPhase.IDLE -> if (sumIsArabic) "جاهز" else "Ready"
                            }

                            RtlContentBlock(isArabic = sumIsArabic) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sumStrings.transmissionStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (syncProgress.phase) {
                                            CatalogSyncPhase.COMPLETED, CatalogSyncPhase.UP_TO_DATE -> MaterialTheme.colorScheme.primary
                                            CatalogSyncPhase.DECLINED, CatalogSyncPhase.FAILED_DISCONNECTED -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = when (syncProgress.phase) {
                                        CatalogSyncPhase.COMPLETED, CatalogSyncPhase.UP_TO_DATE -> MaterialTheme.colorScheme.primaryContainer
                                        CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION -> MaterialTheme.colorScheme.secondaryContainer
                                        CatalogSyncPhase.DECLINED, CatalogSyncPhase.FAILED_DISCONNECTED -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                ) {
                                    Text(
                                        text = when (syncProgress.phase) {
                                            CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION -> "PENDING"
                                            CatalogSyncPhase.COMPLETED, CatalogSyncPhase.UP_TO_DATE -> "DONE"
                                            CatalogSyncPhase.DECLINED -> "DECLINED"
                                            CatalogSyncPhase.FAILED_DISCONNECTED -> "ERROR"
                                            else -> "ACTIVE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (syncProgress.phase) {
                                            CatalogSyncPhase.COMPLETED, CatalogSyncPhase.UP_TO_DATE -> MaterialTheme.colorScheme.primary
                                            CatalogSyncPhase.DECLINED, CatalogSyncPhase.FAILED_DISCONNECTED -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            }

                            if (isBusy) {
                                val fraction = when {
                                    syncProgress.totalBytes > 0L -> syncProgress.transferProgressFraction.coerceIn(0f, 1f)
                                    syncProgress.totalChunks > 0 -> (syncProgress.sentChunks.toFloat() / syncProgress.totalChunks.toFloat()).coerceIn(0f, 1f)
                                    else -> -1f
                                }
                                if (fraction >= 0f) {
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                    if (syncProgress.totalBytes > 0L) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${NearbyMeshManager.formatTransferBytes(syncProgress.bytesTransferred)} / ${NearbyMeshManager.formatTransferBytes(syncProgress.totalBytes)}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "${(fraction * 100).toInt()}%",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // Total Items Sent
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = sumStrings.totalItemsSent,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatSentItemsBreakdown(sumIsArabic, syncProgress.totalItemsSentCount, syncProgress.newItemsSentCount, syncProgress.updatedItemsSentCount),
                                    fontFamily = if (sumIsArabic) null else JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            // Selected Attributes Transmitted
                            val activeFieldSelection = if (syncProgress.isUnifiedSync) {
                                syncProgress.unifiedFieldSelection
                            } else {
                                currentSelection
                            }
                            val transmittedAttrs = activeFieldSelection.selectedFieldLabels()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${sumStrings.selectedAttributesTransmitted} (${isolateLtr(transmittedAttrs.size.toString())})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (transmittedAttrs.isNotEmpty()) {
                                        transmittedAttrs.joinToString(" • ")
                                    } else {
                                        sumStrings.noneLabel
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Overwrite Flags Applied
                            val forceAttrs = activeFieldSelection.forcedFieldLabels()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${sumStrings.forceOverwriteFlagsApplied} (${isolateLtr(forceAttrs.size.toString())})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (forceAttrs.isNotEmpty()) {
                                        forceAttrs.joinToString(" • ")
                                    } else {
                                        if (sumIsArabic) "لا يوجد (تحديث الحقول الفارغة فقط)" else "None (Standard / Fill-empty updates only)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (forceAttrs.isNotEmpty()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }

                            if (syncProgress.peerStatuses.size > 1) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = sumStrings.perDeviceStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    syncProgress.peerStatuses.entries.forEach { (peerName, status) ->
                                        val isDeclinedPeer = status.contains("Declined", ignoreCase = true)
                                        val isErrorPeer = status.contains("Disconnect", ignoreCase = true) ||
                                            status.contains("Failed", ignoreCase = true) ||
                                            status.contains("Timed out", ignoreCase = true)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = peerName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(0.4f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isDeclinedPeer || isErrorPeer) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                textAlign = TextAlign.End,
                                                modifier = Modifier.weight(0.6f)
                                            )
                                        }
                                    }
                                }
                            }

                            if (syncProgress.statusMessage.isNotBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = syncProgress.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (syncProgress.phase == CatalogSyncPhase.DECLINED) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
                    }
                    }
                }

                // Docked Bottom Actions
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    if (isSetupPhase) {
                        val canStartSync = isMeshEnabled &&
                            directSyncPeers.isNotEmpty() &&
                            currentSelection.hasAnySelected &&
                            (totalLocalItems > 0 || totalCategories > 0 || totalKeywordGroups > 0)

                        RtlContentBlock(isArabic = LocalIsArabic.current) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("close_unified_sync_modal_button")
                            ) {
                                Text(LocalAppStrings.current.cancel)
                            }

                            Button(
                                onClick = {
                                    onStartUnifiedSync(selectedTargetEndpointId, currentSelection)
                                },
                                enabled = canStartSync,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("start_unified_sync_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NearMe,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedTargetEndpointId == null) LocalAppStrings.current.syncAll else LocalAppStrings.current.syncPeer,
                                    maxLines = 1
                                )
                            }
                        }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isActiveSync) {
                                OutlinedButton(
                                    onClick = onDismiss,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("cancel_active_unified_sync_button")
                                ) {
                                    Text(LocalAppStrings.current.cancelSync, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Button(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("done_unified_sync_summary_button")
                                ) {
                                    Text(if (syncProgress.phase == CatalogSyncPhase.COMPLETED) LocalAppStrings.current.done else LocalAppStrings.current.close)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private class EditableSyncCandidateState(
    val candidate: UnifiedSyncItemCandidate
) {
    val barcode: String = candidate.incomingItem.barcode
    val isNewItem: Boolean = candidate.isNewBarcode
    var includeItem by mutableStateOf(true)
    var isExpanded by mutableStateOf(false)

    // Per-field acceptance toggles initialized from Sender's Force / Soft rules
    var applyName by mutableStateOf("Names" in candidate.defaultAcceptedFields)
    var applyPrice by mutableStateOf("Prices" in candidate.defaultAcceptedFields)
    var applyCategory by mutableStateOf("Categories" in candidate.defaultAcceptedFields)
    var applyNotes by mutableStateOf("Notes" in candidate.defaultAcceptedFields)
    var applyPhoto by mutableStateOf("Item Photos" in candidate.defaultAcceptedFields)

    // Inline editable incoming values so the Receiver can tweak before applying
    var editedName by mutableStateOf(candidate.incomingItem.name)
    var editedPrice by mutableStateOf(candidate.incomingItem.price)
    var editedCategory by mutableStateOf(candidate.incomingItem.category)
    var editedNotes by mutableStateOf(candidate.incomingItem.notes)

    fun toAppliedChange(): UnifiedSyncAppliedItemChange? {
        if (!includeItem) return null
        val selectedFields = buildSet {
            if (isNewItem) add("Barcodes")
            if (applyName && "Names" in candidate.differingFields) add("Names")
            if (applyPrice && "Prices" in candidate.differingFields) add("Prices")
            if (applyCategory && "Categories" in candidate.differingFields) add("Categories")
            if (applyNotes && "Notes" in candidate.differingFields) add("Notes")
            if (applyPhoto && "Item Photos" in candidate.differingFields) add("Item Photos")
        }
        if (!isNewItem && selectedFields.isEmpty()) return null
        val keepPhoto = applyPhoto && "Item Photos" in candidate.differingFields
        return UnifiedSyncAppliedItemChange(
            barcode = barcode,
            isNewBarcode = isNewItem,
            acceptedFields = selectedFields,
            editedName = editedName.trim(),
            editedPrice = editedPrice.trim(),
            editedCategory = editedCategory.trim(),
            editedNotes = editedNotes.trim(),
            incomingImageBase64 = if (keepPhoto) candidate.incomingItem.imageBase64 else null,
            incomingFeatureVectorCsv = if (keepPhoto) candidate.incomingItem.featureVectorCsv else null,
            createdAt = candidate.incomingItem.createdAt,
            incomingStagedPhotoPath = if (keepPhoto) candidate.incomingItem.stagedPhotoPath else null
        )
    }
}

@Composable
fun IncomingUnifiedSyncDialog(
    offer: UnifiedSyncOffer,
    selectedCurrency: String,
    isApplying: Boolean = false,
    onAccept: (List<UnifiedSyncAppliedItemChange>, List<com.example.mesh.CatalogSyncCategoryPayload>, List<CatalogSyncKeywordGroupPayload>) -> Unit,
    onDecline: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var hasSubmitted by remember(offer.sessionId) { mutableStateOf(false) }
    val busyApplying = isApplying || hasSubmitted

    val itemStates = remember(offer.sessionId) {
        offer.itemCandidates.map { EditableSyncCandidateState(it) }
    }
    val remainingCategories = remember(offer.sessionId) {
        mutableStateListOf<com.example.mesh.CatalogSyncCategoryPayload>().apply {
            addAll(offer.categories)
        }
    }
    val remainingKeywords = remember(offer.sessionId) {
        mutableStateListOf<CatalogSyncKeywordGroupPayload>().apply {
            addAll(offer.keywordGroups)
        }
    }

    val activeItemChangesCount = itemStates.count { it.toAppliedChange() != null }
    val totalActiveCount = activeItemChangesCount + remainingCategories.size + remainingKeywords.size

    InWindowModalOverlay(
        onDismiss = onDecline,
        dismissOnScrimClick = false,
        scrimAlpha = 0.68f,
        horizontalPadding = 14.dp,
        topPadding = 72.dp,
        bottomPadding = 12.dp,
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 8.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Hub,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (LocalIsArabic.current) 8.dp else 0.dp),
                            horizontalAlignment = if (LocalIsArabic.current) Alignment.End else Alignment.Start
                        ) {
                            Text(
                                text = formatIncomingSyncFrom(LocalIsArabic.current, offer.senderDeviceName),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = if (LocalIsArabic.current) TextAlign.End else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    IconButton(onClick = onDecline, enabled = !busyApplying) {
                        Icon(Icons.Default.Close, contentDescription = LocalAppStrings.current.declineAction)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = itemStates,
                        key = { "unified_item_${it.barcode}" }
                    ) { state ->
                        val candidate = state.candidate
                        val incoming = candidate.incomingItem
                        val local = candidate.localItem

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (state.includeItem) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (state.includeItem) {
                                    MaterialTheme.colorScheme.outline
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .animateContentSize()
                                .testTag("incoming_unified_sync_item_${state.barcode}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RtlContentBlock {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                // Summary Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { state.isExpanded = !state.isExpanded },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = state.includeItem,
                                            onCheckedChange = { state.includeItem = it },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("toggle_unified_item_${state.barcode}")
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = state.editedName.ifBlank {
                                                        local?.name?.ifBlank { state.barcode } ?: state.barcode
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        textDirection = TextDirection.ContentOrRtl
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (state.isNewItem) {
                                                        MaterialTheme.colorScheme.primaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    }
                                                ) {
                                                    Text(
                                                        text = if (state.isNewItem) LocalAppStrings.current.newBadge else LocalAppStrings.current.diffBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (state.isNewItem) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        },
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${state.barcode} • Changes: ${candidate.differingFields.joinToString(", ")}",
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { state.isExpanded = !state.isExpanded },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("expand_unified_item_${state.barcode}")
                                    ) {
                                        Icon(
                                            imageVector = if (state.isExpanded) {
                                                Icons.Default.ExpandLess
                                            } else {
                                                Icons.Default.ExpandMore
                                            },
                                            contentDescription = if (state.isExpanded) "Collapse" else "Expand comparison"
                                        )
                                    }
                                }

                                // Expanded Side-by-Side Comparison (Local vs Incoming) & Inline Editing
                                AnimatedVisibility(visible = state.isExpanded && state.includeItem) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Column Headers: Field | Local | Incoming
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = LocalAppStrings.current.localBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(0.42f)
                                            )
                                            Text(
                                                text = LocalAppStrings.current.incomingBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(0.58f)
                                            )
                                        }

                                        // 1. Name Field Comparison
                                        if ("Names" in candidate.differingFields) {
                                            SideBySideEditableFieldRow(
                                                fieldLabel = "Name",
                                                isForced = "Names" in candidate.forcedFields,
                                                isChecked = state.applyName,
                                                onCheckedChange = { state.applyName = it },
                                                localValue = local?.name?.ifBlank { "(Empty)" } ?: "(New Item)",
                                                incomingValue = state.editedName,
                                                onIncomingValueChange = { state.editedName = it },
                                                testTagPrefix = "sync_field_name_${state.barcode}"
                                            )
                                        }

                                        // 2. Price Field Comparison
                                        if ("Prices" in candidate.differingFields) {
                                            SideBySideEditableFieldRow(
                                                fieldLabel = "Price ($selectedCurrency)",
                                                isForced = "Prices" in candidate.forcedFields,
                                                isChecked = state.applyPrice,
                                                onCheckedChange = { state.applyPrice = it },
                                                localValue = local?.price?.ifBlank { "(Empty)" } ?: "(New Item)",
                                                incomingValue = state.editedPrice,
                                                onIncomingValueChange = { state.editedPrice = it },
                                                testTagPrefix = "sync_field_price_${state.barcode}"
                                            )
                                        }

                                        // 3. Category Field Comparison
                                        if ("Categories" in candidate.differingFields) {
                                            SideBySideEditableFieldRow(
                                                fieldLabel = "Category",
                                                isForced = "Categories" in candidate.forcedFields,
                                                isChecked = state.applyCategory,
                                                onCheckedChange = { state.applyCategory = it },
                                                localValue = local?.category?.ifBlank { "(Uncategorized)" } ?: "(New Item)",
                                                incomingValue = state.editedCategory,
                                                onIncomingValueChange = { state.editedCategory = it },
                                                testTagPrefix = "sync_field_category_${state.barcode}"
                                            )
                                        }

                                        // 4. Notes Field Comparison
                                        if ("Notes" in candidate.differingFields) {
                                            SideBySideEditableFieldRow(
                                                fieldLabel = "Notes",
                                                isForced = "Notes" in candidate.forcedFields,
                                                isChecked = state.applyNotes,
                                                onCheckedChange = { state.applyNotes = it },
                                                localValue = local?.notes?.ifBlank { "(Empty)" } ?: "(New Item)",
                                                incomingValue = state.editedNotes,
                                                onIncomingValueChange = { state.editedNotes = it },
                                                testTagPrefix = "sync_field_notes_${state.barcode}"
                                            )
                                        }

                                        // 5. Item Photo Comparison Toggle
                                        if ("Item Photos" in candidate.differingFields) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { state.applyPhoto = !state.applyPhoto }
                                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Checkbox(
                                                            checked = state.applyPhoto,
                                                            onCheckedChange = { state.applyPhoto = it },
                                                            modifier = Modifier.size(28.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Column {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = LocalAppStrings.current.itemPhoto,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                if ("Item Photos" in candidate.forcedFields) {
                                                                    Text(
                                                                        text = LocalAppStrings.current.forceBadge,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontSize = 9.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = MaterialTheme.colorScheme.primary
                                                                    )
                                                                }
                                                            }
                                                            val localHasPhoto = !local?.imagePath.isNullOrBlank()
                                                            val photoStrings = LocalAppStrings.current
                                                            Text(
                                                                text = "${photoStrings.localBadge}: ${if (localHasPhoto) photoStrings.hasPhoto else photoStrings.noPhoto} → ${photoStrings.incomingBadge}: ${photoStrings.newPhoto}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontSize = 11.sp,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            }
                        }
                    }

                    // Categories Section
                    if (remainingCategories.isNotEmpty()) {
                        items(
                            items = remainingCategories,
                            key = { "unified_cat_${it.name}" }
                        ) { cat ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Category: ${cat.name}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Icon: ${cat.iconKey}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { remainingCategories.remove(cat) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove category",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Keyword Groups Section
                    if (remainingKeywords.isNotEmpty()) {
                        items(
                            items = remainingKeywords,
                            key = { "unified_kw_${it.id}_${it.words.joinToString("_")}" }
                        ) { kw ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Keywords: ${kw.words.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    IconButton(
                                        onClick = { remainingKeywords.remove(kw) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Remove keyword group",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                RtlContentBlock(isArabic = LocalIsArabic.current) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDecline,
                        enabled = !busyApplying,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("decline_unified_sync_button")
                    ) {
                        Text(LocalAppStrings.current.declineAction)
                    }

                    Button(
                        onClick = {
                            if (busyApplying) return@Button
                            hasSubmitted = true
                            val changes = itemStates.mapNotNull { it.toAppliedChange() }
                            onAccept(
                                changes,
                                remainingCategories.toList(),
                                remainingKeywords.toList()
                            )
                        },
                        enabled = totalActiveCount > 0 && !busyApplying,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_apply_unified_sync_button")
                    ) {
                        if (busyApplying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LocalAppStrings.current.applyingEllipsis)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${LocalAppStrings.current.apply} (${isolateLtr(totalActiveCount.toString())})")
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun SideBySideEditableFieldRow(
    fieldLabel: String,
    isForced: Boolean,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    localValue: String,
    incomingValue: String,
    onIncomingValueChange: (String) -> Unit,
    testTagPrefix: String
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isChecked) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = onCheckedChange,
                        modifier = Modifier
                            .size(24.dp)
                            .testTag("${testTagPrefix}_check")
                    )
                    Text(
                        text = fieldLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isForced) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (isForced) LocalAppStrings.current.forceOverwriteTag else LocalAppStrings.current.softSuggestionTag,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isForced) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Local Column
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.weight(0.42f)
                ) {
                    Text(
                        text = localValue,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }

                // Incoming Inline Editable Column
                OutlinedTextField(
                    value = incomingValue,
                    onValueChange = {
                        onIncomingValueChange(it)
                        if (!isChecked) onCheckedChange(true)
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        textDirection = TextDirection.ContentOrRtl
                    ),
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("${testTagPrefix}_input")
                )
            }
        }
    }
}



