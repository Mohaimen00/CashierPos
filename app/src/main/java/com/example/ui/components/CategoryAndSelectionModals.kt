package com.example.ui.components

import android.Manifest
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.isActive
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
import com.example.mesh.NearbyMeshManager
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatConfirmCategoryAssignBody
import com.example.ui.i18n.formatDeleteAndOverrideBody
import com.example.ui.i18n.formatDeleteCategoryConfirm
import com.example.ui.i18n.formatDeleteSelectedItemsConfirm
import com.example.ui.i18n.formatImportBackupTitle
import com.example.ui.i18n.formatIncludeScanStatsLabel
import com.example.ui.i18n.formatItemsCount
import com.example.ui.i18n.formatMoveItemsToCategoryTitle
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.BarcodeDecoderUtil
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


@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryManagerModal(
    categories: List<CategoryEntity>,
    allItems: List<BarcodeItem>,
    initialSelectedCategory: CategoryEntity? = null,
    onCreateCategory: (name: String, iconKey: String) -> Unit,
    onUpdateCategory: (category: CategoryEntity, newName: String, newIconKey: String) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    onMoveCategoryUp: (CategoryEntity) -> Unit = {},
    onMoveCategoryDown: (CategoryEntity) -> Unit = {},
    onReorderCategories: (List<String>) -> Unit = {},
    onDismiss: () -> Unit
) {
    var editingCategory by remember(initialSelectedCategory, categories) {
        mutableStateOf(
            initialSelectedCategory?.let { init ->
                categories.find { it.id == init.id || it.name.equals(init.name, ignoreCase = true) }
            }
        )
    }

    var localOrderedCategories by remember {
        mutableStateOf(categories)
    }
    var draggingCategoryId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val categoryListState = rememberLazyListState()
    val density = LocalDensity.current
    val autoScrollEdgeZonePx = remember(density) { with(density) { 80.dp.toPx() } }
    val maxAutoScrollPxPerSec = remember(density) { with(density) { 640.dp.toPx() } }

    // Keep local list synchronized with ViewModel updates only when not actively dragging
    LaunchedEffect(categories, draggingCategoryId) {
        if (draggingCategoryId == null) {
            localOrderedCategories = categories
        }
    }

    fun checkAndSwapDraggedCategory(catId: Long) {
        val currentIdx = localOrderedCategories.indexOfFirst { it.id == catId }
        if (currentIdx == -1) return

        val visibleItems = categoryListState.layoutInfo.visibleItemsInfo
        val draggedInfo = visibleItems.firstOrNull { it.key == catId } ?: return
        val draggedCenterY = draggedInfo.offset + (draggedInfo.size / 2f) + dragOffsetY

        // Find the visible category row whose vertical bounds contain the dragged card's live center
        val targetInfo = visibleItems.firstOrNull { info ->
            val keyLong = info.key as? Long ?: return@firstOrNull false
            keyLong != catId &&
                draggedCenterY >= info.offset &&
                draggedCenterY <= (info.offset + info.size)
        } ?: return

        val targetId = targetInfo.key as? Long ?: return
        val targetIdx = localOrderedCategories.indexOfFirst { it.id == targetId }
        if (targetIdx == -1 || targetIdx == currentIdx) return

        val firstVisibleIdx = categoryListState.firstVisibleItemIndex
        val firstVisibleOffset = categoryListState.firstVisibleItemScrollOffset
        val touchesAnchor = draggedInfo.index == firstVisibleIdx || targetInfo.index == firstVisibleIdx

        val mutable = localOrderedCategories.toMutableList()
        val moved = mutable.removeAt(currentIdx)
        mutable.add(targetIdx, moved)
        localOrderedCategories = mutable

        // Compensate dragOffsetY by the exact pixel distance between the two slots so the card stays under the finger
        dragOffsetY += (draggedInfo.offset - targetInfo.offset).toFloat()

        if (touchesAnchor) {
            categoryListState.requestScrollToItem(firstVisibleIdx, firstVisibleOffset)
        }
        ScanSoundPlayer.triggerHapticFeedback(durationMs = 12L, amplitude = 110)
    }

    // Display-synced smooth edge auto-scrolling when dragging near the top or bottom of the list
    LaunchedEffect(draggingCategoryId) {
        val activeId = draggingCategoryId ?: return@LaunchedEffect
        var lastFrameNanos = 0L
        while (isActive && draggingCategoryId == activeId) {
            val frameNanos = withFrameNanos { it }
            val dtSec = if (lastFrameNanos == 0L) {
                0f
            } else {
                ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            }
            lastFrameNanos = frameNanos
            if (dtSec <= 0f) continue

            val layoutInfo = categoryListState.layoutInfo
            val draggedInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeId } ?: continue
            val viewportStart = layoutInfo.viewportStartOffset.toFloat()
            val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
            val draggedTop = draggedInfo.offset + dragOffsetY
            val draggedBottom = draggedTop + draggedInfo.size

            val scrollVelocityPxPerSec = when {
                draggedBottom > viewportEnd - autoScrollEdgeZonePx && categoryListState.canScrollForward -> {
                    val depth = ((draggedBottom - (viewportEnd - autoScrollEdgeZonePx)) / autoScrollEdgeZonePx)
                        .coerceIn(0f, 1.35f)
                    maxAutoScrollPxPerSec * (0.22f + 0.78f * depth * depth)
                }
                draggedTop < viewportStart + autoScrollEdgeZonePx && categoryListState.canScrollBackward -> {
                    val depth = (((viewportStart + autoScrollEdgeZonePx) - draggedTop) / autoScrollEdgeZonePx)
                        .coerceIn(0f, 1.35f)
                    -maxAutoScrollPxPerSec * (0.22f + 0.78f * depth * depth)
                }
                else -> 0f
            }

            if (scrollVelocityPxPerSec != 0f) {
                val deltaPx = scrollVelocityPxPerSec * dtSec
                val consumed = categoryListState.scrollBy(deltaPx)
                if (consumed != 0f) {
                    dragOffsetY += consumed
                    checkAndSwapDraggedCategory(activeId)
                }
            }
        }
    }

    val categoryItemCounts by remember(allItems) {
        derivedStateOf {
            val counts = HashMap<String, Int>(categories.size.coerceAtLeast(8))
            for (item in allItems) {
                val key = item.category.trim().lowercase()
                if (key.isNotEmpty()) {
                    counts[key] = (counts[key] ?: 0) + 1
                }
            }
            counts
        }
    }

    BackHandler {
        if (editingCategory != null) {
            editingCategory = null
        } else {
            onDismiss()
        }
    }

    var categoryPendingDelete by remember { mutableStateOf<CategoryEntity?>(null) }
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current

    val catToDelete = categoryPendingDelete
    if (catToDelete != null) {
        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { categoryPendingDelete = null },
            title = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(strings.deleteCategoryTitle, modifier = Modifier.fillMaxWidth())
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(
                        formatDeleteCategoryConfirm(isArabic, catToDelete.name),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editingCategory?.id == catToDelete.id) {
                            editingCategory = null
                        }
                        onDeleteCategory(catToDelete)
                        categoryPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_category_button")
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryPendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val extraKeyboardPaddingDp = rememberEffectiveKeyboardPaddingDp(constraints.maxHeight)
        val maxCardHeight = (maxHeight - extraKeyboardPaddingDp - 8.dp).coerceAtLeast(220.dp)

        Surface(
            modifier = Modifier
                .padding(bottom = extraKeyboardPaddingDp)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = maxCardHeight)
                .animateModalSurfaceEntrance(onDragDismiss = onDismiss)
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
            AnimatedContent(
                targetState = editingCategory,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)) +
                        slideInVertically(
                            initialOffsetY = { fullHeight -> fullHeight / 14 },
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                        )).togetherWith(
                        fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)) +
                            slideOutVertically(
                                targetOffsetY = { fullHeight -> fullHeight / 14 },
                                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                            )
                    )
                },
                label = "category_manager_subscreen_transition"
            ) { activeCat ->
                if (activeCat == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Pinned Header Row so title and Close button are always visible
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.categories,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = if (isArabic) TextAlign.End else TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = if (isArabic) 8.dp else 0.dp)
                            )
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("close_category_manager_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = strings.close)
                            }
                        }

                        LazyColumn(
                            state = categoryListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 4.dp,
                                bottom = 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(
                                key = "create_category_header",
                                contentType = "create_header"
                            ) {
                                CreateCategoryInputSection(
                                    onCreateCategory = onCreateCategory,
                                    hasExistingCategories = localOrderedCategories.isNotEmpty()
                                )
                            }

                            itemsIndexed(
                                items = localOrderedCategories,
                                key = { _, it -> it.id },
                                contentType = { _, _ -> "category_row" }
                            ) { _, cat ->
                                val itemCount = categoryItemCounts[cat.name.trim().lowercase()] ?: 0
                                val isDraggingThis = draggingCategoryId == cat.id
                                CategoryListItemRow(
                                    category = cat,
                                    itemCount = itemCount,
                                    isDragging = isDraggingThis,
                                    dragOffsetY = if (isDraggingThis) dragOffsetY else 0f,
                                    modifier = if (isDraggingThis) Modifier else Modifier.animateItem(),
                                    onDragStart = {
                                        draggingCategoryId = cat.id
                                        dragOffsetY = 0f
                                        ScanSoundPlayer.triggerHapticFeedback(durationMs = 24L, amplitude = 160)
                                    },
                                    onDragDelta = { deltaY ->
                                        if (draggingCategoryId != cat.id) return@CategoryListItemRow
                                        dragOffsetY += deltaY
                                        checkAndSwapDraggedCategory(cat.id)
                                    },
                                    onDragEnd = {
                                        if (draggingCategoryId == cat.id) {
                                            draggingCategoryId = null
                                            dragOffsetY = 0f
                                            onReorderCategories(localOrderedCategories.map { it.name })
                                            ScanSoundPlayer.triggerHapticFeedback(durationMs = 16L, amplitude = 120)
                                        }
                                    },
                                    onEditCategory = { editingCategory = cat },
                                    onRequestDeleteCategory = { categoryPendingDelete = cat }
                                )
                            }
                        }
                    }
                } else {
                    EditCategorySubPanel(
                        activeCategory = activeCat,
                        onUpdateCategory = { newName, newIconKey ->
                            onUpdateCategory(activeCat, newName, newIconKey)
                            editingCategory = null
                        },
                        onCloseEdit = { editingCategory = null }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCategoryInputSection(
    onCreateCategory: (name: String, iconKey: String) -> Unit,
    hasExistingCategories: Boolean
) {
    var newCategoryName by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf(CategoryIconOption.GENERAL.key) }
    val canCreate by remember {
        derivedStateOf { newCategoryName.isNotBlank() }
    }

    val strings = LocalAppStrings.current
    RtlContentBlock {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = newCategoryName,
            onValueChange = { newCategoryName = normalizeToWesternDigits(it) },
            label = { Text(strings.categoryName) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                textDirection = TextDirection.ContentOrRtl
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_category_name_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryIconOption.entries.forEach { opt ->
                val isSelected = selectedIconKey == opt.key
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("category_icon_option_${opt.key}"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    ),
                    onClick = { selectedIconKey = opt.key }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = opt.icon,
                            contentDescription = opt.key,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                val clean = newCategoryName.trim()
                if (clean.isNotEmpty()) {
                    onCreateCategory(clean, selectedIconKey)
                    newCategoryName = ""
                }
            },
            enabled = canCreate,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_category_submit_button")
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.createCategory, fontWeight = FontWeight.Bold)
        }

        if (hasExistingCategories) {
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
    }
}

@Composable
private fun CategoryListItemRow(
    category: CategoryEntity,
    itemCount: Int,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    modifier: Modifier = Modifier,
    onDragStart: () -> Unit = {},
    onDragDelta: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onEditCategory: () -> Unit,
    onRequestDeleteCategory: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
                shadowElevation = if (isDragging) 10f else 0f
            }
            .pointerInput(category.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount.y)
                    }
                )
            }
            .testTag("manage_category_row_${category.name}"),
        shape = RoundedCornerShape(14.dp),
        color = if (isDragging) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = BorderStroke(
            width = if (isDragging) 1.5.dp else 1.dp,
            color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        onClick = onEditCategory
    ) {
        RtlContentBlock {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .pointerInput(category.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { onDragStart() },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount.y)
                                }
                            )
                        }
                        .testTag("drag_handle_category_${category.name}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DragHandle,
                        contentDescription = "Hold and drag to reorder ${category.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = CategoryIconOption.iconForKey(category.iconKey),
                    contentDescription = category.name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatItemsCount(LocalIsArabic.current, itemCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEditCategory,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("edit_category_${category.name}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = LocalAppStrings.current.editCategory,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRequestDeleteCategory,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_category_${category.name}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = LocalAppStrings.current.delete,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditCategorySubPanel(
    activeCategory: CategoryEntity,
    onUpdateCategory: (newName: String, newIconKey: String) -> Unit,
    onCloseEdit: () -> Unit
) {
    var editCategoryName by remember(activeCategory.id) {
        mutableStateOf(activeCategory.name)
    }
    var editCategoryIconKey by remember(activeCategory.id) {
        mutableStateOf(
            activeCategory.iconKey.takeIf { key ->
                CategoryIconOption.entries.any { it.key.equals(key, ignoreCase = true) }
            } ?: CategoryIconOption.GENERAL.key
        )
    }
    val canSave by remember {
        derivedStateOf { editCategoryName.isNotBlank() }
    }
    val editScrollState = rememberScrollState()

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RtlContentBlock(isArabic = LocalIsArabic.current) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (LocalIsArabic.current) 8.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start)
                ) {
                    Icon(
                        imageVector = CategoryIconOption.iconForKey(editCategoryIconKey),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = LocalAppStrings.current.editCategory,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = onCloseEdit,
                modifier = Modifier.testTag("close_edit_category_button")
            ) {
                Icon(Icons.Default.Close, contentDescription = LocalAppStrings.current.back)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(editScrollState)
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            RtlContentBlock {
            Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = editCategoryName,
                onValueChange = { editCategoryName = normalizeToWesternDigits(it) },
                label = { Text(LocalAppStrings.current.categoryName) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    textDirection = TextDirection.ContentOrRtl
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_category_name_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            RtlContentBlock {
                Text(
                    text = LocalAppStrings.current.categoryIcon,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryIconOption.entries.forEach { opt ->
                    val isSelected = editCategoryIconKey == opt.key
                    Surface(
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("edit_category_icon_${opt.key}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        ),
                        onClick = { editCategoryIconKey = opt.key }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = opt.icon,
                                contentDescription = opt.key,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            RtlContentBlock(isArabic = LocalIsArabic.current) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCloseEdit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("cancel_edit_category_button")
                ) {
                    Text(LocalAppStrings.current.cancel)
                }
                Button(
                    onClick = {
                        val cleanName = editCategoryName.trim()
                        if (cleanName.isNotEmpty()) {
                            onUpdateCategory(cleanName, editCategoryIconKey)
                        }
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_edit_category_button")
                ) {
                    Text(LocalAppStrings.current.saveChanges, fontWeight = FontWeight.Bold)
                }
            }
            }
            }
            }
        }
    }
}

@Composable
fun ConfirmDeleteSelectedDialog(
    selectedCount: Int,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    RtlContentBlock(isArabic = isArabic) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock(isArabic = isArabic) {
                Text(strings.deleteSelectedItemsTitle, modifier = Modifier.fillMaxWidth())
            }
        },
        text = {
            RtlContentBlock(isArabic = isArabic) {
                Text(
                    formatDeleteSelectedItemsConfirm(isArabic, selectedCount),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_multi_delete_button")
            ) {
                Text(strings.delete)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
    }
}

@Composable
fun MoveSelectedToCategoryDialog(
    selectedCount: Int,
    categories: List<CategoryEntity>,
    onMoveToCategory: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    var newCategoryName by remember { mutableStateOf("") }
    var pendingConfirmationCategory by remember { mutableStateOf<String?>(null) }

    val targetCat = pendingConfirmationCategory
    if (targetCat != null) {
        val displayCat = if (targetCat.isBlank()) strings.allNoSpecificCategory else "\"$targetCat\""
        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { pendingConfirmationCategory = null },
            title = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(strings.confirmCategoryAssignTitle, modifier = Modifier.fillMaxWidth())
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(
                        formatConfirmCategoryAssignBody(isArabic, selectedCount, displayCat),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingConfirmationCategory = null
                        onMoveToCategory(targetCat)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("confirm_move_to_category_button")
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirmationCategory = null }) {
                    Text(strings.cancel)
                }
            }
        )
        }
        return
    }

    RtlContentBlock(isArabic = isArabic) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock(isArabic = isArabic) {
                Text(
                    formatMoveItemsToCategoryTitle(isArabic, selectedCount),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            RtlContentBlock(isArabic = isArabic) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Move to 'All' (clear category assignment)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("move_to_category_all"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = { pendingConfirmationCategory = "" }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = CategoryIconOption.GENERAL.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.allNoSpecificCategory,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                categories.forEach { cat ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("move_to_category_${cat.name}"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { pendingConfirmationCategory = cat.name }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = CategoryIconOption.iconForKey(cat.iconKey),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDirection = TextDirection.ContentOrRtl
                                ),
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = normalizeToWesternDigits(it) },
                        label = { Text(strings.newCategory) },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("move_new_category_input")
                    )
                    Button(
                        onClick = {
                            val clean = newCategoryName.trim()
                            if (clean.isNotEmpty()) {
                                pendingConfirmationCategory = clean
                            }
                        },
                        enabled = newCategoryName.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("move_new_category_submit")
                    ) {
                        Text(strings.move)
                    }
                }
            }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
    }
}

