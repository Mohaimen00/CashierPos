package com.example.ui.managers

import com.example.util.AppLog
import com.example.data.BarcodeItem
import com.example.data.BarcodeRepository
import com.example.data.DailyDateCount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class AnalyticsUiSlice(
    val topItems: List<BarcodeItem> = emptyList(),
    val weeklyChart: List<DailyDateCount> = emptyList(),
    val weekRangeLabel: String = "",
    val weekOffset: Int = 0,
    val selectedDate: String = "",
    val dailySummary: BarcodeRepository.DailyAnalyticsBreakdown? = null
)

data class WeekDateRange(
    val startDate: String,
    val endDate: String,
    val rangeLabel: String
)

/**
 * Dedicated domain manager for analytics filtering, date-range calculations,
 * daily/weekly chart loading, and scan scheduling & cooldown rules.
 */
class PosAnalyticsManager(
    private val repository: BarcodeRepository,
    private val scope: CoroutineScope
) {
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _selectedAnalyticsDate = MutableStateFlow(isoDateFormat.format(Date()))
    val selectedAnalyticsDateFlow: StateFlow<String> = _selectedAnalyticsDate.asStateFlow()

    private val _analyticsWeekOffset = MutableStateFlow(0)
    val analyticsWeekOffsetFlow: StateFlow<Int> = _analyticsWeekOffset.asStateFlow()

    private val _analyticsWeeklyChart = MutableStateFlow<List<DailyDateCount>>(emptyList())
    private val _analyticsWeekRangeLabel = MutableStateFlow("")
    private val _analyticsDailySummary = MutableStateFlow<BarcodeRepository.DailyAnalyticsBreakdown?>(null)

    private var itemScanThresholdJob: Job? = null
    private var currentThresholdItemId: Long? = null
    private var currentFocusCountedBarcodeKey: String? = null
    private val lastScanRecordedAtByKey = mutableMapOf<String, Long>()

    val analyticsStateFlow: StateFlow<AnalyticsUiSlice> = combine(
        repository.getAllTimeTopItemsFlow(),
        _analyticsWeeklyChart,
        _analyticsWeekRangeLabel,
        _analyticsWeekOffset,
        combine(_selectedAnalyticsDate, _analyticsDailySummary) { date, summary -> date to summary }
    ) { topItems, chart, label, offset, (date, summary) ->
        AnalyticsUiSlice(
            topItems = topItems.filter { it.barcode.isNotBlank() },
            weeklyChart = chart,
            weekRangeLabel = label,
            weekOffset = offset,
            selectedDate = date,
            dailySummary = summary
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AnalyticsUiSlice(selectedDate = _selectedAnalyticsDate.value)
    )

    companion object {
        const val SCAN_INITIAL_OPEN_DELAY_MS = 1500L
        const val SCAN_SWIPE_DELAY_MS = 3000L
        const val SCAN_REOPEN_COOLDOWN_MS = 15_000L
        const val DEFAULT_SCAN_SCHEDULE_START_MINUTES = 15 * 60 + 30 // 3:30 PM (15:30)
        const val DEFAULT_SCAN_SCHEDULE_END_MINUTES = 23 * 60 + 30   // 11:30 PM (23:30)

        fun isTimeWithinScheduleWindow(
            currentMinutes: Int,
            startMinutes: Int,
            endMinutes: Int
        ): Boolean {
            val cur = currentMinutes.coerceIn(0, 24 * 60 - 1)
            val start = startMinutes.coerceIn(0, 24 * 60 - 1)
            val end = endMinutes.coerceIn(0, 24 * 60 - 1)
            return if (start <= end) {
                cur in start..end
            } else {
                // Overnight shift crossing midnight (e.g., 22:00 -> 04:00)
                cur >= start || cur <= end
            }
        }

        fun computeWeekDateRange(weekOffset: Int, referenceTimeMs: Long = System.currentTimeMillis()): WeekDateRange {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val labelFormat = SimpleDateFormat("MMM d", Locale.US)
            val calendar = Calendar.getInstance().apply {
                timeInMillis = referenceTimeMs
                firstDayOfWeek = Calendar.SUNDAY
            }
            val daysFromSunday = (calendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
            calendar.add(Calendar.DAY_OF_YEAR, -daysFromSunday + (weekOffset * 7))
            val startDate = isoFormat.format(calendar.time)
            val startLabel = labelFormat.format(calendar.time)

            calendar.add(Calendar.DAY_OF_YEAR, 6)
            val endDate = isoFormat.format(calendar.time)
            val endLabel = labelFormat.format(calendar.time)

            return WeekDateRange(
                startDate = startDate,
                endDate = endDate,
                rangeLabel = "$startLabel - $endLabel"
            )
        }

        fun getScanCooldownKey(item: BarcodeItem): String {
            val cleanBarcode = item.barcode.trim().lowercase(Locale.ROOT)
            return if (cleanBarcode.isNotEmpty()) "bc:$cleanBarcode" else "id:${item.id}"
        }
    }

    fun isWithinScheduledHours(
        nowMs: Long = System.currentTimeMillis(),
        scheduleEnabled: Boolean,
        startMinutes: Int,
        endMinutes: Int
    ): Boolean {
        if (!scheduleEnabled) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val currentMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return isTimeWithinScheduleWindow(
            currentMinutes = currentMinutes,
            startMinutes = startMinutes,
            endMinutes = endMinutes
        )
    }

    fun isCurrentThresholdItem(itemId: Long): Boolean = currentThresholdItemId == itemId

    fun refreshActiveItemCooldownOnLeave() {
        val countedKey = currentFocusCountedBarcodeKey
        if (countedKey != null) {
            lastScanRecordedAtByKey[countedKey] = System.currentTimeMillis()
            currentFocusCountedBarcodeKey = null
        }
    }

    fun scheduleScanCountingThreshold(
        item: BarcodeItem,
        delayMs: Long,
        localDeviceId: String,
        isWithinSchedule: (Long) -> Boolean,
        onItemRefreshed: (BarcodeItem) -> Unit,
        onStatsChanged: () -> Unit
    ) {
        itemScanThresholdJob?.cancel()
        itemScanThresholdJob = null
        currentThresholdItemId = item.id
        currentFocusCountedBarcodeKey = null

        val cooldownKey = getScanCooldownKey(item)
        val now = System.currentTimeMillis()
        val lastCountedAt = lastScanRecordedAtByKey[cooldownKey]
        if (lastCountedAt != null && (now - lastCountedAt) < SCAN_REOPEN_COOLDOWN_MS) {
            return
        }

        itemScanThresholdJob = scope.launch {
            delay(delayMs)
            val fireTime = System.currentTimeMillis()
            if (!isWithinSchedule(fireTime)) {
                return@launch
            }
            val recentCountAt = lastScanRecordedAtByKey[cooldownKey]
            if (recentCountAt != null && (fireTime - recentCountAt) < SCAN_REOPEN_COOLDOWN_MS) {
                return@launch
            }
            lastScanRecordedAtByKey[cooldownKey] = fireTime
            currentFocusCountedBarcodeKey = cooldownKey
            repository.recordScanEvent(localDeviceId, item)
            val refreshedItem = repository.getItemById(item.id)
            if (refreshedItem != null) {
                onItemRefreshed(refreshedItem)
            }
            refreshCurrentAnalytics()
            onStatsChanged()
        }
    }

    fun cancelScanCountingThreshold() {
        itemScanThresholdJob?.cancel()
        itemScanThresholdJob = null
        currentThresholdItemId = null
        refreshActiveItemCooldownOnLeave()
    }

    fun refreshCurrentAnalytics() {
        loadDailyAnalytics(_selectedAnalyticsDate.value)
        loadWeeklyChart(_analyticsWeekOffset.value)
    }

    fun loadDailyAnalytics(dateStr: String = _selectedAnalyticsDate.value) {
        scope.launch {
            try {
                val breakdown = repository.getDailyAnalyticsBreakdown(dateStr)
                _analyticsDailySummary.value = breakdown
            } catch (e: Exception) {
                AppLog.e("PosAnalyticsManager", "Failed to load daily analytics for $dateStr", e)
            }
        }
    }

    fun loadWeeklyChart(weekOffset: Int = _analyticsWeekOffset.value) {
        scope.launch {
            try {
                val range = computeWeekDateRange(weekOffset)
                _analyticsWeekRangeLabel.value = range.rangeLabel
                val chart = repository.getWeeklyChartData(range.startDate, range.endDate)
                _analyticsWeeklyChart.value = chart
            } catch (e: Exception) {
                AppLog.e("PosAnalyticsManager", "Failed to load weekly chart for offset $weekOffset", e)
            }
        }
    }

    fun selectAnalyticsDate(dateStr: String) {
        _selectedAnalyticsDate.value = dateStr
        loadDailyAnalytics(dateStr)
    }

    fun setAnalyticsWeekOffset(offset: Int) {
        _analyticsWeekOffset.value = offset
        loadWeeklyChart(offset)
    }

    suspend fun getTopItemsForDateRange(startDate: String, endDate: String): List<BarcodeItem> {
        return if (startDate <= "0000-01-01" && endDate >= "9999-12-31") {
            repository.getAllTimeTopItems()
        } else {
            repository.getTopItemsBetweenDates(startDate, endDate)
        }
    }
}
