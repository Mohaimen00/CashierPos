package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.mesh.SharedBarcodePayload
import com.example.mesh.UnifiedSyncAppliedItemChange
import com.example.mesh.UnifiedSyncFieldSelection
import com.example.mesh.UnifiedSyncItemCandidate
import com.example.mesh.UnifiedSyncOffer
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatFromSender
import com.example.ui.i18n.formatProgressOf
import com.example.ui.i18n.formatSaveNewCount
import com.example.ui.i18n.formatSelectedOfTotal
import com.example.ui.i18n.formatSendToPeer
import com.example.ui.i18n.formatSwipeThroughRegisters
import com.example.ui.i18n.isolateLtr
import com.example.ui.managers.BeamTrayState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.HighContrastBarcodeCard
import com.example.util.ScanSoundPlayer
import com.example.util.VisualFeatureExtractor
import com.example.util.normalizeToWesternDigits
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Animated version of Material's [Icons.Default.Hub] icon (exact 24×24 viewport coordinates).
 * When [isConnected] is true, the 5 stems link the center node to all 5 outer dots;
 * when false, the stems retract cleanly leaving the exact outer-dot ring unlinked.
 */
@Composable
fun AnimatedBeamLogo(
    isConnected: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val connectionProgress by animateFloatAsState(
        targetValue = if (isConnected) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "beamLogoConnect"
    )
    val centerScale = remember { Animatable(1f) }
    var hasComposed by remember { mutableStateOf(false) }
    LaunchedEffect(isConnected) {
        if (!hasComposed) {
            hasComposed = true
            return@LaunchedEffect
        }
        centerScale.animateTo(
            targetValue = 1.12f,
            animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
        )
        centerScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val s = minOf(sx, sy)
        val center = Offset(12f * sx, 12.5f * sy)

        val outerDots = arrayOf(
            Offset(12f * sx, 3f * sy),
            Offset(21f * sx, 9.5f * sy),
            Offset(18f * sx, 20f * sy),
            Offset(6f * sx, 20f * sy),
            Offset(3f * sx, 9.5f * sy)
        )

        val centerRadius = 4.5f * s * centerScale.value
        val outerRadius = 3.0f * s

        if (connectionProgress > 0.01f) {
            val lineColor = tint.copy(alpha = tint.alpha * connectionProgress.coerceIn(0f, 1f))
            val strokePx = 1.5f * s
            for (dot in outerDots) {
                val dx = dot.x - center.x
                val dy = dot.y - center.y
                val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                val ux = dx / dist
                val uy = dy / dist
                val startOffset = centerRadius
                val maxEndOffset = (dist - outerRadius).coerceAtLeast(startOffset)
                val currentEndOffset = startOffset + (maxEndOffset - startOffset) * connectionProgress
                if (currentEndOffset > startOffset + 0.25f) {
                    drawLine(
                        color = lineColor,
                        start = Offset(center.x + ux * startOffset, center.y + uy * startOffset),
                        end = Offset(center.x + ux * currentEndOffset, center.y + uy * currentEndOffset),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Butt
                    )
                }
            }
        }

        for (dot in outerDots) {
            drawCircle(
                color = tint,
                radius = outerRadius,
                center = dot
            )
        }

        drawCircle(
            color = tint,
            radius = centerRadius,
            center = center
        )
    }
}

