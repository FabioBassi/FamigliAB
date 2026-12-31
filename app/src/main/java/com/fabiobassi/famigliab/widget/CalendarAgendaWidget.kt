package com.fabiobassi.famigliab.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.fabiobassi.famigliab.MainActivity
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarEvent
import com.fabiobassi.famigliab.data.calendar.GoogleCalendarBridge
import com.fabiobassi.famigliab.data.calendar.PersonalCalendarRepository
import com.fabiobassi.famigliab.ui.features.calendar.buildSingleDaySnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val MAX_FUTURE_DAYS = 6L

private data class WidgetCalendarEvent(
    val title: String,
    val timeLabel: String,
    val accentColor: Color,
    val badge: String? = null
)

private data class WidgetDaySchedule(
    val date: LocalDate,
    val dayOffset: Int,
    val events: List<WidgetCalendarEvent>
)

private data class CalendarWidgetStrings(
    val todayLabel: String,
    val tomorrowLabel: String,
    val noEventsLabel: String
)

/**
 * Read-only, resizable, size-reactive Calendar widget that displays today's events
 * along with upcoming days' events scaled to the widget's current dimensions.
 */
class CalendarAgendaWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val today = LocalDate.now()
        val locale = Locale.getDefault()
        val daysByOffset = withContext(Dispatchers.IO) {
            loadScheduleWindow(context, today)
        }
        val strings = CalendarWidgetStrings(
            todayLabel = context.getString(R.string.calendar_today),
            tomorrowLabel = context.getString(R.string.calendar_tomorrow),
            noEventsLabel = context.getString(R.string.calendar_widget_no_events)
        )

        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                CalendarAgendaContent(
                    size = size,
                    today = today,
                    locale = locale,
                    daysByOffset = daysByOffset,
                    strings = strings
                )
            }
        }
    }

    private suspend fun loadScheduleWindow(
        context: Context,
        today: LocalDate
    ): Map<Int, WidgetDaySchedule> {
        val startDate = today
        val endDate = today.plusDays(MAX_FUTURE_DAYS)
        val allDayLabel = context.getString(R.string.calendar_all_day)
        val untitledLabel = context.getString(R.string.calendar_untitled_event)
        val defaultOnCallTitle = context.getString(R.string.shift_on_call_default_title)
        val onCallBadge = context.getString(R.string.shift_on_call_short)
        val prevDayBadge = context.getString(R.string.shift_prev_day_badge)
        val nextDayBadge = context.getString(R.string.shift_next_day_badge)

        val store = PersonalCalendarRepository.getInstance(context).storeState.value
        val excludedSyncedIds = buildSet {
            store.assignedShifts.forEach { it.syncedGoogleEventId?.let(::add) }
            store.onCallShifts.forEach { addAll(it.syncedGoogleEventIds) }
        }
        val syncTargetId = store.syncConfig.takeIf { it.syncShiftsToGoogle }?.targetGoogleCalendarId
        val exportedFingerprints = if (syncTargetId != null) {
            runCatching {
                GoogleCalendarBridge.buildExportedShiftFingerprints(context, store)
            }.getOrDefault(emptySet())
        } else {
            emptySet()
        }

        val deviceEvents = if (GoogleCalendarBridge.hasReadPermission(context)) {
            runCatching {
                GoogleCalendarBridge.queryEventsInRange(
                    context = context,
                    startDate = startDate,
                    endDate = endDate,
                    hiddenCalendarIds = store.syncConfig.hiddenCalendarIds,
                    excludedSyncedEventIds = excludedSyncedIds,
                    targetSyncCalendarId = syncTargetId,
                    exportedShiftFingerprints = exportedFingerprints
                )
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val result = linkedMapOf<Int, WidgetDaySchedule>()
        for (offset in 0..MAX_FUTURE_DAYS.toInt()) {
            val date = today.plusDays(offset.toLong())
            val snapshot = buildSingleDaySnapshot(
                date = date,
                displayedMonth = YearMonth.from(date),
                store = store,
                events = deviceEvents
            )
            val items = mutableListOf<WidgetCalendarEvent>()

            // 1. Overnight shifts from the previous day continuing past midnight into this date
            snapshot.overnightShiftsEndingToday
                .sortedBy { it.endHour * 60 + it.endMinute }
                .forEach { shift ->
                    val color = runCatching { Color(shift.colorHex.toColorInt()) }
                        .getOrDefault(Color(0xFF1E88E5))
                    items += WidgetCalendarEvent(
                        title = shift.shortCode.ifBlank { shift.name },
                        timeLabel = "↳ ${shift.formattedEndTime()}",
                        accentColor = color
                    )
                }

            // 2. Work shifts anchored on this date (including those with startsOnPreviousDay)
            snapshot.shiftsStartingToday
                .sortedBy { it.startHour * 60 + it.startMinute }
                .forEach { shift ->
                    val color = runCatching { Color(shift.colorHex.toColorInt()) }
                        .getOrDefault(Color(0xFF1E88E5))
                    val timeStr = when {
                        shift.spansFromPreviousDay -> "$prevDayBadge ${shift.formattedTimeRange()}"
                        shift.spansPastMidnightIntoNextDay -> "${shift.formattedTimeRange()} $nextDayBadge"
                        else -> shift.formattedTimeRange()
                    }
                    items += WidgetCalendarEvent(
                        title = shift.shortCode.ifBlank { shift.name },
                        timeLabel = timeStr,
                        accentColor = color
                    )
                }

            // 3. Shifts anchored on the next day that start on this evening (startsOnPreviousDay = true)
            snapshot.overnightShiftsStartingTodayForTomorrow
                .sortedBy { it.startHour * 60 + it.startMinute }
                .forEach { shift ->
                    val color = runCatching { Color(shift.colorHex.toColorInt()) }
                        .getOrDefault(Color(0xFF1E88E5))
                    items += WidgetCalendarEvent(
                        title = shift.shortCode.ifBlank { shift.name },
                        timeLabel = "${shift.formattedStartTime()} →",
                        accentColor = color
                    )
                }

            // 4. Standalone on-call shifts anchored on this date
            snapshot.onCallShiftsAnchoredToday.forEach { onCall ->
                val color = runCatching { Color(onCall.colorHex.toColorInt()) }
                    .getOrDefault(Color(0xFFEF6C00))
                val timeStr = onCall.intervals.firstOrNull()?.let {
                    "${it.formattedStartTime()} – ${it.formattedEndTime()}"
                }.orEmpty()
                items += WidgetCalendarEvent(
                    title = onCall.title.ifBlank { defaultOnCallTitle },
                    timeLabel = timeStr,
                    accentColor = color,
                    badge = onCallBadge
                )
            }

            // 5. External on-call intervals overlapping this date (e.g. from tomorrow's/yesterday's on-call)
            snapshot.externalOnCallIntervalsToday.forEach { linked ->
                val color = runCatching { Color(linked.parentShift.colorHex.toColorInt()) }
                    .getOrDefault(Color(0xFFEF6C00))
                items += WidgetCalendarEvent(
                    title = linked.parentShift.title.ifBlank { defaultOnCallTitle },
                    timeLabel = "${linked.interval.formattedStartTime()} – ${linked.interval.formattedEndTime()}",
                    accentColor = color,
                    badge = onCallBadge
                )
            }

            // 6. Device / Google Calendar events occurring on this date
            snapshot.calendarEvents
                .sortedWith(
                    compareBy<DeviceCalendarEvent> { !it.allDay }
                        .thenBy { it.startMillis }
                )
                .forEach { event ->
                    items += WidgetCalendarEvent(
                        title = event.title.ifBlank { event.calendarName.ifBlank { untitledLabel } },
                        timeLabel = event.formattedTimeForDate(date, allDayLabel),
                        accentColor = Color(event.colorArgb),
                        badge = null
                    )
                }

            result[offset] = WidgetDaySchedule(
                date = date,
                dayOffset = offset,
                events = items
            )
        }
        return result
    }

    companion object {
        private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun triggerUpdateAsync(context: Context) {
            val appContext = context.applicationContext
            updateScope.launch {
                runCatching {
                    CalendarAgendaWidget().updateAll(appContext)
                }
            }
        }
    }
}

class CalendarAgendaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarAgendaWidget()
}

