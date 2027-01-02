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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.ui.i18n.formatDuplicateBarcodesCountBody
import com.example.ui.i18n.formatVisualIndexingProgress
import com.example.ui.i18n.isolateLtr
import com.example.ui.theme.AppThemePreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.util.BarcodeDecoderUtil
import com.example.util.HighContrastBarcodeCard
import com.example.util.KeywordGroup
import com.example.util.ScanSoundPlayer
import com.example.util.VisualFeatureExtractor
import com.example.util.normalizeToWesternDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
internal fun highContrastSwitchColors() = standardM3SwitchColors()

internal fun formatScheduleTime12h(minutesFromMidnight: Int): String {
    val normalized = ((minutesFromMidnight % 1440) + 1440) % 1440
    val hour24 = normalized / 60
    val minute = normalized % 60
    val amPm = if (hour24 < 12) "AM" else "PM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
}

@Composable
fun BarcodeScannerModal(
    isSecure: Boolean = false,
    isQrMode: Boolean = false,
    onDismiss: () -> Unit,
    onBarcodeDetected: (String) -> Unit
) {
    DismissOnScreenOffOrStopEffect(onDismiss = onDismiss)

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var manualBarcode by remember { mutableStateOf("") }
    var imageScanError by remember { mutableStateOf<String?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isScannerPaused by remember { mutableStateOf(false) }
    var isCameraFrozen by remember { mutableStateOf(false) }
    var frozenFrameBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    val hasDeliveredResult = remember { AtomicBoolean(false) }

    // Fast 2-frame (<150ms) stability verifier to prevent single-frame misreads without verifying loops
    val stabilityVerifier = remember {
        BarcodeDecoderUtil.BarcodeStabilityVerifier(
            requiredDurationMs = 40L,
            requiredMatches = 2,
            maxFrameGapMs = 1200L
        )
    }
    var verifyingCandidate by remember { mutableStateOf<String?>(null) }
    var verificationProgress by remember { mutableFloatStateOf(0f) }

    // Smooth progress updater, fast confirmation checker, and stale lock resetter
    LaunchedEffect(verifyingCandidate, isScannerPaused, isCameraFrozen) {
        if (isScannerPaused || isCameraFrozen) {
            stabilityVerifier.reset()
            verifyingCandidate = null
            verificationProgress = 0f
            return@LaunchedEffect
        }
        while (verifyingCandidate != null && !hasDeliveredResult.get()) {
            delay(30L)
            val nowMs = System.currentTimeMillis()
            val status = stabilityVerifier.currentStatus(nowMs)
            if (status.candidateCode == null) {
                verifyingCandidate = null
                verificationProgress = 0f
            } else if (status.isConfirmed) {
                verifyingCandidate = status.candidateCode
                verificationProgress = 1f
                if (hasDeliveredResult.compareAndSet(false, true)) {
                    ScanSoundPlayer.playScanSuccess()
                    onBarcodeDetected(status.candidateCode)
                    break
                }
            } else if (status.matchCount < 2 && (nowMs - stabilityVerifier.lastSeenMs) > 750L) {
                // Single stray frame without a 2nd confirming frame within 750ms: clear verifying badge
                stabilityVerifier.reset()
                verifyingCandidate = null
                verificationProgress = 0f
            } else {
                verifyingCandidate = status.candidateCode
                verificationProgress = status.progress
            }
        }
    }

    // 60-second camera scanner inactivity auto-pause watchdog (Battery Saver)
    // Do not auto-pause while the user has intentionally frozen the frame to read digits manually
    LaunchedEffect(isScannerPaused, isCameraFrozen) {
        if (!isScannerPaused && !isCameraFrozen) {
            delay(60_000L)
            isScannerPaused = true
            torchEnabled = false
        }
    }

    // 30-second torch auto-off watchdog to prevent LED battery drain
    LaunchedEffect(torchEnabled) {
        if (torchEnabled) {
            delay(30_000L)
            torchEnabled = false
        }
    }

    val savedImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                imageScanError = null
                val bmp = withContext(Dispatchers.IO) {
                    loadBitmapFromUri(context, uri)
                }
                if (bmp != null) {
                    val code = BarcodeDecoderUtil.decodeFromBitmap(bmp)
                    if (!code.isNullOrBlank()) {
                        if (hasDeliveredResult.compareAndSet(false, true)) {
                            ScanSoundPlayer.playScanSuccess()
                            onBarcodeDetected(code)
                        }
                    } else {
                        ScanSoundPlayer.playActionError()
                        imageScanError = strings.couldNotDetectBarcodeInImage
                    }
                } else {
                    ScanSoundPlayer.playActionError()
                    imageScanError = strings.couldNotLoadImage
                }
            }
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary

    InWindowModalOverlay(
        onDismiss = onDismiss,
        isSecure = isSecure,
        horizontalPadding = 16.dp,
        verticalPadding = 10.dp,
        contentAlignment = Alignment.Center
    ) {
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val scannerScrollState = rememberScrollState()

        val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
        val cameraViewportHeight = remember(screenHeightDp) {
            (screenHeightDp * 0.28f).coerceIn(176.dp, 236.dp)
        }
        val qrViewportSize = remember(screenHeightDp) {
            (screenHeightDp * 0.36f).coerceIn(220.dp, 300.dp)
        }
        val maxCardHeight = (maxHeight - 4.dp).coerceAtLeast(200.dp)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = maxCardHeight)
                .wrapContentHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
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
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                        // Pinned Header (without Verified Scan text banner)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isQrMode) strings.scanQrCode else strings.scanBarcode,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = if (isArabic) TextAlign.End else TextAlign.Start,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = if (isArabic) 8.dp else 0.dp)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (hasCameraPermission && !isScannerPaused) {
                                    IconButton(
                                        onClick = { torchEnabled = !torchEnabled },
                                        modifier = Modifier.testTag("scanner_torch_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                            contentDescription = if (torchEnabled) strings.turnOffFlashlightDesc else strings.turnOnFlashlightDesc,
                                            tint = if (torchEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("close_scanner_modal_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(scannerScrollState)
                                .testTag("scanner_modal_scroll_body")
                        ) {

                    val isLockingOn = !verifyingCandidate.isNullOrBlank() && !isCameraFrozen
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0B0B0E),
                        border = BorderStroke(
                            width = if (isLockingOn || isCameraFrozen) 2.dp else 1.dp,
                            color = if (isLockingOn || isCameraFrozen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = if (isQrMode) {
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(qrViewportSize)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .height(cameraViewportHeight)
                        }
                    ) {
                            Box(
                                modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (hasCameraPermission && !isScannerPaused) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (!isCameraFrozen) {
                                                val snapshot = try {
                                                    previewViewRef?.bitmap
                                                } catch (_: Exception) {
                                                    null
                                                }
                                                frozenFrameBitmap = snapshot
                                                isCameraFrozen = true
                                                stabilityVerifier.reset()
                                                verifyingCandidate = null
                                                verificationProgress = 0f
                                            } else {
                                                isCameraFrozen = false
                                                frozenFrameBitmap = null
                                            }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("scanner_camera_viewport"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!hasCameraPermission) {
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text(strings.allowCamera)
                                }
                            } else if (isScannerPaused) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EnergySavingsLeaf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = strings.scannerPausedTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = strings.scannerPausedBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB0B0C0),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = {
                                            isScannerPaused = false
                                            isCameraFrozen = false
                                            frozenFrameBitmap = null
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("resume_scanner_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.resumeScanner)
                                    }
                                }
                            } else {
                                LiveBarcodeCameraView(
                                    torchEnabled = torchEnabled && !isCameraFrozen,
                                    onPreviewReady = { previewViewRef = it },
                                    onBarcodeDecoded = { detectedResult ->
                                        if (isCameraFrozen || hasDeliveredResult.get()) return@LiveBarcodeCameraView
                                        val update = stabilityVerifier.onFrameDecoded(
                                            rawCode = detectedResult.text,
                                            format = detectedResult.format
                                        )
                                        verifyingCandidate = update.candidateCode
                                        verificationProgress = update.progress
                                        if (update.isConfirmed && hasDeliveredResult.compareAndSet(false, true)) {
                                            ScanSoundPlayer.playScanSuccess()
                                            onBarcodeDetected(detectedResult.text)
                                        }
                                    }
                                )

                                // If the user tapped the camera screen to freeze the frame for manual entry,
                                // render the captured bitmap frame directly over the viewport.
                                val capturedBmp = frozenFrameBitmap
                                if (isCameraFrozen && capturedBmp != null) {
                                    Image(
                                        bitmap = capturedBmp.asImageBitmap(),
                                        contentDescription = "Frozen camera frame",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("scanner_frozen_frame_image")
                                    )
                                }

                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val reticleColor = if (isLockingOn || isCameraFrozen) primaryColor else primaryColor.copy(alpha = 0.78f)
                                    val frameW: Float
                                    val frameH: Float
                                    val cornerLen: Float
                                    if (isQrMode) {
                                        val side = minOf(size.width, size.height) * 0.72f
                                        frameW = side
                                        frameH = side
                                        cornerLen = side * 0.22f
                                    } else {
                                        frameW = size.width * 0.80f
                                        frameH = size.height * 0.50f
                                        cornerLen = minOf(frameW, frameH) * 0.24f
                                    }
                                    val left = (size.width - frameW) / 2f
                                    val top = (size.height - frameH) / 2f
                                    val right = left + frameW
                                    val bottom = top + frameH
                                    val strokeW = if (isLockingOn || isCameraFrozen) 8f else 5f

                                    // Top-left bracket
                                    drawLine(reticleColor, Offset(left, top), Offset(left + cornerLen, top), strokeW, StrokeCap.Round)
                                    drawLine(reticleColor, Offset(left, top), Offset(left, top + cornerLen), strokeW, StrokeCap.Round)
                                    // Top-right bracket
                                    drawLine(reticleColor, Offset(right, top), Offset(right - cornerLen, top), strokeW, StrokeCap.Round)
                                    drawLine(reticleColor, Offset(right, top), Offset(right, top + cornerLen), strokeW, StrokeCap.Round)
                                    // Bottom-left bracket
                                    drawLine(reticleColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeW, StrokeCap.Round)
                                    drawLine(reticleColor, Offset(left, bottom), Offset(left, bottom - cornerLen), strokeW, StrokeCap.Round)
                                    // Bottom-right bracket
                                    drawLine(reticleColor, Offset(right, bottom), Offset(right - cornerLen, bottom), strokeW, StrokeCap.Round)
                                    drawLine(reticleColor, Offset(right, bottom), Offset(right, bottom - cornerLen), strokeW, StrokeCap.Round)
                                }

                                // Subtle, minimal lock icon overlay when camera preview is frozen (no text banner)
                                if (isCameraFrozen) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xB3101016),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp)
                                            .size(36.dp)
                                            .testTag("scanner_frozen_badge")
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Camera preview frozen",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Visual Lock-On Verification Indicator at bottom of camera viewport
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isLockingOn && !isCameraFrozen,
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically(),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xD9101016),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.testTag("scanner_verifying_indicator")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = "${strings.verifyingPrefix} ${isolateLtr(verifyingCandidate.orEmpty())}…",
                                                fontFamily = if (isArabic) null else JetBrainsMonoFontFamily,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            LinearProgressIndicator(
                                                progress = { verificationProgress.coerceIn(0f, 1f) },
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = Color.White.copy(alpha = 0.18f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(5.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            savedImagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scan_from_saved_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.scanFromSavedImage)
                    }

                    imageScanError?.let { errorText ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val submitManualBarcode: () -> Unit = {
                        if (manualBarcode.isNotBlank() && hasDeliveredResult.compareAndSet(false, true)) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            ScanSoundPlayer.playScanSuccess()
                            onBarcodeDetected(manualBarcode)
                        } else if (manualBarcode.isBlank()) {
                            ScanSoundPlayer.playActionError()
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            RtlContentBlock(isArabic = isArabic) {
                                OutlinedTextField(
                                    value = manualBarcode,
                                    onValueChange = {
                                        manualBarcode = if (isQrMode) it else normalizeToWesternDigits(it)
                                    },
                                    label = { Text(if (isQrMode) strings.qrOrRoomCode else strings.barcodeNumber) },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(
                                        textDirection = TextDirection.Ltr
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = if (isQrMode) KeyboardType.Text else KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitManualBarcode() }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("scanner_manual_input")
                                )
                            }
                        }
                        Button(
                            onClick = submitManualBarcode,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("scanner_submit_button")
                        ) {
                            Text(strings.done)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
fun VisualImageSearchModal(
    catalogItems: List<BarcodeItem>,
    isProcessing: Boolean = false,
    indexingProgress: Pair<Int, Int>? = null,
    onDismiss: () -> Unit,
    onBitmapCapturedForSearch: (Bitmap) -> Unit
) {
    DismissOnScreenOffOrStopEffect(onDismiss = onDismiss)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isScannerPaused by remember { mutableStateOf(false) }
    var captureError by remember { mutableStateOf<String?>(null) }
    var pendingGalleryBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isDecodingGallery by remember { mutableStateOf(false) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current
    val hasCatalogPhotos = remember(catalogItems) { catalogItems.any { it.imagePath.isNotBlank() } }

    // 60-second camera inactivity auto-pause watchdog (Battery Saver)
    LaunchedEffect(isScannerPaused, isProcessing, pendingGalleryBitmap) {
        if (!isScannerPaused && !isProcessing && pendingGalleryBitmap == null) {
            delay(60_000L)
            isScannerPaused = true
            torchEnabled = false
        }
    }

    // 30-second torch auto-off watchdog to prevent LED battery drain
    LaunchedEffect(torchEnabled) {
        if (torchEnabled) {
            delay(30_000L)
            torchEnabled = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            captureError = null
            isDecodingGallery = true
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    loadBitmapFromUri(context, uri)
                }
                isDecodingGallery = false
                if (bmp != null) {
                    pendingGalleryBitmap = bmp
                } else {
                    ScanSoundPlayer.playActionError()
                    captureError = strings.couldNotLoadImage
                }
            }
        }
    }

    val galleryBitmapToCrop = pendingGalleryBitmap
    if (galleryBitmapToCrop != null) {
        CropAndRotateImageDialog(
            initialBitmap = galleryBitmapToCrop,
            onDismiss = { pendingGalleryBitmap = null },
            onApply = { croppedBmp ->
                pendingGalleryBitmap = null
                torchEnabled = false
                onBitmapCapturedForSearch(croppedBmp)
            }
        )
    }

    val busy = isProcessing || isDecodingGallery

    InWindowModalOverlay(
        onDismiss = {
            if (!busy) {
                torchEnabled = false
                onDismiss()
            }
        },
        horizontalPadding = 16.dp,
        verticalPadding = 12.dp,
        contentAlignment = Alignment.Center
    ) {
        val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
        val viewportSize = remember(screenHeightDp) {
            (screenHeightDp * 0.36f).coerceIn(220.dp, 310.dp)
        }
        val maxCardHeight = (maxHeight - 4.dp).coerceAtLeast(220.dp)

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = maxCardHeight)
                .wrapContentHeight()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.imageSearch,
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = if (isArabic) TextAlign.End else TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (isArabic) 8.dp else 0.dp)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (hasCameraPermission && !isScannerPaused && !busy) {
                            IconButton(
                                onClick = { torchEnabled = !torchEnabled },
                                modifier = Modifier.testTag("visual_search_torch_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                    contentDescription = if (torchEnabled) strings.turnOffFlashlightDesc else strings.turnOnFlashlightDesc,
                                    tint = if (torchEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                torchEnabled = false
                                onDismiss()
                            },
                            enabled = !busy,
                            modifier = Modifier.testTag("close_visual_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close
                            )
                        }
                    }
                }

                if (!hasCatalogPhotos) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.noCatalogPhotosHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (indexingProgress != null && indexingProgress.second > 0 && indexingProgress.first < indexingProgress.second) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = formatVisualIndexingProgress(isArabic, indexingProgress.first, indexingProgress.second),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0B0B0E),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(viewportSize)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!hasCameraPermission) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(strings.allowCamera)
                            }
                        } else if (isScannerPaused) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EnergySavingsLeaf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = strings.scannerPausedTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = strings.scannerPausedBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB0B0C0),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = { isScannerPaused = false },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("resume_visual_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.resumeScanner)
                                }
                            }
                        } else {
                            LivePreviewOnlyCameraView(
                                torchEnabled = torchEnabled,
                                onPreviewReady = { previewViewRef = it }
                            )

                            // Exact 76% square framing guide matching the crop applied on capture
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxSide = minOf(size.width, size.height) * 0.76f
                                val left = (size.width - boxSide) / 2f
                                val top = (size.height - boxSide) / 2f

                                drawRoundRect(
                                    color = primaryColor.copy(alpha = 0.85f),
                                    topLeft = Offset(left, top),
                                    size = Size(boxSide, boxSide),
                                    cornerRadius = CornerRadius(24f, 24f),
                                    style = Stroke(width = 3.5f)
                                )
                            }
                        }

                        if (busy) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x99000000)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = strings.analyzingImage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                captureError?.let { err ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val frameBmp = try {
                                previewViewRef?.bitmap
                            } catch (_: Exception) {
                                null
                            }
                            if (frameBmp != null) {
                                captureError = null
                                ScanSoundPlayer.triggerSelectionHaptic()
                                ScanSoundPlayer.playSoftClick()
                                val sq = VisualFeatureExtractor.centerCropSquare(frameBmp, 420)
                                val innerSize = (sq.width * 0.76f).toInt().coerceAtLeast(160)
                                val offset = (sq.width - innerSize) / 2
                                val focusedBmp = Bitmap.createBitmap(sq, offset, offset, innerSize, innerSize)
                                torchEnabled = false
                                onBitmapCapturedForSearch(focusedBmp)
                            } else {
                                ScanSoundPlayer.playActionError()
                                captureError = strings.cameraNotReadyError
                            }
                        },
                        enabled = !busy && hasCameraPermission && !isScannerPaused,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("capture_camera_frame_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.capture, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            captureError = null
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("visual_search_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.savedImage)
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDuplicatesDialog(
    allItems: List<BarcodeItem>,
    onConfirmDeleteDuplicates: () -> Unit,
    onDismiss: () -> Unit
) {
    val duplicateItems = remember(allItems) {
        allItems
            .groupBy { it.barcode.trim() }
            .values
            .filter { it.size > 1 }
            .flatMap { group ->
                group.sortedWith(
                    compareByDescending<BarcodeItem> { it.createdAt }
                        .thenByDescending { it.id }
                ).drop(1)
            }
    }
    var showDuplicatesList by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current

    RtlContentBlock(isArabic = isArabic) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RtlContentBlock(isArabic = isArabic) {
                Text(strings.deleteDuplicateBarcodes, modifier = Modifier.fillMaxWidth())
            }
        },
        text = {
            RtlContentBlock(isArabic = isArabic) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = formatDuplicateBarcodesCountBody(isArabic, duplicateItems.size),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (duplicateItems.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showDuplicatesList = !showDuplicatesList },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("view_duplicates_button")
                        ) {
                            Text(
                                text = if (showDuplicatesList) {
                                    "${strings.hideDuplicates} (${isolateLtr(duplicateItems.size.toString())})"
                                } else {
                                    "${strings.viewDuplicates} (${isolateLtr(duplicateItems.size.toString())})"
                                }
                            )
                        }

                        if (showDuplicatesList) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(8.dp)
                                    .testTag("duplicates_list_container"),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(duplicateItems, key = { it.id }) { dupItem ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = dupItem.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = dupItem.barcode,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                textDirection = TextDirection.Ltr
                                            ),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (duplicateItems.isNotEmpty()) {
                Button(
                    onClick = onConfirmDeleteDuplicates,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_duplicates_button")
                ) {
                    Text("${strings.delete} (${isolateLtr(duplicateItems.size.toString())})")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("confirm_delete_duplicates_button")
                ) {
                    Text(strings.ok)
                }
            }
        },
        dismissButton = {
            if (duplicateItems.isNotEmpty()) {
                TextButton(onClick = onDismiss) {
                    Text(strings.cancel)
                }
            }
        }
    )
    }
}

