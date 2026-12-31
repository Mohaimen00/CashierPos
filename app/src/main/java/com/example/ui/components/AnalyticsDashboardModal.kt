package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BarcodeItem
import com.example.data.BarcodeRepository
import com.example.data.DailyDateCount
import com.example.data.ItemScanSummary
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.LocalIsArabic
import com.example.ui.i18n.RtlContentBlock
import com.example.ui.i18n.formatMostScannedProducts
import com.example.ui.i18n.formatScannedProductsOnDate
import com.example.ui.i18n.formatScansCount
import com.example.ui.i18n.formatShowMoreCount
import com.example.ui.i18n.formatTotalWeekScans
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsDashboardModal(
    topItems: List<BarcodeItem>,
    weeklyChart: List<DailyDateCount>,
    weekRangeLabel: String,
    currentWeekOffset: Int,
    selectedDate: String,
    dailySummary: BarcodeRepository.DailyAnalyticsBreakdown?,
    connectedPeersCount: Int,
    onNavigateWeek: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onTriggerPeerSync: () -> Unit,
    onDismiss: () -> Unit,
    onFetchTopItemsForRange: (suspend (String, String) -> List<BarcodeItem>)? = null,
    pendingMilestone: Int? = null,
    onDismissMilestone: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    val handleDismiss: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            coroutineScope.launch {
                animProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
                onDismiss()
            }
        }
    }

    BackHandler(onBack = handleDismiss)

    var showDatePickerDialog by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val displayDayFormat = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.US) }

    val formattedSelectedDate = remember(selectedDate) {
        try {
            val d = dateFormat.parse(selectedDate)
            if (d != null) displayDayFormat.format(d) else selectedDate
        } catch (_: Exception) {
            selectedDate
        }
    }

    Dialog(
        onDismissRequest = handleDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .modalDragToDismiss(handleDismiss)
                .graphicsLayer {
                    val p = animProgress.value
                    alpha = p
                    val scale = 0.96f + (0.04f * p)
                    scaleX = scale
                    scaleY = scale
                    translationY = (1f - p) * 140f
                }
                .testTag("analytics_dashboard_modal"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Minimized Header Bar (without sync button)
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = handleDismiss,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("analytics_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close Analytics",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = LocalAppStrings.current.statistics,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                AnalyticsDashboardContent(
                    topItems = topItems,
                    weeklyChart = weeklyChart,
                    weekRangeLabel = weekRangeLabel,
                    currentWeekOffset = currentWeekOffset,
                    selectedDate = selectedDate,
                    dailySummary = dailySummary,
                    connectedPeersCount = connectedPeersCount,
                    onNavigateWeek = onNavigateWeek,
                    onSelectDate = onSelectDate,
                    onTriggerPeerSync = onTriggerPeerSync,
                    onFetchTopItemsForRange = onFetchTopItemsForRange,
                    pendingMilestone = pendingMilestone,
                    onDismissMilestone = onDismissMilestone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsDashboardContent(
    topItems: List<BarcodeItem>,
    weeklyChart: List<DailyDateCount>,
    weekRangeLabel: String,
    currentWeekOffset: Int,
    selectedDate: String,
    dailySummary: BarcodeRepository.DailyAnalyticsBreakdown?,
    connectedPeersCount: Int,
    onNavigateWeek: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onTriggerPeerSync: () -> Unit,
    modifier: Modifier = Modifier,
    onFetchTopItemsForRange: (suspend (String, String) -> List<BarcodeItem>)? = null,
    pendingMilestone: Int? = null,
    onDismissMilestone: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    var showDatePickerDialog by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val isArabic = LocalIsArabic.current
    val milestoneInfo = remember(pendingMilestone) {
        pendingMilestone?.let { milestoneInfoFor(it) }
    }
    androidx.compose.runtime.DisposableEffect(pendingMilestone) {
        onDispose {
            if (pendingMilestone != null) {
                onDismissMilestone()
            }
        }
    }

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val displayDayFormat = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.US) }

    val formattedSelectedDate = remember(selectedDate) {
        try {
            val d = dateFormat.parse(selectedDate)
            if (d != null) displayDayFormat.format(d) else selectedDate
        } catch (_: Exception) {
            selectedDate
        }
    }

    Column(
        modifier = modifier
    ) {
        if (milestoneInfo != null) {
            MilestoneCelebrationCard(
                milestone = milestoneInfo,
                isArabic = isArabic,
                onDismiss = onDismissMilestone,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        // Compact Tab Navigation synchronized with HorizontalPager
        TabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.height(46.dp)
        ) {
            Tab(
                selected = pagerState.currentPage == 0,
                onClick = {
                    coroutineScope.launch { pagerState.animateScrollToPage(0) }
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = LocalAppStrings.current.weekly,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                modifier = Modifier.testTag("analytics_tab_weekly")
            )
            Tab(
                selected = pagerState.currentPage == 1,
                onClick = {
                    coroutineScope.launch { pagerState.animateScrollToPage(1) }
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = LocalAppStrings.current.daily,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                modifier = Modifier.testTag("analytics_tab_daily")
            )
            Tab(
                selected = pagerState.currentPage == 2,
                onClick = {
                    coroutineScope.launch { pagerState.animateScrollToPage(2) }
                },
                text = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = LocalAppStrings.current.topItems,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                modifier = Modifier.testTag("analytics_tab_top_items")
            )
        }

        // Swipeable HorizontalPager Tab Content
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { page ->
            when (page) {
                0 -> WeeklyOverviewTab(
                    weeklyChart = weeklyChart,
                    weekRangeLabel = weekRangeLabel,
                    currentWeekOffset = currentWeekOffset,
                    selectedDate = selectedDate,
                    dailySummary = dailySummary,
                    onNavigateWeek = onNavigateWeek,
                    onSelectDate = {
                        onSelectDate(it)
                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                    }
                )

                1 -> DailyVolumeTab(
                    selectedDate = selectedDate,
                    formattedSelectedDate = formattedSelectedDate,
                    dailySummary = dailySummary,
                    onSelectDate = onSelectDate,
                    onOpenDatePicker = { showDatePickerDialog = true }
                )

                2 -> MostUsedItemsTab(
                    topItems = topItems,
                    onFetchTopItemsForRange = onFetchTopItemsForRange
                )
            }
        }
    }

    // Material 3 Date Picker Dialog
    if (showDatePickerDialog) {
        val initialEpochMillis = remember(selectedDate) {
            try {
                dateFormat.parse(selectedDate)?.time ?: System.currentTimeMillis()
            } catch (_: Exception) {
                System.currentTimeMillis()
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialEpochMillis)

        DatePickerDialog(
            onDismissRequest = { showDatePickerDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val pickedDate = dateFormat.format(Date(millis))
                            onSelectDate(pickedDate)
                        }
                        showDatePickerDialog = false
                    },
                    modifier = Modifier.testTag("date_picker_confirm_button")
                ) {
                    Text(LocalAppStrings.current.ok)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePickerDialog = false }) {
                    Text(LocalAppStrings.current.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun WeeklyOverviewTab(
    weeklyChart: List<DailyDateCount>,
    weekRangeLabel: String,
    currentWeekOffset: Int,
    selectedDate: String,
    dailySummary: BarcodeRepository.DailyAnalyticsBreakdown?,
    onNavigateWeek: (Int) -> Unit,
    onSelectDate: (String) -> Unit
) {
    val totalWeekScans = remember(weeklyChart) { weeklyChart.sumOf { it.count } }
    val strings = LocalAppStrings.current
    val isArabic = LocalIsArabic.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Week Navigator Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { onNavigateWeek(currentWeekOffset - 1) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("weekly_prev_week_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous week"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = weekRangeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = formatTotalWeekScans(isArabic, totalWeekScans),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        IconButton(
                            onClick = { onNavigateWeek(currentWeekOffset + 1) },
                            enabled = currentWeekOffset < 0,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("weekly_next_week_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next week",
                                tint = if (currentWeekOffset < 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            )
                        }
                    }

                    if (currentWeekOffset != 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            OutlinedButton(
                                onClick = { onNavigateWeek(0) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("weekly_current_week_button")
                            ) {
                                Text(strings.jumpToCurrentWeek, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Weekly Canvas Column Graph
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    RtlContentBlock(isArabic = isArabic) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = strings.dailyScansColumnGraph,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.tapDayColumnHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    WeeklyColumnGraph(
                        weeklyChart = weeklyChart,
                        selectedDate = selectedDate,
                        onColumnClick = onSelectDate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(205.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyColumnGraph(
    weeklyChart: List<DailyDateCount>,
    selectedDate: String,
    onColumnClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    val maxCount = remember(weeklyChart) {
        (weeklyChart.maxOfOrNull { it.count } ?: 0).coerceAtLeast(5)
    }

    val dayLabels = remember(weeklyChart) {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val numFmt = SimpleDateFormat("d", Locale.US)
        weeklyChart.map { item ->
            try {
                val d = parser.parse(item.dateStr)
                if (d != null) dayFmt.format(d) to numFmt.format(d) else item.dateStr to ""
            } catch (_: Exception) {
                item.dateStr to ""
            }
        }
    }

    val maxBarAreaHeight = 128.dp

    Box(
        modifier = modifier,
        contentAlignment = Alignment.BottomStart
    ) {
        // Subtle background reference lines across the bar chart area
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(maxBarAreaHeight)
                .align(Alignment.TopCenter)
                .padding(top = 22.dp)
        ) {
            drawLine(
                color = surfaceVariantColor,
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = surfaceVariantColor.copy(alpha = 0.5f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = surfaceVariantColor.copy(alpha = 0.7f),
                start = Offset(0f, size.height),
                end = Offset(size.width, size.height),
                strokeWidth = 1.dp.toPx()
            )
        }

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            weeklyChart.forEachIndexed { index, item ->
                val isSelected = item.dateStr == selectedDate
                val fraction = remember(item.count, maxCount) {
                    if (maxCount > 0) (item.count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f) else 0f
                }
                val barHeightDp = remember(fraction, item.count) {
                    val raw = maxBarAreaHeight * fraction
                    if (item.count > 0) raw.coerceAtLeast(8.dp) else 4.dp
                }
                val (dayLabel, dateNumLabel) = dayLabels.getOrNull(index) ?: ("" to "")

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onColumnClick(item.dateStr) }
                        .padding(vertical = 2.dp)
                        .testTag("weekly_chart_column_${item.dateStr}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    // Top area: flexible spacer pushing value text + bar to the bottom of the bar area
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = item.count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected || item.count > 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) primaryColor else onSurfaceColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .widthIn(max = 32.dp)
                                .height(barHeightDp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    when {
                                        isSelected -> primaryColor
                                        item.count > 0 -> secondaryColor
                                        else -> surfaceVariantColor
                                    }
                                )
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 1.5.dp,
                                            color = primaryColor,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Two-line Day + Date Number label at the bottom
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) primaryColor else onSurfaceVariantColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = dateNumLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) primaryColor else onSurfaceColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyVolumeTab(
    selectedDate: String,
    formattedSelectedDate: String,
    dailySummary: BarcodeRepository.DailyAnalyticsBreakdown?,
    onSelectDate: (String) -> Unit,
    onOpenDatePicker: () -> Unit
) {
    val barcoded = dailySummary?.barcodedScans ?: 0
    val allItems = dailySummary?.topItems.orEmpty().filter { it.hasBarcode && it.barcode.isNotBlank() }

    val parser = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    fun shiftDay(offsetDays: Int) {
        try {
            val d = parser.parse(selectedDate) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = d
                add(Calendar.DAY_OF_YEAR, offsetDays)
            }
            onSelectDate(parser.format(cal.time))
        } catch (_: Exception) {
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Date Selector Bar
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { shiftDay(-1) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("daily_prev_day_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOpenDatePicker() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("daily_date_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Pick date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = formattedSelectedDate,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = LocalAppStrings.current.tapToPickDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(
                        onClick = { shiftDay(1) },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("daily_next_day_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
            }
        }

        // Summary Metric Cards (Clean 2-card layout for barcoded scans)
        item {
            val dailyStrings = LocalAppStrings.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = dailyStrings.totalScans,
                    value = barcoded.toString(),
                    subtitle = dailyStrings.scansRecorded,
                    icon = BarcodeScannerIcon,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                MetricCard(
                    title = dailyStrings.products,
                    value = allItems.size.toString(),
                    subtitle = dailyStrings.uniqueScanned,
                    icon = Icons.Default.ShoppingBag,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // All Items Scanned on this Date
        item {
            RtlContentBlock {
                Text(
                    text = formatScannedProductsOnDate(LocalIsArabic.current, selectedDate, allItems.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (allItems.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = LocalAppStrings.current.noScanTelemetryForDate,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(allItems) { idx, summary ->
                ItemSummaryRow(
                    rank = idx + 1,
                    summary = summary
                )
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp,
        modifier = modifier
    ) {
        RtlContentBlock {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ItemSummaryRow(
    rank: Int,
    summary: ItemScanSummary
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                RankBadge(rank = rank)

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = summary.itemName.ifBlank { LocalAppStrings.current.unnamedProduct },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = summary.barcode,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (summary.category.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = summary.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = formatScansCount(LocalIsArabic.current, summary.scanCount),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

enum class TopItemsTimeFilter(val label: String) {
    ALL_TIME("All Time"),
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    THREE_MONTHS("3 Months"),
    SIX_MONTHS("6 Months"),
    YEAR("Year")
}

private data class TopItemsCalendarWindow(
    val startDate: String,
    val endDate: String,
    val periodLabel: String,
    val startEpochMs: Long,
    val endEpochMs: Long
)

private fun computeTopItemsCalendarWindow(
    filter: TopItemsTimeFilter,
    periodOffset: Int
): TopItemsCalendarWindow {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()

    fun setStartOfDay(c: Calendar) {
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
    }

    fun setEndOfDay(c: Calendar) {
        c.set(Calendar.HOUR_OF_DAY, 23)
        c.set(Calendar.MINUTE, 59)
        c.set(Calendar.SECOND, 59)
        c.set(Calendar.MILLISECOND, 999)
    }

    return when (filter) {
        TopItemsTimeFilter.ALL_TIME -> {
            TopItemsCalendarWindow(
                startDate = "0000-01-01",
                endDate = "9999-12-31",
                periodLabel = "All Time",
                startEpochMs = 0L,
                endEpochMs = Long.MAX_VALUE
            )
        }

        TopItemsTimeFilter.DAY -> {
            cal.add(Calendar.DAY_OF_YEAR, periodOffset)
            setStartOfDay(cal)
            val startMs = cal.timeInMillis
            val dateStr = isoFmt.format(cal.time)
            val labelFmt = SimpleDateFormat("EEE, MMM d, yyyy", Locale.US)
            val label = labelFmt.format(cal.time)
            setEndOfDay(cal)
            val endMs = cal.timeInMillis
            TopItemsCalendarWindow(
                startDate = dateStr,
                endDate = dateStr,
                periodLabel = label,
                startEpochMs = startMs,
                endEpochMs = endMs
            )
        }

        TopItemsTimeFilter.WEEK -> {
            cal.firstDayOfWeek = Calendar.SUNDAY
            val daysFromSunday = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
            cal.add(Calendar.DAY_OF_YEAR, -daysFromSunday + (periodOffset * 7))
            setStartOfDay(cal)
            val startMs = cal.timeInMillis
            val startDate = isoFmt.format(cal.time)
            val startFmt = SimpleDateFormat("MMM d", Locale.US)
            val startLabel = startFmt.format(cal.time)

            cal.add(Calendar.DAY_OF_YEAR, 6)
            setEndOfDay(cal)
            val endMs = cal.timeInMillis
            val endDate = isoFmt.format(cal.time)
            val endFmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
            val endLabel = endFmt.format(cal.time)

            TopItemsCalendarWindow(
                startDate = startDate,
                endDate = endDate,
                periodLabel = "$startLabel - $endLabel",
                startEpochMs = startMs,
                endEpochMs = endMs
            )
        }

        TopItemsTimeFilter.MONTH -> {
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.add(Calendar.MONTH, periodOffset)
            setStartOfDay(cal)
            val startMs = cal.timeInMillis
            val startDate = isoFmt.format(cal.time)
            val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
            val label = monthFmt.format(cal.time)

            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            setEndOfDay(cal)
            val endMs = cal.timeInMillis
            val endDate = isoFmt.format(cal.time)

            TopItemsCalendarWindow(
                startDate = startDate,
                endDate = endDate,
                periodLabel = label,
                startEpochMs = startMs,
                endEpochMs = endMs
            )
        }

        TopItemsTimeFilter.THREE_MONTHS -> {
            val currentQuarterStartMonth = (cal.get(Calendar.MONTH) / 3) * 3
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.MONTH, currentQuarterStartMonth)
            cal.add(Calendar.MONTH, periodOffset * 3)
            setStartOfDay(cal)
            val startMs = cal.timeInMillis
            val startDate = isoFmt.format(cal.time)
            val shortMonthFmt = SimpleDateFormat("MMM", Locale.US)
            val startMonthLabel = shortMonthFmt.format(cal.time)
            val startYear = cal.get(Calendar.YEAR)

            cal.add(Calendar.MONTH, 2)
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            setEndOfDay(cal)
            val endMs = cal.timeInMillis
            val endDate = isoFmt.format(cal.time)
            val endMonthYearFmt = SimpleDateFormat("MMM yyyy", Locale.US)
            val endLabel = endMonthYearFmt.format(cal.time)
            val endYear = cal.get(Calendar.YEAR)

            val label = if (startYear == endYear) {
                "$startMonthLabel - $endLabel"
            } else {
                "$startMonthLabel $startYear - $endLabel"
            }

            TopItemsCalendarWindow(
                startDate = startDate,
                endDate = endDate,
                periodLabel = label,
                startEpochMs = startMs,
                endEpochMs = endMs
            )
        }

        TopItemsTimeFilter.SIX_MONTHS -> {
            val currentHalfStartMonth = (cal.get(Calendar.MONTH) / 6) * 6
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.MONTH, currentHalfStartMonth)
            cal.add(Calendar.MONTH, periodOffset * 6)
            setStartOfDay(cal)
            val startMs = cal.timeInMillis
            val startDate = isoFmt.format(cal.time)
            val shortMonthFmt = SimpleDateFormat("MMM", Locale.US)
            val startMonthLabel = shortMonthFmt.format(cal.time)
            val startYear = cal.get(Calendar.YEAR)

            cal.add(Calendar.MONTH, 5)
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            setEndOfDay(cal)
            val endMs = cal.timeInMillis
            val endDate = isoFmt.format(cal.time)
            val endMonthYearFmt = SimpleDateFormat("MMM yyyy", Locale.US)
            val endLabel = endMonthYearFmt.format(cal.time)
            val endYear = cal.get(Calendar.YEAR)

            val label = if (startYear == endYear) {
                "$startMonthLabel - $endLabel"
            } else {
                "$startMonthLabel $startYear - $endLabel"
            }

            TopItemsCalendarWindow(
                startDate = startDate,
                endDate = endDate,
                periodLabel = label,
                startEpochMs = startMs,
                endEpochMs = endMs
            )
        }

        TopItemsTimeFilter.YEAR -> {
            cal.add(Calendar.YEAR, periodOffset)
            val year = cal.get(Calendar.YEAR)
            cal.set(year, Calendar.JANUARY, 1)
            setStartOfDay(cal)
            val startMs = cal.timeInMillis
            val startDate = "$year-01-01"

            cal.set(year, Calendar.DECEMBER, 31)
            setEndOfDay(cal)
            val endMs = cal.timeInMillis
            val endDate = "$year-12-31"

            TopItemsCalendarWindow(
                startDate = startDate,
                endDate = endDate,
                periodLabel = year.toString(),
                startEpochMs = startMs,
                endEpochMs = endMs
            )
        }
    }
}

@Composable
private fun MostUsedItemsTab(
    topItems: List<BarcodeItem>,
    onFetchTopItemsForRange: (suspend (String, String) -> List<BarcodeItem>)? = null
) {
    var selectedFilter by remember { mutableStateOf(TopItemsTimeFilter.ALL_TIME) }
    var periodOffset by remember { mutableIntStateOf(0) }
    var visibleCount by remember { mutableIntStateOf(100) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var rangeFilteredItems by remember { mutableStateOf<List<BarcodeItem>>(emptyList()) }

    DisposableEffect(Unit) {
        onDispose {
            selectedFilter = TopItemsTimeFilter.ALL_TIME
            periodOffset = 0
            visibleCount = 100
        }
    }

    val allTimeBarcodedItems = remember(topItems) {
        topItems.filter { it.barcode.isNotBlank() }
    }

    val calendarWindow = remember(selectedFilter, periodOffset) {
        computeTopItemsCalendarWindow(selectedFilter, periodOffset)
    }

    LaunchedEffect(selectedFilter, periodOffset, allTimeBarcodedItems) {
        if (selectedFilter == TopItemsTimeFilter.ALL_TIME) {
            rangeFilteredItems = if (onFetchTopItemsForRange != null) {
                onFetchTopItemsForRange(calendarWindow.startDate, calendarWindow.endDate)
            } else {
                allTimeBarcodedItems
            }
        } else if (onFetchTopItemsForRange != null) {
            rangeFilteredItems = onFetchTopItemsForRange(calendarWindow.startDate, calendarWindow.endDate)
        } else {
            rangeFilteredItems = allTimeBarcodedItems.filter { item ->
                item.usageCount > 0 && item.lastUsedAt in calendarWindow.startEpochMs..calendarWindow.endEpochMs
            }
        }
    }

    val displayedItems = if (selectedFilter == TopItemsTimeFilter.ALL_TIME) {
        if (rangeFilteredItems.isNotEmpty() || allTimeBarcodedItems.isEmpty()) rangeFilteredItems else allTimeBarcodedItems
    } else {
        rangeFilteredItems
    }

    val totalScans = remember(displayedItems) {
        displayedItems.sumOf { it.usageCount }
    }

    val visibleItems = remember(displayedItems, visibleCount) {
        displayedItems.take(visibleCount)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("top_items_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Total Scans Metric Summary Card with Time-Period Filter & Calendar Period Navigator
        item(key = "top_items_summary_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("top_items_all_time_scans_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = LocalAppStrings.current.totalScans,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = totalScans.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { filterMenuExpanded = !filterMenuExpanded }
                                .testTag("top_items_time_filter_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "Filter time period",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = selectedFilter.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = filterMenuExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(vertical = 4.dp)
                        ) {
                            TopItemsTimeFilter.entries.forEach { filterOption ->
                                val isCurrent = filterOption == selectedFilter
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            filterMenuExpanded = false
                                            if (selectedFilter != filterOption) {
                                                selectedFilter = filterOption
                                                periodOffset = 0
                                                visibleCount = 100
                                            }
                                        }
                                        .background(
                                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            else Color.Transparent
                                        )
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                        .testTag("top_items_filter_option_${filterOption.name.lowercase()}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = filterOption.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (isCurrent) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedFilter != TopItemsTimeFilter.ALL_TIME) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(
                                onClick = {
                                    periodOffset -= 1
                                    visibleCount = 100
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("top_items_prev_period_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous period"
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = calendarWindow.periodLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (periodOffset < 0) {
                                        periodOffset += 1
                                        visibleCount = 100
                                    }
                                },
                                enabled = periodOffset < 0,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("top_items_next_period_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next period",
                                    tint = if (periodOffset < 0) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (displayedItems.isEmpty()) {
            item(key = "top_items_empty_state") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (selectedFilter == TopItemsTimeFilter.ALL_TIME) {
                                "No barcoded items scanned yet"
                            } else {
                                "No scans recorded for ${calendarWindow.periodLabel}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            item(key = "top_items_section_header") {
                Spacer(modifier = Modifier.height(4.dp))
                RtlContentBlock {
                    Text(
                        text = formatMostScannedProducts(LocalIsArabic.current, displayedItems.size),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            itemsIndexed(
                items = visibleItems,
                key = { _, item -> item.id.takeIf { it != 0L } ?: item.barcode },
                contentType = { _, _ -> "ranked_item" }
            ) { index, item ->
                RankedItemCard(rank = index + 1, item = item)
            }

            if (displayedItems.size > visibleCount) {
                item(key = "top_items_show_more") {
                    val remaining = displayedItems.size - visibleCount
                    val nextBatch = minOf(100, remaining)
                    OutlinedButton(
                        onClick = { visibleCount += 100 },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("top_items_show_more_button")
                    ) {
                        Text(
                            text = formatShowMoreCount(LocalIsArabic.current, nextBatch),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item(key = "top_items_bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun RankedItemCard(rank: Int, item: BarcodeItem) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                RankBadge(rank = rank)

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.name.ifBlank { item.barcode },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.restrictSavingAndScreenshots) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Confidential item",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.barcode,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.category.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = item.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = formatScansCount(LocalIsArabic.current, item.usageCount),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun RankBadge(rank: Int) {
    val (badgeBg, badgeFg) = when (rank) {
        1 -> Color(0xFFFFD700) to Color(0xFF5A4400) // Gold
        2 -> Color(0xFFC0C0C0) to Color(0xFF333333) // Silver
        3 -> Color(0xFFCD7F32) to Color(0xFF4A2600) // Bronze
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(badgeBg)
    ) {
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = badgeFg
        )
    }
}
