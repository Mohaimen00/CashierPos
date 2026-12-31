package com.example.ui.components

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.os.Build
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.UUID
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Automatically invokes [onDismiss] if the device screen turns off / locks
 * ([Intent.ACTION_SCREEN_OFF]) or the lifecycle transitions to [Lifecycle.Event.ON_STOP].
 * Cleans up both the [LifecycleEventObserver] and [BroadcastReceiver] on disposal without leaks.
 */
@Composable
fun DismissOnScreenOffOrStopEffect(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    DisposableEffect(lifecycleOwner, context) {
        val hasDismissed = AtomicBoolean(false)
        val triggerDismissOnce: () -> Unit = {
            if (hasDismissed.compareAndSet(false, true)) {
                currentOnDismiss()
            }
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                triggerDismissOnce()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        val screenOffReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                    triggerDismissOnce()
                }
            }
        }
        var receiverRegistered = false
        try {
            ContextCompat.registerReceiver(
                context,
                screenOffReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        } catch (_: Throwable) {
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            if (receiverRegistered) {
                try {
                    context.unregisterReceiver(screenOffReceiver)
                } catch (_: Throwable) {
                }
            }
        }
    }
}

/**
 * Standard Material 3 high-contrast switch colors across all dark and light theme presets:
 * - Unchecked: clear track with subtle thumb and defined outline border
 * - Checked: vivid primary track with crisp white thumb
 */
@Composable
fun standardM3SwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
    checkedTrackColor = MaterialTheme.colorScheme.primary,
    checkedBorderColor = MaterialTheme.colorScheme.primary,
    checkedIconColor = MaterialTheme.colorScheme.primary,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedTrackColor = Color.Transparent,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
    uncheckedIconColor = MaterialTheme.colorScheme.surface
)

/**
 * Adds downward drag-to-dismiss gesture support to modal overlay cards.
 * Dragging downward translates the card with finger tracking and invokes [onDismiss]
 * once dragged past [thresholdDp]; releasing early springs the card back into place.
 */
@Composable
fun Modifier.modalDragToDismiss(
    onDismiss: () -> Unit,
    thresholdDp: Dp = 84.dp
): Modifier {
    val density = LocalDensity.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val scope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    var rawDragAccum by remember { mutableFloatStateOf(0f) }
    val thresholdPx = with(density) { thresholdDp.toPx() }

    return this
        .pointerInput(thresholdPx) {
            detectVerticalDragGestures(
                onDragStart = {
                    rawDragAccum = 0f
                },
                onVerticalDrag = { change, dragAmount ->
                    val next = (rawDragAccum + dragAmount).coerceAtLeast(0f)
                    if (next > 0f || rawDragAccum > 0f) {
                        change.consume()
                        rawDragAccum = next
                        scope.launch {
                            dragOffsetY.snapTo(next * 0.85f)
                        }
                    }
                },
                onDragCancel = {
                    rawDragAccum = 0f
                    scope.launch {
                        dragOffsetY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                },
                onDragEnd = {
                    val finalDrag = rawDragAccum
                    rawDragAccum = 0f
                    if (finalDrag >= thresholdPx) {
                        currentOnDismiss()
                    } else {
                        scope.launch {
                            dragOffsetY.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    }
                }
            )
        }
        .graphicsLayer {
            val dy = dragOffsetY.value
            if (dy > 0f) {
                translationY = dy
                val fadeFraction = (dy / (thresholdPx * 2.4f)).coerceIn(0f, 0.35f)
                alpha = 1f - fadeFraction
            }
        }
}

/**
 * Applies a snappy 220ms FastOutSlowInEasing bottom-up slide and fade-in (0f -> 1f)
 * entrance animation rendered exclusively on the GPU via Modifier.graphicsLayer so it does not
 * trigger Compose layout or recomposition passes. Optionally attaches downward drag-to-dismiss
 * when [onDragDismiss] is provided.
 */
@Composable
fun Modifier.animateModalSurfaceEntrance(
    onDragDismiss: (() -> Unit)? = null
): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }
    val baseModifier = this.graphicsLayer {
        val p = progress.value
        alpha = p
        val scale = 0.96f + (0.04f * p)
        scaleX = scale
        scaleY = scale
        translationY = (1f - p) * 140f
    }
    return if (onDragDismiss != null) {
        baseModifier.modalDragToDismiss(onDismiss = onDragDismiss)
    } else {
        baseModifier
    }
}