@Composable
private fun LiveBarcodeCameraView(
    torchEnabled: Boolean = false,
    onPreviewReady: (PreviewView) -> Unit = {},
    onBarcodeDecoded: (BarcodeDecoderUtil.DecodedBarcodeResult) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = ContextCompat.getMainExecutor(LocalContext.current)
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val isDisposed = remember { AtomicBoolean(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var boundImageAnalysis by remember { mutableStateOf<ImageAnalysis?>(null) }
    var pendingProviderFuture by remember {
        mutableStateOf<com.google.common.util.concurrent.ListenableFuture<ProcessCameraProvider>?>(null)
    }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            try {
                activeCamera?.cameraControl?.enableTorch(false)
            } catch (_: Exception) {
            }
            try {
                boundImageAnalysis?.clearAnalyzer()
            } catch (_: Exception) {
            }
            try {
                val provider = boundCameraProvider ?: pendingProviderFuture?.takeIf { it.isDone }?.get()
                provider?.unbindAll()
            } catch (_: Exception) {
            }
            activeCamera = null
            boundImageAnalysis = null
            boundCameraProvider = null
            analysisExecutor.shutdownNow()
        }
    }

    LaunchedEffect(torchEnabled, activeCamera) {
        try {
            activeCamera?.cameraControl?.enableTorch(torchEnabled)
        } catch (_: Exception) {
        }
    }

    // Continuous center-viewfinder auto-focus, auto-exposure, and auto-white-balance metering
    // so colored and close-up barcodes stay sharply focused and properly exposed
    LaunchedEffect(activeCamera) {
        val cam = activeCamera ?: return@LaunchedEffect
        while (!isDisposed.get()) {
            try {
                val factory = SurfaceOrientedMeteringPointFactory(1f, 1f)
                val centerPoint = factory.createPoint(0.5f, 0.5f)
                val action = FocusMeteringAction.Builder(
                    centerPoint,
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
                )
                    .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                cam.cameraControl.startFocusAndMetering(action)
            } catch (_: Exception) {
            }
            delay(2600L)
        }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            onPreviewReady(previewView)

            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            pendingProviderFuture = cameraProviderFuture
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    if (isDisposed.get()) {
                        try {
                            cameraProvider.unbindAll()
                        } catch (_: Exception) {
                        }
                        return@addListener
                    }
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                android.util.Size(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                if (isDisposed.get()) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                BarcodeDecoderUtil.analyzeCameraFrameWithFormat(imageProxy) { decodedResult ->
                                    if (!isDisposed.get()) {
                                        mainExecutor.execute {
                                            if (!isDisposed.get()) {
                                                onBarcodeDecoded(decodedResult)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                    boundCameraProvider = cameraProvider
                    boundImageAnalysis = imageAnalysis
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    activeCamera = camera
                    try {
                        camera.cameraControl.enableTorch(torchEnabled)
                    } catch (_: Exception) {
                    }
                } catch (_: Exception) {
                }
            }, mainExecutor)

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun LivePreviewOnlyCameraView(
    torchEnabled: Boolean = false,
    onPreviewReady: (PreviewView) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = ContextCompat.getMainExecutor(LocalContext.current)
    val isDisposed = remember { AtomicBoolean(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var pendingProviderFuture by remember {
        mutableStateOf<com.google.common.util.concurrent.ListenableFuture<ProcessCameraProvider>?>(null)
    }

    DisposableEffect(Unit) {
        onDispose {
            isDisposed.set(true)
            try {
                activeCamera?.cameraControl?.enableTorch(false)
            } catch (_: Exception) {
            }
            try {
                val provider = boundCameraProvider ?: pendingProviderFuture?.takeIf { it.isDone }?.get()
                provider?.unbindAll()
            } catch (_: Exception) {
            }
            activeCamera = null
            boundCameraProvider = null
        }
    }

    LaunchedEffect(torchEnabled, activeCamera) {
        try {
            activeCamera?.cameraControl?.enableTorch(torchEnabled)
        } catch (_: Exception) {
        }
    }

    // Continuous center-viewfinder AF/AE/AWB metering for sharp close-up product & barcode photos
    LaunchedEffect(activeCamera) {
        val cam = activeCamera ?: return@LaunchedEffect
        while (!isDisposed.get()) {
            try {
                val factory = SurfaceOrientedMeteringPointFactory(1f, 1f)
                val centerPoint = factory.createPoint(0.5f, 0.5f)
                val action = FocusMeteringAction.Builder(
                    centerPoint,
                    FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AWB
                )
                    .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
                cam.cameraControl.startFocusAndMetering(action)
            } catch (_: Exception) {
            }
            delay(2600L)
        }
    }

    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusTapToken by remember { mutableIntStateOf(0) }
    val focusRingScale = remember { androidx.compose.animation.core.Animatable(1.35f) }
    val focusRingAlpha = remember { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(focusTapToken) {
        if (focusTapToken > 0 && focusTapOffset != null) {
            focusRingScale.snapTo(1.35f)
            focusRingAlpha.snapTo(1f)
            launch {
                focusRingScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                )
            }
            delay(320L)
            focusRingAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420)
            )
            focusTapOffset = null
        }
    }

    val ringColor = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
                previewViewRef = previewView
                onPreviewReady(previewView)

                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                pendingProviderFuture = cameraProviderFuture
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        if (isDisposed.get()) {
                            try {
                                cameraProvider.unbindAll()
                            } catch (_: Exception) {
                            }
                            return@addListener
                        }
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        boundCameraProvider = cameraProvider
                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview
                        )
                        activeCamera = camera
                        try {
                            camera.cameraControl.enableTorch(torchEnabled)
                        } catch (_: Exception) {
                        }
                    } catch (_: Exception) {
                    }
                }, mainExecutor)

                previewView
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(activeCamera) {
                    detectTapGestures { offset ->
                        focusTapOffset = offset
                        focusTapToken++
                        val cam = activeCamera ?: return@detectTapGestures
                        val pv = previewViewRef ?: return@detectTapGestures
                        try {
                            val point = pv.meteringPointFactory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(
                                point,
                                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                            )
                                .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
                                .build()
                            cam.cameraControl.startFocusAndMetering(action)
                        } catch (_: Exception) {
                        }
                    }
                }
        )

        val tapPos = focusTapOffset
        if (tapPos != null && focusRingAlpha.value > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radiusPx = 28.dp.toPx() * focusRingScale.value
                drawCircle(
                    color = ringColor.copy(alpha = focusRingAlpha.value),
                    radius = radiusPx,
                    center = tapPos,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }
    }
}