private fun openCalendarSectionAction() = actionStartActivity<MainActivity>(
    actionParametersOf(NavigationAction.NavigationKey to "calendar")
)

@Composable
private fun CalendarAgendaContent(
    size: DpSize,
    today: LocalDate,
    locale: Locale,
    daysByOffset: Map<Int, WidgetDaySchedule>,
    strings: CalendarWidgetStrings
) {
    val isHorizontalStrip = size.width >= 230.dp && size.height < 165.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .clickable(openCalendarSectionAction())
            .padding(if (isHorizontalStrip) 10.dp else 12.dp)
    ) {
        if (isHorizontalStrip) {
            HorizontalDaysStrip(
                size = size,
                locale = locale,
                daysByOffset = daysByOffset,
                strings = strings
            )
        } else {
            VerticalAgendaLayout(
                size = size,
                today = today,
                locale = locale,
                daysByOffset = daysByOffset,
                strings = strings
            )
        }
    }
}

@Composable
private fun HorizontalDaysStrip(
    size: DpSize,
    locale: Locale,
    daysByOffset: Map<Int, WidgetDaySchedule>,
    strings: CalendarWidgetStrings
) {
    val offsets = if (size.width >= 390.dp) {
        listOf(0, 1, 2, 3, 4)
    } else {
        listOf(0, 1, 2)
    }
    val shortDayFormatter = DateTimeFormatter.ofPattern("EEE d", locale)

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Top
    ) {
        offsets.forEachIndexed { index, offset ->
            val day = daysByOffset[offset]
            if (day != null) {
                val isToday = offset == 0
                val containerModifier = if (isToday) {
                    GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .background(GlanceTheme.colors.tertiaryContainer)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 7.dp, vertical = 6.dp)
                } else {
                    GlanceModifier
                        .defaultWeight()
                        .fillMaxHeight()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                }

                Column(modifier = containerModifier) {
                    val headerText = if (isToday) {
                        "${strings.todayLabel} · ${day.date.dayOfMonth}"
                    } else {
                        day.date.format(shortDayFormatter).replaceFirstChar { it.titlecase(locale) }
                    }
                    Text(
                        text = headerText,
                        style = TextStyle(
                            color = if (isToday) {
                                GlanceTheme.colors.onTertiaryContainer
                            } else {
                                GlanceTheme.colors.onSurface
                            },
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))

                    if (day.events.isEmpty()) {
                        Text(
                            text = strings.noEventsLabel,
                            style = TextStyle(
                                color = if (isToday) {
                                    GlanceTheme.colors.onTertiaryContainer
                                } else {
                                    GlanceTheme.colors.onSurfaceVariant
                                },
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    } else {
                        LazyColumn(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .defaultWeight()
                        ) {
                            items(day.events) { event ->
                                Box(
                                    modifier = GlanceModifier
                                        .fillMaxWidth()
                                        .clickable(openCalendarSectionAction())
                                        .padding(bottom = 2.dp)
                                ) {
                                    CompactEventRow(
                                        event = event,
                                        isToday = isToday,
                                        showTime = false
                                    )
                                }
                            }
                        }
                    }
                }

                if (index < offsets.lastIndex) {
                    Spacer(modifier = GlanceModifier.width(4.dp))
                }
            }
        }
    }
}

