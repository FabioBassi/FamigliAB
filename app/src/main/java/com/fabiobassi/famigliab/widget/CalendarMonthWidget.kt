package com.fabiobassi.famigliab.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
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
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.fabiobassi.famigliab.MainActivity
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.calendar.AssignedShift
import com.fabiobassi.famigliab.data.calendar.DayScheduleSnapshot
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarEvent
import com.fabiobassi.famigliab.data.calendar.GoogleCalendarBridge
import com.fabiobassi.famigliab.data.calendar.LinkedOnCallInterval
import com.fabiobassi.famigliab.data.calendar.OnCallShift
import com.fabiobassi.famigliab.data.calendar.PersonalCalendarRepository
import com.fabiobassi.famigliab.data.calendar.contrastingContentColor
import com.fabiobassi.famigliab.data.calendar.formatDurationHoursMinutes
import com.fabiobassi.famigliab.data.calendar.parseHexColor
import com.fabiobassi.famigliab.ui.features.calendar.buildMonthGridSnapshots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MonthOffsetKey = intPreferencesKey("month_offset")
private val MonthDeltaParamKey = ActionParameters.Key<Int>("month_delta")

private data class MonthWidgetSnapshot(
    val yearMonth: YearMonth,
    val monthOffset: Int,
    val today: LocalDate,
    val days: List<DayScheduleSnapshot>,
    val daysOfWeek: List<String>,
    val hoursLabel: String,
    val onCallShortLabel: String
)

/**
 * Resizable 6-week monthly calendar widget mirroring the in-app PersonalCalendarScreen grid:
 * displays month navigation, weekday header, work shift badges, overnight shifts, on-call badges,
 * and Google/device calendar event pills.
 */
class CalendarMonthWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = PersonalCalendarRepository.getInstance(context)
        val today = LocalDate.now()
        val daysOfWeek = context.resources.getStringArray(R.array.days_of_week).toList()
        val onCallShortLabel = context.getString(R.string.shift_on_call_short)

        // Preload current state's target month data; ActionCallbacks call update() on month changes
        val initialOffset = withContext(Dispatchers.IO) {
            runCatching {
                val prefs = androidx.glance.appwidget.state.getAppWidgetState(
                    context,
                    PreferencesGlanceStateDefinition,
                    id
                )
                prefs[MonthOffsetKey] ?: 0
            }.getOrDefault(0)
        }

        val targetMonth = YearMonth.from(today).plusMonths(initialOffset.toLong())
        val monthData = withContext(Dispatchers.IO) {
            loadMonthData(
                context = context,
                repository = repository,
                yearMonth = targetMonth,
                monthOffset = initialOffset,
                today = today,
                daysOfWeek = daysOfWeek,
                onCallShortLabel = onCallShortLabel
            )
        }

        provideContent {
            GlanceTheme {
                val prefs = currentState<Preferences>()
                val liveOffset = prefs[MonthOffsetKey] ?: initialOffset
                val size = LocalSize.current
                var displayedData by remember { mutableStateOf(monthData) }

                LaunchedEffect(liveOffset) {
                    if (displayedData.monthOffset != liveOffset) {
                        val nextMonth = YearMonth.from(today).plusMonths(liveOffset.toLong())
                        displayedData = withContext(Dispatchers.IO) {
                            loadMonthData(
                                context = context,
                                repository = repository,
                                yearMonth = nextMonth,
                                monthOffset = liveOffset,
                                today = today,
                                daysOfWeek = daysOfWeek,
                                onCallShortLabel = onCallShortLabel
                            )
                        }
                    }
                }

                CalendarMonthWidgetContent(
                    size = size,
                    data = displayedData
                )
            }
        }
    }

    private suspend fun loadMonthData(
        context: Context,
        repository: PersonalCalendarRepository,
        yearMonth: YearMonth,
        monthOffset: Int,
        today: LocalDate,
        daysOfWeek: List<String>,
        onCallShortLabel: String
    ): MonthWidgetSnapshot {
        val store = repository.storeState.value
        val windowStart = yearMonth.atDay(1).minusDays(7)
        val windowEnd = yearMonth.atEndOfMonth().plusDays(14)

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

        val events = if (GoogleCalendarBridge.hasReadPermission(context)) {
            runCatching {
                GoogleCalendarBridge.queryEventsInRange(
                    context = context,
                    startDate = windowStart,
                    endDate = windowEnd,
                    hiddenCalendarIds = store.syncConfig.hiddenCalendarIds,
                    excludedSyncedEventIds = excludedSyncedIds,
                    targetSyncCalendarId = syncTargetId,
                    exportedShiftFingerprints = exportedFingerprints
                )
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val gridDays = buildMonthGridSnapshots(
            yearMonth = yearMonth,
            store = store,
            events = events
        )
        val recap = repository.calculateMonthlyRecap(yearMonth, store)
        val hoursLabel = context.getString(
            R.string.calendar_recap_button_label,
            formatDurationHoursMinutes(recap.totalCountedMinutes)
        )

        return MonthWidgetSnapshot(
            yearMonth = yearMonth,
            monthOffset = monthOffset,
            today = today,
            days = gridDays,
            daysOfWeek = daysOfWeek,
            hoursLabel = hoursLabel,
            onCallShortLabel = onCallShortLabel
        )
    }

    companion object {
        private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun triggerUpdateAsync(context: Context) {
            val appContext = context.applicationContext
            updateScope.launch {
                runCatching {
                    CalendarMonthWidget().updateAll(appContext)
                }
            }
        }
    }
}

class CalendarMonthWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CalendarMonthWidget()
}

class ChangeMonthAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val delta = parameters[MonthDeltaParamKey] ?: 0
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                val current = this[MonthOffsetKey] ?: 0
                this[MonthOffsetKey] = if (delta == 0) 0 else (current + delta).coerceIn(-60, 60)
            }
        }
        CalendarMonthWidget().update(context, glanceId)
    }
}

@Composable
private fun CalendarMonthWidgetContent(
    size: DpSize,
    data: MonthWidgetSnapshot
) {
    val locale = Locale.getDefault()
    val monthTitle = data.yearMonth
        .format(DateTimeFormatter.ofPattern("MMMM", locale))
        .replaceFirstChar { it.titlecase(locale) }
    val yearTitle = data.yearMonth.year.toString()

    val showHoursPill = size.width >= 260.dp
    val showEventText = size.width >= 230.dp
    val cellHeightDp = ((size.height.value - 72f) / 6f).coerceAtLeast(24f)
    val maxBadges = when {
        cellHeightDp < 34f -> 1
        cellHeightDp < 52f -> 2
        cellHeightDp < 72f -> 3
        else -> 4
    }

    val openCalendarAction = actionStartActivity<MainActivity>(
        actionParametersOf(NavigationAction.NavigationKey to "calendar")
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .clickable(openCalendarAction)
            .padding(8.dp)
    ) {
        // Top navigation bar mirroring CalendarTopNavigationBar
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(16.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .clickable(
                        actionRunCallback<ChangeMonthAction>(
                            actionParametersOf(MonthDeltaParamKey to -1)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "‹",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            val titleClickAction = if (data.monthOffset != 0) {
                actionRunCallback<ChangeMonthAction>(
                    actionParametersOf(MonthDeltaParamKey to 0)
                )
            } else {
                openCalendarAction
            }

            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(titleClickAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthTitle,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.width(4.dp))
                Text(
                    text = yearTitle,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }

            if (showHoursPill) {
                Box(
                    modifier = GlanceModifier
                        .background(GlanceTheme.colors.tertiaryContainer)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = data.hoursLabel,
                        style = TextStyle(
                            color = GlanceTheme.colors.onTertiaryContainer,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.width(2.dp))
            }

            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .clickable(
                        actionRunCallback<ChangeMonthAction>(
                            actionParametersOf(MonthDeltaParamKey to 1)
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "›",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSecondaryContainer,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        // Weekday header (Mon..Sun / Lun..Dom) mirroring VerticalSwipingMonthCalendar
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            data.daysOfWeek.forEachIndexed { index, label ->
                val isSunday = index == 6
                Text(
                    text = label,
                    modifier = GlanceModifier.defaultWeight(),
                    style = TextStyle(
                        color = if (isSunday) {
                            GlanceTheme.colors.error
                        } else {
                            GlanceTheme.colors.onSurfaceVariant
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(2.dp))

        // 6-week grid mirroring MonthSixWeekGrid
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .clickable(openCalendarAction)
        ) {
            for (weekIdx in 0 until 6) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .padding(vertical = 1.dp)
                ) {
                    for (dayIdx in 0 until 7) {
                        val snapshot = data.days[weekIdx * 7 + dayIdx]
                        MonthWidgetDayCell(
                            snapshot = snapshot,
                            isToday = snapshot.date == data.today,
                            isSunday = dayIdx == 6,
                            maxBadges = maxBadges,
                            showEventText = showEventText,
                            onCallShortLabel = data.onCallShortLabel,
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                                .padding(horizontal = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthWidgetDayCell(
    snapshot: DayScheduleSnapshot,
    isToday: Boolean,
    isSunday: Boolean,
    maxBadges: Int,
    showEventText: Boolean,
    onCallShortLabel: String,
    modifier: ModifierAlias = GlanceModifier
) {
    val isMarginal = !snapshot.isInDisplayedMonth
    val cellBg = when {
        isToday -> GlanceTheme.colors.primaryContainer
        isMarginal -> GlanceTheme.colors.surfaceVariant
        else -> GlanceTheme.colors.surface
    }

    Column(
        modifier = modifier
            .background(cellBg)
            .cornerRadius(7.dp)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        // Day number
        Box(
            modifier = if (isToday) {
                GlanceModifier
                    .background(GlanceTheme.colors.primary)
                    .cornerRadius(8.dp)
                    .padding(horizontal = 4.dp)
            } else {
                GlanceModifier.padding(horizontal = 1.dp)
            },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = snapshot.date.dayOfMonth.toString(),
                style = TextStyle(
                    color = when {
                        isToday -> GlanceTheme.colors.onPrimary
                        isMarginal -> GlanceTheme.colors.onSurfaceVariant
                        isSunday -> GlanceTheme.colors.error
                        else -> GlanceTheme.colors.onSurface
                    },
                    fontSize = 10.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                ),
                maxLines = 1
            )
        }

        // Render items in the exact same priority order as CalendarDayCell
        val totalItems = snapshot.overnightShiftsEndingToday.size +
            snapshot.shiftsStartingToday.size +
            snapshot.overnightShiftsStartingTodayForTomorrow.size +
            snapshot.onCallShiftsAnchoredToday.size +
            snapshot.externalOnCallIntervalsToday.size +
            snapshot.calendarEvents.size

        var rendered = 0

        for (overnight in snapshot.overnightShiftsEndingToday) {
            if (rendered >= maxBadges) break
            WidgetOvernightBadge(shift = overnight, isLeadIn = false)
            rendered++
        }

        for (shift in snapshot.shiftsStartingToday) {
            if (rendered >= maxBadges) break
            WidgetWorkShiftBadge(shift = shift, compact = !showEventText)
            rendered++
        }

        for (upcoming in snapshot.overnightShiftsStartingTodayForTomorrow) {
            if (rendered >= maxBadges) break
            WidgetOvernightBadge(shift = upcoming, isLeadIn = true)
            rendered++
        }

        for (onCall in snapshot.onCallShiftsAnchoredToday) {
            if (rendered >= maxBadges) break
            WidgetOnCallBadge(onCall = onCall, shortLabel = onCallShortLabel)
            rendered++
        }

        for (linked in snapshot.externalOnCallIntervalsToday) {
            if (rendered >= maxBadges) break
            WidgetExternalOnCallBadge(linked = linked)
            rendered++
        }

        for (event in snapshot.calendarEvents) {
            if (rendered >= maxBadges) break
            WidgetCalendarEventPill(event = event, showText = showEventText)
            rendered++
        }

        val remaining = totalItems - rendered
        if (remaining > 0) {
            Text(
                text = "+$remaining",
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

private typealias ModifierAlias = GlanceModifier

@Composable
private fun WidgetWorkShiftBadge(shift: AssignedShift, compact: Boolean) {
    val shiftColor = parseHexColor(shift.colorHex)
    val contentColor = contrastingContentColor(shiftColor)
    val label = if (!compact && (shift.spansPastMidnightIntoNextDay || shift.spansFromPreviousDay)) {
        "${shift.shortCode} ${shift.startHour}→${shift.endHour}"
    } else {
        shift.shortCode
    }
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(top = 1.dp)
            .background(shiftColor)
            .cornerRadius(3.dp)
            .padding(horizontal = 2.dp, vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = androidx.glance.color.ColorProvider(day = contentColor, night = contentColor),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetOvernightBadge(shift: AssignedShift, isLeadIn: Boolean) {
    val shiftColor = parseHexColor(shift.colorHex)
    val label = if (isLeadIn) "${shift.formattedStartTime()}→" else "↳${shift.formattedEndTime()}"
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(top = 1.dp)
            .background(shiftColor.copy(alpha = 0.25f))
            .cornerRadius(3.dp)
            .padding(horizontal = 2.dp, vertical = 1.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetOnCallBadge(onCall: OnCallShift, shortLabel: String) {
    val accent = parseHexColor(onCall.colorHex, Color(0xFFEF6C00))
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(top = 1.dp)
            .background(accent.copy(alpha = 0.22f))
            .cornerRadius(3.dp)
            .padding(horizontal = 2.dp, vertical = 1.dp)
    ) {
        Text(
            text = shortLabel,
            style = TextStyle(
                color = GlanceTheme.colors.onSurface,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetExternalOnCallBadge(linked: LinkedOnCallInterval) {
    val accent = parseHexColor(linked.parentShift.colorHex, Color(0xFFEF6C00))
    Box(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(top = 1.dp)
            .background(accent.copy(alpha = 0.16f))
            .cornerRadius(3.dp)
            .padding(horizontal = 2.dp, vertical = 1.dp)
    ) {
        Text(
            text = linked.interval.formattedStartTime(),
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WidgetCalendarEventPill(event: DeviceCalendarEvent, showText: Boolean) {
    val eventColor = Color(event.colorArgb)
    if (showText) {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(top = 1.dp)
                .background(eventColor.copy(alpha = 0.22f))
                .cornerRadius(6.dp)
                .padding(horizontal = 3.dp, vertical = 1.dp)
        ) {
            Text(
                text = event.title,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    } else {
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .height(4.dp)
                .background(eventColor)
                .cornerRadius(2.dp)
        ) {}
    }
}