fun shouldApplyHardwareFlagSecure(): Boolean {
    val fingerprint = android.os.Build.FINGERPRINT.lowercase()
    val model = android.os.Build.MODEL.lowercase()
    val manufacturer = android.os.Build.MANUFACTURER.lowercase()
    val brand = android.os.Build.BRAND.lowercase()
    val device = android.os.Build.DEVICE.lowercase()
    val product = android.os.Build.PRODUCT.lowercase()
    val hardware = android.os.Build.HARDWARE.lowercase()
    val board = android.os.Build.BOARD.lowercase()
    val tags = android.os.Build.TAGS.lowercase()
    val type = android.os.Build.TYPE.lowercase()
    val hasX86Abi = android.os.Build.SUPPORTED_ABIS.any { it.lowercase().contains("x86") }

    val isEmulatorOrStreamingEnv =
        hasX86Abi ||
        type == "userdebug" ||
        type == "eng" ||
        tags.contains("test-keys") ||
        tags.contains("dev-keys") ||
        fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        fingerprint.contains("emulator") ||
        fingerprint.contains("sdk_gphone") ||
        fingerprint.contains("cutf") ||
        fingerprint.contains("vsoc") ||
        fingerprint.contains("aosp") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk") ||
        model.contains("sdk_gphone") ||
        model.contains("cuttlefish") ||
        model.contains("aosp") ||
        manufacturer.contains("genymotion") ||
        manufacturer.contains("unknown") ||
        (brand.startsWith("generic") && device.startsWith("generic")) ||
        device.contains("emulator") ||
        device.contains("emu64") ||
        device.contains("vsoc") ||
        device.contains("cutf") ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("simulator") ||
        product.contains("vbox") ||
        product.contains("cutf") ||
        product.contains("cf_") ||
        product.contains("aosp") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf") ||
        hardware.contains("vsoc") ||
        hardware.contains("vbox") ||
        board.contains("goldfish") ||
        board.contains("ranchu") ||
        board.contains("cutf") ||
        board.contains("vsoc")

    return !isEmulatorOrStreamingEnv
}