@Composable
private fun VerticalAgendaLayout(
    size: DpSize,
    today: LocalDate,
    locale: Locale,
    daysByOffset: Map<Int, WidgetDaySchedule>,
    strings: CalendarWidgetStrings
) {
    val showTopHeader = size.height >= 160.dp
    val showTime = size.width >= 190.dp
    val showFullDate = size.width >= 220.dp
    val headerHeightDp = if (showTopHeader) 28f else 0f
    val usableHeight = (size.height.value - 24f - headerHeightDp).coerceAtLeast(60f)

    // Choose how many upcoming days to show based on available widget height
    val futureCount = when {
        usableHeight < 130f -> 1 // 2 days (Today, Tomorrow)
        usableHeight < 195f -> 2 // 3 days (Today..+2)
        usableHeight < 270f -> 3 // 4 days (Today..+3)
        usableHeight < 345f -> 4 // 5 days (Today..+4)
        usableHeight < 425f -> 5 // 6 days (Today..+5)
        else -> 6                // 7 days (Today..+6)
    }

    val visibleOffsets = (0..futureCount).toList()
    val visibleDays = visibleOffsets.mapNotNull { daysByOffset[it] }

    val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    val fullDayFormatter = DateTimeFormatter.ofPattern("EEE d MMM", locale)
    val shortDayFormatter = DateTimeFormatter.ofPattern("EEE d", locale)

    Column(modifier = GlanceModifier.fillMaxSize()) {
        if (showTopHeader) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_calendar),
                    contentDescription = null,
                    modifier = GlanceModifier.size(16.dp),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primary)
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = today.format(monthYearFormatter).replaceFirstChar { it.titlecase(locale) },
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
        }

        LazyColumn(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
        ) {
            items(visibleDays, itemId = { it.dayOffset.toLong() }) { day ->
                val isToday = day.dayOffset == 0
                val datePart = day.date
                    .format(if (showFullDate) fullDayFormatter else shortDayFormatter)
                    .replaceFirstChar { it.titlecase(locale) }
                val dayHeaderLabel = when (day.dayOffset) {
                    0 -> "${strings.todayLabel} · $datePart"
                    1 -> if (showFullDate) "${strings.tomorrowLabel} · $datePart" else datePart
                    else -> datePart
                }

                val sectionModifier = if (isToday) {
                    GlanceModifier
                        .fillMaxWidth()
                        .background(GlanceTheme.colors.tertiaryContainer)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                } else {
                    GlanceModifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 3.dp)
                }

                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .clickable(openCalendarSectionAction())
                        .padding(bottom = 4.dp)
                ) {
                    Column(modifier = sectionModifier) {
                        Text(
                            text = dayHeaderLabel,
                            style = TextStyle(
                                color = if (isToday) {
                                    GlanceTheme.colors.onTertiaryContainer
                                } else {
                                    GlanceTheme.colors.primary
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )

                        if (day.events.isEmpty()) {
                            Text(
                                text = strings.noEventsLabel,
                                style = TextStyle(
                                    color = if (isToday) {
                                        GlanceTheme.colors.onTertiaryContainer
                                    } else {
                                        GlanceTheme.colors.onSurfaceVariant
                                    },
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        } else {
                            day.events.forEach { event ->
                                Spacer(modifier = GlanceModifier.height(2.dp))
                                CompactEventRow(
                                    event = event,
                                    isToday = isToday,
                                    showTime = showTime
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactEventRow(
    event: WidgetCalendarEvent,
    isToday: Boolean,
    showTime: Boolean
) {
    val textColor = if (isToday) {
        GlanceTheme.colors.onTertiaryContainer
    } else {
        GlanceTheme.colors.onSurface
    }
    val secondaryTextColor = if (isToday) {
        GlanceTheme.colors.onTertiaryContainer
    } else {
        GlanceTheme.colors.onSurfaceVariant
    }

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .width(3.dp)
                .height(12.dp)
                .background(event.accentColor)
                .cornerRadius(2.dp)
        ) {}
        Spacer(modifier = GlanceModifier.width(6.dp))

        val displayTitle = if (!event.badge.isNullOrBlank()) {
            "[${event.badge}] ${event.title}"
        } else {
            event.title
        }

        Text(
            text = displayTitle,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = textColor,
                fontSize = 11.sp,
                fontWeight = if (isToday) FontWeight.Medium else FontWeight.Normal
            ),
            maxLines = 1
        )

        if (showTime && event.timeLabel.isNotBlank()) {
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = event.timeLabel,
                style = TextStyle(
                    color = secondaryTextColor,
                    fontSize = 10.sp
                ),
                maxLines = 1
            )
        }
    }
}
