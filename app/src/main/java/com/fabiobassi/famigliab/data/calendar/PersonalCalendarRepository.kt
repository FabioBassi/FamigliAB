package com.fabiobassi.famigliab.data.calendar

import android.content.Context
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.wearsync.WearSyncManager
import com.fabiobassi.famigliab.widget.CalendarAgendaWidget
import com.fabiobassi.famigliab.widget.CalendarMonthWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

class PersonalCalendarRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val _storeState = MutableStateFlow(readFromDisk())
    val storeState: StateFlow<PersonalCalendarStoreData> = _storeState.asStateFlow()

    init {
        // Ensure any existing shifts are cleanly exported as standard Google Calendar events on startup
        if (_storeState.value.syncConfig.syncShiftsToGoogle &&
            _storeState.value.syncConfig.targetGoogleCalendarId != null
        ) {
            triggerBackgroundSync()
        }
    }

    private fun getStorageFile(): File {
        val baseDir = appContext.getExternalFilesDir(null) ?: appContext.filesDir
        val dir = File(baseDir, "FamigliAB/Calendar")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, "personal_calendar.json")
    }

    private fun readFromDisk(): PersonalCalendarStoreData {
        val file = getStorageFile()
        if (!file.exists()) return PersonalCalendarStoreData()
        return runCatching {
            json.decodeFromString<PersonalCalendarStoreData>(file.readText())
        }.getOrDefault(PersonalCalendarStoreData())
    }

    private suspend fun persistLocked(data: PersonalCalendarStoreData) = withContext(Dispatchers.IO) {
        runCatching {
            getStorageFile().writeText(json.encodeToString(PersonalCalendarStoreData.serializer(), data))
        }
        _storeState.value = data
        WearSyncManager.pushSnapshotAsync(appContext)
        CalendarAgendaWidget.triggerUpdateAsync(appContext)
        CalendarMonthWidget.triggerUpdateAsync(appContext)
    }

    // --- Shift Templates (Supershift-style standard shifts) ---

    suspend fun upsertTemplate(template: ShiftTemplate) {
        mutex.withLock {
            val current = _storeState.value
            val exists = current.templates.any { it.id == template.id }
            val updatedTemplates = if (exists) {
                current.templates.map { if (it.id == template.id) template else it }
            } else {
                current.templates + template
            }
            // Optionally keep future/linked assigned shifts' colors & names consistent if user edits template?
            // Keeping assigned shifts independent preserves historical hours while updating color/name on matching templateId is convenient
            val updatedShifts = current.assignedShifts.map { shift ->
                if (shift.templateId == template.id) {
                    shift.copy(
                        name = template.name,
                        shortCode = template.shortCode,
                        colorHex = template.colorHex
                    )
                } else {
                    shift
                }
            }
            persistLocked(current.copy(templates = updatedTemplates, assignedShifts = updatedShifts))
        }
        triggerBackgroundSync()
    }

    suspend fun deleteTemplate(templateId: String) {
        mutex.withLock {
            val current = _storeState.value
            persistLocked(current.copy(templates = current.templates.filterNot { it.id == templateId }))
        }
    }

    suspend fun addDefaultPresetTemplates() {
        val morning = ShiftTemplate(
            name = appContext.getString(R.string.settings_preset_morning),
            shortCode = appContext.getString(R.string.settings_preset_morning_code),
            startHour = 7,
            startMinute = 0,
            endHour = 15,
            endMinute = 0,
            colorHex = "#1E88E5"
        )
        val afternoon = ShiftTemplate(
            name = appContext.getString(R.string.settings_preset_afternoon),
            shortCode = appContext.getString(R.string.settings_preset_afternoon_code),
            startHour = 15,
            startMinute = 0,
            endHour = 23,
            endMinute = 0,
            colorHex = "#FB8C00"
        )
        val night = ShiftTemplate(
            name = appContext.getString(R.string.settings_preset_night),
            shortCode = appContext.getString(R.string.settings_preset_night_code),
            startHour = 23,
            startMinute = 0,
            endHour = 7,
            endMinute = 0,
            colorHex = "#5E35B1"
        )
        mutex.withLock {
            val current = _storeState.value
            persistLocked(current.copy(templates = current.templates + listOf(morning, afternoon, night)))
        }
    }

    // --- Assigned Work Shifts ---

    suspend fun assignTemplateToDate(
        date: LocalDate,
        template: ShiftTemplate,
        replaceExistingOnDate: Boolean = true
    ) {
        val dateStr = date.toString()
        val removedEventIds = mutableListOf<Long>()
        var newShift = AssignedShift(
            dateIso = dateStr,
            templateId = template.id,
            name = template.name,
            shortCode = template.shortCode,
            startHour = template.startHour,
            startMinute = template.startMinute,
            endHour = template.endHour,
            endMinute = template.endMinute,
            breakMinutes = template.breakMinutes,
            colorHex = template.colorHex,
            isOnCall = template.isOnCall,
            countedMinutesOverride = template.countedMinutesOverride,
            startsOnPreviousDay = template.startsOnPreviousDay
        )

        val syncTargetId = mutex.withLock {
            val current = _storeState.value
            val remaining = if (replaceExistingOnDate) {
                current.assignedShifts.filter {
                    if (it.dateIso == dateStr) {
                        it.syncedGoogleEventId?.let(removedEventIds::add)
                        false
                    } else {
                        true
                    }
                }
            } else {
                current.assignedShifts
            }
            persistLocked(current.copy(assignedShifts = remaining + newShift))
            current.syncConfig.takeIf { it.syncShiftsToGoogle }?.targetGoogleCalendarId
        }

        if (removedEventIds.isNotEmpty()) {
            GoogleCalendarBridge.deleteSyncedEvents(appContext, removedEventIds)
        }
        if (syncTargetId != null) {
            val eventId = GoogleCalendarBridge.upsertSyncedAssignedShift(appContext, syncTargetId, newShift)
            if (eventId != null) {
                newShift = newShift.copy(syncedGoogleEventId = eventId)
                updateShiftSyncedIdOnly(newShift.id, eventId)
            }
        }
    }

    suspend fun upsertAssignedShift(shift: AssignedShift) {
        val syncTargetId = mutex.withLock {
            val current = _storeState.value
            val exists = current.assignedShifts.any { it.id == shift.id }
            val updated = if (exists) {
                current.assignedShifts.map { if (it.id == shift.id) shift else it }
            } else {
                current.assignedShifts + shift
            }
            persistLocked(current.copy(assignedShifts = updated))
            current.syncConfig.takeIf { it.syncShiftsToGoogle }?.targetGoogleCalendarId
        }

        if (syncTargetId != null) {
            val eventId = GoogleCalendarBridge.upsertSyncedAssignedShift(appContext, syncTargetId, shift)
            if (eventId != null && eventId != shift.syncedGoogleEventId) {
                updateShiftSyncedIdOnly(shift.id, eventId)
            }
        }
    }

    suspend fun updateShiftStatusTag(shiftId: String, statusTag: ShiftStatusTag) {
        var updatedShift: AssignedShift? = null
        val syncTargetId = mutex.withLock {
            val current = _storeState.value
            val updated = current.assignedShifts.map {
                if (it.id == shiftId) {
                    it.copy(statusTag = statusTag).also { s -> updatedShift = s }
                } else {
                    it
                }
            }
            persistLocked(current.copy(assignedShifts = updated))
            current.syncConfig.takeIf { it.syncShiftsToGoogle }?.targetGoogleCalendarId
        }

        val targetShift = updatedShift
        if (syncTargetId != null && targetShift != null) {
            val eventId = GoogleCalendarBridge.upsertSyncedAssignedShift(appContext, syncTargetId, targetShift)
            if (eventId != null && eventId != targetShift.syncedGoogleEventId) {
                updateShiftSyncedIdOnly(targetShift.id, eventId)
            }
        }
    }

    suspend fun deleteAssignedShift(shiftId: String) {
        var eventIdToDelete: Long? = null
        mutex.withLock {
            val current = _storeState.value
            val target = current.assignedShifts.find { it.id == shiftId }
            eventIdToDelete = target?.syncedGoogleEventId
            persistLocked(current.copy(assignedShifts = current.assignedShifts.filterNot { it.id == shiftId }))
        }
        eventIdToDelete?.let {
            GoogleCalendarBridge.deleteSyncedEvents(appContext, listOf(it))
        }
    }

    suspend fun clearShiftsOnDate(date: LocalDate) {
        val dateStr = date.toString()
        val eventIdsToDelete = mutableListOf<Long>()
        mutex.withLock {
            val current = _storeState.value
            val remainingShifts = current.assignedShifts.filter {
                if (it.dateIso == dateStr) {
                    it.syncedGoogleEventId?.let(eventIdsToDelete::add)
                    false
                } else {
                    true
                }
            }
            val remainingOnCall = current.onCallShifts.filter {
                if (it.dateIso == dateStr) {
                    eventIdsToDelete.addAll(it.syncedGoogleEventIds)
                    false
                } else {
                    true
                }
            }
            persistLocked(
                current.copy(
                    assignedShifts = remainingShifts,
                    onCallShifts = remainingOnCall
                )
            )
        }
        if (eventIdsToDelete.isNotEmpty()) {
            GoogleCalendarBridge.deleteSyncedEvents(appContext, eventIdsToDelete)
        }
    }

    private suspend fun updateShiftSyncedIdOnly(shiftId: String, syncedEventId: Long?) {
        mutex.withLock {
            val current = _storeState.value
            val updated = current.assignedShifts.map {
                if (it.id == shiftId) it.copy(syncedGoogleEventId = syncedEventId) else it
            }
            persistLocked(current.copy(assignedShifts = updated))
        }
    }

    // --- On-Call Shifts ---

    suspend fun upsertOnCallShift(onCallShift: OnCallShift) {
        val syncTargetId = mutex.withLock {
            val current = _storeState.value
            val exists = current.onCallShifts.any { it.id == onCallShift.id }
            val updated = if (exists) {
                current.onCallShifts.map { if (it.id == onCallShift.id) onCallShift else it }
            } else {
                current.onCallShifts + onCallShift
            }
            persistLocked(current.copy(onCallShifts = updated))
            current.syncConfig.takeIf { it.syncShiftsToGoogle }?.targetGoogleCalendarId
        }

        if (syncTargetId != null) {
            val createdIds = GoogleCalendarBridge.upsertSyncedOnCallShift(appContext, syncTargetId, onCallShift)
            mutex.withLock {
                val current = _storeState.value
                val updated = current.onCallShifts.map {
                    if (it.id == onCallShift.id) it.copy(syncedGoogleEventIds = createdIds) else it
                }
                persistLocked(current.copy(onCallShifts = updated))
            }
        }
    }

    suspend fun deleteOnCallShift(onCallShiftId: String) {
        var eventIdsToDelete: List<Long> = emptyList()
        mutex.withLock {
            val current = _storeState.value
            val target = current.onCallShifts.find { it.id == onCallShiftId }
            eventIdsToDelete = target?.syncedGoogleEventIds.orEmpty()
            persistLocked(current.copy(onCallShifts = current.onCallShifts.filterNot { it.id == onCallShiftId }))
        }
        if (eventIdsToDelete.isNotEmpty()) {
            GoogleCalendarBridge.deleteSyncedEvents(appContext, eventIdsToDelete)
        }
    }

    // --- Calendar Visibility & Google Calendar Shift Sync Config ---

    suspend fun setCalendarVisibleInApp(calendarId: Long, visible: Boolean) {
        mutex.withLock {
            val current = _storeState.value
            val updatedHidden = if (visible) {
                current.syncConfig.hiddenCalendarIds - calendarId
            } else {
                current.syncConfig.hiddenCalendarIds + calendarId
            }
            persistLocked(
                current.copy(
                    syncConfig = current.syncConfig.copy(hiddenCalendarIds = updatedHidden)
                )
            )
        }
    }

    suspend fun configureGoogleShiftSync(
        enabled: Boolean,
        targetCalendar: DeviceCalendarInfo?
    ) {
        var previousCalendarId: Long? = null
        var newCalendarId: Long? = null
        mutex.withLock {
            val current = _storeState.value
            previousCalendarId = current.syncConfig.targetGoogleCalendarId
            val updatedConfig = if (targetCalendar != null) {
                current.syncConfig.copy(
                    syncShiftsToGoogle = enabled,
                    targetGoogleCalendarId = targetCalendar.id,
                    targetGoogleCalendarName = targetCalendar.displayName,
                    targetGoogleAccountName = targetCalendar.accountName
                )
            } else {
                current.syncConfig.copy(syncShiftsToGoogle = enabled)
            }
            newCalendarId = updatedConfig.targetGoogleCalendarId
            persistLocked(current.copy(syncConfig = updatedConfig))
        }

        if (!enabled) {
            // Clean up previously synced events when sync is turned off
            previousCalendarId?.let { oldId ->
                GoogleCalendarBridge.purgeAllAppSyncedShiftEventsInCalendar(appContext, oldId)
            }
            clearAllStoredSyncedIds()
        } else {
            if (previousCalendarId != null && previousCalendarId != newCalendarId) {
                GoogleCalendarBridge.purgeAllAppSyncedShiftEventsInCalendar(appContext, previousCalendarId!!)
                clearAllStoredSyncedIds()
            }
            if (newCalendarId != null) {
                syncAllShiftsNow()
            }
        }
    }

    private suspend fun clearAllStoredSyncedIds() {
        mutex.withLock {
            val current = _storeState.value
            persistLocked(
                current.copy(
                    assignedShifts = current.assignedShifts.map { it.copy(syncedGoogleEventId = null) },
                    onCallShifts = current.onCallShifts.map { it.copy(syncedGoogleEventIds = emptyList()) }
                )
            )
        }
    }

    suspend fun syncAllShiftsNow(): Boolean {
        val snapshot = _storeState.value
        val targetCalendarId = snapshot.syncConfig.targetGoogleCalendarId ?: return false
        if (!GoogleCalendarBridge.hasWritePermission(appContext)) return false

        GoogleCalendarBridge.enableCalendarSyncAndVisibility(appContext, targetCalendarId)

        // Update existing synced Google Calendar events in-place (preserving _sync_id) or insert missing ones
        val syncedShifts = snapshot.assignedShifts.map { shift ->
            val newId = GoogleCalendarBridge.upsertSyncedAssignedShift(
                context = appContext,
                calendarId = targetCalendarId,
                shift = shift,
                triggerSyncNow = false
            )
            shift.copy(syncedGoogleEventId = newId)
        }

        val syncedOnCalls = snapshot.onCallShifts.map { onCall ->
            val newIds = GoogleCalendarBridge.upsertSyncedOnCallShift(
                context = appContext,
                calendarId = targetCalendarId,
                onCallShift = onCall,
                triggerSyncNow = false
            )
            onCall.copy(syncedGoogleEventIds = newIds)
        }

        val activeEventIds = buildSet {
            syncedShifts.forEach { it.syncedGoogleEventId?.let(::add) }
            syncedOnCalls.forEach { addAll(it.syncedGoogleEventIds) }
        }
        GoogleCalendarBridge.purgeOrphanAppSyncedShiftEventsInCalendar(
            context = appContext,
            calendarId = targetCalendarId,
            keepEventIds = activeEventIds
        )

        mutex.withLock {
            val latest = _storeState.value
            val shiftIdMap = syncedShifts.associate { it.id to it.syncedGoogleEventId }
            val onCallIdMap = syncedOnCalls.associate { it.id to it.syncedGoogleEventIds }
            persistLocked(
                latest.copy(
                    assignedShifts = latest.assignedShifts.map { s ->
                        if (shiftIdMap.containsKey(s.id)) s.copy(syncedGoogleEventId = shiftIdMap[s.id]) else s
                    },
                    onCallShifts = latest.onCallShifts.map { oc ->
                        if (onCallIdMap.containsKey(oc.id)) oc.copy(syncedGoogleEventIds = onCallIdMap[oc.id].orEmpty()) else oc
                    }
                )
            )
        }

        GoogleCalendarBridge.requestImmediateGoogleSync(appContext, targetCalendarId)
        return true
    }

    fun triggerBackgroundSync() {
        scope.launch {
            if (_storeState.value.syncConfig.syncShiftsToGoogle) {
                syncAllShiftsNow()
            }
        }
    }

    // --- Monthly Hours Recap Calculation ---

    fun calculateMonthlyRecap(
        yearMonth: YearMonth,
        data: PersonalCalendarStoreData = _storeState.value
    ): MonthlyHoursRecap {
        var regularMinutes = 0
        var holidayMinutes = 0
        var sickMinutes = 0
        var regularCount = 0
        var holidayCount = 0
        var sickCount = 0
        var onCallCount = 0
        var onCallMinutes = 0

        data.assignedShifts.forEach { shift ->
            val shiftYm = runCatching { YearMonth.from(shift.localDate) }.getOrNull()
            if (shiftYm == yearMonth) {
                val mins = shift.durationMinutes
                when (shift.statusTag) {
                    ShiftStatusTag.WORKED -> {
                        if (shift.isOnCall) {
                            onCallMinutes += mins
                            onCallCount++
                        } else {
                            regularMinutes += mins
                            regularCount++
                        }
                    }
                    ShiftStatusTag.HOLIDAY -> {
                        holidayMinutes += mins
                        holidayCount++
                    }
                    ShiftStatusTag.SICK_DAY -> {
                        sickMinutes += mins
                        sickCount++
                    }
                }
            }
        }

        // Preserve any legacy standalone on-call entries if present in existing user data
        data.onCallShifts.forEach { onCall ->
            val ocYm = runCatching { YearMonth.from(onCall.anchorDate) }.getOrNull()
            if (ocYm == yearMonth) {
                onCallCount++
                onCallMinutes += onCall.totalDurationMinutes
            }
        }

        return MonthlyHoursRecap(
            yearMonth = yearMonth,
            regularWorkedMinutes = regularMinutes,
            holidayMinutes = holidayMinutes,
            sickMinutes = sickMinutes,
            regularShiftCount = regularCount,
            holidayShiftCount = holidayCount,
            sickShiftCount = sickCount,
            onCallShiftCount = onCallCount,
            onCallIntervalMinutes = onCallMinutes
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: PersonalCalendarRepository? = null

        fun getInstance(context: Context): PersonalCalendarRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PersonalCalendarRepository(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