@Composable
fun ConnectedPeersModal(
    isMeshEnabled: Boolean,
    connectedPeers: Map<String, String>,
    isAdvertising: Boolean,
    isDiscovering: Boolean,
    receivedHistoryCount: Int = 0,
    isAdminMode: Boolean = false,
    beamTrayState: BeamTrayState = BeamTrayState(),
    selectedCurrency: String = "IQD",
    onRemoveBeamTrayItem: (String) -> Unit = {},
    onClearBeamTray: () -> Unit = {},
    onBeamTrayNow: (Set<String>?, Boolean) -> Unit = { _, _ -> },
    onOpenReceivedHistory: () -> Unit = {},
    onEnableMesh: () -> Unit = {},
    onToggleMesh: (Boolean) -> Unit = {},
    onBeamCustomPayload: (barcode: String, text: String, targetEndpointIds: Set<String>?, targetName: String?, restrictSavingAndScreenshots: Boolean) -> Unit = { _, _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    var quickBeamExpanded by remember { mutableStateOf(true) }
    var showBeamTrayShowcase by remember { mutableStateOf(false) }

    BackHandler(enabled = !showBeamTrayShowcase, onBack = onDismiss)
    var customBarcodeInput by remember { mutableStateOf("") }
    var customTextInput by remember { mutableStateOf("") }
    var restrictCustomBeam by remember { mutableStateOf(false) }
    var restrictBeamTray by remember { mutableStateOf(false) }
    var selectedPeerEndpoints by remember {
        mutableStateOf(connectedPeers.keys.toSet())
    }
    LaunchedEffect(connectedPeers) {
        val currentKeys = connectedPeers.keys
        val retained = selectedPeerEndpoints.intersect(currentKeys)
        selectedPeerEndpoints = if (retained.isEmpty() && currentKeys.isNotEmpty()) {
            currentKeys.toSet()
        } else {
            retained + currentKeys
        }
    }
    val hasQuickBeamInput = customBarcodeInput.isNotBlank() || customTextInput.isNotBlank()

    val infiniteTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    if (showBeamTrayShowcase && beamTrayState.items.isNotEmpty()) {
        BeamTrayShowcaseModal(
            items = beamTrayState.items,
            onDismiss = { showBeamTrayShowcase = false }
        )
        return
    }

    InWindowModalOverlay(
        onDismiss = onDismiss,
        horizontalPadding = 16.dp,
        verticalPadding = 14.dp,
        contentAlignment = Alignment.TopCenter
    ) {
        val isKeyboardOpen by rememberKeyboardOpenState()
        val meshModalScrollState = rememberScrollState()
        val meshFieldOffsets = rememberFieldTopOffsetMap<String>()
        var focusedMeshField by remember { mutableStateOf<String?>(null) }
        val maxCardHeight = (maxHeight - 8.dp).coerceAtLeast(220.dp)
        val minCardHeight = if (isKeyboardOpen) {
            220.dp
        } else {
            (maxCardHeight * 0.80f).coerceAtLeast(360.dp).coerceAtMost(maxCardHeight)
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(min = minCardHeight, max = maxCardHeight)
                .modalDragToDismiss(onDismiss)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("connected_peers_modal"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 6.dp,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minCardHeight, max = maxCardHeight)
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)
                ) {
                    // Pinned Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isMeshEnabled && (isAdvertising || isDiscovering)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                )
                            }
                            val animatedHeaderLogoTint by animateColorAsState(
                                targetValue = if (isMeshEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                },
                                animationSpec = tween(durationMillis = 250),
                                label = "beamPanelHeaderLogoTint"
                            )
                            AnimatedBeamLogo(
                                isConnected = isMeshEnabled,
                                tint = animatedHeaderLogoTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (LocalIsArabic.current) 8.dp else 0.dp),
                            horizontalAlignment = if (LocalIsArabic.current) Alignment.End else Alignment.Start
                        ) {
                            Text(
                                text = LocalAppStrings.current.offlineP2pMesh,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = if (LocalIsArabic.current) TextAlign.End else TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (isMeshEnabled) {
                                Text(
                                    text = LocalAppStrings.current.p2pClusterActive,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = if (LocalIsArabic.current) TextAlign.End else TextAlign.Start,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Compact Toggle Switch for Mesh Power
                        Switch(
                            checked = isMeshEnabled,
                            onCheckedChange = { onToggleMesh(it) },
                            modifier = Modifier
                                .scale(0.78f)
                                .testTag("mesh_panel_power_switch"),
                            colors = highContrastSwitchColors()
                        )

                        // Compact Received History Button in Header
                        Box(contentAlignment = Alignment.TopEnd) {
                            IconButton(
                                onClick = onOpenReceivedHistory,
                                modifier = Modifier.testTag("open_received_beam_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = "Received Beam History",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (receivedHistoryCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (receivedHistoryCount > 15) "15" else receivedHistoryCount.toString(),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 9.sp,
                                        lineHeight = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_connected_peers_modal_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable body (keeps Header & Done footer completely pinned)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(meshModalScrollState)
                ) {
                // Section 1: Discovered / Connected Registers (Top)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${LocalAppStrings.current.discoveredRegisters} (${isolateLtr(connectedPeers.size.toString())})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isMeshEnabled && (isAdvertising || isDiscovering)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4CAF50))
                            )
                            Text(
                                text = LocalAppStrings.current.liveLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (!isMeshEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onEnableMesh,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("enable_mesh_from_modal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bluetooth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = LocalAppStrings.current.turnOnOfflineBeam,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else if (connectedPeers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CellTower,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = LocalAppStrings.current.searchingNearbyRegisters,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Multi-selection bar for Discovered Registers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatSelectedOfTotal(LocalIsArabic.current, selectedPeerEndpoints.size, connectedPeers.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { selectedPeerEndpoints = connectedPeers.keys.toSet() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("select_all_peers_button")
                            ) {
                                Text(
                                    text = LocalAppStrings.current.selectAll,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (selectedPeerEndpoints.isNotEmpty()) {
                                TextButton(
                                    onClick = { selectedPeerEndpoints = emptySet() },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(28.dp)
                                        .testTag("clear_peer_selection_button")
                                ) {
                                    Text(
                                        text = LocalAppStrings.current.clearAction,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val peersListScrollState = rememberScrollState()
                    val canScrollPeers = peersListScrollState.maxValue > 0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp, max = 168.dp)
                            .verticalScroll(peersListScrollState)
                            .testTag("connected_peers_scroll_list"),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        connectedPeers.entries.forEach { entry ->
                            val isSelected = selectedPeerEndpoints.contains(entry.key)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        selectedPeerEndpoints = if (isSelected) {
                                            selectedPeerEndpoints - entry.key
                                        } else {
                                            selectedPeerEndpoints + entry.key
                                        }
                                    }
                                    .testTag("peer_row_${entry.key}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Checkbox(
                                            checked = isSelected,
                                            onCheckedChange = { checked ->
                                                selectedPeerEndpoints = if (checked) {
                                                    selectedPeerEndpoints + entry.key
                                                } else {
                                                    selectedPeerEndpoints - entry.key
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF4CAF50))
                                        )
                                        Text(
                                            text = entry.value,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                textDirection = TextDirection.ContentOrRtl
                                            ),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (isSelected) {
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

                    if (canScrollPeers) {
                        Text(
                            text = formatSwipeThroughRegisters(LocalIsArabic.current, connectedPeers.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(6.dp))

                // Section 2: Compact Quick Beam (Text & Non-Saved Barcodes) Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .border(
                            width = 1.dp,
                            color = if (quickBeamExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(10.dp)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight()
                                .clickable { quickBeamExpanded = !quickBeamExpanded }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("quick_beam_toggle_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NearMe,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = LocalAppStrings.current.quickBeam,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (quickBeamExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (quickBeamExpanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        AnimatedVisibility(
                            visible = quickBeamExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            RtlContentBlock {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp, top = 0.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedTextField(
                                    value = customBarcodeInput,
                                    onValueChange = { customBarcodeInput = normalizeToWesternDigits(it) },
                                    placeholder = { Text(LocalAppStrings.current.fieldBarcode, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.QrCode,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (customBarcodeInput.isNotEmpty()) {
                                            IconButton(
                                                onClick = { customBarcodeInput = "" },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear barcode",
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.Ltr
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 42.dp)
                                        .onGloballyPositioned { coords ->
                                            meshFieldOffsets["quick_beam_barcode"] =
                                                coords.positionInParent().y.toInt() + 140
                                        }
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                focusedMeshField = "quick_beam_barcode"
                                            } else if (focusedMeshField == "quick_beam_barcode" && !isKeyboardOpen) {
                                                focusedMeshField = null
                                            }
                                        }
                                        .testTag("quick_beam_barcode_input")
                                )

                                OutlinedTextField(
                                    value = customTextInput,
                                    onValueChange = { customTextInput = normalizeToWesternDigits(it) },
                                    placeholder = { Text(LocalAppStrings.current.textOrMessage, style = MaterialTheme.typography.labelSmall) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    trailingIcon = {
                                        if (customTextInput.isNotEmpty()) {
                                            IconButton(
                                                onClick = { customTextInput = "" },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Clear text",
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 42.dp)
                                        .onGloballyPositioned { coords ->
                                            meshFieldOffsets["quick_beam_text"] =
                                                coords.positionInParent().y.toInt() + 140
                                        }
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused) {
                                                focusedMeshField = "quick_beam_text"
                                            } else if (focusedMeshField == "quick_beam_text" && !isKeyboardOpen) {
                                                focusedMeshField = null
                                            }
                                        }
                                        .testTag("quick_beam_text_input")
                                )

                                if (isAdminMode) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight()
                                            .clickable {
                                                ScanSoundPlayer.triggerSelectionHaptic()
                                                restrictCustomBeam = !restrictCustomBeam
                                            }
                                            .testTag("quick_beam_restrict_receiver_row")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AdminPanelSettings,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = LocalAppStrings.current.viewOnly,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Switch(
                                                checked = restrictCustomBeam,
                                                onCheckedChange = {
                                                    ScanSoundPlayer.triggerSelectionHaptic()
                                                    restrictCustomBeam = it
                                                },
                                                colors = highContrastSwitchColors(),
                                                modifier = Modifier
                                                    .scale(0.75f)
                                                    .height(28.dp)
                                                    .testTag("quick_beam_restrict_receiver_toggle")
                                            )
                                        }
                                    }
                                }

                                val targetCount = if (selectedPeerEndpoints.isEmpty() || selectedPeerEndpoints.size == connectedPeers.size) {
                                    connectedPeers.size
                                } else {
                                    selectedPeerEndpoints.size
                                }
                                val isSubset = selectedPeerEndpoints.isNotEmpty() && selectedPeerEndpoints.size < connectedPeers.size
                                val buttonLabel = when {
                                    connectedPeers.isEmpty() -> "No Registers Connected"
                                    isSubset -> "Beam to Selected ($targetCount)"
                                    else -> "Broadcast to All ($targetCount)"
                                }

                                Button(
                                    onClick = {
                                        if (hasQuickBeamInput && connectedPeers.isNotEmpty()) {
                                            val targets = if (isSubset) selectedPeerEndpoints else null
                                            onBeamCustomPayload(
                                                customBarcodeInput.trim(),
                                                customTextInput.trim(),
                                                targets,
                                                null,
                                                isAdminMode && restrictCustomBeam
                                            )
                                            customBarcodeInput = ""
                                            customTextInput = ""
                                        }
                                    },
                                    enabled = hasQuickBeamInput && connectedPeers.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .testTag("quick_beam_broadcast_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NearMe,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = buttonLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            }
                        }
                    }

                    // Multi-Item Beam Tray (Staging Tray with Delivery-Verified Clear)
                    if (beamTrayState.items.isNotEmpty() || !beamTrayState.statusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("beam_tray_section")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                        Icon(
                                            imageVector = Icons.Default.NearMe,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "${LocalAppStrings.current.beamTray} (${isolateLtr(beamTrayState.items.size.toString())})",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (beamTrayState.items.isNotEmpty() && !beamTrayState.isTransmitting) {
                                        TextButton(
                                            onClick = {
                                                ScanSoundPlayer.playItemDeleted()
                                                onClearBeamTray()
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .height(26.dp)
                                                .testTag("clear_beam_tray_button")
                                        ) {
                                            Text(
                                                text = LocalAppStrings.current.clearAction,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }

                                if (beamTrayState.items.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        beamTrayState.items.forEach { trayItem ->
                                            key(trayItem.barcode) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("beam_tray_item_${trayItem.barcode}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Column(
                                                            modifier = Modifier.weight(1f),
                                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                                        ) {
                                                            Text(
                                                                text = trayItem.name.ifBlank { trayItem.barcode },
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Text(
                                                                    text = trayItem.barcode,
                                                                    fontFamily = JetBrainsMonoFontFamily,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                if (trayItem.price.isNotBlank()) {
                                                                    Text(
                                                                        text = "${trayItem.price} $selectedCurrency",
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = MaterialTheme.colorScheme.primary,
                                                                        maxLines = 1
                                                                    )
                                                                }
                                                            }
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .clickable(
                                                                    interactionSource = remember { MutableInteractionSource() },
                                                                    indication = null,
                                                                    enabled = !beamTrayState.isTransmitting
                                                                ) {
                                                                    ScanSoundPlayer.playItemDeleted()
                                                                    onRemoveBeamTrayItem(trayItem.barcode)
                                                                }
                                                                .testTag("beam_tray_remove_${trayItem.barcode}"),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.DeleteOutline,
                                                                contentDescription = "Remove ${trayItem.name} from Beam Tray",
                                                                tint = MaterialTheme.colorScheme.error,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!beamTrayState.statusMessage.isNullOrBlank()) {
                                    Text(
                                        text = beamTrayState.statusMessage,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (beamTrayState.isTransmitting) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("beam_tray_status_message")
                                    )
                                }

                                if (beamTrayState.isTransmitting && beamTrayState.totalExpectedDeliveriesCount > 0) {
                                    val progressFraction = (beamTrayState.confirmedDeliveriesCount.toFloat() /
                                        beamTrayState.totalExpectedDeliveriesCount.coerceAtLeast(1).toFloat())
                                        .coerceIn(0f, 1f)
                                    LinearProgressIndicator(
                                        progress = { progressFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .testTag("beam_tray_progress_bar")
                                    )
                                }

                                if (beamTrayState.items.isNotEmpty()) {
                                    if (isAdminMode) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .wrapContentHeight()
                                                .clickable {
                                                    ScanSoundPlayer.triggerSelectionHaptic()
                                                    restrictBeamTray = !restrictBeamTray
                                                }
                                                .testTag("beam_tray_restrict_receiver_row")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AdminPanelSettings,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = LocalAppStrings.current.viewOnly,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Switch(
                                                    checked = restrictBeamTray,
                                                    onCheckedChange = {
                                                        ScanSoundPlayer.triggerSelectionHaptic()
                                                        restrictBeamTray = it
                                                    },
                                                    colors = highContrastSwitchColors(),
                                                    modifier = Modifier
                                                        .scale(0.75f)
                                                        .height(28.dp)
                                                        .testTag("beam_tray_restrict_receiver_toggle")
                                                )
                                            }
                                        }
                                    }

                                    val targetCount = if (selectedPeerEndpoints.isEmpty() || selectedPeerEndpoints.size == connectedPeers.size) {
                                        connectedPeers.size
                                    } else {
                                        selectedPeerEndpoints.size
                                    }
                                    val isSubset = selectedPeerEndpoints.isNotEmpty() && selectedPeerEndpoints.size < connectedPeers.size
                                    val isArabicTray = LocalIsArabic.current
                                    val trayButtonLabel = when {
                                        beamTrayState.isTransmitting ->
                                            if (isArabicTray) "بانتظار التأكيد (${isolateLtr("${beamTrayState.confirmedDeliveriesCount}/${beamTrayState.totalExpectedDeliveriesCount}")})"
                                            else "Awaiting Confirmation (${beamTrayState.confirmedDeliveriesCount}/${beamTrayState.totalExpectedDeliveriesCount})"
                                        connectedPeers.isEmpty() ->
                                            if (isArabicTray) "لا توجد أجهزة متصلة" else "No Registers Connected"
                                        isSubset ->
                                            if (isArabicTray) "إرسال الصينية (${isolateLtr(targetCount.toString())})"
                                            else "Beam Tray Now ($targetCount Register${if (targetCount == 1) "" else "s"})"
                                        else ->
                                            if (isArabicTray) "إرسال الصينية (${isolateLtr(targetCount.toString())})"
                                            else "Beam Tray Now ($targetCount Register${if (targetCount == 1) "" else "s"})"
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                ScanSoundPlayer.playSoftClick()
                                                showBeamTrayShowcase = true
                                            },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                            modifier = Modifier
                                                .height(34.dp)
                                                .testTag("beam_tray_show_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.QrCode,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = LocalAppStrings.current.showAction,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                if (connectedPeers.isNotEmpty() && !beamTrayState.isTransmitting) {
                                                    val targets = if (isSubset) selectedPeerEndpoints else null
                                                    onBeamTrayNow(targets, isAdminMode && restrictBeamTray)
                                                }
                                            },
                                            enabled = connectedPeers.isNotEmpty() && !beamTrayState.isTransmitting,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .testTag("beam_tray_now_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.NearMe,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = trayButtonLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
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

                } // End scrollable body

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .testTag("done_connected_peers_button")
                ) {
                    Text(LocalAppStrings.current.done, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun BeamTrayShowcaseModal(
    items: List<BarcodeItem>,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { items.size })

    val holdProgress = remember { Animatable(0f) }
    var showHoldHint by remember { mutableStateOf(false) }

    LaunchedEffect(showHoldHint) {
        if (showHoldHint) {
            delay(1600L)
            showHoldHint = false
        }
    }

    // Accidental-exit protection: disable scrim click, disable drag-to-dismiss, and block system Back button
    InWindowModalOverlay(
        onDismiss = {},
        handleBackPress = false,
        dismissOnScrimClick = false,
        horizontalPadding = 16.dp,
        verticalPadding = 12.dp,
        contentAlignment = Alignment.Center
    ) {
        BackHandler(enabled = true) {
            showHoldHint = true
        }

        val ringColor = MaterialTheme.colorScheme.error
        val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .wrapContentHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("beam_tray_showcase_modal"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: Page counter on left, brief hold hint in center, small hold-to-close X button on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1} / ${items.size}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = showHoldHint,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Text(
                            text = LocalAppStrings.current.holdXToClose,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .pointerInput(onDismiss) {
                                detectTapGestures(
                                    onPress = {
                                        var completed = false
                                        val fillJob = scope.launch {
                                            holdProgress.snapTo(0f)
                                            holdProgress.animateTo(
                                                targetValue = 1f,
                                                animationSpec = tween(durationMillis = 550, easing = LinearEasing)
                                            )
                                            completed = true
                                            ScanSoundPlayer.triggerHapticFeedback(durationMs = 35L, amplitude = 190)
                                            onDismiss()
                                        }
                                        tryAwaitRelease()
                                        if (!completed) {
                                            fillJob.cancel()
                                            scope.launch { holdProgress.snapTo(0f) }
                                            showHoldHint = true
                                        }
                                    }
                                )
                            }
                            .testTag("beam_tray_showcase_hold_close_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        val progress = holdProgress.value
                        Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                            val strokePx = 2.5.dp.toPx()
                            drawCircle(
                                color = trackColor,
                                style = Stroke(width = strokePx)
                            )
                            if (progress > 0.01f) {
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f * progress,
                                    useCenter = false,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hold to close",
                            tint = if (progress > 0.01f) ringColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                HorizontalPager(
                    state = pagerState,
                    key = { index -> items[index].barcode },
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("beam_tray_showcase_pager")
                ) { pageIndex ->
                    val pageItem = items[pageIndex]
                    val pageImagePath = pageItem.imagePath
                    var pageBitmap by remember(pageItem.id, pageImagePath) {
                        mutableStateOf<ImageBitmap?>(VisualFeatureExtractor.peekCachedImageBitmap(pageImagePath))
                    }
                    if (pageImagePath.isNotBlank() && pageBitmap == null) {
                        LaunchedEffect(pageItem.id, pageImagePath) {
                            pageBitmap = VisualFeatureExtractor.loadImageBitmapAsync(pageImagePath)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        // 1. Photo (compact 112.dp matching normal item preview when item has a photo)
                        val bmp = pageBitmap
                        if (bmp != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(112.dp)
                                    .testTag("beam_tray_showcase_photo")
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = pageItem.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // 2. Item Name (matching normal item preview style)
                        Text(
                            text = pageItem.name.ifBlank { LocalAppStrings.current.untitledItem },
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .testTag("beam_tray_showcase_name")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. High-Contrast Barcode (matching normal item preview dimensions)
                        HighContrastBarcodeCard(
                            barcodeNumber = pageItem.barcode,
                            barHeight = 96.dp,
                            verticalPadding = 8.dp,
                            textSpacerHeight = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("beam_tray_showcase_barcode")
                        )
                    }
                }

                if (items.size > 1) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .testTag("beam_tray_showcase_dots")
                        ) {
                            items.forEachIndexed { idx, _ ->
                                val selected = idx == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                        .clickable {
                                            scope.launch {
                                                pagerState.animateScrollToPage(idx)
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RenameDeviceDialog(
    currentName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by remember { mutableStateOf(currentName) }

    InWindowModalOverlay(
        onDismiss = onDismiss,
        horizontalPadding = 20.dp,
        verticalPadding = 12.dp,
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .heightIn(max = maxHeight)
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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RtlContentBlock {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = LocalAppStrings.current.registerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = LocalAppStrings.current.renameRegisterHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val trimmedName = newName.trim()
                val isValidName = trimmedName.length in
                    com.example.mesh.NearbyMeshManager.MIN_DEVICE_NAME_LENGTH..com.example.mesh.NearbyMeshManager.MAX_DEVICE_NAME_LENGTH
                RtlContentBlock {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { raw ->
                            val normalized = normalizeToWesternDigits(raw)
                            if (normalized.length <= com.example.mesh.NearbyMeshManager.MAX_DEVICE_NAME_LENGTH) {
                                newName = normalized
                            }
                        },
                        label = { Text(LocalAppStrings.current.deviceNameLabel) },
                        singleLine = true,
                        isError = trimmedName.isNotEmpty() && !isValidName,
                        supportingText = {
                            Text(
                                text = if (!isValidName) {
                                    if (LocalIsArabic.current) "يجب أن يكون الاسم من 3 إلى 12 حرفاً (${isolateLtr("${trimmedName.length}/12")})"
                                    else "Name must be 3 to 12 characters (${trimmedName.length}/12)"
                                } else {
                                    if (LocalIsArabic.current) "${isolateLtr("${trimmedName.length}/12")} حرف"
                                    else "${trimmedName.length}/12 characters"
                                }
                            )
                        },
                        textStyle = LocalTextStyle.current.copy(
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .testTag("device_name_input")
                    )
                }
                RtlContentBlock(isArabic = LocalIsArabic.current) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(LocalAppStrings.current.cancel)
                    }
                    Button(
                        onClick = { if (isValidName) onConfirm(trimmedName) },
                        enabled = isValidName,
                        modifier = Modifier.testTag("save_device_name_button")
                    ) {
                        Text(LocalAppStrings.current.save)
                    }
                }
                }
            }
        }
    }
}

@Composable
fun BeamItemModal(
    item: BarcodeItem,
    connectedPeers: Map<String, String>,
    isMeshEnabled: Boolean,
    selectedCurrency: String = "IQD",
    isAdminMode: Boolean = false,
    onBeamToPeer: (endpointId: String?, targetName: String?, restrictSavingAndScreenshots: Boolean) -> Unit,
    onOpenMeshSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    var restrictReceiverSaveAndScreenshot by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("beam_item_modal"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RtlContentBlock(isArabic = LocalIsArabic.current) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (LocalIsArabic.current) 8.dp else 0.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = LocalAppStrings.current.beamBarcode,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_beam_item_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = LocalAppStrings.current.close)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Barcode Preview Card
                HighContrastBarcodeCard(
                    barcodeNumber = item.barcode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Item info
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Barcode: ${item.barcode}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            style = LocalTextStyle.current.copy(
                                textDirection = TextDirection.Ltr
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.price.isNotBlank()) {
                            Text(
                                text = "${item.price} $selectedCurrency",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDirection = TextDirection.Ltr
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (isAdminMode) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .clickable {
                                ScanSoundPlayer.playSoftClick()
                                restrictReceiverSaveAndScreenshot = !restrictReceiverSaveAndScreenshot
                            }
                            .testTag("beam_item_restrict_receiver_row")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = LocalAppStrings.current.viewOnly,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = restrictReceiverSaveAndScreenshot,
                                onCheckedChange = {
                                    ScanSoundPlayer.triggerSelectionHaptic()
                                    restrictReceiverSaveAndScreenshot = it
                                },
                                colors = highContrastSwitchColors(),
                                modifier = Modifier.testTag("beam_item_restrict_receiver_toggle")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(12.dp))

                if (!isMeshEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = LocalAppStrings.current.meshTurnedOff,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenMeshSettings,
                            modifier = Modifier.testTag("enable_mesh_for_beam_button")
                        ) {
                            Icon(Icons.Default.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(LocalAppStrings.current.turnOnMesh)
                        }
                    }
                } else if (connectedPeers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = LocalAppStrings.current.noRegistersConnected,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = LocalAppStrings.current.bringAnotherDeviceHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Text(
                        text = LocalAppStrings.current.selectDestinationRegister,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Broadcast Option
                    Button(
                        onClick = { onBeamToPeer(null, null, isAdminMode && restrictReceiverSaveAndScreenshot) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .testTag("broadcast_to_all_button")
                    ) {
                        Icon(Icons.Default.NearMe, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${LocalAppStrings.current.broadcastToAll} (${isolateLtr(connectedPeers.size.toString())})",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Individual Peers
                    val beamPeersScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .verticalScroll(beamPeersScrollState),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        connectedPeers.entries.forEach { peer ->
                            OutlinedButton(
                                onClick = { onBeamToPeer(peer.key, peer.value, isAdminMode && restrictReceiverSaveAndScreenshot) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .testTag("beam_to_peer_${peer.key}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wrapContentHeight(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Devices,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = formatSendToPeer(LocalIsArabic.current, peer.value),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.NearMe,
                                        contentDescription = "Send",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun IncomingBarcodeReviewDialog(
    payloads: List<SharedBarcodePayload>,
    selectedCurrency: String = "IQD",
    existingBarcodes: Set<String> = emptySet(),
    onSaveNewItems: ((List<SharedBarcodePayload>) -> Unit)? = null,
    onAccept: (SharedBarcodePayload) -> Unit,
    onDismiss: () -> Unit
) {
    if (payloads.isEmpty()) return

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { payloads.size }
    )
    val coroutineScope = rememberCoroutineScope()
    val currentIndex = pagerState.currentPage.coerceIn(0, payloads.lastIndex)
    val currentPayload = payloads[currentIndex]
    val hasBarcode = currentPayload.barcode.isNotBlank()
    val hasText = currentPayload.name.isNotBlank()
    val isRestricted = currentPayload.restrictSavingAndScreenshots
    val anyHasBarcode = remember(payloads) { payloads.any { it.barcode.isNotBlank() } }
    val anySaveableBarcode = remember(payloads) {
        payloads.any { it.barcode.isNotBlank() && !it.restrictSavingAndScreenshots }
    }
    val newSaveablePayloads = remember(payloads, existingBarcodes) {
        val seen = HashSet<String>()
        payloads.filter { p ->
            val clean = p.barcode.trim()
            !p.restrictSavingAndScreenshots &&
                clean.isNotEmpty() &&
                clean !in existingBarcodes &&
                seen.add(clean)
        }
    }
    val pagerHeight = if (anyHasBarcode) 304.dp else 172.dp
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        val activityWindow = remember(context) { context.findActivity()?.window }

        DisposableEffect(isRestricted, dialogWindow, activityWindow) {
            val prevActivitySecure = activityWindow?.attributes?.flags?.let {
                (it and WindowManager.LayoutParams.FLAG_SECURE) != 0
            } ?: false

            if (isRestricted) {
                dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                activityWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                if (!prevActivitySecure) {
                    activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            onDispose {
                dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                if (!prevActivitySecure) {
                    activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
                .widthIn(max = 500.dp)
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("incoming_barcode_review_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            tonalElevation = 8.dp,
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when {
                                        hasBarcode && hasText -> "Received Beam"
                                        hasBarcode -> "Received Barcode"
                                        else -> "Received Message"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (payloads.size > 1) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.testTag("incoming_beam_counter_badge")
                                    ) {
                                        Text(
                                            text = formatProgressOf(LocalIsArabic.current, currentIndex + 1, payloads.size),
                                            fontFamily = if (LocalIsArabic.current) null else JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = formatFromSender(LocalIsArabic.current, currentPayload.senderDeviceName.ifBlank { LocalAppStrings.current.peerRegister }),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Fixed-height Horizontal Pager so cards never jitter when swiping between varying item names/notes
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pagerHeight)
                        .testTag("incoming_barcode_pager")
                ) { page ->
                    val pagePayload = payloads.getOrElse(page) { currentPayload }
                    val pageCleanBarcode = pagePayload.barcode.trim()
                    val pageHasBarcode = pageCleanBarcode.isNotBlank()
                    val pageHasText = pagePayload.name.isNotBlank()
                    val pageRestricted = pagePayload.restrictSavingAndScreenshots
                    val pageAlreadyExists = pageHasBarcode && pageCleanBarcode in existingBarcodes

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        if (pageRestricted) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .testTag("incoming_restricted_beam_badge")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = LocalAppStrings.current.viewOnlyBanner,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Compact Scannable Barcode Card Preview (leaves more room for item details)
                        if (pageHasBarcode) {
                            HighContrastBarcodeCard(
                                barcodeNumber = pagePayload.barcode,
                                barHeight = 92.dp,
                                verticalPadding = 12.dp,
                                textSpacerHeight = 6.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Uniform-height Item / Text Details with internal scroll for extra-long names or notes
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (pageAlreadyExists) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.testTag("incoming_already_exists_badge")
                                    ) {
                                        Text(
                                            text = LocalAppStrings.current.alreadyInCatalog,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (pageHasText) {
                                    Text(
                                        text = pagePayload.name,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            textDirection = TextDirection.ContentOrRtl
                                        ),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (pagePayload.price.isNotBlank()) {
                                    Text(
                                        text = "Price: ${pagePayload.price} $selectedCurrency",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.Ltr
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (pagePayload.categoryName.isNotBlank()) {
                                    Text(
                                        text = "Category: ${pagePayload.categoryName}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.ContentOrRtl
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (pagePayload.notes.isNotBlank()) {
                                    Text(
                                        text = "Notes: ${pagePayload.notes}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.ContentOrRtl
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                // Pager Dot Indicators when multiple barcodes were received (swiping navigates)
                if (payloads.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            payloads.forEachIndexed { idx, _ ->
                                val selected = idx == currentIndex
                                Box(
                                    modifier = Modifier
                                        .size(if (selected) 8.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        )
                                        .clickable {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(idx)
                                            }
                                        }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Action Buttons
                RtlContentBlock(isArabic = LocalIsArabic.current) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .wrapContentHeight()
                            .testTag("dismiss_incoming_barcode_button")
                    ) {
                        Text(LocalAppStrings.current.close)
                    }

                    if (anySaveableBarcode) {
                        val newCount = newSaveablePayloads.size
                        if (newCount > 0) {
                            Button(
                                onClick = {
                                    if (onSaveNewItems != null) {
                                        onSaveNewItems(newSaveablePayloads)
                                    } else {
                                        onAccept(newSaveablePayloads.first())
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .wrapContentHeight()
                                    .testTag("accept_incoming_barcode_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (payloads.size > 1) formatSaveNewCount(LocalIsArabic.current, newCount) else LocalAppStrings.current.saveToCatalog,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = {},
                                enabled = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .wrapContentHeight()
                                    .testTag("accept_incoming_barcode_button")
                            ) {
                                Text(
                                    text = if (payloads.size > 1) LocalAppStrings.current.allInCatalog else LocalAppStrings.current.alreadyInCatalog,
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

@Composable
fun ReceivedBeamHistoryModal(
    history: List<SharedBarcodePayload>,
    selectedCurrency: String = "IQD",
    onSelectPayload: (SharedBarcodePayload) -> Unit,
    onDeletePayload: (SharedBarcodePayload) -> Unit,
    onClearAll: () -> Unit,
    onBack: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onBack)

    val dateFormatter = remember {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    }

    InWindowModalOverlay(
        onDismiss = onDismiss,
        horizontalPadding = 16.dp,
        verticalPadding = 14.dp,
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .fillMaxHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("received_beam_history_modal"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("back_from_received_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Mesh",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = LocalAppStrings.current.receivedHistory,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = if (LocalIsArabic.current) TextAlign.End else TextAlign.Start,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (LocalIsArabic.current) 8.dp else 0.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (history.isNotEmpty()) {
                            TextButton(
                                onClick = onClearAll,
                                modifier = Modifier.testTag("clear_received_history_button")
                            ) {
                                Text(
                                    text = LocalAppStrings.current.clearAction,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_received_history_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Spacer(modifier = Modifier.height(12.dp))

                if (history.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = LocalAppStrings.current.noReceivedBeamsYet,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = LocalAppStrings.current.receivedBeamsEmptyHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = history,
                            key = { "${it.timestamp}_${it.barcode}_${it.name}_${it.senderDeviceName}" }
                        ) { entry ->
                            val hasBarcode = entry.barcode.isNotBlank()
                            val hasText = entry.name.isNotBlank()
                            val formattedTime = remember(entry.timestamp) {
                                try {
                                    dateFormatter.format(Date(entry.timestamp))
                                } catch (_: Exception) {
                                    ""
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight()
                                    .clickable { onSelectPayload(entry) }
                                    .testTag("received_history_card_${entry.timestamp}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .wrapContentHeight()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = entry.senderDeviceName.ifBlank { LocalAppStrings.current.peerRegister },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            if (formattedTime.isNotBlank()) {
                                                Text(
                                                    text = "• $formattedTime",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        if (hasText) {
                                            Text(
                                                text = entry.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    textDirection = TextDirection.ContentOrRtl
                                                ),
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        if (hasBarcode) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.QrCode,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = entry.barcode,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 12.sp,
                                                    style = LocalTextStyle.current.copy(
                                                        textDirection = TextDirection.Ltr
                                                    ),
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (entry.price.isNotBlank()) {
                                                    Text(
                                                        text = "• ${entry.price} $selectedCurrency",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            textDirection = TextDirection.Ltr
                                                        ),
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { onDeletePayload(entry) },
                                        modifier = Modifier.testTag("delete_history_item_${entry.timestamp}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete history entry",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .testTag("back_to_mesh_bottom_button")
                ) {
                    Text(LocalAppStrings.current.backToMesh)
                }
            }
        }
    }
}



