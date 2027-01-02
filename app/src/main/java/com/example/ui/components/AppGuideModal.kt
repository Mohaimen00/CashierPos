package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EnergySavingsLeaf
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class GuideCategory(val labelEn: String, val labelAr: String) {
    ALL("All", "الكل"),
    GESTURES("Gestures", "الاختصارات"),
    INDICATOR("Indicator", "المؤشر"),
    BEAM("Beam & Tray", "الإرسال"),
    SEARCH("Search", "البحث"),
    DATA("Data & Sync", "البيانات"),
    ADMIN("Admin", "المشرف"),
    EASTER_EGGS("Secrets", "الأسرار")
}

private data class GuideTipItem(
    val icon: ImageVector,
    val title: String,
    val badge: String? = null,
    val description: String,
    val illustration: (@Composable () -> Unit)? = null,
    val onLongClick: (() -> Unit)? = null
)

// Wrap ← with Right-to-Left Marks (RLM) so BiDi keeps English menu paths flowing
// strictly right-to-left in Arabic prose (e.g. "من Advanced Settings ← Keywords").
private const val ARABIC_NAV_ARROW = "\u200F←\u200F"

@Composable
fun AppGuideContent(
    isAdminMode: Boolean,
    isArabic: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val prefs = remember(context) { context.getSharedPreferences("pos_prefs", Context.MODE_PRIVATE) }
    var easterEggsUnlocked by remember {
        mutableStateOf(prefs.getBoolean("guide_easter_eggs_unlocked_v1", false))
    }
    var headerOverscrollCount by remember { mutableIntStateOf(0) }
    var scrollToSecretsChip by remember { mutableIntStateOf(0) }
    var showMilestonePreviewDialog by remember { mutableStateOf(false) }

    val visibleCategories = remember(easterEggsUnlocked) {
        buildList {
            add(GuideCategory.ALL)
            add(GuideCategory.GESTURES)
            add(GuideCategory.INDICATOR)
            add(GuideCategory.BEAM)
            add(GuideCategory.SEARCH)
            add(GuideCategory.DATA)
            add(GuideCategory.ADMIN)
            if (easterEggsUnlocked) {
                add(GuideCategory.EASTER_EGGS)
            }
        }
    }

    var selectedCategory by remember { mutableStateOf(GuideCategory.ALL) }
    val filterRowState = rememberLazyListState()
    val listState = rememberLazyListState()
    val latestIsArabic by rememberUpdatedState(isArabic)
    val latestUnlocked by rememberUpdatedState(easterEggsUnlocked)
    val overscrollThresholdPx = with(density) { 24.dp.toPx() }

    LaunchedEffect(selectedCategory) {
        listState.scrollToItem(0)
    }

    LaunchedEffect(isArabic) {
        filterRowState.scrollToItem(0)
    }

    LaunchedEffect(scrollToSecretsChip) {
        if (scrollToSecretsChip > 0) {
            kotlinx.coroutines.delay(50L)
            filterRowState.animateScrollToItem(visibleCategories.lastIndex)
        }
    }

    val showSection: (GuideCategory) -> Boolean = { cat ->
        selectedCategory == GuideCategory.ALL || selectedCategory == cat
    }

    val contentDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .testTag("app_guide_panel")
        ) {
            // Horizontal category filter bar
            LazyRow(
                state = filterRowState,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(filterRowState, overscrollThresholdPx) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                var lastX = down.position.x
                                var accum = 0f
                                var firedThisGesture = false
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) break
                                    val dx = change.position.x - lastX
                                    lastX = change.position.x
                                    if (latestUnlocked) continue
                                    val pullPastEnd = if (latestIsArabic) dx else -dx
                                    if (pullPastEnd < -4f) {
                                        accum = 0f
                                    } else if (!filterRowState.canScrollForward && pullPastEnd > 0f && !firedThisGesture) {
                                        accum += pullPastEnd
                                        if (accum >= overscrollThresholdPx) {
                                            firedThisGesture = true
                                            accum = 0f
                                            headerOverscrollCount += 1
                                            if (headerOverscrollCount >= 7) {
                                                headerOverscrollCount = 0
                                                prefs.edit()
                                                    .putBoolean("guide_easter_eggs_unlocked_v1", true)
                                                    .apply()
                                                easterEggsUnlocked = true
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedCategory = GuideCategory.EASTER_EGGS
                                                scrollToSecretsChip += 1
                                            } else {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("guide_category_filter_row"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(visibleCategories, key = { it.name }) { category ->
                    val isSelected = selectedCategory == category
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedCategory = category }
                            .testTag("guide_filter_${category.name.lowercase()}")
                    ) {
                        Text(
                            text = if (isArabic) category.labelAr else category.labelEn,
                            style = MaterialTheme.typography.labelMedium.copy(
                                textDirection = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
                            ),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            // Scroll-safe categorized guide content (fixed-height parent prevents jumping between tabs)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showSection(GuideCategory.GESTURES)) {
                    item(key = "section_gestures") {
                        GuideSectionCard(
                            title = if (isArabic) "الاختصارات وميزات المعاينة" else "Quick Gestures & Preview Tricks",
                            icon = Icons.Default.TouchApp,
                            isArabic = isArabic,
                            tips = listOf(
                                GuideTipItem(
                                    icon = Icons.Default.Edit,
                                    title = if (isArabic) "التعديل السريع من رقم الباركود" else "Quick-Edit from Barcode Pill",
                                    badge = if (isArabic) "ضغط مطوّل" else "HOLD",
                                    description = if (isArabic) {
                                        "اضغط مطوّلاً على رقم الباركود في بطاقة أي منتج للانتقال مباشرة إلى صفحة التعديل دون الحاجة لفتح المعاينة أولاً."
                                    } else {
                                        "Press and hold the barcode badge on any catalog item card to jump straight into Edit Item without opening the preview first."
                                    },
                                    illustration = { BarcodeHoldToEditIllustration() }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Lock,
                                    title = if (isArabic) "قفل المعاينة بالسحب للأسفل" else "Pull-Down Lock on Item Preview",
                                    badge = if (isArabic) "قفل العرض" else "ONE-WAY",
                                    description = if (isArabic) {
                                        "اسحب بطاقة معاينة المنتج للأسفل لقفلها. يتم إيقاف التمرير والنقر بالخارج وزر الرجوع وأزرار التعديل حتى يتمكن غيرك من مسح الباركود دون إغلاق الشاشة بالخطأ. للخروج، اضغط مطوّلاً على زر X في الأعلى أو أغلق شاشة الهاتف."
                                    } else {
                                        "Pull down on an open Item Preview card to lock it. Swiping, tapping outside, Back, and action buttons are disabled so another person can scan safely. Hold the top-right X briefly (or turn off the screen) to exit."
                                    },
                                    illustration = { PullDownLockIllustration() }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.ContentCopy,
                                    title = if (isArabic) "النسخ بلمسة واحدة داخل المعاينة" else "Tap to Copy in Preview",
                                    description = if (isArabic) {
                                        "انقر على اسم المنتج أو السعر أو بطاقة الباركود داخل المعاينة لنسخ النص مباشرة إلى الحافظة."
                                    } else {
                                        "Tap the item Name, Price badge, or Barcode card inside Item Preview to instantly copy that value to the clipboard."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.TouchApp,
                                    title = if (isArabic) "رفع السطوع مؤقتاً لمسح الباركود" else "Hold Barcode for Brightness Boost",
                                    badge = if (isArabic) "ضغط مطوّل" else "HOLD",
                                    description = if (isArabic) {
                                        "اضغط مطوّلاً على بطاقة الباركود داخل معاينة المنتج لرفع سطوع الشاشة مؤقتاً إلى أقصى درجة لتسهيل المسح. يعود السطوع تلقائياً إلى وضعه الطبيعي بعد 3 ثوانٍ من رفع إصبعك، أو فوراً عند السحب لمنتج آخر أو إغلاق المعاينة."
                                    } else {
                                        "Press and hold the barcode card inside Item Preview briefly to temporarily boost screen brightness to maximum for easier scanning. Brightness automatically returns to normal 3 seconds after release, or immediately when swiping away or closing the preview."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.SwapHoriz,
                                    title = if (isArabic) "التنقل بالسحب بين المنتجات" else "Swipe Between Items",
                                    description = if (isArabic) {
                                        "اسحب لليمين أو اليسار داخل المعاينة للتنقل مباشرة بين المنتجات المجاورة في القائمة الحالية أو نتائج البحث دون إغلاق النافذة."
                                    } else {
                                        "Swipe left or right inside Item Preview to flip directly through neighboring items in your current list or search results."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.SelectAll,
                                    title = if (isArabic) "التحديد المتعدد وإجراءات الدُفعات" else "Multi-Select & Bulk Actions",
                                    badge = if (isArabic) "ضغط مطوّل" else "HOLD",
                                    description = if (isArabic) {
                                        "اضغط مطوّلاً على أي بطاقة منتج لتفعيل وضع التحديد المتعدد. من الشريط السفلي يمكنك تحديد الكل أو نقل المحدد إلى قسم أو حذفه، ومن زر الإرسال في الأعلى يمكنك إضافته إلى قائمة الإرسال (Beam Tray)."
                                    } else {
                                        "Press and hold any item card to enter Multi-Select mode. From the bottom bar, tap Select All, Move to Category, or Delete—or tap the top-bar Beam icon to load selected items into your Beam Tray."
                                    }
                                )
                            )
                        )
                    }
                }

                if (showSection(GuideCategory.INDICATOR)) {
                    item(key = "section_indicator") {
                        GuideSectionCard(
                            title = if (isArabic) "مؤشر الحالة في أعلى اليسار" else "Top-Left Multi-Use Indicator",
                            icon = Icons.Default.Sync,
                            isArabic = isArabic,
                            tips = listOf(
                                GuideTipItem(
                                    icon = Icons.Default.DoneAll,
                                    title = if (isArabic) "حالات المزامنة والضغط للمعاينة" else "Live Sync States & Tap-to-Peek",
                                    description = if (isArabic) {
                                        "يتحوّل عدّاد المنتجات في أعلى اليسار إلى مؤشر دائري يوضّح حالة الإحصائيات، أو إرسال المزامنة (↑%) أو انتظار تأكيد المستلم، أو استلامها (↓%)، أو التحقق والتطبيق، أو أوامر الصيانة (X/N)، أو النجاح (✓/✓✓)، أو الخطأ/الرفض (! باللون الأحمر لمدة ثانيتين). كما يبقى رمز التحديث باللون الكهرماني ظاهراً عند توفر إصدار جديد حتى تقوم بالتحديث: انقر عليه لبدء التنزيل مباشرةً بحلقة تقدم (↓%) وفتح المثبّت تلقائياً عند الانتهاء (أو يبقى باللون الأخضر «جاهز للتثبيت» إذا ألغيت التثبيت). انقر على المؤشر أثناء المزامنة المُصغّرة لإعادة فتح نافذتها، أو أثناء أي حالة أخرى لعرض رسالة الحالة المختصرة."
                                    } else {
                                        "The top-left item counter smoothly morphs into a circular status indicator for stats sync, outgoing sync (↑%) and awaiting confirmation, incoming sync (↓%), unpacking/applying, admin calls (X/N), success (✓/✓✓), or errors/declines (red ! for 2s). When an app update is available, a pulsing amber update icon stays visible until you update: tap it to download directly with a live progress ring (↓%) and auto-open the installer when done (or stay green as Ready to Install if cancelled). Tap the indicator while an outgoing sync is minimized to reopen its panel, or during any other active/error state to peek at the status message."
                                    },
                                    illustration = { TopLeftIndicatorStatesIllustration() }
                                )
                            )
                        )
                    }
                }

                if (showSection(GuideCategory.BEAM)) {
                    item(key = "section_beam") {
                        GuideSectionCard(
                            title = if (isArabic) "الإرسال القريب (Beam) وقائمة الإرسال" else "Offline Beam & Beam Tray",
                            icon = Icons.Default.Hub,
                            isArabic = isArabic,
                            tips = listOf(
                                GuideTipItem(
                                    icon = Icons.Default.QrCode,
                                    title = if (isArabic) "غرف الشبكة والمتجر (Solo / Peer / Store)" else "Mesh Rooms & Stores (Solo / Peer / Store)",
                                    description = if (isArabic) {
                                        "من Settings $ARABIC_NAV_ARROW Mesh Room / Store، تكتشف الأجهزة بعضها فقط عند مشاركة نفس رمز الغرفة المكوّن من 12 حرفاً (قناة معزولة بدون إنترنت). انضم عبر مسح رمز QR أو كتابة الرمز، واختر اسماً للجهاز من 3 إلى 12 حرفاً. مغادرة الغرفة أو تغييرها لا تحذف منتجاتك أو أقسامك أو إحصائياتك أبداً."
                                    } else {
                                        "In Settings → Mesh Room / Store, devices only discover each other when sharing the same 12-character room code (isolated offline channel). Join by scanning the QR code or typing the 12-char fallback code, with a 3–12 character Register Name. Leaving or switching rooms never deletes your local items, categories, keywords, or analytics."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Hub,
                                    title = if (isArabic) "تشغيل وإيقاف الإرسال بسرعة" else "Instant Beam Power Toggle",
                                    badge = if (isArabic) "ضغط مطوّل" else "HOLD",
                                    description = if (isArabic) {
                                        "انقر على أيقونة الإرسال في الشريط العلوي لفتح نافذة الإرسال فقط دون تغيير الطاقة. يمكنك التشغيل أو الإيقاف من مفتاح الطاقة داخل أعلى نافذة الإرسال، أو مباشرةً بالضغط المطوّل على أيقونة الشريط العلوي."
                                    } else {
                                        "Tap the top-bar Beam icon to open the Beam panel without changing radio power. Turn Offline Beam ON or OFF using the power switch in the panel header, or directly by pressing and holding the top-bar icon."
                                    },
                                    illustration = { MeshHoldToggleIllustration() }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.NearMe,
                                    title = if (isArabic) "قائمة الإرسال (Beam Tray) وحفظ الجديد فقط" else "Beam Tray & Save New Only",
                                    description = if (isArabic) {
                                        "حدّد عدة منتجات ثم انقر على أيقونة الإرسال المضيئة في الأعلى لإضافتها إلى قائمة الإرسال (Beam Tray). عند الاستلام، اسحب بين البطاقات (أو انقر على النقاط) ويعرض المستلم زر Save New (n) لحفظ الباركودات غير الموجودة لديه فقط دون استبدال المنتجات الحالية."
                                    } else {
                                        "Select multiple items, then tap the highlighted top-bar Beam icon to load them into your Beam Tray. On the receiving device, swipe between cards (or tap the dots) and tap Save New (n) to save only barcodes not already in the catalog."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.QrCode,
                                    title = if (isArabic) "عرض الباركودات للمسح المباشر (Show)" else "Beam Tray Show Mode",
                                    badge = if (isArabic) "ضغط مطوّل X" else "HOLD X",
                                    description = if (isArabic) {
                                        "انقر على زر Show داخل قائمة الإرسال لعرض المنتجات واحداً تلو الآخر (الصورة والاسم والباركود) ليمسحها شخص آخر مباشرة من شاشتك. تنقّل بالسحب أو بالنقر على النقاط السفلية فقط؛ النقر بالخارج وزر الرجوع معطلان، وللخروج اضغط مطوّلاً على زر X."
                                    } else {
                                        "Tap Show inside the Beam Tray to present queued items one by one (photo, name, and barcode) for another cashier to scan from your screen. Swipe left/right or tap the dots below to switch; tap-away and Back are blocked—hold X briefly to exit."
                                    },
                                    illustration = { BeamTrayShowIllustration() }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Sync,
                                    title = if (isArabic) "الإرسال السريع واختيار أجهزة محددة" else "Quick Beam & Target Registers",
                                    description = if (isArabic) {
                                        "من خانة Quick Beam يمكنك إرسال باركود غير محفوظ أو ملاحظة نصية مباشرة. كما يمكنك النقر على أسماء الأجهزة المتصلة للإرسال إلى أجهزة محددة فقط بدلاً من الجميع."
                                    } else {
                                        "Send an unsaved barcode or note on the fly from Quick Beam. Tap individual connected register chips to beam only to chosen registers instead of broadcasting to all."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Sync,
                                    title = if (isArabic) "الاتصال السريع بدون إنترنت والتوصيل التلقائي بين الكاشيرات" else "Fast Offline Star Link & Auto Peer Fallback",
                                    description = if (isArabic) {
                                        "يعمل جهاز المشرف كمركز رئيسي لتسريع النقل بدون شبكة Wi-Fi عبر اتصال مباشر وتمرير الإرسال بين الأجهزة المتصلة تلقائياً. وإذا لم يكن المشرف متواجداً، يتصل جهازان من الكاشيرات ببعضهما تلقائياً بعد حوالي 2.5 ثانية دون أي إعداد يدوي."
                                    } else {
                                        "The Admin device automatically acts as the central Hub for fast offline Wi-Fi Direct transfers and silently relays beams between connected cashiers. When Admin is away, two cashiers still connect directly automatically after ~2.5s with no manual toggle."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.History,
                                    title = if (isArabic) "سجل الاستلام" else "Received Beam History",
                                    description = if (isArabic) {
                                        "انقر على أيقونة الساعة في أعلى نافذة الإرسال للرجوع إلى آخر 15 عنصراً تم استلامها وإعادة فتحها في أي وقت."
                                    } else {
                                        "Tap the clock icon in the Mesh panel header to re-open any of the last 15 received beams anytime."
                                    }
                                )
                            )
                        )
                    }
                }

                if (showSection(GuideCategory.SEARCH)) {
                    item(key = "section_search") {
                        GuideSectionCard(
                            title = if (isArabic) "البحث الذكي وقراءة الصور" else "Smart Search & Gallery Reading",
                            icon = Icons.Default.ImageSearch,
                            isArabic = isArabic,
                            tips = listOf(
                                GuideTipItem(
                                    icon = Icons.Default.ImageSearch,
                                    title = if (isArabic) "البحث بالصورة" else "Visual Image Search",
                                    description = if (isArabic) {
                                        "افتح البحث ثم انقر على أيقونة البحث بالصورة للعثور على المنتج بالكاميرا أو من المعرض بدون إنترنت (يدعم الألوان والنكهات المختلفة لنفس المنتج). انقر على الشاشة للتركيز التلقائي أو شغّل الفلاش، ثم انقر على صورة البحث لإعادة القص أو اضغط عرض المزيد من النتائج."
                                    } else {
                                        "Open Search and tap the photo-search icon to match items offline from your camera or gallery (including different colors and flavors of the same product). Tap to focus or use the torch, tap the query thumbnail to re-crop, or press Show more matches to widen results."
                                    },
                                    illustration = { SearchBarImageAndHistoryIllustration() }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.History,
                                    title = if (isArabic) "سجل كلمات البحث" else "Search History Chips",
                                    badge = if (isArabic) "ضغط مطوّل للحذف" else "HOLD TO REMOVE",
                                    description = if (isArabic) {
                                        "انقر على أي كلمة سابقة لإعادة البحث بها (وانقر على الكلمة المحددة لمسح البحث)، أو اضغط مطوّلاً على أي كلمة لحذفها فوراً من السجل."
                                    } else {
                                        "Tap a history chip to re-run that search (tap the active chip again to clear). Press and hold any history chip to delete it immediately."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Image,
                                    title = if (isArabic) "قراءة الباركود من صور الجهاز" else "Read Barcodes from Saved Photos",
                                    description = if (isArabic) {
                                        "داخل صفحة إضافة أو تعديل المنتج (وكذلك في Item Maintenance للمشرف)، انقر على أيقونة البحث في الصور داخل حقل الباركود لاستخراج الرقم من صورة محفوظة بدلاً من التصوير المباشر."
                                    } else {
                                        "In Create/Edit Item (and Admin Item Maintenance), tap the gallery-search icon in the barcode field to decode a barcode straight from your photos instead of scanning live."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Spellcheck,
                                    title = if (isArabic) "تحمّل الأخطاء الإملائية" else "Typo Tolerance",
                                    description = if (isArabic) {
                                        "من Advanced Settings يمكنك تحديد عدد الأحرف المسموح بالخطأ فيها (من 0 إلى 4) ليجد البحث المنتج حتى مع وجود خطأ بسيط في الكتابة."
                                    } else {
                                        "In Advanced Settings, adjust Search Typo Character Count (0–4) so slightly misspelled product names still match."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Translate,
                                    title = if (isArabic) "الكلمات المتشابهة والبديلة" else "Keyword Equivalence Groups",
                                    description = if (isArabic) {
                                        "من Advanced Settings $ARABIC_NAV_ARROW Keywords يمكنك ربط الأسماء البديلة أو الماركات أو الكلمات العربية والإنجليزية المتشابهة في مجموعة واحدة، ليظهر المنتج عند البحث بأي كلمة منها."
                                    } else {
                                        "In Advanced Settings, link nicknames, brand spellings, or Arabic & English equivalents into one group so searching any word finds items using the others."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.SwapHoriz,
                                    title = if (isArabic) "البحث داخل القسم واختصارات الأقسام" else "Category Search & Shortcuts",
                                    description = if (isArabic) {
                                        "عند البحث أثناء اختيار قسم معين، تظهر نتائج القسم أولاً ثم قسم «أقسام أخرى» مع زر All لعرض الكل. يمكنك أيضاً تفعيل أو إيقاف اختصارات الأقسام في نتائج البحث عبر خيار Show Category Search Shortcuts في الإعدادات المتقدمة."
                                    } else {
                                        "When searching inside a category, in-category matches appear first followed by an Other categories section with a quick All chip. You can toggle category shortcut cards in search via Show Category Search Shortcuts in Advanced Settings."
                                    }
                                )
                            )
                        )
                    }
                }

                if (showSection(GuideCategory.DATA)) {
                    item(key = "section_data") {
                        GuideSectionCard(
                            title = if (isArabic) "الإحصائيات والجدولة وحماية البيانات" else "Stats, Schedule & Data Safety",
                            icon = Icons.Default.Schedule,
                            isArabic = isArabic,
                            tips = listOf(
                                GuideTipItem(
                                    icon = Icons.Default.Schedule,
                                    title = if (isArabic) "أوقات احتساب الإحصائيات" else "Scan Count Schedule",
                                    description = if (isArabic) {
                                        "من Advanced Settings $ARABIC_NAV_ARROW Scan Count Schedule يمكنك تحديد ساعات العمل ليتم احتساب عمليات المسح خلالها فقط، وعند إيقاف الخيار يتوقف احتساب الإحصائيات بالكامل."
                                    } else {
                                        "In Advanced Settings, set your active shift hours so analytics only count scans during work hours. Turning the toggle OFF pauses scan counting completely."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Sync,
                                    title = if (isArabic) "مزامنة الإحصائيات عند الاتصال فقط" else "Connection-Only Queued Stats Sync",
                                    description = if (isArabic) {
                                        "تُحفظ عمليات المسح محلياً أثناء العمل لتجنب تداخل الإرسال وفقدان البيانات. وعند اتصال الأجهزة، تتبادل الإحصائيات تلقائياً بالدور وبشكل مؤكد (أو يدوياً من Scan Analytics & Statistics)."
                                    } else {
                                        "Scans stay local during shifts to avoid radio collisions. When registers connect, unsynced stats exchange cleanly in an ACK-verified queue (or tap Sync inside Scan Analytics & Statistics)."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.DeleteSweep,
                                    title = if (isArabic) "سلة المحذوفات (24 ساعة)" else "24-Hour Recently Deleted",
                                    description = if (isArabic) {
                                        "تبقى المنتجات المحذوفة محلياً على هذا الجهاز فقط لمدة 24 ساعة قبل الحذف النهائي (لا تُرسل عبر الإرسال القريب ولا تُضمّن في النسخ الاحتياطي). من Advanced Settings $ARABIC_NAV_ARROW Recently Deleted يمكنك التحديد المتعدد أو الاسترجاع للكل (Restore All) أو الحذف النهائي للكل (Delete All)."
                                    } else {
                                        "Locally deleted items stay on this register only for 24 hours before permanent removal (never synced over Offline Beam or included in backups). In Advanced Settings → Recently Deleted, use multi-select, Restore All, or Delete All."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.DeleteSweep,
                                    title = if (isArabic) "حذف الباركودات المكررة" else "Delete Duplicate Barcodes",
                                    description = if (isArabic) {
                                        "من قائمة النقاط الثلاث في الأسفل، اختر Delete Duplicate Barcodes للعثور على أي منتجات تحمل نفس رقم الباركود. يحتفظ التطبيق بأحدث نسخة، ويجمع عدد عمليات المسح، ويحذف الصور غير المستخدمة تلقائياً."
                                    } else {
                                        "Open the bottom 3-dots menu and tap Delete Duplicate Barcodes to clean up any items sharing the same barcode. The newest entry is kept, total scan counts are summed, and orphaned duplicate photos are removed automatically."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Timer,
                                    title = if (isArabic) "إيقاف الإرسال تلقائياً (Beam Auto-Turn Off)" else "Beam Auto-Turn Off",
                                    description = if (isArabic) {
                                        "من Advanced Settings $ARABIC_NAV_ARROW Beam Auto-Turn Off يمكنك ضبط مؤقت الخمول لإيقاف الإرسال القريب تلقائياً بعد فترة من عدم الاستخدام لتوفير البطارية."
                                    } else {
                                        "In Advanced Settings → Beam Auto-Turn Off, configure the idle timer to automatically switch off Beam radio after inactivity to save battery."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Image,
                                    title = if (isArabic) "التحميل الذكي للصور (Smart Photo Loading)" else "Smart Photo Loading",
                                    description = if (isArabic) {
                                        "من Advanced Settings يمكنك تفعيل Smart Photo Loading لتحميل الصور فقط عند البحث أو فتح قسم أو تقليل النتائج، مما يجعل تصفح القوائم الكبيرة أسرع وأكثر سلاسة."
                                    } else {
                                        "Enable Smart Photo Loading in Advanced Settings to load thumbnails only when browsing a category, searching, or viewing shorter lists—keeping large catalogs snappy."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Hub,
                                    title = if (isArabic) "المزامنة اللاسلكية مقابل النسخ الاحتياطي" else "Wireless Sync vs Export / Import",
                                    description = if (isArabic) {
                                        "استخدم زر Sync في الإعدادات لمزامنة الحقول المختارة لاسلكياً عبر حزمة سريعة واحدة. يمكنك تصغير نافذة الإرسال أثناء المزامنة بزر (—) في الأعلى وإعادة فتحها بالنقر على مؤشر التقدم (↑%) في الشريط العلوي، وللإلغاء استخدم Cancel Sync في الأسفل. على جهاز المستلم تظهر نافذة المراجعة أسفل الشريط العلوي لإبقاء المؤشر ظاهراً، وبحجم ممدّد ليسهل الوصول لزرّي Decline و Apply (n). أو استخدم Export / Import لحفظ نسخة احتياطية كاملة في ملف."
                                    } else {
                                        "Use Sync in Settings to wirelessly merge chosen fields in one fast archive. While sending, minimize the panel with the top-right (—) button and reopen it by tapping the top-left indicator (↑%), or tap Cancel Sync at the bottom to abort. On the receiver, the review panel sits below the top bar so the indicator stays visible, and stretches to the bottom for easy access to Decline and Apply (n). Or use Export / Import for a full backup file."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.SystemUpdate,
                                    title = if (isArabic) "التحديثات المباشرة من GitHub" else "In-App Updates (GitHub Releases)",
                                    description = if (isArabic) {
                                        "يتحقق التطبيق تلقائياً وبصمت كل 3 ساعات عند فتح التطبيق أو العودة إليه (مع إعادة المحاولة تلقائياً إذا كان الجهاز غير متصل). عند توفر إصدار جديد، يظهر مؤشر التحديث باللون الكهرماني أعلى اليسار ويبقى حتى يتم التحديث: انقر عليه للتنزيل المباشر مع حركة تقدم وفتح مثبّت Android تلقائياً عند الانتهاء. كما يمكنك التحقق يدوياً وإعادة قراءة ملاحظات الإصدار في أي وقت من Settings $ARABIC_NAV_ARROW Check for Updates (تظهر نقطة زرقاء للملاحظات غير المقروءة)، أو إيقاف التحقق التلقائي من Auto-Check Updates داخل Advanced Settings. تبقى بيانات المنتجات والإحصائيات محلية بالكامل، ويُستخدم الإنترنت للتحديثات فقط."
                                    } else {
                                        "The app silently checks GitHub Releases every 3 hours on launch or resume (retrying next time if offline). When an update is found, a persistent amber update icon appears in the top-left indicator until you update: tap it to download directly with a live progress animation and auto-open Android's installer when done. Press Settings → Check for Updates anytime to check for updates and re-read release notes (a blue dot highlights unseen notes), or toggle Auto-Check Updates in Advanced Settings. All catalog, analytics, and sync data stays strictly offline; internet is used solely for updates."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Translate,
                                    title = if (isArabic) "دعم اللغة العربية والإنجليزية بالكامل" else "Full Arabic & English Support",
                                    description = if (isArabic) {
                                        "بدّل بين العربية والإنجليزية في أي وقت من الإعدادات $ARABIC_NAV_ARROW اللغة. يتطابق التطبيق تلقائياً مع لغة جهازك عند أول تشغيل (العربية على الأجهزة العربية والإنجليزية لغيرها)، ويتبع الدليل وملاحظات الإصدار وكافة النوافذ لغة التطبيق المختارة تلقائياً، مع بقاء أزرار التنقل الرئيسية ثابتة لسهولة الاستخدام بيد واحدة والأرقام بالإنجليزية (0–9)."
                                    } else {
                                        "Switch between English and Arabic anytime in Settings → Language. Fresh installs automatically match your phone's language (Arabic on Arabic devices, English otherwise). The Guide, release notes, and all panels follow the active app language automatically, while outer navigation stays anchored for comfortable one-handed use and digits stay Western (0–9)."
                                    }
                                )
                            )
                        )
                    }
                }

                if (showSection(GuideCategory.ADMIN)) {
                    item(key = "section_admin") {
                        GuideSectionCard(
                            title = if (isArabic) "أدوات المشرف" else "Admin Tools & Managed Stores",
                            icon = Icons.Default.AdminPanelSettings,
                            isArabic = isArabic,
                            tips = listOf(
                                GuideTipItem(
                                    icon = Icons.Default.AdminPanelSettings,
                                    title = if (isArabic) "إنشاء متجر مُدار ورمز PIN محلي" else "Create Managed Store & Local Admin PIN",
                                    description = if (isArabic) {
                                        "من Settings $ARABIC_NAV_ARROW Mesh Room / Store اختر Create Managed Store. يُنشئ التطبيق مفاتيح تشفير ECDSA خاصة بمتجرك ويطلب تعيين رمز PIN محلي (4–8 أرقام) على هاتفك لحماية رموز الانضمام والنسخ. لا توجد كلمات مرور ثابتة أو قفل عند أول تشغيل."
                                    } else {
                                        "Go to Settings → Mesh Room / Store → Create Managed Store. This generates cryptographic ECDSA keys on-device and asks you to set a 4–8 digit local Admin PIN to protect your Admin QRs. Fresh installs have no activation lock or hardcoded passwords."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.QrCode,
                                    title = if (isArabic) "رمز انضمام الكاشير (محمي برمز الحماية)" else "Cashier Join QR & Fallback Code (PIN)",
                                    description = if (isArabic) {
                                        "أدخل رمز الحماية المحلي لعرض «رمز انضمام الكاشير» أو الرمز البديل المكوّن من 12 حرفاً. تقوم أجهزة الكاشير بتثبيت المفتاح العام للمشرف، فلا تُقبل أوامر الصيانة أو خيار «عرض فقط» إلا إذا كانت موقّعة رقمياً من مشرف المتجر."
                                    } else {
                                        "Enter your local Admin PIN to reveal the Cashier Join QR or 12-character fallback code. Enrolled cashiers pin your Admin public key, so Remote Item Maintenance and View-Only flags are accepted strictly when cryptographically signed by your Store Admin."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.SwapHoriz,
                                    title = if (isArabic) "تعدد المشرفين (إضافة مدير آخر / نسخة احتياطية)" else "Multi-Admin (Clone Admin QR / Backup Key)",
                                    description = if (isArabic) {
                                        "بعد التحقق برمز الحماية، يمكنك فتح «إضافة مدير آخر / نسخة احتياطية» لجعل هاتف ثانٍ مشرفاً متساوياً في الصلاحيات (مع ضبط رمز حماية محلي خاص به). يدعم المشرفون المتعددون حلّ التعارض تلقائياً (الأحدث يفوز) وتمرير الأوامر عبر المركز الرئيسي."
                                    } else {
                                        "After verifying your PIN, open Clone Admin QR / Backup to grant equal Store Admin access to a second phone (each sets its own local PIN). Multiple Admins coordinate smoothly with Last-Write-Wins conflict safety and automatic Hub relaying."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Devices,
                                    title = if (isArabic) "إشعارات الانضمام والحظر وإلغاء الحظر" else "Store Registers, Join Alerts & Ban / Unban",
                                    description = if (isArabic) {
                                        "يتلقى المشرف إشعاراً مرة واحدة عند انضمام أي جهاز جديد لأول مرة. افتح «أجهزة المتجر» لعرض جميع الأجهزة وحظر أي جهاز أو إلغاء حظره: يفصل الحظر الجهاز ويمنعه من الاتصال بالشبكة فوراً دون قفل تطبيقه المحلي، وتتزامن قائمة الحظر تلقائياً بين المشرفين."
                                    } else {
                                        "Admins receive a one-time alert whenever a new register joins for the first time. Open Store Registers to view joined devices and Ban or Unban any register: banning disconnects and blocks it from the store network without locking its local app, and ban lists sync automatically across cloned Admins."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Sync,
                                    title = if (isArabic) "تغيير رمز المتجر" else "Rotate Store Code (2-Tap + 3s Timer)",
                                    description = if (isArabic) {
                                        "افتح قسم «تغيير رمز المتجر» ثم اضغط مرتين (مع مؤقت أمان لمدة 3 ثوانٍ) لإنشاء رمز اكتشاف جديد وإرساله تلقائياً إلى جميع الأجهزة المتصلة حالياً. إذا غادر أحد الأجهزة، يمكنك أيضاً إنشاء متجر جديد دون فقدان بياناتك."
                                    } else {
                                        "Expand the Rotate Store Code dropdown and tap twice (with a 3-second safety timer) to generate a new discovery code and automatically push it to all currently online registers. Existing catalog data is never wiped."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Build,
                                    title = if (isArabic) "صيانة المنتجات عن بُعد (Item Maintenance)" else "Remote Item Maintenance (Signed)",
                                    description = if (isArabic) {
                                        "من Advanced Settings $ARABIC_NAV_ARROW Item Maintenance يمكنك إرسال أوامر حذف أو تعديل موقّعة للمنتجات إلى جميع الأجهزة. تُطبَّق الأوامر بالدور مع مؤشر تقدم X/N وتأكيد لكل جهاز (Done / Not Found / Pending) وحماية من التعارض (الأحدث يُطبَّق)."
                                    } else {
                                        "Queue signed Delete or Edit/Overwrite calls in Advanced Settings → Item Maintenance. Connected cashiers verify the Admin signature and apply them one by one with live X/N progress, ACK tracking (Done / Not Found / Pending), and Last-Write-Wins conflict protection."
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Build,
                                    title = if (isArabic) "اختصار الصيانة من المعاينة" else "Item Preview Maintenance Shortcut",
                                    badge = if (isArabic) "ضغط مطوّل" else "HOLD",
                                    description = if (isArabic) {
                                        "أثناء فتح معاينة أي منتج، اضغط مطوّلاً على أيقونة الصيانة في الزاوية العلوية لفتح Item Maintenance مع تعبئة باركود المنتج تلقائياً."
                                    } else {
                                        "While viewing any item in Item Preview, press and hold the Wrench icon in the top-right header to open Item Maintenance pre-filled with that item's barcode."
                                    },
                                    illustration = { AdminWrenchHoldIllustration() }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Security,
                                    title = if (isArabic) "عرض فقط (View-Only)" else "View-Only (Verified Admins Only)",
                                    description = if (isArabic) {
                                        "فعّل خيار View-Only على المنتجات أو Quick Beam أو Beam Tray لمنع المستلم من حفظها في قائمته أو في سجل الاستلام أو أخذ لقطة شاشة أثناء عرضها. لا يُقبل هذا القيد إلا من مشرف متجر موثّق."
                                    } else {
                                        "Toggle View-Only on items, Quick Beam, or Beam Tray so receiving cashiers can view and scan without saving them to their catalog, keeping them in Beam history, or taking screenshots. Enforced strictly for verified Store Admins."
                                    }
                                )
                            )
                        )
                    }
                }

                if (easterEggsUnlocked && selectedCategory == GuideCategory.EASTER_EGGS) {
                    item(key = "section_easter_eggs") {
                        GuideSectionCard(
                            title = if (isArabic) "الأسرار" else "Secrets",
                            icon = Icons.Default.AutoAwesome,
                            isArabic = isArabic,
                            tips = listOf(
                                GuideTipItem(
                                    icon = Icons.Default.SportsSoccer,
                                    title = if (isArabic) "ريال مدريد" else "Real Madrid",
                                    badge = "07",
                                    description = if (isArabic) "ابحث أو امسح 07 لفتح الشعار والسمة." else "Search or scan 07 for the crest and theme."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.SportsSoccer,
                                    title = if (isArabic) "برشلونة" else "FC Barcelona",
                                    badge = "10",
                                    description = if (isArabic) "ابحث أو امسح 10 لفتح الشعار والسمة." else "Search or scan 10 for the crest and theme."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Palette,
                                    title = if (isArabic) "نيون أركيد" else "Neon Arcade",
                                    badge = "2077",
                                    description = if (isArabic) "ابحث أو امسح 2077 لفتح العرض والسمة." else "Search or scan 2077 for the animation and theme."
                                ),
                                GuideTipItem(
                                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                    title = if (isArabic) "تشا-تشينغ" else "Cha-Ching",
                                    badge = "0000000000",
                                    description = if (isArabic) "ابحث أو امسح 0000000000 لفتح الصوت وسمة الفاتورة." else "Search or scan 0000000000 for the sound and Paper Receipt theme."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.ErrorOutline,
                                    title = if (isArabic) "خطأ 404" else "404 Error",
                                    badge = "404",
                                    description = if (isArabic) "ابحث أو امسح 404 لرسالة المنتج غير موجود." else "Search or scan 404 for the Item Not Found joke."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.Shuffle,
                                    title = if (isArabic) "سمة عشوائي" else "Random Theme",
                                    badge = if (isArabic) "سحب ×7" else "PULL ×7",
                                    description = if (isArabic) "اسحب أسفل قائمة ألوان السمة 7 مرات." else "Pull past the bottom of Theme Color 7 times."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.MusicNote,
                                    title = if (isArabic) "بيانو الباركود" else "Barcode Piano",
                                    badge = if (isArabic) "ضغط 5ث" else "HOLD 5s",
                                    description = if (isArabic) "اضغط مطوّلاً على العدّاد داخل المعاينة لمدة 5 ثوانٍ." else "Hold the counter badge inside Preview for 5 seconds."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.EmojiEvents,
                                    title = if (isArabic) "إنجازات المسح" else "Scan Milestones",
                                    badge = "50 → 10K",
                                    description = if (isArabic) "تظهر في الإحصائيات. اضغط مطوّلاً للمعاينة." else "Shown in Stats. Hold to preview all 8.",
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showMilestonePreviewDialog = true
                                    }
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.NightsStay,
                                    title = if (isArabic) "المناوبة الليلية" else "Night Shift",
                                    badge = "00:00–05:00",
                                    description = if (isArabic) "افتح التطبيق بين 12 ليلاً و5 صباحاً." else "Open the app between 12 AM and 5 AM."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.EnergySavingsLeaf,
                                    title = if (isArabic) "التفاحة الخضراء" else "Green Apple",
                                    badge = if (isArabic) "ضغط مطوّل" else "HOLD",
                                    description = if (isArabic) "اضغط مطوّلاً على عدّاد المنتجات في الشاشة الرئيسية." else "Hold the top-left item counter on the main screen."
                                ),
                                GuideTipItem(
                                    icon = Icons.Default.TouchApp,
                                    title = if (isArabic) "تجريبية" else "Experimental",
                                    badge = if (isArabic) "نقر ×7" else "TAP ×7",
                                    description = if (isArabic) "انقر على About في الإعدادات 7 مرات." else "Tap About in Settings 7 times."
                                )
                            )
                        )
                    }
                }

                item(key = "guide_bottom_nav_spacer") {
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }

    if (showMilestonePreviewDialog) {
        InWindowModalOverlay(
            onDismiss = { showMilestonePreviewDialog = false },
            handleBackPress = true,
            dismissOnScrimClick = true
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.20f)),
                    tonalElevation = 0.dp,
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("milestone_preview_modal")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isArabic) "معاينة أوسمة الإنجازات" else "Milestone Badges Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { showMilestonePreviewDialog = false },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isArabic) "إغلاق" else "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(420.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(PERSONAL_SCAN_MILESTONES, key = { it.threshold }) { milestone ->
                                MilestoneCelebrationCard(
                                    milestone = milestone,
                                    isArabic = isArabic,
                                    showDismissButton = false,
                                    onDismiss = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GuideSectionCard(
    title: String,
    icon: ImageVector,
    isArabic: Boolean,
    tips: List<GuideTipItem>
) {
    val textDir = if (isArabic) TextDirection.Rtl else TextDirection.Ltr
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(textDirection = textDir),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            tips.forEachIndexed { index, tip ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { base ->
                            val longClick = tip.onLongClick
                            if (longClick != null) {
                                base
                                    .clip(RoundedCornerShape(10.dp))
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = longClick
                                    )
                            } else base
                        },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = tip.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = tip.title,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = textDir),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (!tip.badge.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = tip.badge,
                                    fontFamily = if (isArabic) null else JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelSmall.copy(textDirection = textDir),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = tip.description,
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = textDir),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = if (isArabic) 19.sp else 17.sp
                    )

                    tip.illustration?.invoke()
                }
            }
        }
    }
}

// --- Theme-Aware Illustrative Mini-Diagrams (Always LTR to preserve English labels & arrow direction) ---

@Composable
private fun IllustrationFrame(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    }
}

@Composable
private fun BarcodeHoldToEditIllustration() {
    IllustrationFrame {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "62810042",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Edit Item",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun PullDownLockIllustration() {
    val ringColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    IllustrationFrame {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Pull down cue
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Pull",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            // Locked badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Locked",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            // Hold X exit ring
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier.size(26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 2.dp.toPx()
                        drawCircle(color = trackColor, style = Stroke(width = strokePx))
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 250f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = ringColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "Hold X",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TopLeftIndicatorStatesIllustration() {
    val primaryColor = MaterialTheme.colorScheme.primary
    val downloadAccent = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val successGreen = Color(0xFF16A34A)
    val errorRed = MaterialTheme.colorScheme.error

    IllustrationFrame {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Saved Items, Stats Syncing (with chart icon), Sending Sync ↑%, Awaiting Confirm
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IndicatorLegendItem(label = "Saved\nItems", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(width = 40.dp, height = 36.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "124",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                lineHeight = 11.sp,
                                color = primaryColor
                            )
                            Text(
                                text = "Items",
                                fontSize = 7.sp,
                                lineHeight = 8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IndicatorLegendItem(label = "Stats\nSyncing", modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 2.5.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = -60f,
                                sweepAngle = 115f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                IndicatorLegendItem(label = "Sending\nSync ↑%", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = 0.10f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 2.5.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = primaryColor,
                                    startAngle = -90f,
                                    sweepAngle = 210f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowUpward,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(9.dp)
                                )
                                Text(
                                    text = "58%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 7.5.sp,
                                    lineHeight = 8.sp,
                                    color = primaryColor
                                )
                            }
                        }
                    }
                }

                IndicatorLegendItem(label = "Awaiting\nConfirm", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = primaryColor.copy(alpha = 0.10f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 2.5.dp.toPx()
                                val inset = strokePx / 2f
                                drawArc(
                                    color = primaryColor.copy(alpha = 0.7f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - strokePx, size.height - strokePx),
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Row 2: Receiving Sync ↓%, Applying, Admin X/N, Done ✓ / Error !
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IndicatorLegendItem(label = "Receiving\nSync ↓%", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = downloadAccent.copy(alpha = 0.12f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 2.5.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = downloadAccent,
                                    startAngle = -90f,
                                    sweepAngle = 230f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    tint = downloadAccent,
                                    modifier = Modifier.size(9.dp)
                                )
                                Text(
                                    text = "64%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 7.5.sp,
                                    lineHeight = 8.sp,
                                    color = downloadAccent
                                )
                            }
                        }
                    }
                }

                IndicatorLegendItem(label = "Verify &\nApply", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = downloadAccent.copy(alpha = 0.12f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 2.5.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = downloadAccent,
                                    startAngle = -90f,
                                    sweepAngle = 140f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = downloadAccent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                IndicatorLegendItem(label = "Admin\nCalls X/N", modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 2.5.dp.toPx()
                            val inset = strokePx / 2f
                            val arcSize = Size(size.width - strokePx, size.height - strokePx)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 216f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "3/5",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = primaryColor
                        )
                    }
                }

                IndicatorLegendItem(label = "Done ✓ /\nError !", modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = successGreen.copy(alpha = 0.16f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokePx = 2.dp.toPx()
                                    val inset = strokePx / 2f
                                    drawArc(
                                        color = successGreen,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - strokePx, size.height - strokePx),
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = successGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = errorRed.copy(alpha = 0.16f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokePx = 2.dp.toPx()
                                    val inset = strokePx / 2f
                                    drawArc(
                                        color = errorRed,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - strokePx, size.height - strokePx),
                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.PriorityHigh,
                                    contentDescription = null,
                                    tint = errorRed,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Row 3: Update Available, Downloading Update ↓%, Ready to Install
            val updateAmber = Color(0xFFE58A00)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IndicatorLegendItem(label = "Update\nAvailable", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = updateAmber.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 2.5.dp.toPx()
                                val inset = strokePx / 2f
                                drawArc(
                                    color = updateAmber,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - strokePx, size.height - strokePx),
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = updateAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                IndicatorLegendItem(label = "Update\nDownload ↓%", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = updateAmber.copy(alpha = 0.14f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 2.5.dp.toPx()
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(
                                    color = trackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = updateAmber,
                                    startAngle = -90f,
                                    sweepAngle = 152f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = updateAmber,
                                    modifier = Modifier.size(9.dp)
                                )
                                Text(
                                    text = "42%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 7.5.sp,
                                    lineHeight = 8.sp,
                                    color = updateAmber
                                )
                            }
                        }
                    }
                }

                IndicatorLegendItem(label = "Ready to\nInstall", modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = successGreen.copy(alpha = 0.16f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 2.5.dp.toPx()
                                val inset = strokePx / 2f
                                drawArc(
                                    color = successGreen,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - strokePx, size.height - strokePx),
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = successGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicatorLegendItem(
    label: String,
    modifier: Modifier = Modifier,
    badgeContent: @Composable () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        badgeContent()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.5.sp,
            lineHeight = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MeshHoldToggleIllustration() {
    IllustrationFrame {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Hub,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = "Hold",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF16A34A).copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color(0xFF16A34A))
            ) {
                Text(
                    text = "Beam ON / OFF",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF16A34A),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun BeamTrayShowIllustration() {
    val ringColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    IllustrationFrame {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "1 / 4  •  Item Name",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "||||||||  62810042  ||||||||",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 2.dp.toPx()
                            drawCircle(color = trackColor, style = Stroke(width = strokePx))
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 240f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = ringColor,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
            // Centered swipe dots indicator (no arrows)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchBarImageAndHistoryIllustration() {
    IllustrationFrame {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.ImageSearch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(15.dp)
                        )
                    }
                    Text(
                        text = "Tap icon for Image Search…",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Milk  (hold to remove)",
                            fontSize = 9.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminWrenchHoldIllustration() {
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    IllustrationFrame {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.dp.toPx()
                    drawCircle(color = trackColor, style = Stroke(width = strokePx))
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 260f,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Item Maintenance (Pre-filled)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