internal class InWindowOverlayEntry(
    val id: String,
    content: @Composable () -> Unit
) {
    var content by mutableStateOf(content)
}

/**
 * Activity-window portal host for full-screen modals.
 *
 * Rendering text-input modals inside the Activity's own window (instead of separate Android
 * `Dialog` windows) ensures `WindowInsets.ime` is natively frame-synced at 60/120Hz with zero
 * jitter, zero `OnGlobalLayoutListener` lag, and full compatibility with Compose's built-in
 * `BringIntoView` scrolling — even when nested modals (e.g. Barcode Scanner or Catalog Picker)
 * are launched from inside another modal.
 */
class InWindowOverlayHost {
    internal val entries = mutableStateListOf<InWindowOverlayEntry>()

    internal fun upsert(id: String, content: @Composable () -> Unit) {
        val existing = entries.firstOrNull { it.id == id }
        if (existing != null) {
            existing.content = content
        } else {
            entries.add(InWindowOverlayEntry(id, content))
        }
    }

    internal fun remove(id: String) {
        entries.removeAll { it.id == id }
    }
}

val LocalInWindowOverlayHost = staticCompositionLocalOf<InWindowOverlayHost?> { null }

@Composable
fun InWindowOverlayHostRenderer(host: InWindowOverlayHost) {
    host.entries.forEach { entry ->
        key(entry.id) {
            Box(modifier = Modifier.fillMaxSize()) {
                entry.content()
            }
        }
    }
}

/**
 * Renders a full-screen, native-IME-aware modal overlay inside the Activity window via
 * [LocalInWindowOverlayHost] (falling back to inline rendering if no host is provided).
 *
 * The outer scrim covers the full screen edge-to-edge while the inner [BoxWithConstraints]
 * applies `.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime))`, so:
 * - Short modals glide smoothly above the keyboard in exact 60/120Hz sync.
 * - Tall scrollable modals smoothly cap to the exact area above the keyboard, allowing
 *   Compose's native `BringIntoView` to keep any focused text field visible with zero jitter.
 */
@Composable
fun InWindowModalOverlay(
    onDismiss: () -> Unit,
    handleBackPress: Boolean = true,
    isSecure: Boolean = false,
    dismissOnScrimClick: Boolean = true,
    scrimAlpha: Float = 0.68f,
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 10.dp,
    topPadding: Dp = verticalPadding,
    bottomPadding: Dp = verticalPadding,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxWithConstraintsScope.() -> Unit
) {
    val host = LocalInWindowOverlayHost.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentContent by rememberUpdatedState(content)
    val currentHandleBack by rememberUpdatedState(handleBackPress)
    val currentIsSecure by rememberUpdatedState(isSecure)
    val currentDismissOnScrim by rememberUpdatedState(dismissOnScrimClick)

    val overlayBody: @Composable () -> Unit = remember {
        {
            val context = LocalContext.current
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            val dismissCleanly: () -> Unit = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                currentOnDismiss()
            }

            if (currentHandleBack) {
                BackHandler(onBack = dismissCleanly)
            }

            ClearFocusOnKeyboardCloseEffect()

            if (currentIsSecure && shouldApplyHardwareFlagSecure()) {
                val activity = remember(context) {
                    var ctx = context
                    while (ctx is ContextWrapper) {
                        if (ctx is Activity) break
                        ctx = ctx.baseContext
                    }
                    ctx as? Activity
                }
                DisposableEffect(activity) {
                    val prevSecure = activity?.window?.attributes?.flags?.let {
                        (it and WindowManager.LayoutParams.FLAG_SECURE) != 0
                    } ?: false
                    activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    onDispose {
                        if (!prevSecure) {
                            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (currentDismissOnScrim) {
                                dismissCleanly()
                            }
                        }
                    )
                    .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime))
                    .padding(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = topPadding,
                        bottom = bottomPadding
                    )
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = contentAlignment,
                    content = currentContent
                )
            }
        }
    }

    if (host != null) {
        val slotId = remember { UUID.randomUUID().toString() }
        DisposableEffect(host, slotId) {
            host.upsert(slotId, overlayBody)
            onDispose {
                host.remove(slotId)
            }
        }
    } else {
        overlayBody()
    }
}

/**
 * Clears text-field focus automatically when the software keyboard transitions from open to closed,
 * without interfering with native `BringIntoView` scrolling during IME animation.
 */