@Composable
fun BackupImportModeDialog(
    importedCount: Int,
    scanEventsCount: Int = 0,
    isFromDifferentDevice: Boolean = false,
    defaultIncludeStatistics: Boolean = true,
    onAddToExisting: (includeStatistics: Boolean) -> Unit,
    onOverrideExisting: (includeStatistics: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    var showOverrideConfirm by remember { mutableStateOf(false) }
    var includeStatistics by remember(scanEventsCount, defaultIncludeStatistics) {
        mutableStateOf(scanEventsCount > 0 && defaultIncludeStatistics)
    }

    if (showOverrideConfirm) {
        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { showOverrideConfirm = false },
            title = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(strings.deleteAndOverrideTitle, modifier = Modifier.fillMaxWidth())
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(
                        formatDeleteAndOverrideBody(
                            isArabic = isArabic,
                            importedCount = importedCount,
                            includeStatistics = includeStatistics,
                            scanEventsCount = scanEventsCount
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showOverrideConfirm = false
                        onOverrideExisting(includeStatistics)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_backup_override_button")
                ) {
                    Text(strings.deleteAndOverrideAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverrideConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
        }
        return
    }

    RtlContentBlock(isArabic = isArabic) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock(isArabic = isArabic) {
                Text(formatImportBackupTitle(isArabic, importedCount), modifier = Modifier.fillMaxWidth())
            }
        },
        text = {
            RtlContentBlock(isArabic = isArabic) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.importBackupBody)
                    if (scanEventsCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { includeStatistics = !includeStatistics }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = formatIncludeScanStatsLabel(isArabic, scanEventsCount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (isFromDifferentDevice) {
                                            strings.importStatsOtherRegisterHint
                                        } else {
                                            strings.importStatsSameDeviceHint
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = includeStatistics,
                                    onCheckedChange = { includeStatistics = it },
                                    colors = highContrastSwitchColors(),
                                    modifier = Modifier.testTag("backup_include_statistics_switch")
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { showOverrideConfirm = true },
                    modifier = Modifier.testTag("backup_override_button")
                ) {
                    Text(strings.overrideAction)
                }
                Button(
                    onClick = { onAddToExisting(includeStatistics) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("backup_add_button")
                ) {
                    Text(strings.addToExistingAction)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
    }
}

