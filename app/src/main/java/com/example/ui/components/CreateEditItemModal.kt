package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import android.graphics.Matrix
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Icecream
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RiceBowl
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BarcodeItem
import com.example.data.CategoryEntity
import com.example.ui.CreateDraftState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.BarcodeDecoderUtil
import com.example.util.ScanSoundPlayer
import com.example.util.VisualFeatureExtractor
import com.example.util.normalizeToWesternDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val NutsCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "NutsAcorn",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Stem and acorn/nut cap
        path(fill = SolidColor(Color.Black)) {
            moveTo(11.2f, 2.5f)
            lineTo(12.8f, 2.5f)
            lineTo(12.8f, 5f)
            curveTo(16.5f, 5.2f, 19f, 7.5f, 19f, 10.5f)
            lineTo(5f, 10.5f)
            curveTo(5f, 7.5f, 7.5f, 5.2f, 11.2f, 5f)
            close()
        }
        // Nut body tapering down
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.5f, 12f)
            lineTo(17.5f, 12f)
            curveTo(17.5f, 16.8f, 15f, 20.2f, 12f, 21.5f)
            curveTo(9f, 20.2f, 6.5f, 16.8f, 6.5f, 12f)
            close()
        }
    }.build()
}

private val BreadCategoryVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "BreadLoaf",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Rounded bread loaf crown & base
        path(fill = SolidColor(Color.Black)) {
            moveTo(4.5f, 11f)
            curveTo(3f, 9.5f, 3.5f, 5f, 8.5f, 4.5f)
            curveTo(10.5f, 4.2f, 13.5f, 4.2f, 15.5f, 4.5f)
            curveTo(20.5f, 5f, 21f, 9.5f, 19.5f, 11f)
            lineTo(19f, 20f)
            lineTo(5f, 20f)
            close()
        }
    }.build()
}

enum class CategoryIconOption(val key: String, val icon: ImageVector) {
    DAIRY_CHEESE("DAIRY_CHEESE", DairyCheeseCategoryVector),
    RICE("RICE", Icons.Default.RiceBowl),
    SOUP("SOUP", Icons.Default.SoupKitchen),
    FROZEN("FROZEN", Icons.Default.AcUnit),
    BREAD("BREAD", BreadCategoryVector),
    BAKERY("BAKERY", Icons.Default.BakeryDining),
    DRINKS("DRINKS", Icons.Default.LocalDrink),
    COFFEE("COFFEE", Icons.Default.LocalCafe),
    PRODUCE("PRODUCE", Icons.Default.Eco),
    SNACKS("SNACKS", Icons.Default.Fastfood),
    ICECREAM("ICECREAM", Icons.Default.Icecream),
    CLEANING("CLEANING", Icons.Default.CleaningServices),
    WHITE_GOODS("WHITE_GOODS", WhiteGoodsCategoryVector),
    GLASSES("GLASSES", GlassesCategoryVector),
    ACCESSORIES("ACCESSORIES", AccessoriesCategoryVector),
    MAKEUP("MAKEUP", MakeupCategoryVector),
    COSMETICS("COSMETICS", CosmeticsCategoryVector),
    PARFUME("PARFUME", ParfumeCategoryVector),
    CANDLE("CANDLE", CandleCategoryVector),
    TISSUE("TISSUE", TissueCategoryVector),
    TOOLS("TOOLS", Icons.Default.Handyman),
    TOYS("TOYS", Icons.Default.Toys),
    PETS("PETS", Icons.Default.Pets),
    NUTS("NUTS", NutsCategoryVector),
    TEMPORARY("TEMPORARY", Icons.Default.HourglassBottom),
    PHARMACY("PHARMACY", Icons.Default.LocalPharmacy),
    TRASH_BIN("TRASH_BIN", Icons.Default.Delete),
    GENERAL("GENERAL", Icons.Default.Category);

    companion object {
        fun iconForKey(key: String): ImageVector =
            when {
                key.equals("TRASH_BIN", ignoreCase = true) ||
                    key.equals("TRASH", ignoreCase = true) ||
                    key.equals("DELETE", ignoreCase = true) -> Icons.Default.Delete
                else -> entries.find { it.key.equals(key, ignoreCase = true) }?.icon ?: Icons.Default.Category
            }
    }
}

