package com.fabiobassi.famigliab.ui.features.calendar

import android.app.Application
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fabiobassi.famigliab.data.calendar.AssignedShift
import com.fabiobassi.famigliab.data.calendar.DayScheduleSnapshot
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarEvent
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarInfo
import com.fabiobassi.famigliab.data.calendar.GoogleCalendarBridge
import com.fabiobassi.famigliab.data.calendar.LinkedOnCallInterval
import com.fabiobassi.famigliab.data.calendar.MonthlyHoursRecap
import com.fabiobassi.famigliab.data.calendar.OnCallShift
import com.fabiobassi.famigliab.data.calendar.PersonalCalendarRepository
import com.fabiobassi.famigliab.data.calendar.PersonalCalendarStoreData
import com.fabiobassi.famigliab.data.calendar.ShiftStatusTag
import com.fabiobassi.famigliab.data.calendar.ShiftTemplate
import com.fabiobassi.famigliab.data.calendar.parseHexColor
import com.fabiobassi.famigliab.widget.CalendarAgendaWidget
import com.fabiobassi.famigliab.widget.CalendarMonthWidget
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

class PersonalCalendarViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val TOTAL_MONTH_PAGES = 2400
        const val INITIAL_MONTH_PAGE = 1200
        const val ERASER_TEMPLATE_ID = "__ERASER__"
    }

    private val appContext = application.applicationContext
    private val repository = PersonalCalendarRepository.getInstance(appContext)
    private val baseYearMonth: YearMonth = YearMonth.now()

    val storeState: StateFlow<PersonalCalendarStoreData> = repository.storeState

    private val _displayedYearMonth = MutableStateFlow(baseYearMonth)
    val displayedYearMonth: StateFlow<YearMonth> = _displayedYearMonth.asStateFlow()

    private val _hasCalendarPermission = MutableStateFlow(GoogleCalendarBridge.hasReadPermission(appContext))
    val hasCalendarPermission: StateFlow<Boolean> = _hasCalendarPermission.asStateFlow()

    private val _calendars = MutableStateFlow<List<DeviceCalendarInfo>>(emptyList())
    val calendars: StateFlow<List<DeviceCalendarInfo>> = _calendars.asStateFlow()

    private val _loadedEvents = MutableStateFlow<List<DeviceCalendarEvent>>(emptyList())
    val loadedEvents: StateFlow<List<DeviceCalendarEvent>> = _loadedEvents.asStateFlow()

    private val _isQuickStampMode = MutableStateFlow(false)
    val isQuickStampMode: StateFlow<Boolean> = _isQuickStampMode.asStateFlow()

    private val _selectedQuickTemplateId = MutableStateFlow<String?>(null)
    val selectedQuickTemplateId: StateFlow<String?> = _selectedQuickTemplateId.asStateFlow()

    val monthlyRecap: StateFlow<MonthlyHoursRecap> = combine(
        _displayedYearMonth,
        repository.storeState
    ) { ym, store ->
        repository.calculateMonthlyRecap(ym, store)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = repository.calculateMonthlyRecap(baseYearMonth)
    )

    private var eventsReloadJob: Job? = null
    private var observerDebounceJob: Job? = null

    private val calendarContentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            if (!_hasCalendarPermission.value) return
            observerDebounceJob?.cancel()
            observerDebounceJob = viewModelScope.launch {
                delay(400)
                _calendars.value = GoogleCalendarBridge.queryCalendars(appContext)
                reloadEventsAroundMonth(_displayedYearMonth.value, repository.storeState.value)
            }
        }
    }

    init {
        registerCalendarObserverIfPermitted()
        refreshPermissionAndCalendars(pullFromCloud = true)
        viewModelScope.launch {
            combine(
                _displayedYearMonth,
                repository.storeState,
                _hasCalendarPermission
            ) { ym, store, hasPerm ->
                Triple(ym, store, hasPerm)
            }.collect { (ym, store, hasPerm) ->
                if (hasPerm) {
                    reloadEventsAroundMonth(ym, store)
                } else {
                    _loadedEvents.value = emptyList()
                }
            }
        }
    }

    private var isObserverRegistered = false

    private fun registerCalendarObserverIfPermitted() {
        if (!isObserverRegistered && GoogleCalendarBridge.hasReadPermission(appContext)) {
            runCatching {
                appContext.contentResolver.registerContentObserver(
                    CalendarContract.CONTENT_URI,
                    true,
                    calendarContentObserver
                )
                isObserverRegistered = true
            }
        }
    }

    override fun onCleared() {
        if (isObserverRegistered) {
            runCatching {
                appContext.contentResolver.unregisterContentObserver(calendarContentObserver)
            }
            isObserverRegistered = false
        }
        super.onCleared()
    }

    fun yearMonthForPage(page: Int): YearMonth =
        baseYearMonth.plusMonths((page - INITIAL_MONTH_PAGE).toLong())

    fun pageForYearMonth(target: YearMonth): Int {
        val diff = ChronoUnit.MONTHS.between(baseYearMonth, target).toInt()
        return (INITIAL_MONTH_PAGE + diff).coerceIn(0, TOTAL_MONTH_PAGES - 1)
    }

    fun setDisplayedYearMonth(yearMonth: YearMonth) {
        if (_displayedYearMonth.value != yearMonth) {
            _displayedYearMonth.value = yearMonth
        }
    }

    fun refreshPermissionAndCalendars(pullFromCloud: Boolean = false) {
        val hasPerm = GoogleCalendarBridge.hasReadPermission(appContext)
        _hasCalendarPermission.value = hasPerm
        if (hasPerm) {
            registerCalendarObserverIfPermitted()
            if (pullFromCloud) {
                GoogleCalendarBridge.requestPullFromGoogleCalendars(appContext)
            }
            viewModelScope.launch {
                _calendars.value = GoogleCalendarBridge.queryCalendars(appContext)
                reloadEventsAroundMonth(_displayedYearMonth.value, repository.storeState.value)
            }
        } else {
            _calendars.value = emptyList()
            _loadedEvents.value = emptyList()
        }
    }

    private fun reloadEventsAroundMonth(centerMonth: YearMonth, store: PersonalCalendarStoreData) {
        eventsReloadJob?.cancel()
        eventsReloadJob = viewModelScope.launch {
            val windowStart = centerMonth.minusMonths(2).atDay(1).minusDays(7)
            val windowEnd = centerMonth.plusMonths(2).atEndOfMonth().plusDays(14)

            val excludedSyncedIds = buildSet {
                store.assignedShifts.forEach { s -> s.syncedGoogleEventId?.let(::add) }
                store.onCallShifts.forEach { oc -> addAll(oc.syncedGoogleEventIds) }
            }
            val syncTargetId = store.syncConfig.takeIf { it.syncShiftsToGoogle }?.targetGoogleCalendarId
            val exportedFingerprints = if (syncTargetId != null) {
                GoogleCalendarBridge.buildExportedShiftFingerprints(appContext, store)
            } else {
                emptySet()
            }

            _loadedEvents.value = GoogleCalendarBridge.queryEventsInRange(
                context = appContext,
                startDate = windowStart,
                endDate = windowEnd,
                hiddenCalendarIds = store.syncConfig.hiddenCalendarIds,
                excludedSyncedEventIds = excludedSyncedIds,
                targetSyncCalendarId = syncTargetId,
                exportedShiftFingerprints = exportedFingerprints
            )
            CalendarAgendaWidget.triggerUpdateAsync(appContext)
            CalendarMonthWidget.triggerUpdateAsync(appContext)
        }
    }

    fun toggleQuickStampMode() {
        val next = !_isQuickStampMode.value
        _isQuickStampMode.value = next
        if (next && _selectedQuickTemplateId.value == null) {
            _selectedQuickTemplateId.value = repository.storeState.value.templates.firstOrNull()?.id
                ?: ERASER_TEMPLATE_ID
        }
    }

    fun selectQuickStampTemplate(templateId: String) {
        _selectedQuickTemplateId.value = templateId
    }

    fun handleQuickStampOnDay(date: LocalDate) {
        val selectedId = _selectedQuickTemplateId.value ?: return
        viewModelScope.launch {
            if (selectedId == ERASER_TEMPLATE_ID) {
                repository.clearShiftsOnDate(date)
            } else {
                val tpl = repository.storeState.value.templates.find { it.id == selectedId }
                if (tpl != null) {
                    repository.assignTemplateToDate(date, tpl, replaceExistingOnDate = true)
                }
            }
        }
    }

    fun assignTemplateToDate(date: LocalDate, template: ShiftTemplate, replaceExisting: Boolean = false) {
        viewModelScope.launch {
            repository.assignTemplateToDate(date, template, replaceExistingOnDate = replaceExisting)
        }
    }

    fun upsertAssignedShift(shift: AssignedShift) {
        viewModelScope.launch {
            repository.upsertAssignedShift(shift)
        }
    }

    fun updateShiftStatusTag(shiftId: String, tag: ShiftStatusTag) {
        viewModelScope.launch {
            repository.updateShiftStatusTag(shiftId, tag)
        }
    }

    fun deleteAssignedShift(shiftId: String) {
        viewModelScope.launch {
            repository.deleteAssignedShift(shiftId)
        }
    }

    fun upsertOnCallShift(onCallShift: OnCallShift) {
        viewModelScope.launch {
            repository.upsertOnCallShift(onCallShift)
        }
    }

    fun deleteOnCallShift(onCallShiftId: String) {
        viewModelScope.launch {
            repository.deleteOnCallShift(onCallShiftId)
        }
    }

    fun setCalendarVisible(calendar: DeviceCalendarInfo, visible: Boolean) {
        viewModelScope.launch {
            if (visible && (!calendar.isVisibleInSystem || !calendar.syncEvents)) {
                GoogleCalendarBridge.enableCalendarSyncAndVisibility(appContext, calendar.id)
                _calendars.value = GoogleCalendarBridge.queryCalendars(appContext)
            }
            repository.setCalendarVisibleInApp(calendar.id, visible)
        }
    }

    fun createNewCalendar(
        name: String,
        colorHex: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val argb = parseHexColor(colorHex).toArgb()
            val newId = GoogleCalendarBridge.createLocalCalendar(appContext, name, argb)
            if (newId != null) {
                repository.setCalendarVisibleInApp(newId, true)
                _calendars.value = GoogleCalendarBridge.queryCalendars(appContext)
                reloadEventsAroundMonth(_displayedYearMonth.value, repository.storeState.value)
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun addUserCalendarEvent(
        calendarId: Long,
        title: String,
        description: String,
        location: String,
        startDateTime: LocalDateTime,
        endDateTime: LocalDateTime,
        allDay: Boolean,
        rrule: String? = null,
        reminderMinutes: List<Int> = emptyList()
    ) {
        viewModelScope.launch {
            GoogleCalendarBridge.insertUserCalendarEvent(
                context = appContext,
                calendarId = calendarId,
                title = title,
                description = description,
                location = location,
                startDateTime = startDateTime,
                endDateTime = endDateTime,
                allDay = allDay,
                rrule = rrule,
                reminderMinutes = reminderMinutes
            )
            reloadEventsAroundMonth(_displayedYearMonth.value, repository.storeState.value)
        }
    }

    fun updateUserCalendarEvent(
        eventId: Long,
        previousCalendarId: Long,
        newCalendarId: Long,
        title: String,
        description: String,
        location: String,
        startDateTime: LocalDateTime,
        endDateTime: LocalDateTime,
        allDay: Boolean,
        rrule: String? = null,
        reminderMinutes: List<Int> = emptyList()
    ) {
        viewModelScope.launch {
            GoogleCalendarBridge.updateUserCalendarEvent(
                context = appContext,
                eventId = eventId,
                previousCalendarId = previousCalendarId,
                newCalendarId = newCalendarId,
                title = title,
                description = description,
                location = location,
                startDateTime = startDateTime,
                endDateTime = endDateTime,
                allDay = allDay,
                rrule = rrule,
                reminderMinutes = reminderMinutes
            )
            reloadEventsAroundMonth(_displayedYearMonth.value, repository.storeState.value)
        }
    }

    fun deleteUserCalendarEvent(event: DeviceCalendarEvent) {
        viewModelScope.launch {
            GoogleCalendarBridge.deleteUserCalendarEvent(
                context = appContext,
                eventId = event.eventId,
                calendarId = event.calendarId
            )
            reloadEventsAroundMonth(_displayedYearMonth.value, repository.storeState.value)
        }
    }
}

/**
 * Builds the 6-week (42-day) grid for [yearMonth], always starting on Monday and including
 * the marginal days of the previous and next months.
 * Note: even when the 1st falls on a Monday, if we start 7 days earlier? Wait: standard calendars start on the Monday of week 1
 * (0..6 days from previous month, plus 7..13 days of next month). If the 1st IS Monday, showing 7 trailing days of the previous month
 * OR starting on the 1st? Wait: let's check! If the 1st is Monday and we start on Monday the 1st, there would be 0 previous-month days in that rare month.
 * Wait — standard Google Calendar & Supershift start week 1 on the Monday of the week containing the 1st (so 0..6 days of previous month and 7..14 days of next month).
 */
fun buildMonthGridSnapshots(
    yearMonth: YearMonth,
    store: PersonalCalendarStoreData,
    events: List<DeviceCalendarEvent>
): List<DayScheduleSnapshot> {
    val firstOfMonth = yearMonth.atDay(1)
    // DayOfWeek.MONDAY.value == 1 .. SUNDAY.value == 7.
    // When the 1st is Monday (raw == 0), use 7 so marginal days of BOTH previous and next months are always visible.
    val rawLeading = firstOfMonth.dayOfWeek.value - 1
    val leadingDaysFromPrevMonth = if (rawLeading == 0) 7 else rawLeading
    val gridStart = firstOfMonth.minusDays(leadingDaysFromPrevMonth.toLong())

    val shiftsByStartDate = store.assignedShifts.groupBy { it.dateIso }
    val overnightByEndDate = store.assignedShifts
        .filter { it.spansPastMidnightIntoNextDay }
        .groupBy { it.endDate }
    val overnightByStartDateForTomorrow = store.assignedShifts
        .filter { it.spansFromPreviousDay }
        .groupBy { it.startDate }

    val onCallsByAnchorDate = store.onCallShifts.groupBy { it.dateIso }

    return (0 until 42).map { offset ->
        val date = gridStart.plusDays(offset.toLong())
        val dateIso = date.toString()

        val startingShifts = shiftsByStartDate[dateIso].orEmpty()
        val endingOvernightShifts = overnightByEndDate[date].orEmpty()
        val startingForTomorrowShifts = overnightByStartDateForTomorrow[date].orEmpty()
        val anchoredOnCalls = onCallsByAnchorDate[dateIso].orEmpty()

        // Find any call intervals belonging to an on-call shift anchored on ANOTHER day (e.g. tomorrow's on-call shift having an interval tonight!)
        val externalIntervals = mutableListOf<LinkedOnCallInterval>()
        store.onCallShifts.forEach { oc ->
            if (oc.dateIso != dateIso) {
                val anchor = oc.anchorDate
                // Fast bounding check: intervals are within [-2, +3] days of anchorDate
                if (kotlin.math.abs(ChronoUnit.DAYS.between(anchor, date)) <= 3L) {
                    oc.intervals.forEach { interval ->
                        if (interval.overlapsDate(anchor, date)) {
                            externalIntervals.add(LinkedOnCallInterval(oc, interval))
                        }
                    }
                }
            }
        }

        val dayEvents = events.filter { it.occursOnDate(date) }

        DayScheduleSnapshot(
            date = date,
            isInDisplayedMonth = YearMonth.from(date) == yearMonth,
            shiftsStartingToday = startingShifts,
            overnightShiftsEndingToday = endingOvernightShifts,
            overnightShiftsStartingTodayForTomorrow = startingForTomorrowShifts,
            onCallShiftsAnchoredToday = anchoredOnCalls,
            externalOnCallIntervalsToday = externalIntervals,
            calendarEvents = dayEvents
        )
    }
}

fun buildSingleDaySnapshot(
    date: LocalDate,
    displayedMonth: YearMonth,
    store: PersonalCalendarStoreData,
    events: List<DeviceCalendarEvent>
): DayScheduleSnapshot {
    val dateIso = date.toString()
    val startingShifts = store.assignedShifts.filter { it.dateIso == dateIso }
    val endingOvernightShifts = store.assignedShifts.filter {
        it.spansPastMidnightIntoNextDay && it.endDate == date
    }
    val startingForTomorrowShifts = store.assignedShifts.filter {
        it.spansFromPreviousDay && it.startDate == date
    }
    val anchoredOnCalls = store.onCallShifts.filter { it.dateIso == dateIso }
    val externalIntervals = buildList {
        store.onCallShifts.forEach { oc ->
            if (oc.dateIso != dateIso) {
                val anchor = oc.anchorDate
                if (kotlin.math.abs(ChronoUnit.DAYS.between(anchor, date)) <= 3L) {
                    oc.intervals.forEach { interval ->
                        if (interval.overlapsDate(anchor, date)) {
                            add(LinkedOnCallInterval(oc, interval))
                        }
                    }
                }
            }
        }
    }
    val dayEvents = events.filter { it.occursOnDate(date) }

    return DayScheduleSnapshot(
        date = date,
        isInDisplayedMonth = YearMonth.from(date) == displayedMonth,
        shiftsStartingToday = startingShifts,
        overnightShiftsEndingToday = endingOvernightShifts,
        overnightShiftsStartingTodayForTomorrow = startingForTomorrowShifts,
        onCallShiftsAnchoredToday = anchoredOnCalls,
        externalOnCallIntervalsToday = externalIntervals,
        calendarEvents = dayEvents
    )
}
