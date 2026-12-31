package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BarcodeItem
import com.example.data.CategoryEntity
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatDeleteItemConfirm
import com.example.ui.i18n.formatProgressOf
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.HighContrastBarcodeCard
import com.example.util.ScanSoundPlayer
import com.example.util.VisualFeatureExtractor
import com.example.util.formatPrice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ItemDetailModal(
    item: BarcodeItem,
    orderedItems: List<BarcodeItem> = listOf(item),
    categories: List<CategoryEntity> = emptyList(),
    priceEnabled: Boolean = false,
    selectedCurrency: String = "IQD",
    notesEnabled: Boolean = false,
    onFocusedItemChanged: (BarcodeItem) -> Unit = {},
    onDismiss: () -> Unit,
    onEdit: (BarcodeItem) -> Unit,
    onDelete: (BarcodeItem) -> Unit,
    onRemoveImage: (BarcodeItem) -> Unit = {},
    onBeam: (BarcodeItem) -> Unit = {},
    isAdminMode: Boolean = false,
    onOpenItemMaintenance: (BarcodeItem) -> Unit = {}
) {
    // One-way swipe lock for the modal session: dragging down past a short threshold locks the panel
    // so the user cannot swipe pages or exit except by holding the top-right X button (550ms) or locking the phone.
    var isSwipeLocked by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (!isSwipeLocked) {
            onDismiss()
        }
    }
    DismissOnScreenOffOrStopEffect(onDismiss = onDismiss)

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val dragOffsetY = remember { Animatable(0f) }
    var rawDragAccum by remember { mutableFloatStateOf(0f) }
    val lockThresholdPx = with(density) { 36.dp.toPx() }
    val maxPullPx = with(density) { 48.dp.toPx() }

    val categoryIconByName = remember(categories) {
        categories.associate { cat ->
            cat.name.trim().lowercase() to CategoryIconOption.iconForKey(cat.iconKey)
        }
    }

    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }
    // Freeze the sequence of item IDs when opening the detail modal so background usageCount
    // updates (e.g. under MOST_USED sort order) never reshuffle pages mid-session.
    val sessionItemIds = remember {
        val baseIds = orderedItems.map { it.id }
        if (baseIds.contains(item.id)) baseIds else listOf(item.id)
    }

    val pagerItems = remember(orderedItems, sessionItemIds, item) {
        val byId = orderedItems.associateBy { it.id }
        val resolved = sessionItemIds.mapNotNull { id ->
            byId[id] ?: if (item.id == id) item else null
        }
        resolved.ifEmpty { listOf(item) }
    }

    val initialIndex = remember(sessionItemIds) {
        sessionItemIds.indexOf(item.id).coerceAtLeast(0)
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { pagerItems.size }
    )

    val currentItem = pagerItems.getOrElse(pagerState.currentPage) { item }
    val settledItem = pagerItems.getOrElse(pagerState.settledPage) { currentItem }

    LaunchedEffect(pagerState.settledPage, settledItem.id) {
        onFocusedItemChanged(settledItem)
    }

    var copiedMessage by remember { mutableStateOf<String?>(null) }
    var itemPendingDelete by remember { mutableStateOf<BarcodeItem?>(null) }
    var notePopupItem by remember { mutableStateOf<BarcodeItem?>(null) }
    var isPianoMode by remember { mutableStateOf(false) }
    val pianoHoldProgress = remember { Animatable(0f) }
    var activePianoKey by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(activePianoKey) {
        if (activePianoKey != null) {
            delay(180L)
            activePianoKey = null
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        isPianoMode = false
        pianoHoldProgress.snapTo(0f)
    }

    DisposableEffect(Unit) {
        onDispose {
            isPianoMode = false
        }
    }

    val activityWindow = remember(context) {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) break
            ctx = ctx.baseContext
        }
        (ctx as? Activity)?.window
    }
    var isBrightnessBoosted by remember { mutableStateOf(false) }
    var brightnessRestoreJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val savedOriginalBrightness = remember { mutableStateOf<Float?>(null) }

    fun applyBrightnessBoost() {
        val window = activityWindow ?: return
        brightnessRestoreJob?.cancel()
        brightnessRestoreJob = null
        val attrs = window.attributes
        if (savedOriginalBrightness.value == null) {
            savedOriginalBrightness.value = attrs.screenBrightness
        }
        attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
        window.attributes = attrs
        isBrightnessBoosted = true
    }

    fun restoreBrightnessImmediately() {
        brightnessRestoreJob?.cancel()
        brightnessRestoreJob = null
        val original = savedOriginalBrightness.value
        val window = activityWindow
        if (original != null && window != null) {
            val attrs = window.attributes
            attrs.screenBrightness = original
            window.attributes = attrs
        }
        savedOriginalBrightness.value = null
        isBrightnessBoosted = false
    }

    DisposableEffect(activityWindow) {
        onDispose {
            restoreBrightnessImmediately()
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        restoreBrightnessImmediately()
    }

    LaunchedEffect(copiedMessage) {
        if (copiedMessage != null) {
            delay(1800)
            copiedMessage = null
        }
    }

    fun copyToClipboard(label: String, value: String, feedback: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
        ScanSoundPlayer.playSoftClick()
        copiedMessage = feedback
    }

    val activeNoteItem = notePopupItem
    if (activeNoteItem != null) {
        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { notePopupItem = null },
            title = {
                RtlContentBlock(isArabic = isArabic) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = activeNoteItem.name.ifBlank { strings.itemNoteTitle },
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("detail_item_note_dialog_content")
                    ) {
                        Text(
                            text = activeNoteItem.notes,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    copyToClipboard("Note", activeNoteItem.notes, strings.noteCopied)
                                }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { notePopupItem = null },
                    modifier = Modifier.testTag("close_note_dialog_button")
                ) {
                    Text(strings.close)
                }
            }
        )
        }
    }

    val pendingDelete = itemPendingDelete
    if (pendingDelete != null) {
        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(
                        text = strings.deleteItemTitle,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(
                        text = formatDeleteItemConfirm(isArabic, pendingDelete.name, pendingDelete.barcode),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        itemPendingDelete = null
                        onDelete(pendingDelete)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_single_item_button")
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
        }
    }

    val activity = remember(context) {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) break
            ctx = ctx.baseContext
        }
        ctx as? Activity
    }

    DisposableEffect(currentItem.restrictSavingAndScreenshots, activity) {
        val isRestricted = currentItem.restrictSavingAndScreenshots
        val prevSecure = activity?.window?.attributes?.flags?.let {
            (it and WindowManager.LayoutParams.FLAG_SECURE) != 0
        } ?: false

        if (isRestricted) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else if (!prevSecure) {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        onDispose {
            if (!prevSecure) {
                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (!isSwipeLocked) {
                        onDismiss()
                    }
                }
            )
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .wrapContentHeight()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .animateModalSurfaceEntrance(onDragDismiss = null)
                .pointerInput(lockThresholdPx, maxPullPx) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            rawDragAccum = 0f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            val next = (rawDragAccum + dragAmount).coerceAtLeast(0f)
                            if (next > 0f || rawDragAccum > 0f) {
                                change.consume()
                                rawDragAccum = next
                                if (!isSwipeLocked && rawDragAccum >= lockThresholdPx) {
                                    isSwipeLocked = true
                                    ScanSoundPlayer.playSoftClick()
                                }
                                scope.launch {
                                    dragOffsetY.snapTo((next * 0.55f).coerceAtMost(maxPullPx))
                                }
                            }
                        },
                        onDragCancel = {
                            rawDragAccum = 0f
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onDragEnd = {
                            if (!isSwipeLocked && rawDragAccum >= lockThresholdPx) {
                                isSwipeLocked = true
                                ScanSoundPlayer.playSoftClick()
                            }
                            rawDragAccum = 0f
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    )
                }
                .graphicsLayer {
                    translationY = dragOffsetY.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)),
            tonalElevation = 0.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header row: Category badge (left), Item counter badge "5 of 120" (center), Lock indicator & Close button (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isPianoMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isPianoMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .pointerInput(isPianoMode, isSwipeLocked) {
                                    if (isSwipeLocked) return@pointerInput
                                    detectTapGestures(
                                        onTap = {
                                            if (isPianoMode) {
                                                isPianoMode = false
                                                ScanSoundPlayer.playSoftClick()
                                            }
                                        },
                                        onPress = {
                                            if (isPianoMode) return@detectTapGestures
                                            var unlocked = false
                                            val holdJob = scope.launch {
                                                try {
                                                    pianoHoldProgress.snapTo(0f)
                                                    delay(1000L)
                                                    pianoHoldProgress.animateTo(
                                                        targetValue = 1f,
                                                        animationSpec = tween(durationMillis = 4000, easing = LinearEasing)
                                                    )
                                                    unlocked = true
                                                    ScanSoundPlayer.triggerHapticFeedback(durationMs = 45L, amplitude = 200)
                                                    ScanSoundPlayer.playPianoNote(7)
                                                    isPianoMode = true
                                                    pianoHoldProgress.snapTo(0f)
                                                    copiedMessage = if (isArabic) "اضغط على الباركود للعزف!" else "Tap across the barcode to play!"
                                                } catch (_: CancellationException) {
                                                }
                                            }
                                            tryAwaitRelease()
                                            if (!unlocked) {
                                                holdJob.cancel()
                                                scope.launch { pianoHoldProgress.snapTo(0f) }
                                            }
                                        }
                                    )
                                }
                                .testTag("detail_item_counter_badge")
                        ) {
                            Box(contentAlignment = Alignment.BottomStart) {
                                Text(
                                    text = if (isPianoMode) {
                                        if (isArabic) "♪ بيانو" else "♪ Piano"
                                    } else {
                                        formatProgressOf(isArabic, pagerState.currentPage + 1, pagerItems.size)
                                    },
                                    fontFamily = if (isArabic || isPianoMode) null else JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                                    ),
                                    color = if (isPianoMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                                if (!isPianoMode && pianoHoldProgress.value > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(pianoHoldProgress.value.coerceIn(0f, 1f))
                                            .height(2.dp)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }

                        if (currentItem.category.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Text(
                                    text = currentItem.category,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (currentItem.restrictSavingAndScreenshots) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.testTag("detail_confidential_badge")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = strings.confidential,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (isSwipeLocked) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("detail_swipe_lock_badge")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "Swipe Locked",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = strings.locked,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (isAdminMode) {
                            val holdProgress = remember { Animatable(0f) }
                            val ringColor = MaterialTheme.colorScheme.primary
                            val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .pointerInput(isSwipeLocked, currentItem.id) {
                                        if (isSwipeLocked) return@pointerInput
                                        detectTapGestures(
                                            onPress = {
                                                val holdJob = scope.launch {
                                                    try {
                                                        holdProgress.snapTo(0f)
                                                        holdProgress.animateTo(
                                                            targetValue = 1f,
                                                            animationSpec = tween(
                                                                durationMillis = 550,
                                                                easing = LinearEasing
                                                            )
                                                        )
                                                        ScanSoundPlayer.triggerHapticFeedback(durationMs = 35L, amplitude = 190)
                                                        ScanSoundPlayer.playSoftClick()
                                                        onOpenItemMaintenance(currentItem)
                                                    } catch (_: CancellationException) {
                                                        // Released before hold completed
                                                    }
                                                }
                                                tryAwaitRelease()
                                                if (holdJob.isActive) {
                                                    holdJob.cancel()
                                                    scope.launch {
                                                        holdProgress.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = tween(durationMillis = 150)
                                                        )
                                                    }
                                                }
                                            }
                                        )
                                    }
                                    .testTag("detail_admin_maintenance_shortcut_button")
                            ) {
                                val progress = holdProgress.value
                                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                    if (progress > 0.01f) {
                                        val strokeWidth = 2.5.dp.toPx()
                                        drawCircle(
                                            color = trackColor,
                                            style = Stroke(width = strokeWidth)
                                        )
                                        drawArc(
                                            color = ringColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f * progress,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = "Hold to open Item Maintenance",
                                    tint = if (isSwipeLocked) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    } else if (progress > 0.01f) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        val closeHoldProgress = remember { Animatable(0f) }
                        val closeRingColor = MaterialTheme.colorScheme.error
                        val closeTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .pointerInput(isSwipeLocked, onDismiss) {
                                    if (!isSwipeLocked) {
                                        detectTapGestures(onTap = { onDismiss() })
                                    } else {
                                        detectTapGestures(
                                            onPress = {
                                                var completed = false
                                                val holdJob = scope.launch {
                                                    try {
                                                        closeHoldProgress.snapTo(0f)
                                                        closeHoldProgress.animateTo(
                                                            targetValue = 1f,
                                                            animationSpec = tween(
                                                                durationMillis = 550,
                                                                easing = LinearEasing
                                                            )
                                                        )
                                                        completed = true
                                                        ScanSoundPlayer.triggerHapticFeedback(durationMs = 35L, amplitude = 190)
                                                        onDismiss()
                                                    } catch (_: CancellationException) {
                                                    }
                                                }
                                                tryAwaitRelease()
                                                if (!completed) {
                                                    holdJob.cancel()
                                                    scope.launch { closeHoldProgress.snapTo(0f) }
                                                    copiedMessage = strings.holdXToClose
                                                }
                                            }
                                        )
                                    }
                                }
                                .testTag("close_detail_modal_button")
                        ) {
                            val closeProgress = closeHoldProgress.value
                            if (isSwipeLocked) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                                    val strokePx = 2.5.dp.toPx()
                                    drawCircle(
                                        color = closeTrackColor,
                                        style = Stroke(width = strokePx)
                                    )
                                    if (closeProgress > 0.01f) {
                                        drawArc(
                                            color = closeRingColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f * closeProgress,
                                            useCenter = false,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isSwipeLocked) "Hold to close" else "Close",
                                tint = if (isSwipeLocked && closeProgress > 0.01f) closeRingColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                val compactPagerMinHeight = remember(priceEnabled, notesEnabled) {
                    286.dp + (if (priceEnabled || notesEnabled) 24.dp else 0.dp)
                }

                // Swipeable HorizontalPager with compact, steady minimum height (locks when isSwipeLocked is true)
                HorizontalPager(
                    state = pagerState,
                    key = { index -> pagerItems[index].id },
                    userScrollEnabled = !isSwipeLocked,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = compactPagerMinHeight)
                        .testTag("item_detail_horizontal_pager")
                ) { pageIndex ->
                    val pageItem = pagerItems[pageIndex]
                    val pageImagePath = pageItem.imagePath

                    var pageBitmap by remember(pageItem.id, pageImagePath) {
                        mutableStateOf<ImageBitmap?>(VisualFeatureExtractor.peekCachedImageBitmap(pageImagePath))
                    }

                    if (pageImagePath.isNotBlank() && pageBitmap == null) {
                        LaunchedEffect(pageItem.id, pageImagePath) {
                            pageBitmap = VisualFeatureExtractor.loadImageBitmapAsync(pageImagePath)
                        }
                    }

                    val fallbackCategoryIcon = remember(pageItem.category, categoryIconByName) {
                        val cleanCat = pageItem.category.trim().lowercase()
                        if (cleanCat.isNotEmpty()) {
                            categoryIconByName[cleanCat] ?: CategoryIconOption.GENERAL.icon
                        } else {
                            Icons.Default.ShoppingBasket
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        // Compact 112.dp media container: shows photo if available, or Category Icon centered
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .size(112.dp)
                                .testTag("detail_item_media_container")
                        ) {
                            val bmp = pageBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = pageItem.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .testTag("detail_item_category_icon_fallback"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = fallbackCategoryIcon,
                                        contentDescription = pageItem.category.ifBlank { pageItem.name },
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(50.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Tapping the name copies the name to the clipboard
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    copyToClipboard("Item Name", pageItem.name, strings.nameCopied)
                                }
                                .padding(horizontal = 8.dp, vertical = 1.dp)
                                .testTag("detail_item_name_copy")
                        ) {
                            Text(
                                text = pageItem.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    textDirection = TextDirection.ContentOrRtl
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val formattedPrice = if (priceEnabled && pageItem.price.isNotBlank()) {
                            remember(pageItem.price, selectedCurrency) {
                                formatPrice(pageItem.price, selectedCurrency)
                            }
                        } else {
                            ""
                        }
                        val hasPriceBadge = formattedPrice.isNotBlank()
                        val hasNoteChip = notesEnabled && pageItem.notes.isNotBlank()

                        if (hasPriceBadge || hasNoteChip) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (hasPriceBadge) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .clickable {
                                                copyToClipboard("Price", formattedPrice, strings.priceCopied)
                                            }
                                            .testTag("detail_item_price_badge")
                                    ) {
                                        Text(
                                            text = formattedPrice,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                textDirection = TextDirection.Ltr
                                            ),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                if (hasNoteChip) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .clickable {
                                                ScanSoundPlayer.playSoftClick()
                                                notePopupItem = pageItem
                                            }
                                            .testTag("detail_item_notes_card")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.StickyNote2,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = strings.viewNote,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact reserved fixed-height sub-row (20.dp) so showing/hiding copy feedback
                        // causes zero layout shift while keeping the title-to-barcode gap tight.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp)
                                .testTag("detail_copy_feedback_slot"),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = copiedMessage != null,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = copiedMessage ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // High-Contrast Barcode to Scan — tap copies (or plays note in Piano Mode), hold (550ms) boosts brightness
                        Box(modifier = Modifier.fillMaxWidth()) {
                            HighContrastBarcodeCard(
                                barcodeNumber = pageItem.barcode,
                                barHeight = 96.dp,
                                verticalPadding = 8.dp,
                                textSpacerHeight = 4.dp,
                                modifier = Modifier
                                    .then(
                                        if (isBrightnessBoosted || isPianoMode) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .pointerInput(pageItem.barcode, isPianoMode) {
                                        if (isPianoMode) {
                                            detectTapGestures(
                                                onTap = { offset ->
                                                    val widthPx = size.width.coerceAtLeast(1)
                                                    val noteIdx = ((offset.x / widthPx.toFloat()) * 8f).toInt().coerceIn(0, 7)
                                                    activePianoKey = noteIdx
                                                    ScanSoundPlayer.playPianoNote(noteIdx)
                                                }
                                            )
                                        } else {
                                            detectTapGestures(
                                                onPress = {
                                                    var boostTriggered = false
                                                    val holdJob = scope.launch {
                                                        delay(550L)
                                                        boostTriggered = true
                                                        ScanSoundPlayer.triggerHapticFeedback(durationMs = 35L, amplitude = 190)
                                                        ScanSoundPlayer.playSoftClick()
                                                        applyBrightnessBoost()
                                                    }
                                                    val released = tryAwaitRelease()
                                                    if (!boostTriggered) {
                                                        holdJob.cancel()
                                                        if (released) {
                                                            copyToClipboard("Barcode", pageItem.barcode, strings.barcodeCopied)
                                                        }
                                                    } else {
                                                        brightnessRestoreJob?.cancel()
                                                        brightnessRestoreJob = scope.launch {
                                                            delay(3000L)
                                                            restoreBrightnessImmediately()
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    .testTag("high_contrast_barcode_card")
                            )
                            val pianoKey = activePianoKey
                            if (isPianoMode && pianoKey != null) {
                                Row(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                ) {
                                    for (k in 0..7) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .background(
                                                    if (k == pianoKey) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                                    else Color.Transparent
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { itemPendingDelete = currentItem },
                        enabled = !isSwipeLocked,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.42f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("delete_item_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = strings.delete,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.delete, maxLines = 1, softWrap = false)
                    }

                    FilledTonalButton(
                        onClick = { onBeam(currentItem) },
                        enabled = !isSwipeLocked,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("detail_beam_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sensors,
                            contentDescription = strings.beam,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.beam, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    Button(
                        onClick = { onEdit(currentItem) },
                        enabled = !isSwipeLocked,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_item_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = strings.edit,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.edit, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