@Composable
fun ClearFocusOnKeyboardCloseEffect(
    enabled: Boolean = true,
    onKeyboardClosed: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val isKeyboardOpen by rememberKeyboardOpenState()
    val currentOnClosed by rememberUpdatedState(onKeyboardClosed)
    var wasOpen by remember { mutableStateOf(false) }

    LaunchedEffect(isKeyboardOpen, enabled) {
        if (isKeyboardOpen) {
            wasOpen = true
        } else if (wasOpen) {
            wasOpen = false
            if (enabled) {
                focusManager.clearFocus()
            }
            currentOnClosed()
        }
    }
}

/**
 * Configures the enclosing Compose Dialog window (if present) for smooth edge-to-edge IME insets.
 */
@Composable
fun ConfigureDialogSoftInputResize() {
    val view = LocalView.current
    DisposableEffect(view) {
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        if (dialogWindow != null) {
            WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
            dialogWindow.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            @Suppress("DEPRECATION")
            dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        onDispose {}
    }
}

private data class DialogImeState(
    val netBottomPx: Int = 0
)

private class SharedDialogImeTracker(
    private val decorView: View
) {
    val state = mutableStateOf(DialogImeState())
    private val visibleRect = Rect()
    private var refCount = 0

    private val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
        updateFromDecorView()
    }

    private fun readCurrentNetImePx(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val rootInsets = decorView.rootWindowInsets
            val navBottom = rootInsets?.getInsets(android.view.WindowInsets.Type.navigationBars())?.bottom ?: 0
            val imeBottom = rootInsets?.getInsets(android.view.WindowInsets.Type.ime())?.bottom ?: 0
            val fromInsets = (imeBottom - navBottom).coerceAtLeast(0)
            if (fromInsets > 0) return fromInsets
        }
        decorView.getWindowVisibleDisplayFrame(visibleRect)
        val screenHeight = decorView.height
        val detectedHeight = (screenHeight - visibleRect.bottom).coerceAtLeast(0)
        val navBottom = ViewCompat.getRootWindowInsets(decorView)
            ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        return if (screenHeight > 0 && detectedHeight > screenHeight * 0.14f) {
            (detectedHeight - navBottom).coerceAtLeast(0)
        } else {
            0
        }
    }

    private fun updateFromDecorView() {
        val currentNet = readCurrentNetImePx()
        if (state.value.netBottomPx != currentNet) {
            state.value = DialogImeState(netBottomPx = currentNet)
        }
    }

    fun retain() {
        if (refCount == 0) {
            updateFromDecorView()
            decorView.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        }
        refCount++
    }

    fun release(): Boolean {
        refCount = (refCount - 1).coerceAtLeast(0)
        if (refCount == 0) {
            if (decorView.viewTreeObserver.isAlive) {
                decorView.viewTreeObserver.removeOnGlobalLayoutListener(layoutListener)
            }
            return true
        }
        return false
    }
}

private val dialogImeTrackers = WeakHashMap<View, SharedDialogImeTracker>()

/**
 * Tracks fallback IME bottom inset (in px, net of navigation bars) for a Compose Dialog window
 * without ever installing a [android.view.WindowInsetsAnimation.Callback] on `decorView` (which
 * would clobber Compose's own native `WindowInsets.ime` animation listener and cause jitter).
 * Multiple callers within the same Dialog share one reference-counted [SharedDialogImeTracker].
 */
@Composable
private fun rememberDialogImeState(): State<DialogImeState> {
    val view = LocalView.current
    val dialogWindow = remember(view) { (view.parent as? DialogWindowProvider)?.window }
    val emptyState = remember { mutableStateOf(DialogImeState()) }

    if (dialogWindow == null) {
        return emptyState
    }

    val decorView = dialogWindow.decorView
    val tracker = remember(decorView) {
        dialogImeTrackers.getOrPut(decorView) { SharedDialogImeTracker(decorView) }
    }

    DisposableEffect(decorView, tracker) {
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        dialogWindow.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT
        )
        @Suppress("DEPRECATION")
        dialogWindow.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        tracker.retain()
        onDispose {
            if (tracker.release()) {
                dialogImeTrackers.remove(decorView)
            }
        }
    }

    return tracker.state
}

/**
 * Tracks the current software keyboard (IME) height in pixels across both Activity and Dialog windows.
 */