internal fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, _, _ ->
                decoder.isMutableRequired = true
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun CreateEditItemModal(
    editingItem: BarcodeItem?,
    draft: CreateDraftState,
    categories: List<CategoryEntity>,
    priceEnabled: Boolean = false,
    selectedCurrency: String = "IQD",
    notesEnabled: Boolean = false,
    onUpdateDraft: ((CreateDraftState) -> CreateDraftState) -> Unit,
    onDismiss: () -> Unit,
    onRequestScanBarcode: () -> Unit,
    onSave: (
        existingId: Long?,
        name: String,
        barcode: String,
        price: String,
        notes: String,
        category: String,
        bitmap: Bitmap?,
        existingImagePath: String?,
        existingVectorCsv: String?,
        restrictSavingAndScreenshots: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    val scope = rememberCoroutineScope()

    var validationError by remember { mutableStateOf<String?>(null) }
    var showRemoveImageConfirm by remember { mutableStateOf(false) }
    var showImageEditorDialog by remember { mutableStateOf(false) }

    val currentBitmapForEdit = draft.selectedBitmap
    if (showImageEditorDialog && currentBitmapForEdit != null) {
        CropAndRotateImageDialog(
            initialBitmap = currentBitmapForEdit,
            onDismiss = { showImageEditorDialog = false },
            onApply = { editedBitmap ->
                showImageEditorDialog = false
                ScanSoundPlayer.playSoftClick()
                onUpdateDraft { it.copy(selectedBitmap = editedBitmap, isPhotoModified = true) }
            }
        )
    }

    if (showRemoveImageConfirm) {
        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { showRemoveImageConfirm = false },
            title = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(strings.removeImageTitle, modifier = Modifier.fillMaxWidth())
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(strings.removeImageBody, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRemoveImageConfirm = false
                        ScanSoundPlayer.playItemDeleted()
                        onUpdateDraft { it.copy(selectedBitmap = null, isPhotoModified = true) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_remove_draft_image_button")
                ) {
                    Text(strings.remove)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveImageConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
        }
    }

    val itemName = draft.itemName
    val barcodeNumber = draft.barcodeNumber
    val itemPrice = draft.price
    val itemNotes = draft.notes
    val selectedCategory = draft.selectedCategory
    val showNewCategoryInput = draft.showNewCategoryInput
    val newCategoryName = draft.newCategoryName
    val selectedBitmap = draft.selectedBitmap
    val restrictSavingAndScreenshots = draft.restrictSavingAndScreenshots

    // Upload Product Image Launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val cropped = withContext(Dispatchers.IO) {
                    val bmp = loadBitmapFromUri(context, uri)
                    bmp?.let { VisualFeatureExtractor.centerCropSquare(it, 220) }
                }
                if (cropped != null) {
                    onUpdateDraft { it.copy(selectedBitmap = cropped, isPhotoModified = true) }
                }
            }
        }
    }

    // Scan Barcode from Saved Image Launcher (plays beep sound on scan)
    val barcodeImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    loadBitmapFromUri(context, uri)
                }
                if (bmp != null) {
                    val decoded = BarcodeDecoderUtil.decodeFromBitmap(bmp)
                    if (!decoded.isNullOrBlank()) {
                        ScanSoundPlayer.playScanSuccess()
                        onUpdateDraft { it.copy(barcodeNumber = decoded) }
                        validationError = null
                    } else {
                        ScanSoundPlayer.playActionError()
                        validationError = strings.noBarcodeInImage
                    }
                } else {
                    ScanSoundPlayer.playActionError()
                    validationError = strings.couldNotLoadImage
                }
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            val cropped = VisualFeatureExtractor.centerCropSquare(bmp, 220)
            onUpdateDraft { it.copy(selectedBitmap = cropped, isPhotoModified = true) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            takePictureLauncher.launch(null)
        }
    }

    val formScrollState = rememberScrollState()
    val fieldTopOffsetsPx = rememberFieldTopOffsetMap<String>()
    var focusedFieldKey by remember { mutableStateOf<String?>(null) }
    val isKeyboardOpen by rememberKeyboardOpenState()

    val nameBringIntoViewRequester = remember { BringIntoViewRequester() }
    val barcodeBringIntoViewRequester = remember { BringIntoViewRequester() }
    val priceBringIntoViewRequester = remember { BringIntoViewRequester() }
    val notesBringIntoViewRequester = remember { BringIntoViewRequester() }

    SmoothKeyboardScrollRestoreEffect(
        focusedFieldKey = focusedFieldKey,
        onClearFocusedField = { focusedFieldKey = null },
        scrollState = formScrollState,
        fieldTopOffsetsPx = fieldTopOffsetsPx,
        isKeyboardOpen = isKeyboardOpen,
        topClearanceDp = 8.dp
    )

    // Rendered as an in-window overlay instead of a separate OS Dialog window so switching
    // to another app to copy info and returning never detaches, flickers, or resets the form,
    // and WindowInsets.ime animates natively at 60/120Hz with zero jitter.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime)),
        contentAlignment = Alignment.Center
    ) {
        val maxModalHeight = (maxHeight - 16.dp).coerceAtLeast(240.dp)
        val modalBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
        val crispBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.26f)
        val subtleDividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = crispBorderColor,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
        )
        val secondaryButtonColors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
        val secondaryButtonBorder = BorderStroke(1.dp, crispBorderColor)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(max = maxModalHeight)
                .wrapContentHeight()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .animateModalSurfaceEntrance(onDragDismiss = onDismiss)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, modalBorderColor),
            tonalElevation = 0.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Pinned Sticky Header Row (Title + Close X button)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingItem == null) strings.createItem else strings.editItem,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = if (isArabic) TextAlign.End else TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (isArabic) 8.dp else 0.dp)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_create_modal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                    color = subtleDividerColor
                )

                // Scrollable Form Body (middle content only)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(formScrollState)
                ) {
                    RtlContentBlock(isArabic = isArabic) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    // Item Name
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { newText ->
                            val normalized = normalizeToWesternDigits(newText)
                            onUpdateDraft { it.copy(itemName = normalized) }
                            validationError = null
                        },
                        label = { Text(strings.itemName) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        textStyle = LocalTextStyle.current.copy(
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                fieldTopOffsetsPx["NAME"] = coords.positionInParent().y.toInt()
                            }
                            .bringIntoViewRequester(nameBringIntoViewRequester)
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    focusedFieldKey = "NAME"
                                }
                            }
                            .testTag("item_name_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Barcode Number with Camera Scan & Saved Image Scan
                    OutlinedTextField(
                        value = barcodeNumber,
                        onValueChange = { newCode ->
                            val normalized = normalizeToWesternDigits(newCode)
                            onUpdateDraft { it.copy(barcodeNumber = normalized) }
                            validationError = null
                        },
                        label = { Text(strings.barcodeNumber) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        textStyle = LocalTextStyle.current.copy(
                            textDirection = TextDirection.Ltr
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onRequestScanBarcode,
                                    modifier = Modifier.testTag("scan_barcode_into_form_button")
                                ) {
                                    Icon(
                                        imageVector = BarcodeScannerIcon,
                                        contentDescription = strings.scanBarcodeWithCameraDesc,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        barcodeImagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("scan_barcode_from_image_form_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ImageSearch,
                                        contentDescription = strings.scanBarcodeFromSavedImageDesc,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { coords ->
                                fieldTopOffsetsPx["BARCODE"] = coords.positionInParent().y.toInt()
                            }
                            .bringIntoViewRequester(barcodeBringIntoViewRequester)
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    focusedFieldKey = "BARCODE"
                                }
                            }
                            .testTag("barcode_number_input")
                    )

                    if (priceEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = itemPrice,
                            onValueChange = { newPrice ->
                                val filtered = normalizeToWesternDigits(newPrice).filter { ch ->
                                    ch.isDigit() || ch == ',' || ch == '.' || ch == ' '
                                }
                                onUpdateDraft { it.copy(price = filtered) }
                            },
                            label = { Text(strings.price) },
                            placeholder = { Text(strings.pricePlaceholder) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            textStyle = LocalTextStyle.current.copy(
                                textDirection = TextDirection.Ltr
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            trailingIcon = {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 10.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .border(1.dp, crispBorderColor, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = selectedCurrency,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    fieldTopOffsetsPx["PRICE"] = coords.positionInParent().y.toInt()
                                }
                                .bringIntoViewRequester(priceBringIntoViewRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        focusedFieldKey = "PRICE"
                                    }
                                }
                                .testTag("item_price_input")
                        )
                    }

                    if (notesEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = itemNotes,
                            onValueChange = { newNotes ->
                                val normalized = normalizeToWesternDigits(newNotes)
                                onUpdateDraft { it.copy(notes = normalized) }
                            },
                            label = { Text(strings.notes) },
                            placeholder = { Text(strings.notesPlaceholder) },
                            minLines = 1,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = fieldColors,
                            textStyle = LocalTextStyle.current.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    fieldTopOffsetsPx["NOTES"] = coords.positionInParent().y.toInt()
                                }
                                .bringIntoViewRequester(notesBringIntoViewRequester)
                                .onFocusChanged { state ->
                                    if (state.isFocused) {
                                        focusedFieldKey = "NOTES"
                                    }
                                }
                                .testTag("item_notes_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                // Category Selector Card (opens Category Picker & Creation Dialog on press)
                var showCategoryPickerDialog by remember { mutableStateOf(false) }
                val activeCategoryName = remember(selectedCategory, newCategoryName, showNewCategoryInput) {
                    val trimmedNew = newCategoryName.trim()
                    val trimmedSel = selectedCategory.trim()
                    when {
                        showNewCategoryInput && trimmedNew.isNotEmpty() -> trimmedNew
                        trimmedSel.isNotEmpty() -> trimmedSel
                        else -> "All"
                    }
                }
                val activeCategoryIcon = remember(activeCategoryName, categories) {
                    if (activeCategoryName.equals("All", ignoreCase = true)) {
                        Icons.Default.Category
                    } else {
                        val matched = categories.firstOrNull {
                            it.name.equals(activeCategoryName, ignoreCase = true)
                        }
                        if (matched != null) {
                            CategoryIconOption.iconForKey(matched.iconKey)
                        } else {
                            Icons.Default.Category
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, crispBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showCategoryPickerDialog = true }
                        .testTag("create_edit_category_selector_card")
                ) {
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
                            Icon(
                                imageVector = Icons.Default.Category,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.category,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = crispBorderColor
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = activeCategoryIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = activeCategoryName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = strings.chooseCategoryDesc,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (showCategoryPickerDialog) {
                    var pendingNewCatInput by remember(newCategoryName) {
                        mutableStateOf(newCategoryName)
                    }
                    val newCategoryFocusRequester = remember { FocusRequester() }
                    val categoryListScrollState = rememberScrollState()
                    RtlContentBlock(isArabic = isArabic) {
                    AlertDialog(
                        onDismissRequest = { showCategoryPickerDialog = false },
                        title = {
                            RtlContentBlock(isArabic = isArabic) {
                                Text(
                                    text = strings.selectCategory,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        text = {
                            RtlContentBlock(isArabic = isArabic) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 420.dp)
                                    .testTag("create_edit_category_picker_dialog")
                            ) {
                                // Scrollable list of categories above pinned footer
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f, fill = false)
                                        .verticalScroll(categoryListScrollState),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val isAllSelected = selectedCategory.isBlank() && !showNewCategoryInput
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                onUpdateDraft {
                                                    it.copy(
                                                        selectedCategory = "",
                                                        newCategoryName = "",
                                                        showNewCategoryInput = false
                                                    )
                                                }
                                                showCategoryPickerDialog = false
                                            }
                                            .testTag("category_picker_option_All"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isAllSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isAllSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Category,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = strings.allCategory,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isAllSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (isAllSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = strings.selected,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    categories.forEach { cat ->
                                        val isCatSelected =
                                            !showNewCategoryInput && selectedCategory.equals(cat.name, ignoreCase = true)
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    onUpdateDraft {
                                                        it.copy(
                                                            selectedCategory = cat.name,
                                                            newCategoryName = "",
                                                            showNewCategoryInput = false
                                                        )
                                                    }
                                                    showCategoryPickerDialog = false
                                                }
                                                .testTag("category_picker_option_${cat.name}"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isCatSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                            border = BorderStroke(
                                                width = 1.dp,
                                                color = if (isCatSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(
                                                        imageVector = CategoryIconOption.iconForKey(cat.iconKey),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = cat.name,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            textDirection = TextDirection.ContentOrRtl
                                                        ),
                                                        fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (isCatSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = strings.selected,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 10.dp, bottom = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )

                                // Pinned bottom section: "Create new" input & side-by-side "Create new" + "Close" buttons
                                OutlinedTextField(
                                    value = pendingNewCatInput,
                                    onValueChange = { newCat ->
                                        pendingNewCatInput = normalizeToWesternDigits(newCat)
                                    },
                                    label = { Text(strings.createNew) },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(newCategoryFocusRequester)
                                        .testTag("create_item_new_category_input")
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val clean = pendingNewCatInput.trim()
                                            if (clean.isNotEmpty()) {
                                                onUpdateDraft {
                                                    it.copy(
                                                        newCategoryName = clean,
                                                        selectedCategory = clean,
                                                        showNewCategoryInput = true
                                                    )
                                                }
                                                showCategoryPickerDialog = false
                                            } else {
                                                try {
                                                    newCategoryFocusRequester.requestFocus()
                                                } catch (_: Exception) {
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("create_item_confirm_new_category_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = strings.createNew,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { showCategoryPickerDialog = false },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("close_category_picker_dialog_button")
                                    ) {
                                        Text(strings.close)
                                    }
                                }
                            }
                            }
                        },
                        confirmButton = {},
                        dismissButton = null
                    )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Product Image (Tap thumbnail to Crop & Rotate when an image is selected)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, crispBorderColor),
                        modifier = Modifier
                            .size(84.dp)
                            .clickable {
                                if (selectedBitmap != null) {
                                    ScanSoundPlayer.playSoftClick()
                                    showImageEditorDialog = true
                                } else {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            }
                            .testTag("edit_item_image_thumbnail")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val bmp = selectedBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = strings.productImageDesc,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Crop,
                                        contentDescription = strings.cropOrRotateImageDesc,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else {
                                AbstractGroceriesThumbnail(
                                    variantIndex = barcodeNumber.hashCode(),
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            colors = secondaryButtonColors,
                            border = secondaryButtonBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.uploadImage)
                        }

                        OutlinedButton(
                            onClick = {
                                val hasCamPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCamPerm) {
                                    takePictureLauncher.launch(null)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            colors = secondaryButtonColors,
                            border = secondaryButtonBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("camera_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.camera)
                        }

                        if (selectedBitmap != null) {
                            OutlinedButton(
                                onClick = {
                                    showRemoveImageConfirm = true
                                },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("remove_item_image_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = strings.removeImage,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.removeImage)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Restrict Sync toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, crispBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RtlContentBlock(isArabic = isArabic) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    ScanSoundPlayer.playSoftClick()
                                    onUpdateDraft { it.copy(restrictSavingAndScreenshots = !it.restrictSavingAndScreenshots) }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (restrictSavingAndScreenshots) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = if (restrictSavingAndScreenshots) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = strings.restrictSync,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Switch(
                                checked = restrictSavingAndScreenshots,
                                onCheckedChange = { checked ->
                                    ScanSoundPlayer.playSoftClick()
                                    onUpdateDraft { it.copy(restrictSavingAndScreenshots = checked) }
                                },
                                colors = highContrastSwitchColors(),
                                modifier = Modifier.testTag("confidential_item_switch")
                            )
                        }
                    }
                }

                    validationError?.let { errorText ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                    color = subtleDividerColor
                )

                // Pinned Sticky Bottom Row (Cancel + Save)
                RtlContentBlock(isArabic = isArabic) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        colors = secondaryButtonColors,
                        border = secondaryButtonBorder,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_create_button")
                    ) {
                        Text(strings.cancel)
                    }

                    Button(
                        onClick = {
                            if (itemName.isBlank()) {
                                ScanSoundPlayer.playActionError()
                                validationError = strings.enterItemNameError
                                return@Button
                            }
                            if (barcodeNumber.isBlank()) {
                                ScanSoundPlayer.playActionError()
                                validationError = strings.enterOrScanBarcodeError
                                return@Button
                            }
                            val finalCat = if (showNewCategoryInput && newCategoryName.isNotBlank()) {
                                newCategoryName.trim()
                            } else {
                                selectedCategory.trim()
                            }
                            onSave(
                                editingItem?.id,
                                itemName,
                                barcodeNumber,
                                itemPrice,
                                itemNotes,
                                finalCat,
                                if (draft.isPhotoModified) selectedBitmap else null,
                                if (selectedBitmap != null) editingItem?.imagePath else null,
                                if (selectedBitmap != null) editingItem?.featureVectorCsv else null,
                                restrictSavingAndScreenshots
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_item_button")
                    ) {
                        Text(
                            text = strings.save,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
internal fun CropAndRotateImageDialog(
    initialBitmap: Bitmap,
    onDismiss: () -> Unit,
    onApply: (Bitmap) -> Unit
) {
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var cropZoom by remember { mutableFloatStateOf(1f) }
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }

    val previewBitmap = remember(initialBitmap, rotationDegrees, cropZoom, panOffsetX, panOffsetY) {
        transformAndCropSquareBitmap(
            source = initialBitmap,
            rotationDegrees = rotationDegrees,
            cropZoom = cropZoom,
            normalizedPanX = panOffsetX,
            normalizedPanY = panOffsetY
        )
    }

    val cropStrings = LocalAppStrings.current
    val cropIsArabic = LocalIsArabic.current
    RtlContentBlock(isArabic = cropIsArabic) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock(isArabic = cropIsArabic) {
                Text(
                    text = cropStrings.cropAndRotateImage,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("image_editor_dialog"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .size(200.dp)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextZoom = (cropZoom * zoom).coerceIn(1f, 2.5f)
                                cropZoom = nextZoom
                                if (nextZoom > 1.01f) {
                                    val sensitivity = 1f / (200f * nextZoom)
                                    panOffsetX = (panOffsetX - pan.x * sensitivity).coerceIn(-1f, 1f)
                                    panOffsetY = (panOffsetY - pan.y * sensitivity).coerceIn(-1f, 1f)
                                } else {
                                    panOffsetX = 0f
                                    panOffsetY = 0f
                                }
                            }
                        }
                ) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = cropStrings.editedImagePreviewDesc,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            ScanSoundPlayer.playSoftClick()
                            rotationDegrees = (rotationDegrees + 90) % 360
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("image_editor_rotate_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.RotateRight,
                            contentDescription = cropStrings.rotate90,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(cropStrings.rotate90)
                    }

                    OutlinedButton(
                        onClick = {
                            ScanSoundPlayer.playSoftClick()
                            cropZoom = if (cropZoom < 1.25f) 1.35f else 1f
                            panOffsetX = 0f
                            panOffsetY = 0f
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("image_editor_crop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Crop,
                            contentDescription = cropStrings.tightCrop,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (cropZoom > 1.02f) cropStrings.resetCrop else cropStrings.tightCrop)
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    RtlContentBlock(isArabic = cropIsArabic) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cropStrings.cropZoom,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${(cropZoom * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Slider(
                        value = cropZoom,
                        onValueChange = { newZoom ->
                            cropZoom = newZoom.coerceIn(1f, 2.5f)
                            if (cropZoom <= 1.01f) {
                                panOffsetX = 0f
                                panOffsetY = 0f
                            }
                        },
                        valueRange = 1f..2.5f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("image_editor_crop_slider")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(previewBitmap) },
                modifier = Modifier.testTag("image_editor_apply_button")
            ) {
                Text(cropStrings.apply, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("image_editor_cancel_button")
            ) {
                Text(cropStrings.cancel)
            }
        }
    )
    }
}

private fun transformAndCropSquareBitmap(
    source: Bitmap,
    rotationDegrees: Int,
    cropZoom: Float,
    normalizedPanX: Float,
    normalizedPanY: Float,
    targetSize: Int = 220
): Bitmap {
    return try {
        val rotated = if (rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate((rotationDegrees % 360).toFloat()) }
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }
        val baseSide = minOf(rotated.width, rotated.height).coerceAtLeast(1)
        val safeZoom = cropZoom.coerceIn(1f, 2.5f)
        val cropSide = (baseSide / safeZoom).toInt().coerceIn(16, baseSide)
        val maxOffsetX = (rotated.width - cropSide).coerceAtLeast(0)
        val maxOffsetY = (rotated.height - cropSide).coerceAtLeast(0)
        val centerX = maxOffsetX * 0.5f
        val centerY = maxOffsetY * 0.5f
        val startX = (centerX + normalizedPanX * centerX).toInt().coerceIn(0, maxOffsetX)
        val startY = (centerY + normalizedPanY * centerY).toInt().coerceIn(0, maxOffsetY)
        val cropped = Bitmap.createBitmap(rotated, startX, startY, cropSide, cropSide)
        if (cropped.width == targetSize && cropped.height == targetSize) {
            cropped
        } else {
            Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
        }
    } catch (_: Exception) {
        VisualFeatureExtractor.centerCropSquare(source, targetSize)
    }
}


