package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BarcodeItem
import com.example.data.CategoryEntity
import com.example.mesh.AdminMaintenanceCommand
import com.example.mesh.KnownMeshPeer
import com.example.mesh.MaintenanceCommandType
import com.example.mesh.PeerAckRecord
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatDismissCallBody
import com.example.ui.i18n.formatItemsFoundCount
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.BarcodeDecoderUtil
import com.example.util.ScanSoundPlayer
import com.example.util.normalizeToWesternDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AdminItemMaintenanceSection(
    maintenanceCommands: List<AdminMaintenanceCommand>,
    allItems: List<BarcodeItem>,
    categories: List<CategoryEntity> = emptyList(),
    knownMeshPeers: List<KnownMeshPeer> = emptyList(),
    initialTargetBarcode: String? = null,
    onIssueDeleteCommand: (String, Boolean) -> Unit,
    onIssueOverwriteCommand: (
        oldBarcode: String,
        newBarcode: String?,
        newName: String?,
        newCategory: String?,
        newPrice: String?,
        newNotes: String?,
        applyLocally: Boolean
    ) -> Unit,
    onCancelMaintenanceCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current

    // Active sub-tool tab: 0 = Delete Command, 1 = Edit / Overwrite Command
    var activeTab by remember(initialTargetBarcode) {
        mutableIntStateOf(if (!initialTargetBarcode.isNullOrBlank()) 1 else 0)
    }

    // Apply command locally on Admin's own catalog as well (default TRUE)
    var applyLocally by remember { mutableStateOf(true) }

    // Delete inputs
    var deleteTargetBarcode by remember(initialTargetBarcode) {
        mutableStateOf(initialTargetBarcode?.trim().orEmpty())
    }
    var deleteInputError by remember { mutableStateOf<String?>(null) }

    // Unified Edit / Overwrite inputs
    var overwriteOldBarcode by remember(initialTargetBarcode) {
        mutableStateOf(initialTargetBarcode?.trim().orEmpty())
    }
    var editBarcodeEnabled by remember { mutableStateOf(false) }
    var editNameEnabled by remember { mutableStateOf(false) }
    var editCategoryEnabled by remember { mutableStateOf(false) }
    var editPriceEnabled by remember { mutableStateOf(false) }
    var editNotesEnabled by remember { mutableStateOf(false) }

    var overwriteNewBarcode by remember { mutableStateOf("") }
    var overwriteNewName by remember { mutableStateOf("") }
    var overwriteNewCategory by remember { mutableStateOf("") }
    var overwriteNewPrice by remember { mutableStateOf("") }
    var overwriteNewNotes by remember { mutableStateOf("") }
    var overwriteInputError by remember { mutableStateOf<String?>(null) }

    val matchedLocalItem = remember(overwriteOldBarcode, allItems) {
        val clean = overwriteOldBarcode.trim()
        if (clean.isEmpty()) null
        else allItems.firstOrNull { it.barcode.trim().equals(clean, ignoreCase = true) }
    }

    // Auto pre-fill local item values whenever target barcode matches a local item
    var lastPrefilledItemId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(matchedLocalItem?.id) {
        val matched = matchedLocalItem
        if (matched != null && matched.id != lastPrefilledItemId) {
            lastPrefilledItemId = matched.id
            overwriteNewName = matched.name
            overwriteNewCategory = matched.category
            overwriteNewPrice = matched.price
            overwriteNewNotes = matched.notes
        } else if (matched == null) {
            lastPrefilledItemId = null
        }
    }

    // Overlays
    var activeScanTarget by remember { mutableStateOf<String?>(null) } // "DELETE", "OVERWRITE_OLD", "OVERWRITE_NEW"
    var activePickerTarget by remember { mutableStateOf<String?>(null) } // "DELETE", "OVERWRITE_OLD", "OVERWRITE_NEW"
    var activeGalleryTarget by remember { mutableStateOf<String?>(null) } // "DELETE", "OVERWRITE_OLD", "OVERWRITE_NEW"
    var commandPendingCancel by remember { mutableStateOf<AdminMaintenanceCommand?>(null) }

    val barcodeGalleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = activeGalleryTarget
        activeGalleryTarget = null
        if (uri != null && target != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    loadBitmapFromUri(context, uri)
                }
                if (bmp != null) {
                    val decoded = BarcodeDecoderUtil.decodeFromBitmap(bmp)
                    if (!decoded.isNullOrBlank()) {
                        val cleanCode = normalizeToWesternDigits(decoded.trim())
                        when (target) {
                            "DELETE" -> {
                                deleteTargetBarcode = cleanCode
                                deleteInputError = null
                            }
                            "OVERWRITE_OLD" -> {
                                overwriteOldBarcode = cleanCode
                                overwriteInputError = null
                            }
                            "OVERWRITE_NEW" -> {
                                overwriteNewBarcode = cleanCode
                                overwriteInputError = null
                            }
                        }
                        ScanSoundPlayer.playScanSuccess()
                    } else {
                        ScanSoundPlayer.playActionError()
                        if (target == "DELETE") {
                            deleteInputError = strings.noBarcodeInImage
                        } else {
                            overwriteInputError = strings.noBarcodeInImage
                        }
                    }
                } else {
                    ScanSoundPlayer.playActionError()
                    if (target == "DELETE") {
                        deleteInputError = strings.couldNotLoadImage
                    } else {
                        overwriteInputError = strings.couldNotLoadImage
                    }
                }
            }
        }
    }

    // Command ID selected for viewing receivers in a clean pop-up dialog
    var selectedCommandIdForReceiversPopup by remember { mutableStateOf<String?>(null) }

    val cardShape = RoundedCornerShape(12.dp)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_item_maintenance_container"),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.itemMaintenance,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tab Selector: Delete vs Overwrite
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Delete Tab
                val isDeleteSelected = activeTab == 0
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (activeTab != 0) {
                                deleteTargetBarcode = overwriteOldBarcode.trim()
                                deleteInputError = null
                                activeTab = 0
                            }
                            ScanSoundPlayer.playSoftClick()
                        }
                        .testTag("item_maintenance_tab_delete"),
                    color = if (isDeleteSelected) MaterialTheme.colorScheme.errorContainer else Color.Transparent,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            tint = if (isDeleteSelected) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.deleteItemTab,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isDeleteSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isDeleteSelected) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Overwrite Tab
                val isOverwriteSelected = activeTab == 1
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            if (activeTab != 1) {
                                overwriteOldBarcode = deleteTargetBarcode.trim()
                                overwriteInputError = null
                                activeTab = 1
                            }
                            ScanSoundPlayer.playSoftClick()
                        }
                        .testTag("item_maintenance_tab_overwrite"),
                    color = if (isOverwriteSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = if (isOverwriteSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.editOverwriteTab,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isOverwriteSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isOverwriteSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Sub-Form Content
            if (activeTab == 0) {
                // DELETE FORM
                RtlContentBlock(isArabic = isArabic) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    RtlContentBlock(isArabic = isArabic) {
                        Text(
                            text = strings.targetBarcodeToDelete,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = deleteTargetBarcode,
                        onValueChange = {
                            deleteTargetBarcode = normalizeToWesternDigits(it)
                            deleteInputError = null
                        },
                        placeholder = { Text(strings.enterBarcodePlaceholder) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_maintenance_delete_barcode_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                // Scan barcode from gallery image button
                                IconButton(
                                    onClick = {
                                        activeGalleryTarget = "DELETE"
                                        barcodeGalleryPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.size(32.dp).testTag("delete_barcode_gallery_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ImageSearch,
                                        contentDescription = "Scan barcode from gallery",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Scan with Camera button
                                IconButton(
                                    onClick = { activeScanTarget = "DELETE" },
                                    modifier = Modifier.size(32.dp).testTag("delete_barcode_scan_btn")
                                ) {
                                    Icon(
                                        imageVector = BarcodeScannerIcon,
                                        contentDescription = "Scan",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                // Search from Available Catalog button
                                IconButton(
                                    onClick = { activePickerTarget = "DELETE" },
                                    modifier = Modifier.size(32.dp).testTag("delete_barcode_catalog_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Select from Catalog",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                if (deleteTargetBarcode.isNotEmpty()) {
                                    IconButton(
                                        onClick = { deleteTargetBarcode = "" },
                                        modifier = Modifier.size(32.dp).testTag("delete_barcode_clear_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.error,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )

                    if (deleteInputError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = deleteInputError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                applyLocally = !applyLocally
                                ScanSoundPlayer.playSoftClick()
                            }
                            .padding(vertical = 2.dp)
                            .testTag("item_maintenance_delete_apply_locally_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = applyLocally,
                            onCheckedChange = {
                                applyLocally = it
                                ScanSoundPlayer.playSoftClick()
                            },
                            modifier = Modifier.testTag("item_maintenance_delete_apply_locally_checkbox")
                        )
                        Text(
                            text = strings.alsoApplyOnThisRegister,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val clean = deleteTargetBarcode.trim()
                            if (clean.isEmpty()) {
                                ScanSoundPlayer.playActionError()
                                deleteInputError = strings.enterOrScanBarcodeError
                                return@Button
                            }
                            onIssueDeleteCommand(clean, applyLocally)
                            deleteTargetBarcode = ""
                            if (overwriteOldBarcode.trim().equals(clean, ignoreCase = true)) {
                                overwriteOldBarcode = ""
                            }
                            deleteInputError = null
                            ScanSoundPlayer.playBeamTransferred()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("item_maintenance_issue_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.issueDeleteCall, fontWeight = FontWeight.Bold)
                    }
                }
                }
            } else {
                // UNIFIED EDIT / OVERWRITE FORM
                RtlContentBlock(isArabic = isArabic) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    // Target Item: Current Barcode
                    RtlContentBlock(isArabic = isArabic) {
                        Text(
                            text = strings.currentBarcodeTargetItem,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = overwriteOldBarcode,
                        onValueChange = {
                            overwriteOldBarcode = normalizeToWesternDigits(it)
                            overwriteInputError = null
                        },
                        placeholder = { Text(strings.enterBarcodePlaceholder, maxLines = 1) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_maintenance_overwrite_old_barcode_input"),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        activeGalleryTarget = "OVERWRITE_OLD"
                                        barcodeGalleryPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.size(32.dp).testTag("overwrite_old_gallery_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ImageSearch,
                                        contentDescription = "Scan barcode from gallery",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { activeScanTarget = "OVERWRITE_OLD" },
                                    modifier = Modifier.size(32.dp).testTag("overwrite_old_scan_btn")
                                ) {
                                    Icon(
                                        imageVector = BarcodeScannerIcon,
                                        contentDescription = "Scan",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { activePickerTarget = "OVERWRITE_OLD" },
                                    modifier = Modifier.size(32.dp).testTag("overwrite_old_catalog_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Select from Catalog",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                if (overwriteOldBarcode.isNotEmpty()) {
                                    IconButton(
                                        onClick = { overwriteOldBarcode = "" },
                                        modifier = Modifier.size(32.dp).testTag("overwrite_old_clear_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )

                    if (matchedLocalItem != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("item_maintenance_matched_local_preview")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(matchedLocalItem.name.ifBlank { "Unnamed item" })
                                        if (matchedLocalItem.category.isNotBlank()) {
                                            append(" • ")
                                            append(matchedLocalItem.category)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDirection = TextDirection.ContentOrRtl
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    RtlContentBlock(isArabic = isArabic) {
                        Text(
                            text = strings.selectFieldsToOverwrite,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    @Composable
                    fun OverwriteFieldChip(
                        label: String,
                        selected: Boolean,
                        tag: String,
                        onToggle: () -> Unit
                    ) {
                        Surface(
                            onClick = {
                                onToggle()
                                overwriteInputError = null
                                ScanSoundPlayer.playSoftClick()
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.testTag(tag)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OverwriteFieldChip(
                            label = strings.fieldBarcode,
                            selected = editBarcodeEnabled,
                            tag = "overwrite_field_chip_barcode"
                        ) { editBarcodeEnabled = !editBarcodeEnabled }

                        OverwriteFieldChip(
                            label = strings.fieldName,
                            selected = editNameEnabled,
                            tag = "overwrite_field_chip_name"
                        ) {
                            val next = !editNameEnabled
                            editNameEnabled = next
                            if (next && overwriteNewName.isBlank() && matchedLocalItem != null) {
                                overwriteNewName = matchedLocalItem.name
                            }
                        }

                        OverwriteFieldChip(
                            label = strings.category,
                            selected = editCategoryEnabled,
                            tag = "overwrite_field_chip_category"
                        ) {
                            val next = !editCategoryEnabled
                            editCategoryEnabled = next
                            if (next && overwriteNewCategory.isBlank() && matchedLocalItem != null) {
                                overwriteNewCategory = matchedLocalItem.category
                            }
                        }

                        OverwriteFieldChip(
                            label = strings.price,
                            selected = editPriceEnabled,
                            tag = "overwrite_field_chip_price"
                        ) {
                            val next = !editPriceEnabled
                            editPriceEnabled = next
                            if (next && overwriteNewPrice.isBlank() && matchedLocalItem != null) {
                                overwriteNewPrice = matchedLocalItem.price
                            }
                        }

                        OverwriteFieldChip(
                            label = strings.fieldNote,
                            selected = editNotesEnabled,
                            tag = "overwrite_field_chip_note"
                        ) {
                            val next = !editNotesEnabled
                            editNotesEnabled = next
                            if (next && overwriteNewNotes.isBlank() && matchedLocalItem != null) {
                                overwriteNewNotes = matchedLocalItem.notes
                            }
                        }
                    }

                    // Dynamic Inputs for Selected Fields
                    if (editBarcodeEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        RtlContentBlock(isArabic = isArabic) {
                            Text(
                                text = strings.newBarcode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = overwriteNewBarcode,
                            onValueChange = {
                                overwriteNewBarcode = normalizeToWesternDigits(it)
                                overwriteInputError = null
                            },
                            placeholder = { Text(strings.enterNewBarcodePlaceholder) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("item_maintenance_overwrite_new_barcode_input"),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            activeGalleryTarget = "OVERWRITE_NEW"
                                            barcodeGalleryPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.size(32.dp).testTag("overwrite_new_gallery_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ImageSearch,
                                            contentDescription = "Scan barcode from gallery",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { activeScanTarget = "OVERWRITE_NEW" },
                                        modifier = Modifier.size(32.dp).testTag("overwrite_new_scan_btn")
                                    ) {
                                        Icon(
                                            imageVector = BarcodeScannerIcon,
                                            contentDescription = "Scan",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { activePickerTarget = "OVERWRITE_NEW" },
                                        modifier = Modifier.size(32.dp).testTag("overwrite_new_catalog_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = "Select from Catalog",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    if (overwriteNewBarcode.isNotEmpty()) {
                                        IconButton(
                                            onClick = { overwriteNewBarcode = "" },
                                            modifier = Modifier.size(32.dp).testTag("overwrite_new_clear_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }

                    if (editNameEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        RtlContentBlock(isArabic = isArabic) {
                            Text(
                                text = strings.newItemName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = overwriteNewName,
                            onValueChange = {
                                overwriteNewName = normalizeToWesternDigits(it)
                                overwriteInputError = null
                            },
                            placeholder = { Text(strings.enterItemNamePlaceholder) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("item_maintenance_overwrite_name_input")
                        )
                    }

                    if (editCategoryEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        RtlContentBlock(isArabic = isArabic) {
                            Text(
                                text = strings.newCategory,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = overwriteNewCategory,
                            onValueChange = {
                                overwriteNewCategory = it
                                overwriteInputError = null
                            },
                            placeholder = { Text(strings.typeOrPickCategoryPlaceholder) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            trailingIcon = if (overwriteNewCategory.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { overwriteNewCategory = "" },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear category",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("item_maintenance_overwrite_category_input")
                        )
                        if (categories.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                categories.forEach { cat ->
                                    val isSelected = overwriteNewCategory.trim().equals(cat.name.trim(), ignoreCase = true)
                                    Surface(
                                        onClick = {
                                            overwriteNewCategory = cat.name
                                            overwriteInputError = null
                                            ScanSoundPlayer.playSoftClick()
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                textDirection = TextDirection.ContentOrRtl
                                            ),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (editPriceEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        RtlContentBlock(isArabic = isArabic) {
                            Text(
                                text = strings.newPrice,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = overwriteNewPrice,
                            onValueChange = { raw ->
                                overwriteNewPrice = normalizeToWesternDigits(raw).filter { ch ->
                                    ch.isDigit() || ch == ',' || ch == '.' || ch == ' '
                                }
                                overwriteInputError = null
                            },
                            placeholder = { Text(strings.enterPriceBlankClears) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                textDirection = TextDirection.Ltr
                            ),
                            trailingIcon = if (overwriteNewPrice.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { overwriteNewPrice = "" },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear price",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("item_maintenance_overwrite_price_input")
                        )
                    }

                    if (editNotesEnabled) {
                        Spacer(modifier = Modifier.height(10.dp))
                        RtlContentBlock(isArabic = isArabic) {
                            Text(
                                text = strings.newNote,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = overwriteNewNotes,
                            onValueChange = {
                                overwriteNewNotes = it
                                overwriteInputError = null
                            },
                            placeholder = { Text(strings.enterNoteBlankClears) },
                            minLines = 2,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                textDirection = TextDirection.ContentOrRtl
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("item_maintenance_overwrite_notes_input")
                        )
                    }

                    if (overwriteInputError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = overwriteInputError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                applyLocally = !applyLocally
                                ScanSoundPlayer.playSoftClick()
                            }
                            .padding(vertical = 2.dp)
                            .testTag("item_maintenance_overwrite_apply_locally_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = applyLocally,
                            onCheckedChange = {
                                applyLocally = it
                                ScanSoundPlayer.playSoftClick()
                            },
                            modifier = Modifier.testTag("item_maintenance_overwrite_apply_locally_checkbox")
                        )
                        Text(
                            text = strings.alsoApplyOnThisRegister,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val cleanOld = overwriteOldBarcode.trim()
                            if (cleanOld.isEmpty()) {
                                ScanSoundPlayer.playActionError()
                                overwriteInputError = strings.enterOrScanBarcodeError
                                return@Button
                            }
                            val anySelected = editBarcodeEnabled ||
                                editNameEnabled ||
                                editCategoryEnabled ||
                                editPriceEnabled ||
                                editNotesEnabled
                            if (!anySelected) {
                                ScanSoundPlayer.playActionError()
                                overwriteInputError = "Select at least one field to overwrite"
                                return@Button
                            }
                            val cleanNewBarcode = if (editBarcodeEnabled) {
                                val nb = overwriteNewBarcode.trim()
                                if (nb.isEmpty()) {
                                    ScanSoundPlayer.playActionError()
                                    overwriteInputError = "Please enter the new barcode"
                                    return@Button
                                }
                                if (nb == cleanOld) {
                                    ScanSoundPlayer.playActionError()
                                    overwriteInputError = "New barcode must be different from current barcode"
                                    return@Button
                                }
                                nb
                            } else null

                            val cleanNewName = if (editNameEnabled) {
                                val nn = overwriteNewName.trim()
                                if (nn.isEmpty()) {
                                    ScanSoundPlayer.playActionError()
                                    overwriteInputError = "New item name cannot be empty"
                                    return@Button
                                }
                                nn
                            } else null

                            val cleanNewCategory = if (editCategoryEnabled) overwriteNewCategory.trim() else null
                            val cleanNewPrice = if (editPriceEnabled) overwriteNewPrice.trim() else null
                            val cleanNewNotes = if (editNotesEnabled) overwriteNewNotes.trim() else null

                            onIssueOverwriteCommand(
                                cleanOld,
                                cleanNewBarcode,
                                cleanNewName,
                                cleanNewCategory,
                                cleanNewPrice,
                                cleanNewNotes,
                                applyLocally
                            )
                            overwriteOldBarcode = ""
                            if (deleteTargetBarcode.trim().equals(cleanOld, ignoreCase = true)) {
                                deleteTargetBarcode = ""
                            }
                            overwriteNewBarcode = ""
                            overwriteNewName = ""
                            overwriteNewCategory = ""
                            overwriteNewPrice = ""
                            overwriteNewNotes = ""
                            editBarcodeEnabled = false
                            editNameEnabled = false
                            editCategoryEnabled = false
                            editPriceEnabled = false
                            editNotesEnabled = false
                            overwriteInputError = null
                            ScanSoundPlayer.playBeamTransferred()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .testTag("item_maintenance_issue_overwrite_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.issueEditCall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            fun hasPeerAcknowledged(cmd: AdminMaintenanceCommand, peer: KnownMeshPeer): Boolean {
                return cmd.acknowledgedPeers.any { ack ->
                    ack.peerPersistentId.equals(peer.peerKey, ignoreCase = true) ||
                        (!peer.nodeToken.isNullOrBlank() && ack.peerPersistentId.equals(peer.nodeToken, ignoreCase = true)) ||
                        ack.peerDisplayName.trim().equals(peer.displayName.trim(), ignoreCase = true)
                }
            }

            fun areAllKnownPeersResponded(cmd: AdminMaintenanceCommand): Boolean {
                return if (knownMeshPeers.isNotEmpty()) {
                    knownMeshPeers.all { peer -> hasPeerAcknowledged(cmd, peer) }
                } else {
                    cmd.acknowledgedPeers.isNotEmpty()
                }
            }

            val respondedCommands = remember(maintenanceCommands, knownMeshPeers) {
                maintenanceCommands.filter { areAllKnownPeersResponded(it) }
            }

            // Active Calls List Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.activeCallsLabel} (${isolateLtr(maintenanceCommands.size.toString())})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (respondedCommands.isNotEmpty()) {
                    Surface(
                        onClick = {
                            respondedCommands.forEach { cmd ->
                                onCancelMaintenanceCommand(cmd.commandId)
                            }
                            ScanSoundPlayer.playItemDeleted()
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("clear_responded_maintenance_calls_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.clearResponded,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (maintenanceCommands.isEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                ) {
                    RtlContentBlock(isArabic = isArabic) {
                        Text(
                            text = strings.noActiveCallsBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    maintenanceCommands.forEach { cmd ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedCommandIdForReceiversPopup = cmd.commandId
                                }
                                .testTag("maintenance_command_card_${cmd.commandId}"),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                // Row 1: Type badge on the left, Dismiss Call button on the right
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Type pill
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (cmd.type == MaintenanceCommandType.DELETE)
                                            MaterialTheme.colorScheme.errorContainer
                                        else
                                            MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = cmd.type.name,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (cmd.type == MaintenanceCommandType.DELETE)
                                                MaterialTheme.colorScheme.onErrorContainer
                                            else
                                                MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }

                                    // Clear "Dismiss Call" button to avoid confusion with deleting an item
                                    Surface(
                                        onClick = {
                                            commandPendingCancel = cmd
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .testTag("cancel_command_btn_${cmd.commandId}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = strings.dismissCall,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = strings.dismissCall,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Row 2: Full-width stacked diff rows for barcode & changed attributes
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (cmd.type == MaintenanceCommandType.DELETE || cmd.newBarcode.isNullOrBlank()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = strings.targetLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                                Text(
                                                    text = cmd.targetBarcode,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        textDirection = TextDirection.Ltr
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        } else {
                                            // Stacked Old -> New barcode rows (full width, never squished vertically)
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        modifier = Modifier.width(38.dp)
                                                    ) {
                                                        Text(
                                                            text = strings.oldLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = cmd.targetBarcode,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            textDirection = TextDirection.Ltr,
                                                            textDecoration = TextDecoration.LineThrough
                                                        ),
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier.width(38.dp)
                                                    ) {
                                                        Text(
                                                            text = strings.newLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = cmd.newBarcode,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            textDirection = TextDirection.Ltr
                                                        ),
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }

                                        if (cmd.type == MaintenanceCommandType.OVERWRITE) {
                                            val changedFields = buildList {
                                                if (cmd.newName != null) {
                                                    add(Triple("Name", cmd.newName, false))
                                                }
                                                if (cmd.newCategory != null) {
                                                    add(Triple("Category", cmd.newCategory.ifBlank { "(clear)" }, false))
                                                }
                                                if (cmd.newPrice != null) {
                                                    add(Triple("Price", cmd.newPrice.ifBlank { "(clear)" }, true))
                                                }
                                                if (cmd.newNotes != null) {
                                                    add(Triple("Note", cmd.newNotes.ifBlank { "(clear)" }, false))
                                                }
                                            }
                                            if (changedFields.isNotEmpty()) {
                                                HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                )
                                                changedFields.forEachIndexed { idx, (label, value, isMono) ->
                                                    if (idx > 0) {
                                                        HorizontalDivider(
                                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        Text(
                                                            text = value,
                                                            fontFamily = if (isMono) JetBrainsMonoFontFamily else null,
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                textDirection = if (isMono) TextDirection.Ltr else TextDirection.ContentOrRtl
                                                            ),
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (value == "(clear)")
                                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                            else
                                                                MaterialTheme.colorScheme.onSurface,
                                                            maxLines = if (label == "Note") 3 else 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // Bottom row: Timestamp & Pop-up Receivers Button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val dateStr = remember(cmd.timestamp) {
                                        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(cmd.timestamp))
                                    }
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    val allKnownResponded = areAllKnownPeersResponded(cmd)
                                    val ackGreenBg = Color(0xFF2E7D32).copy(alpha = 0.16f)
                                    val ackGreenBorder = Color(0xFF2E7D32).copy(alpha = 0.75f)
                                    val ackGreenFg = Color(0xFF2E7D32)

                                    Surface(
                                        onClick = {
                                            ScanSoundPlayer.playSoftClick()
                                            selectedCommandIdForReceiversPopup = cmd.commandId
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (allKnownResponded)
                                            ackGreenBg
                                        else
                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            if (allKnownResponded)
                                                ackGreenBorder
                                            else
                                                MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.testTag("view_receivers_btn_${cmd.commandId}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            if (allKnownResponded) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "All known peers acknowledged",
                                                    tint = ackGreenFg,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Text(
                                                text = if (knownMeshPeers.isNotEmpty()) {
                                                    "${cmd.acknowledgedPeers.size}/${knownMeshPeers.size} peer(s) responded"
                                                } else {
                                                    "${cmd.acknowledgedPeers.size} peer(s) responded"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (allKnownResponded)
                                                    ackGreenFg
                                                else
                                                    MaterialTheme.colorScheme.onSurfaceVariant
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

    // Overlay 0: Pop-up Menu / Dialog for Viewing Receivers of a Maintenance Call
    val selectedCommandForPopup = maintenanceCommands.find { it.commandId == selectedCommandIdForReceiversPopup }
    if (selectedCommandForPopup != null) {
        val appliedDoneList = remember(selectedCommandForPopup.acknowledgedPeers) {
            selectedCommandForPopup.acknowledgedPeers.filter { it.isFound }
        }
        val notFoundAckList = remember(selectedCommandForPopup.acknowledgedPeers) {
            selectedCommandForPopup.acknowledgedPeers.filter { !it.isFound }
        }
        val pendingPeersList = remember(selectedCommandForPopup.acknowledgedPeers, knownMeshPeers) {
            knownMeshPeers.filter { peer ->
                selectedCommandForPopup.acknowledgedPeers.none { ack ->
                    ack.peerPersistentId.equals(peer.peerKey, ignoreCase = true) ||
                        (!peer.nodeToken.isNullOrBlank() && ack.peerPersistentId.equals(peer.nodeToken, ignoreCase = true)) ||
                        ack.peerDisplayName.trim().equals(peer.displayName.trim(), ignoreCase = true)
                }
            }
        }

        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { selectedCommandIdForReceiversPopup = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (selectedCommandForPopup.type == MaintenanceCommandType.DELETE)
                            MaterialTheme.colorScheme.errorContainer
                        else
                            MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = selectedCommandForPopup.type.name,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedCommandForPopup.type == MaintenanceCommandType.DELETE)
                                MaterialTheme.colorScheme.onErrorContainer
                            else
                                MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${strings.receiversLabel} (${isolateLtr(selectedCommandForPopup.acknowledgedPeers.size.toString())})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (appliedDoneList.isEmpty() && notFoundAckList.isEmpty() && pendingPeersList.isEmpty()) {
                        Text(
                            text = strings.noRegistersResponded,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Section 1: Applied / Done
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${strings.appliedDoneLabel} (${isolateLtr(appliedDoneList.size.toString())})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                            if (appliedDoneList.isEmpty()) {
                                Text(
                                    text = strings.noneYet,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            } else {
                                appliedDoneList.forEach { ack ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF2E7D32).copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Color(0xFF2E7D32).copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("peer_ack_done_${ack.peerPersistentId}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF2E7D32),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = ack.peerDisplayName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = strings.done,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Section 2: Not Found / Pending
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${strings.notFoundPendingLabel} (${isolateLtr((notFoundAckList.size + pendingPeersList.size).toString())})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (notFoundAckList.isEmpty() && pendingPeersList.isEmpty()) {
                                Text(
                                    text = strings.noneLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            } else {
                                notFoundAckList.forEach { ack ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("peer_ack_not_found_${ack.peerPersistentId}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Info,
                                                    contentDescription = null,
                                                    tint = Color(0xFFE65100),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = ack.peerDisplayName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = strings.notFoundLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFE65100)
                                            )
                                        }
                                    }
                                }

                                pendingPeersList.forEach { peer ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("peer_ack_pending_${peer.peerKey}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Sync,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = peer.displayName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = strings.pendingLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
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
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedCommandIdForReceiversPopup = null },
                    modifier = Modifier.testTag("close_receivers_popup_button")
                ) {
                    Text(strings.close)
                }
            }
        )
        }
    }

    // Overlay 1: Confirmation Dialog for Dismissing Maintenance Command
    val pendingCancel = commandPendingCancel
    if (pendingCancel != null) {
        RtlContentBlock(isArabic = isArabic) {
        AlertDialog(
            onDismissRequest = { commandPendingCancel = null },
            title = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(
                        text = strings.dismissCallTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                RtlContentBlock(isArabic = isArabic) {
                    Text(
                        text = formatDismissCallBody(isArabic, pendingCancel.targetBarcode),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                RtlContentBlock(isArabic = isArabic) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { commandPendingCancel = null },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dismiss_cancel_command_button")
                    ) {
                        Text(strings.keepActive, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            onCancelMaintenanceCommand(pendingCancel.commandId)
                            commandPendingCancel = null
                            ScanSoundPlayer.playItemDeleted()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_cancel_command_button")
                    ) {
                        Text(strings.dismissCall, fontWeight = FontWeight.Bold)
                    }
                }
                }
            },
            dismissButton = null
        )
        }
    }

    // Overlay 2: Catalog Item Barcode Picker Dialog
    val currentPickerTarget = activePickerTarget
    if (currentPickerTarget != null) {
        CatalogBarcodePickerDialog(
            title = when (currentPickerTarget) {
                "DELETE" -> "Select Item to Delete"
                "OVERWRITE_OLD" -> "Select Old Item to Overwrite"
                else -> "Select Replacement Barcode"
            },
            allItems = allItems,
            onDismiss = { activePickerTarget = null },
            onItemSelected = { item ->
                when (currentPickerTarget) {
                    "DELETE" -> {
                        deleteTargetBarcode = item.barcode
                        deleteInputError = null
                    }
                    "OVERWRITE_OLD" -> {
                        overwriteOldBarcode = item.barcode
                        overwriteInputError = null
                    }
                    "OVERWRITE_NEW" -> {
                        overwriteNewBarcode = item.barcode
                        overwriteInputError = null
                    }
                }
                activePickerTarget = null
                ScanSoundPlayer.playScanSuccess()
            }
        )
    }

    // Overlay 3: Camera Barcode Scanner
    val currentScanTarget = activeScanTarget
    if (currentScanTarget != null) {
        BarcodeScannerModal(
            isSecure = false,
            onDismiss = { activeScanTarget = null },
            onBarcodeDetected = { scannedCode ->
                when (currentScanTarget) {
                    "DELETE" -> {
                        deleteTargetBarcode = scannedCode
                        deleteInputError = null
                    }
                    "OVERWRITE_OLD" -> {
                        overwriteOldBarcode = scannedCode
                        overwriteInputError = null
                    }
                    "OVERWRITE_NEW" -> {
                        overwriteNewBarcode = scannedCode
                        overwriteInputError = null
                    }
                }
                activeScanTarget = null
                ScanSoundPlayer.playScanSuccess()
            }
        )
    }
}

@Composable
fun CatalogBarcodePickerDialog(
    title: String,
    allItems: List<BarcodeItem>,
    onDismiss: () -> Unit,
    onItemSelected: (BarcodeItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredItems = remember(searchQuery, allItems) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allItems
        else allItems.filter {
            it.barcode.contains(q, ignoreCase = true) ||
            it.name.contains(q, ignoreCase = true) ||
            it.category.contains(q, ignoreCase = true)
        }
    }

    InWindowModalOverlay(
        onDismiss = onDismiss,
        horizontalPadding = 12.dp,
        verticalPadding = 14.dp,
        contentAlignment = Alignment.TopCenter
    ) {
        val searchFocusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current
        LaunchedEffect(Unit) {
            delay(80)
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .fillMaxHeight(0.85f)
                .modalDragToDismiss(onDismiss)
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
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
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = LocalAppStrings.current.close)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                RtlContentBlock {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(LocalAppStrings.current.searchShortHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = LocalAppStrings.current.clearSearchDesc)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocusRequester)
                            .testTag("catalog_picker_search_input"),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                RtlContentBlock {
                    Text(
                        text = formatItemsFoundCount(LocalIsArabic.current, filteredItems.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (allItems.isEmpty()) LocalAppStrings.current.catalogIsEmpty else LocalAppStrings.current.noMatchingItems,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onItemSelected(item)
                                    }
                                    .testTag("catalog_picker_item_${item.barcode}"),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name.ifBlank { LocalAppStrings.current.untitledItem },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.barcode,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (item.price.isNotBlank()) {
                                        Text(
                                            text = item.price,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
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