@Composable
fun rememberKeyboardHeightPxState(): State<Int> {
    val density = LocalDensity.current
    val composeImeBottomPx = WindowInsets.ime.getBottom(density)
    val dialogImeState by rememberDialogImeState()
    return rememberUpdatedState(maxOf(composeImeBottomPx, dialogImeState.netBottomPx))
}

/**
 * Tracks whether the software keyboard (IME) is currently open across both Activity and Dialog windows.
 * Uses [derivedStateOf] so callers only recompose on open/close transitions rather than every animation frame.
 */
@Composable
fun rememberKeyboardOpenState(): State<Boolean> {
    val heightState = rememberKeyboardHeightPxState()
    return remember(heightState) {
        derivedStateOf { heightState.value > 0 }
    }
}

/**
 * Returns the extra bottom keyboard padding (in Dp) needed ONLY when the enclosing container is a
 * Compose `Dialog` window on an OS/ROM that does not forward `WindowInsets.ime` natively.
 *
 * On Android 11+ (API 30+), Compose's native `WindowInsets.ime` animates frame-by-frame with the
 * system keyboard as long as `decorView`'s `WindowInsetsAnimation.Callback` is left intact, so this
 * returns `0.dp` whenever native `WindowInsets.ime` is active — preventing double-padding jitter.
 */
@Composable
fun rememberEffectiveKeyboardPaddingDp(currentMaxHeightPx: Int): Dp {
    val view = LocalView.current
    val isInsideDialog = remember(view) { (view.parent as? DialogWindowProvider)?.window != null }
    if (!isInsideDialog) {
        return 0.dp
    }

    val density = LocalDensity.current
    val composeImeBottomPx = WindowInsets.ime.getBottom(density)
    val dialogImeState by rememberDialogImeState()

    var composeImeWorks by remember(view) { mutableStateOf(false) }
    if (composeImeBottomPx > 0) {
        composeImeWorks = true
    }

    // On API 30+, avoid a frame-1 race where rootWindowInsets reports the final IME height before
    // WindowInsets.ime's first animation frame arrives; only engage fallback if native IME stays 0.
    var allowApi30Fallback by remember(view) { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.R) }
    LaunchedEffect(dialogImeState.netBottomPx, composeImeBottomPx, composeImeWorks) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (composeImeWorks || composeImeBottomPx > 0 || dialogImeState.netBottomPx == 0) {
                allowApi30Fallback = false
            } else {
                delay(120L)
                if (!composeImeWorks && composeImeBottomPx == 0 && dialogImeState.netBottomPx > 0) {
                    allowApi30Fallback = true
                }
            }
        }
    }

    val targetDp = if (composeImeWorks || composeImeBottomPx > 0 || !allowApi30Fallback) {
        0.dp
    } else {
        with(density) { dialogImeState.netBottomPx.toDp() }
    }

    if (composeImeWorks || composeImeBottomPx > 0) {
        return 0.dp
    }

    val smoothedDp by animateDpAsState(
        targetValue = targetDp,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dialog_ime_padding"
    )

    return smoothedDp
}

/**
 * Remembers a map of field keys to their Y-offset (in px) inside a scrollable container.
 */
@Composable
fun <K> rememberFieldTopOffsetMap(): SnapshotStateMap<K, Int> {
    return remember { mutableStateMapOf() }
}

/**
 * Coordinates keyboard focus cleanup cleanly without fighting Compose's native frame-synced
 * `BringIntoView` scrolling during IME animation.
 */
@Composable
fun <K : Any> SmoothKeyboardScrollRestoreEffect(
    focusedFieldKey: K?,
    onClearFocusedField: () -> Unit,
    scrollState: ScrollState,
    fieldTopOffsetsPx: Map<K, Int>,
    isKeyboardOpen: Boolean,
    topClearanceDp: Dp = 12.dp,
    scrollToBottomWhenFocused: Boolean = false,
    clearFocusOnKeyboardDismiss: Boolean = true
) {
    val focusManager = LocalFocusManager.current
    var wasKeyboardOpen by remember { mutableStateOf(false) }

    LaunchedEffect(isKeyboardOpen) {
        if (isKeyboardOpen) {
            wasKeyboardOpen = true
        } else if (wasKeyboardOpen) {
            wasKeyboardOpen = false
            onClearFocusedField()
            if (clearFocusOnKeyboardDismiss) {
                focusManager.clearFocus()
            }
        }
    }
}
