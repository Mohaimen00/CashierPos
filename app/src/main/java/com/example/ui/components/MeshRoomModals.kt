package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.mesh.KnownMeshPeer
import com.example.mesh.MeshRoomConfig
import com.example.mesh.MeshRoomMode
import com.example.mesh.MeshRoomSecurity
import com.example.mesh.NearbyMeshManager
import com.example.mesh.ParsedMeshQrPayload
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatLastSeen
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.MeshQrCodeCard
import com.example.util.PasswordSecurityUtil
import com.example.util.ScanSoundPlayer
import com.example.util.normalizeToWesternDigits
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminPinAction {
    SHOW_CASHIER_JOIN,
    SHOW_ADMIN_CLONE
}

private enum class RotateCodeStage {
    IDLE,
    COUNTDOWN,
    READY
}

@Composable
fun MeshRoomSetupModal(
    roomConfig: MeshRoomConfig,
    currentDeviceName: String,
    connectedPeersCount: Int,
    knownMeshPeers: List<KnownMeshPeer>,
    cashierJoinQrPayload: String,
    peerRoomQrPayload: String,
    adminCloneQrPayload: String,
    onCreatePeerRoom: (deviceName: String) -> Boolean,
    onCreateManagedStore: (deviceName: String, localPin: String) -> Result<Unit>,
    onJoinFromQr: (deviceName: String, rawQr: String) -> Result<MeshRoomMode>,
    onJoinByTypedCode: (deviceName: String, rawCode: String) -> Result<MeshRoomMode>,
    onCloneAdminFromQr: (deviceName: String, rawQr: String, newLocalPin: String) -> Result<Unit>,
    onVerifyLocalAdminPin: (String) -> Boolean,
    onUpdateLocalAdminPin: (currentPin: String, newPin: String) -> Boolean,
    onRotateStoreCode: () -> Boolean,
    onLeaveCurrentRoom: () -> Unit,
    onSetPeerBanned: (peerKey: String, banned: Boolean) -> Unit,
    onRemoveKnownMeshPeer: (peerKey: String) -> Unit,
    onEnableMeshAfterSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isArabic = LocalIsArabic.current
    val strings = LocalAppStrings.current
    var nameInput by remember(currentDeviceName) { mutableStateOf(currentDeviceName) }
    val trimmedName = nameInput.trim()
    val isNameValid = trimmedName.length in NearbyMeshManager.MIN_DEVICE_NAME_LENGTH..NearbyMeshManager.MAX_DEVICE_NAME_LENGTH

    var statusError by remember { mutableStateOf<String?>(null) }
    var copiedLabel by remember { mutableStateOf<String?>(null) }

    // Sub-dialogs
    var showCreateStorePinDialog by remember { mutableStateOf(false) }
    var showQrScanner by remember { mutableStateOf(false) }
    var pendingAdminCloneQr by remember { mutableStateOf<String?>(null) }
    var showTypedJoinSection by remember { mutableStateOf(false) }
    var typedCodeInput by remember { mutableStateOf("") }
    var showAdminBackupInput by remember { mutableStateOf(false) }
    var adminBackupInput by remember { mutableStateOf("") }

    var pendingPinAction by remember { mutableStateOf<AdminPinAction?>(null) }
    var activeQrOverlay by remember { mutableStateOf<AdminPinAction?>(null) }
    var showRegistersDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showLeaveConfirmDialog by remember { mutableStateOf(false) }

    // 2-tap Rotate Store Code dropdown with 3-second safety timer
    var showRotateCodeDropdown by remember { mutableStateOf(false) }
    var rotateStage by remember { mutableStateOf(RotateCodeStage.IDLE) }
    var rotateCountdown by remember { mutableIntStateOf(3) }

    LaunchedEffect(rotateStage) {
        when (rotateStage) {
            RotateCodeStage.COUNTDOWN -> {
                for (sec in 3 downTo 1) {
                    rotateCountdown = sec
                    delay(1000L)
                }
                rotateStage = RotateCodeStage.READY
            }
            RotateCodeStage.READY -> {
                delay(10_000L)
                rotateStage = RotateCodeStage.IDLE
            }
            RotateCodeStage.IDLE -> Unit
        }
    }

    LaunchedEffect(copiedLabel) {
        if (copiedLabel != null) {
            delay(1800L)
            copiedLabel = null
        }
    }

    val copyToClipboard: (label: String, value: String) -> Unit = { label, value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
        copiedLabel = label
        ScanSoundPlayer.playSoftClick()
    }

    val handleQrScanned: (String) -> Unit = { rawQr ->
        showQrScanner = false
        val parsed = MeshRoomSecurity.parseQrPayload(rawQr)
        when (parsed) {
            is ParsedMeshQrPayload.AdminClone -> {
                pendingAdminCloneQr = rawQr.trim()
                statusError = null
            }
            is ParsedMeshQrPayload.PeerRoom, is ParsedMeshQrPayload.StoreJoin -> {
                val res = onJoinFromQr(trimmedName, rawQr)
                if (res.isSuccess) {
                    statusError = null
                    onEnableMeshAfterSetup()
                } else {
                    statusError = res.exceptionOrNull()?.message ?: if (isArabic) "تعذر الانضمام عبر رمز الاستجابة." else "Could not join from QR code."
                }
            }
            null -> {
                // Fallback if someone scanned a plain 12-char code QR
                if (MeshRoomSecurity.isValidRoomCode(rawQr)) {
                    val res = onJoinByTypedCode(trimmedName, rawQr)
                    if (res.isSuccess) {
                        statusError = null
                        onEnableMeshAfterSetup()
                    } else {
                        statusError = res.exceptionOrNull()?.message ?: if (isArabic) "رمز الغرفة غير صالح." else "Invalid room code."
                    }
                } else {
                    statusError = if (isArabic) "رمز غير معروف. امسح رمز غرفة أو متجر Cashier POS." else "Unrecognized QR code. Scan a Cashier POS Room or Store QR."
                }
            }
        }
    }

    InWindowModalOverlay(
        onDismiss = onDismiss,
        horizontalPadding = 12.dp,
        verticalPadding = 14.dp,
        contentAlignment = Alignment.TopCenter
    ) {
        val scrollState = rememberScrollState()
        val maxCardHeight = (maxHeight - 4.dp).coerceAtLeast(220.dp)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .heightIn(max = maxCardHeight)
                .animateModalSurfaceEntrance(onDragDismiss = onDismiss)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("mesh_room_setup_modal"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)),
            tonalElevation = 0.dp,
            shadowElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (roomConfig.mode) {
                            MeshRoomMode.NONE -> if (isArabic) "غرفة الشبكة / المتجر" else "Mesh Room / Store"
                            MeshRoomMode.PEER_GROUP -> if (isArabic) "غرفة الأقران (بدون مدير)" else "Peer Room (No Admin)"
                            MeshRoomMode.MANAGED_STORE_ADMIN -> if (isArabic) "إدارة المتجر" else "Managed Store (Admin)"
                            MeshRoomMode.MANAGED_STORE_CASHIER -> if (isArabic) "جهاز الكاشير" else "Store Register"
                        },
                        style = MaterialTheme.typography.titleMedium,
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
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("close_mesh_room_modal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (roomConfig.mode) {
                        MeshRoomMode.NONE -> {
                            val roomStrings = LocalAppStrings.current
                            val roomIsArabic = LocalIsArabic.current
                            RtlContentBlock(isArabic = roomIsArabic) {
                                Text(
                                    text = roomStrings.roomSetupIntro,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            RtlContentBlock(isArabic = roomIsArabic) {
                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { raw ->
                                        val normalized = normalizeToWesternDigits(raw)
                                        if (normalized.length <= NearbyMeshManager.MAX_DEVICE_NAME_LENGTH) {
                                            nameInput = normalized
                                            if (statusError != null) statusError = null
                                        }
                                    },
                                    label = { Text(roomStrings.registerNameCharsLabel) },
                                    singleLine = true,
                                    isError = !isNameValid,
                                    supportingText = {
                                        Text(
                                            if (!isNameValid) {
                                                if (roomIsArabic) "أدخل من 3 إلى 12 حرفاً (${isolateLtr("${trimmedName.length}/12")})" else "Enter 3 to 12 characters (${trimmedName.length}/12)"
                                            } else {
                                                if (roomIsArabic) "يظهر للأجهزة الأخرى (${isolateLtr("${trimmedName.length}/12")})" else "Shown to other registers (${trimmedName.length}/12)"
                                            }
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.ContentOrRtl),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mesh_room_register_name_input")
                                )
                            }

                            statusError?.let { err ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            // 1. Join Existing (Primary QR + Fallback Code)
                            Button(
                                onClick = {
                                    if (!isNameValid) {
                                        statusError = "Register name must be 3 to 12 characters."
                                        return@Button
                                    }
                                    statusError = null
                                    showQrScanner = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("mesh_scan_join_qr_button")
                            ) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(LocalAppStrings.current.scanQrToJoin, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = { showTypedJoinSection = !showTypedJoinSection },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(LocalAppStrings.current.type12CharCode)
                            }

                            AnimatedVisibility(visible = showTypedJoinSection) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = typedCodeInput,
                                        onValueChange = { raw ->
                                            val stripped = MeshRoomSecurity.stripRoomCodeFormatting(normalizeToWesternDigits(raw))
                                                .filter { it in MeshRoomSecurity.ROOM_CODE_ALPHABET }
                                                .take(MeshRoomSecurity.ROOM_CODE_RAW_LENGTH)
                                            typedCodeInput = MeshRoomSecurity.formatRoomCode(stripped)
                                            if (statusError != null) statusError = null
                                        },
                                        label = { Text(LocalAppStrings.current.roomStoreCodeLabel) },
                                        placeholder = { Text("XXXX-XXXX-XXXX") },
                                        singleLine = true,
                                        textStyle = LocalTextStyle.current.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mesh_typed_code_input")
                                    )
                                    Button(
                                        onClick = {
                                            if (!isNameValid) {
                                                statusError = "Register name must be 3 to 12 characters."
                                                return@Button
                                            }
                                            val res = onJoinByTypedCode(trimmedName, typedCodeInput)
                                            if (res.isSuccess) {
                                                statusError = null
                                                onEnableMeshAfterSetup()
                                            } else {
                                                statusError = res.exceptionOrNull()?.message ?: "Invalid room code."
                                            }
                                        },
                                        enabled = isNameValid && MeshRoomSecurity.isValidRoomCode(typedCodeInput),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("mesh_join_by_code_button")
                                    ) {
                                        Text(LocalAppStrings.current.joinWithCode)
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            // 2. Create Peer Room (No Admin)
                            RtlContentBlock(isArabic = isArabic) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (!isNameValid) {
                                            statusError = if (isArabic) "اسم الجهاز يجب أن يكون من 3 إلى 12 حرفاً." else "Register name must be 3 to 12 characters."
                                            return@clickable
                                        }
                                        if (onCreatePeerRoom(trimmedName)) {
                                            statusError = null
                                            onEnableMeshAfterSetup()
                                        }
                                    }
                                    .testTag("mesh_create_peer_room_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(strings.createPeerRoom, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            if (isArabic) "أجهزة متساوية تشترك برمز 12 خانة بدون صلاحيات حذف أو حظر." else "Equal registers sharing a random 12-char code & QR. No remote delete or ban controls.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                                }
                            }
                            }

                            // 3. Create Managed Store (Admin)
                            RtlContentBlock(isArabic = isArabic) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (!isNameValid) {
                                            statusError = if (isArabic) "اسم الجهاز يجب أن يكون من 3 إلى 12 حرفاً." else "Register name must be 3 to 12 characters."
                                            return@clickable
                                        }
                                        statusError = null
                                        showCreateStorePinDialog = true
                                    }
                                    .testTag("mesh_create_managed_store_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(strings.createManagedStore, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            if (isArabic) "ينشئ مفاتيح مدير مشفّرة مع رمز حماية محلي لصيانة البيانات وحظر الأجهزة." else "Generates cryptographic Admin keys + local PIN for signed Item Maintenance, Ban/Unban & Multi-Admin.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            }

                            TextButton(
                                onClick = { showAdminBackupInput = !showAdminBackupInput },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(LocalAppStrings.current.pasteAdminBackupKey, style = MaterialTheme.typography.labelMedium)
                            }

                            AnimatedVisibility(visible = showAdminBackupInput) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = adminBackupInput,
                                        onValueChange = { adminBackupInput = it },
                                        label = { Text(LocalAppStrings.current.adminClonePayload) },
                                        placeholder = { Text("CPOS_ADMIN_CLONE_V1:...") },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(10.dp),
                                        textStyle = LocalTextStyle.current.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            textDirection = TextDirection.Ltr
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            if (!isNameValid) {
                                                statusError = "Register name must be 3 to 12 characters."
                                                return@Button
                                            }
                                            val parsed = MeshRoomSecurity.parseQrPayload(adminBackupInput)
                                            if (parsed is ParsedMeshQrPayload.AdminClone) {
                                                pendingAdminCloneQr = adminBackupInput.trim()
                                                statusError = null
                                            } else {
                                                statusError = "Invalid Admin backup key format."
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(LocalAppStrings.current.continueToSetPin)
                                    }
                                }
                            }
                        }

                        MeshRoomMode.PEER_GROUP -> {
                            RtlContentBlock(isArabic = isArabic) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Text(
                                        text = if (roomConfig.awaitingAdminKeyPinning) {
                                            if (isArabic) "تم الاتصال بالرمز • بانتظار جهاز قريب (${isolateLtr(connectedPeersCount.toString())} متصل)" else "Connected by code • waiting for nearby device ($connectedPeersCount online)"
                                        } else {
                                            if (isArabic) "غرفة أقران متساوية • ${isolateLtr(connectedPeersCount.toString())} متصل" else "Equal Peer Room • $connectedPeersCount register(s) online"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            }

                            if (peerRoomQrPayload.isNotBlank()) {
                                MeshQrCodeCard(
                                    title = strings.peerRoomQrCode,
                                    qrContent = peerRoomQrPayload,
                                    subtitle = strings.scanFromAnotherRegister,
                                    qrSize = 185.dp
                                )
                            }

                            RoomCodeCopyRow(
                                label = strings.roomCodeLabel,
                                code = roomConfig.roomCode,
                                copied = copiedLabel == "Room Code",
                                onCopy = { copyToClipboard("Room Code", roomConfig.roomCode) }
                            )

                            OutlinedButton(
                                onClick = { showLeaveConfirmDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.leaveRoom)
                            }
                        }

                        MeshRoomMode.MANAGED_STORE_CASHIER -> {
                            RtlContentBlock(isArabic = isArabic) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                    Column {
                                        Text(
                                            if (isArabic) "جهاز كاشير موثّق" else "Verified Store Register",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            if (isArabic) {
                                                "رمز المتجر: ${isolateLtr(MeshRoomSecurity.maskRoomCode(roomConfig.roomCode))} • ${isolateLtr(connectedPeersCount.toString())} متصل"
                                            } else {
                                                "Store Code: ${MeshRoomSecurity.maskRoomCode(roomConfig.roomCode)} • $connectedPeersCount online"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                            }
                            RtlContentBlock(isArabic = isArabic) {
                                Text(
                                    text = strings.cashierSecurityNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedButton(
                                onClick = { showLeaveConfirmDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.leaveStore)
                            }
                        }

                        MeshRoomMode.MANAGED_STORE_ADMIN -> {
                            RtlContentBlock(isArabic = isArabic) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Clean status banner
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                            Column {
                                                Text(
                                                    if (isArabic) "وضع المدير مفعّل" else "Store Admin Active",
                                                    fontWeight = FontWeight.Bold,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    if (isArabic) {
                                                        "${isolateLtr(connectedPeersCount.toString())} متصل • ${isolateLtr(knownMeshPeers.size.toString())} مسجّل"
                                                    } else {
                                                        "$connectedPeersCount connected • ${knownMeshPeers.size} known"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }

                                    // Grouped management rows for a clean, uncluttered panel
                                    val bannedCount = knownMeshPeers.count { it.isBanned }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        tonalElevation = 0.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            // 1. Store Registers (Ban/Unban)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { showRegistersDialog = true }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                    .testTag("store_registers_list_row"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                    Column {
                                                        Text(
                                                            "${strings.storeRegisters} (${isolateLtr(knownMeshPeers.size.toString())})",
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            if (bannedCount > 0) {
                                                                if (isArabic) "${isolateLtr(bannedCount.toString())} محظور • اضغط للإدارة" else "$bannedCount banned • Tap to manage"
                                                            } else {
                                                                if (isArabic) "عرض الأجهزة المنضمّة وإدارة الحظر" else "View joined registers & ban/unban"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }

                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                            // 2. Cashier Join QR (PIN-protected)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { pendingPinAction = AdminPinAction.SHOW_CASHIER_JOIN }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                    .testTag("show_cashier_join_qr_button"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.QrCode, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                    Column {
                                                        Text(
                                                            strings.cashierJoinQrBtn,
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            if (isArabic) "يتطلب رمز الحماية" else "Requires local PIN",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }

                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                            // 3. Clone Admin / Backup (PIN-protected)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { pendingPinAction = AdminPinAction.SHOW_ADMIN_CLONE }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                                    .testTag("show_clone_admin_qr_button"),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                    Column {
                                                        Text(
                                                            strings.cloneAdminQrBtn,
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            if (isArabic) "يتطلب رمز الحماية" else "Requires local PIN",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }

                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                            // 4. Collapsible 2-Tap Rotate Store Code Row
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            val nextExpanded = !showRotateCodeDropdown
                                                            showRotateCodeDropdown = nextExpanded
                                                            if (!nextExpanded) {
                                                                rotateStage = RotateCodeStage.IDLE
                                                            }
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                                        .testTag("rotate_store_code_dropdown_row"),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(Icons.Default.Refresh, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                        Text(
                                                            strings.rotateStoreCode,
                                                            fontWeight = FontWeight.SemiBold,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = if (showRotateCodeDropdown) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                        contentDescription = if (showRotateCodeDropdown) "Collapse" else "Expand",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }

                                                AnimatedVisibility(visible = showRotateCodeDropdown) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                        Text(
                                                            text = strings.rotateStoreCodeHint,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            Button(
                                                                onClick = {
                                                                    when (rotateStage) {
                                                                        RotateCodeStage.IDLE -> {
                                                                            rotateCountdown = 3
                                                                            rotateStage = RotateCodeStage.COUNTDOWN
                                                                        }
                                                                        RotateCodeStage.READY -> {
                                                                            onRotateStoreCode()
                                                                            rotateStage = RotateCodeStage.IDLE
                                                                            showRotateCodeDropdown = false
                                                                        }
                                                                        RotateCodeStage.COUNTDOWN -> Unit
                                                                    }
                                                                },
                                                                enabled = rotateStage != RotateCodeStage.COUNTDOWN,
                                                                colors = if (rotateStage == RotateCodeStage.READY) {
                                                                    ButtonDefaults.buttonColors(
                                                                        containerColor = MaterialTheme.colorScheme.error,
                                                                        contentColor = MaterialTheme.colorScheme.onError
                                                                    )
                                                                } else {
                                                                    ButtonDefaults.buttonColors()
                                                                },
                                                                shape = RoundedCornerShape(10.dp),
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .testTag("rotate_store_code_button")
                                                            ) {
                                                                Text(
                                                                    when (rotateStage) {
                                                                        RotateCodeStage.IDLE -> strings.rotateStoreCode
                                                                        RotateCodeStage.COUNTDOWN -> if (isArabic) "انتظر ${isolateLtr("${rotateCountdown}ث")}…" else "Wait ${rotateCountdown}s…"
                                                                        RotateCodeStage.READY -> if (isArabic) "اضغط مجدداً للتأكيد" else "Tap Again to Rotate"
                                                                    },
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            if (rotateStage != RotateCodeStage.IDLE) {
                                                                OutlinedButton(
                                                                    onClick = { rotateStage = RotateCodeStage.IDLE },
                                                                    shape = RoundedCornerShape(10.dp)
                                                                ) {
                                                                    Text(strings.cancel)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Bottom Utility Actions: Change PIN & Leave Store
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { showChangePinDialog = true },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text(strings.changePin, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { showLeaveConfirmDialog = true },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(strings.leaveStore, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

    if (showQrScanner) {
        BarcodeScannerModal(
            isSecure = true,
            isQrMode = true,
            onDismiss = { showQrScanner = false },
            onBarcodeDetected = handleQrScanned
        )
    }

    if (showCreateStorePinDialog) {
        val dlgStrings = LocalAppStrings.current
        SetLocalPinDialog(
            title = dlgStrings.setLocalAdminPinTitle,
            subtitle = dlgStrings.setLocalAdminPinSubtitle,
            confirmLabel = dlgStrings.createStoreAction,
            onConfirm = { pin ->
                val res = onCreateManagedStore(trimmedName, pin)
                if (res.isSuccess) {
                    showCreateStorePinDialog = false
                    statusError = null
                    onEnableMeshAfterSetup()
                    null
                } else {
                    res.exceptionOrNull()?.message ?: "Could not create store."
                }
            },
            onDismiss = { showCreateStorePinDialog = false }
        )
    }

    val cloneQr = pendingAdminCloneQr
    if (cloneQr != null) {
        val dlgStrings = LocalAppStrings.current
        SetLocalPinDialog(
            title = dlgStrings.cloneAdminSetPinTitle,
            subtitle = dlgStrings.cloneAdminSetPinSubtitle,
            confirmLabel = dlgStrings.activateAdminAction,
            onConfirm = { pin ->
                val res = onCloneAdminFromQr(trimmedName, cloneQr, pin)
                if (res.isSuccess) {
                    pendingAdminCloneQr = null
                    statusError = null
                    onEnableMeshAfterSetup()
                    null
                } else {
                    res.exceptionOrNull()?.message ?: "Failed to clone Admin key."
                }
            },
            onDismiss = { pendingAdminCloneQr = null }
        )
    }

    val pinAction = pendingPinAction
    if (pinAction != null) {
        val dlgStrings = LocalAppStrings.current
        val dlgIsArabic = LocalIsArabic.current
        VerifyLocalPinDialog(
            title = if (pinAction == AdminPinAction.SHOW_CASHIER_JOIN) dlgStrings.enterAdminPin else dlgStrings.confirmAdminPin,
            subtitle = if (pinAction == AdminPinAction.SHOW_CASHIER_JOIN) {
                if (dlgIsArabic) "تحقق من رمز PIN لإظهار رمز QR وكود انضمام الكاشير." else "Verify your local PIN to reveal the Cashier Join QR and code."
            } else {
                if (dlgIsArabic) "تحقق من رمز PIN لإظهار رمز QR للمدير الإضافي ومفتاح النسخ الاحتياطي." else "Verify your local PIN to reveal the Clone Admin QR and backup key."
            },
            onVerify = { pin -> onVerifyLocalAdminPin(pin) },
            onSuccess = {
                pendingPinAction = null
                activeQrOverlay = pinAction
            },
            onDismiss = { pendingPinAction = null }
        )
    }

    val qrOverlay = activeQrOverlay
    if (qrOverlay != null) {
        Dialog(
            onDismissRequest = { activeQrOverlay = null },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                securePolicy = if (shouldApplyHardwareFlagSecure()) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit
            )
        ) {
            DismissOnScreenOffOrStopEffect(onDismiss = { activeQrOverlay = null })
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { activeQrOverlay = null }
                    )
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, if (qrOverlay == AdminPinAction.SHOW_ADMIN_CLONE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (qrOverlay == AdminPinAction.SHOW_CASHIER_JOIN) LocalAppStrings.current.cashierJoinQr else LocalAppStrings.current.cloneAdminQr,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = if (LocalIsArabic.current) TextAlign.End else TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = if (LocalIsArabic.current) 8.dp else 0.dp)
                            )
                            IconButton(onClick = { activeQrOverlay = null }) {
                                Icon(Icons.Default.Close, contentDescription = LocalAppStrings.current.close)
                            }
                        }

                        if (qrOverlay == AdminPinAction.SHOW_ADMIN_CLONE) {
                            RtlContentBlock(isArabic = isArabic) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                    Text(
                                        if (isArabic) "احتفظ به سراً! أي شخص يملك هذا الرمز يحصل على صلاحيات مدير متجر كاملة." else "Keep this private! Anyone with this QR/key gets equal Store Admin rights.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                            }
                        }

                        val payload = if (qrOverlay == AdminPinAction.SHOW_CASHIER_JOIN) cashierJoinQrPayload else adminCloneQrPayload
                        if (payload.isNotBlank()) {
                            MeshQrCodeCard(
                                title = if (qrOverlay == AdminPinAction.SHOW_CASHIER_JOIN) LocalAppStrings.current.scanOnCashierRegister else LocalAppStrings.current.scanOn2ndAdminPhone,
                                qrContent = payload,
                                subtitle = if (qrOverlay == AdminPinAction.SHOW_CASHIER_JOIN) {
                                    LocalAppStrings.current.scanFromAnotherRegister
                                } else {
                                    if (LocalIsArabic.current) "يمنح صلاحيات مدير كاملة ومتساوية" else "Grants full equal Admin access"
                                },
                                accentColor = if (qrOverlay == AdminPinAction.SHOW_ADMIN_CLONE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                qrSize = 200.dp
                            )
                        }

                        if (qrOverlay == AdminPinAction.SHOW_CASHIER_JOIN) {
                            RoomCodeCopyRow(
                                label = LocalAppStrings.current.fallbackCode,
                                code = roomConfig.roomCode,
                                copied = copiedLabel == "Fallback Code",
                                onCopy = { copyToClipboard("Fallback Code", roomConfig.roomCode) }
                            )
                        } else {
                            OutlinedButton(
                                onClick = { copyToClipboard("Admin Backup Key", adminCloneQrPayload) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    if (copiedLabel == "Admin Backup Key") Icons.Default.Check else Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(if (copiedLabel == "Admin Backup Key") LocalAppStrings.current.backupKeyCopied else LocalAppStrings.current.copyBackupKey)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRegistersDialog) {
        StoreRegistersDialog(
            peers = knownMeshPeers,
            onSetPeerBanned = onSetPeerBanned,
            onRemovePeer = onRemoveKnownMeshPeer,
            onDismiss = { showRegistersDialog = false }
        )
    }

    if (showChangePinDialog) {
        ChangeLocalPinDialog(
            onUpdatePin = onUpdateLocalAdminPin,
            onDismiss = { showChangePinDialog = false }
        )
    }

    if (showLeaveConfirmDialog) {
        val dlgStrings = LocalAppStrings.current
        val dlgIsArabic = LocalIsArabic.current
        RtlContentBlock(isArabic = dlgIsArabic) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirmDialog = false },
            title = {
                RtlContentBlock(isArabic = dlgIsArabic) {
                    Text(dlgStrings.leaveCurrentRoomTitle, modifier = Modifier.fillMaxWidth())
                }
            },
            text = {
                RtlContentBlock(isArabic = dlgIsArabic) {
                    Text(dlgStrings.leaveCurrentRoomBody, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveConfirmDialog = false
                        onLeaveCurrentRoom()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(dlgStrings.leaveAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirmDialog = false }) {
                    Text(dlgStrings.cancel)
                }
            }
        )
        }
    }
}

@Composable
private fun RoomCodeCopyRow(
    label: String,
    code: String,
    copied: Boolean,
    onCopy: () -> Unit
) {
    RtlContentBlock(isArabic = LocalIsArabic.current) {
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
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = code,
                    style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedButton(
                onClick = onCopy,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = LocalAppStrings.current.copyAction,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.size(6.dp))
                Text(if (copied) LocalAppStrings.current.copiedAction else LocalAppStrings.current.copyAction)
            }
        }
    }
    }
}

@Composable
private fun SetLocalPinDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    onConfirm: (String) -> String?,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val pinFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(120L)
        pinFocusRequester.requestFocus()
        keyboardController?.show()
    }

    RtlContentBlock {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock {
                Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
            }
        },
        text = {
            RtlContentBlock {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { raw ->
                            val cleaned = normalizeToWesternDigits(raw).filter { it in '0'..'9' }.take(PasswordSecurityUtil.MAX_LOCAL_PIN_LENGTH)
                            pin = cleaned
                            if (error != null) error = null
                        },
                        label = { Text(LocalAppStrings.current.localPinDigitsLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().focusRequester(pinFocusRequester).testTag("set_local_pin_input")
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { raw ->
                            val cleaned = normalizeToWesternDigits(raw).filter { it in '0'..'9' }.take(PasswordSecurityUtil.MAX_LOCAL_PIN_LENGTH)
                            confirmPin = cleaned
                            if (error != null) error = null
                        },
                        label = { Text(LocalAppStrings.current.confirmPinLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            val isAr = LocalIsArabic.current
            Button(
                onClick = {
                    if (!PasswordSecurityUtil.validateLocalPin(pin)) {
                        error = if (isAr) "يجب أن يكون الرمز من 4 إلى 8 أرقام." else "PIN must be 4 to 8 digits."
                        return@Button
                    }
                    if (pin != confirmPin) {
                        error = if (isAr) "الرمزان غير متطابقين." else "PINs do not match."
                        return@Button
                    }
                    error = onConfirm(pin)
                },
                modifier = Modifier.testTag("confirm_set_local_pin_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(LocalAppStrings.current.cancel) }
        }
    )
    }
}

@Composable
private fun VerifyLocalPinDialog(
    title: String,
    subtitle: String,
    onVerify: (String) -> Boolean,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val pinFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(120L)
        pinFocusRequester.requestFocus()
        keyboardController?.show()
    }

    RtlContentBlock {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock {
                Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
            }
        },
        text = {
            RtlContentBlock {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { raw ->
                            pin = normalizeToWesternDigits(raw).filter { it in '0'..'9' }.take(PasswordSecurityUtil.MAX_LOCAL_PIN_LENGTH)
                            if (error) error = false
                        },
                        label = { Text(LocalAppStrings.current.localAdminPinLabel) },
                        singleLine = true,
                        isError = error,
                        supportingText = if (error) {
                            { Text(LocalAppStrings.current.incorrectPin, color = MaterialTheme.colorScheme.error) }
                        } else null,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().focusRequester(pinFocusRequester).testTag("verify_local_pin_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (onVerify(pin)) {
                        ScanSoundPlayer.playSoftClick()
                        onSuccess()
                    } else {
                        ScanSoundPlayer.playActionError()
                        error = true
                    }
                },
                modifier = Modifier.testTag("confirm_verify_local_pin_button")
            ) {
                Text(LocalAppStrings.current.unlockAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(LocalAppStrings.current.cancel) }
        }
    )
    }
}

@Composable
private fun ChangeLocalPinDialog(
    onUpdatePin: (currentPin: String, newPin: String) -> Boolean,
    onDismiss: () -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val pinFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(120L)
        pinFocusRequester.requestFocus()
        keyboardController?.show()
    }

    RtlContentBlock {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock {
                Text(LocalAppStrings.current.changeLocalAdminPinTitle, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
            }
        },
        text = {
            RtlContentBlock {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = {
                            currentPin = normalizeToWesternDigits(it).filter { c -> c in '0'..'9' }.take(8)
                            error = null
                        },
                        label = { Text(LocalAppStrings.current.currentPinLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().focusRequester(pinFocusRequester)
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = {
                            newPin = normalizeToWesternDigits(it).filter { c -> c in '0'..'9' }.take(8)
                            error = null
                        },
                        label = { Text(LocalAppStrings.current.newPinDigitsLabel) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            val isAr = LocalIsArabic.current
            Button(
                onClick = {
                    if (!PasswordSecurityUtil.validateLocalPin(newPin)) {
                        error = if (isAr) "يجب أن يكون الرمز الجديد من 4 إلى 8 أرقام." else "New PIN must be 4 to 8 digits."
                        return@Button
                    }
                    if (onUpdatePin(currentPin, newPin)) {
                        ScanSoundPlayer.playSoftClick()
                        onDismiss()
                    } else {
                        ScanSoundPlayer.playActionError()
                        error = if (isAr) "رمز الحماية الحالي غير صحيح." else "Current PIN is incorrect."
                    }
                }
            ) {
                Text(if (isAr) "تحديث" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(LocalAppStrings.current.cancel) }
        }
    )
    }
}

@Composable
private fun StoreRegistersDialog(
    peers: List<KnownMeshPeer>,
    onSetPeerBanned: (peerKey: String, banned: Boolean) -> Unit,
    onRemovePeer: (peerKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .heightIn(max = 560.dp)
                .padding(16.dp)
                .testTag("store_registers_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${LocalAppStrings.current.storeRegisters} (${isolateLtr(peers.size.toString())})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (peers.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                        Text(LocalAppStrings.current.noRegistersJoinedYet, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(peers, key = { it.peerKey }) { peer ->
                            val lastSeen = remember(peer.lastConnectedAtMs) {
                                SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(peer.lastConnectedAtMs))
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.dp,
                                    if (peer.isBanned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RtlContentBlock(isArabic = LocalIsArabic.current) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(peer.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (peer.isAdminPeer) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(LocalAppStrings.current.adminBadge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                                }
                                            }
                                            if (peer.isBanned) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.errorContainer
                                                ) {
                                                    Text(LocalAppStrings.current.bannedBadge, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            text = if (peer.isOnline) LocalAppStrings.current.onlineNow else formatLastSeen(LocalIsArabic.current, lastSeen),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (peer.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (!peer.isAdminPeer) {
                                        OutlinedButton(
                                            onClick = { onSetPeerBanned(peer.peerKey, !peer.isBanned) },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            colors = if (peer.isBanned) {
                                                ButtonDefaults.outlinedButtonColors()
                                            } else {
                                                ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (peer.isBanned) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(if (peer.isBanned) LocalAppStrings.current.unbanAction else LocalAppStrings.current.banAction, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemovePeer(peer.peerKey) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = LocalAppStrings.current.remove, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
