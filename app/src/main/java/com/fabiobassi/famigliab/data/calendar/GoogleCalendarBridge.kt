package com.fabiobassi.famigliab.data.calendar

import android.Manifest
import android.accounts.Account
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.notifications.EventReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ExportedShiftFingerprint(
    val startMillis: Long,
    val endMillis: Long,
    val normalizedTitle: String
)

object GoogleCalendarBridge {

    const val SHIFT_SYNC_MARKER = "[FamigliAB-ShiftSync]"
    private const val LOCAL_ACCOUNT_NAME = "FamigliAB"
    private const val GOOGLE_ACCOUNT_TYPE = "com.google"

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var debouncedSyncJob: Job? = null

    fun hasReadPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    fun hasWritePermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    fun hasFullCalendarPermission(context: Context): Boolean =
        hasReadPermission(context) && hasWritePermission(context)

    suspend fun queryCalendars(context: Context): List<DeviceCalendarInfo> = withContext(Dispatchers.IO) {
        if (!hasReadPermission(context)) return@withContext emptyList()

        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.SYNC_EVENTS,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL
        )

        val calendars = mutableListOf<DeviceCalendarInfo>()
        runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val accNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val accTypeIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
                val visibleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.VISIBLE)
                val syncIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.SYNC_EVENTS)
                val accessIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    val displayName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }
                        ?: cursor.getString(accNameIdx).orEmpty()
                    val accountName = cursor.getString(accNameIdx).orEmpty()
                    val accountType = cursor.getString(accTypeIdx).orEmpty()
                    val color = if (!cursor.isNull(colorIdx)) cursor.getInt(colorIdx) else 0xFF1E88E5.toInt()
                    val visible = cursor.getInt(visibleIdx) == 1
                    val syncEvents = cursor.getInt(syncIdx) == 1
                    val accessLevel = cursor.getInt(accessIdx)
                    val isWritable = accessLevel >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR

                    calendars.add(
                        DeviceCalendarInfo(
                            id = id,
                            displayName = displayName,
                            accountName = accountName,
                            accountType = accountType,
                            colorArgb = color,
                            isVisibleInSystem = visible,
                            syncEvents = syncEvents,
                            isWritable = isWritable
                        )
                    )
                }
            }
        }

        calendars.sortedWith(
            compareByDescending<DeviceCalendarInfo> { it.isGoogleAccount }
                .thenBy { it.accountName.lowercase() }
                .thenBy { it.displayName.lowercase() }
        )
    }

    suspend fun enableCalendarSyncAndVisibility(context: Context, calendarId: Long): Boolean =
        withContext(Dispatchers.IO) {
            if (!hasWritePermission(context)) return@withContext false
            runCatching {
                val uri = ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, calendarId)
                val values = ContentValues().apply {
                    put(CalendarContract.Calendars.VISIBLE, 1)
                    put(CalendarContract.Calendars.SYNC_EVENTS, 1)
                }
                context.contentResolver.update(uri, values, null, null) > 0
            }.getOrDefault(false)
        }

    suspend fun createLocalCalendar(
        context: Context,
        displayName: String,
        colorArgb: Int
    ): Long? = withContext(Dispatchers.IO) {
        if (!hasFullCalendarPermission(context)) return@withContext null
        val trimmedName = displayName.trim()
        if (trimmedName.isEmpty()) return@withContext null

        runCatching {
            val syncUri = CalendarContract.Calendars.CONTENT_URI.buildUpon()
                .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .appendQueryParameter(CalendarContract.Calendars.ACCOUNT_NAME, LOCAL_ACCOUNT_NAME)
                .appendQueryParameter(
                    CalendarContract.Calendars.ACCOUNT_TYPE,
                    CalendarContract.ACCOUNT_TYPE_LOCAL
                )
                .build()

            val values = ContentValues().apply {
                put(CalendarContract.Calendars.ACCOUNT_NAME, LOCAL_ACCOUNT_NAME)
                put(CalendarContract.Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
                put(CalendarContract.Calendars.NAME, trimmedName)
                put(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, trimmedName)
                put(CalendarContract.Calendars.CALENDAR_COLOR, colorArgb)
                put(
                    CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
                    CalendarContract.Calendars.CAL_ACCESS_OWNER
                )
                put(CalendarContract.Calendars.OWNER_ACCOUNT, LOCAL_ACCOUNT_NAME)
                put(CalendarContract.Calendars.VISIBLE, 1)
                put(CalendarContract.Calendars.SYNC_EVENTS, 1)
                put(CalendarContract.Calendars.CALENDAR_TIME_ZONE, ZoneId.systemDefault().id)
            }

            val resultUri: Uri? = context.contentResolver.insert(syncUri, values)
            resultUri?.lastPathSegment?.toLongOrNull()
        }.getOrNull()
    }

    suspend fun queryEventsInRange(
        context: Context,
        startDate: LocalDate,
        endDate: LocalDate,
        hiddenCalendarIds: Set<Long>,
        excludedSyncedEventIds: Set<Long>,
        targetSyncCalendarId: Long? = null,
        exportedShiftFingerprints: Set<ExportedShiftFingerprint> = emptySet()
    ): List<DeviceCalendarEvent> = withContext(Dispatchers.IO) {
        if (!hasReadPermission(context)) return@withContext emptyList()

        val zoneId = ZoneId.systemDefault()
        // Pad query window by 1 day on each side to cleanly capture UTC all-day & cross-midnight events
        val queryStartMillis = startDate.minusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val queryEndMillis = endDate.plusDays(2).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, queryStartMillis)
        ContentUris.appendId(builder, queryEndMillis)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.CALENDAR_ID,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
            CalendarContract.Calendars.ACCOUNT_TYPE,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_COLOR,
            CalendarContract.Instances.CUSTOM_APP_PACKAGE,
            CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,
            CalendarContract.Instances.RRULE
        )

        val results = mutableListOf<DeviceCalendarEvent>()
        runCatching {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val eventIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val calIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)
                val calNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val accNameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val accTypeIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val descIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DESCRIPTION)
                val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_LOCATION)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val displayColorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DISPLAY_COLOR)
                val calColorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_COLOR)
                val customPkgIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CUSTOM_APP_PACKAGE)
                val accessIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL)
                val rruleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.RRULE)

                while (cursor.moveToNext()) {
                    val eventId = cursor.getLong(eventIdIdx)
                    val calendarId = cursor.getLong(calIdIdx)
                    if (calendarId in hiddenCalendarIds) continue
                    if (eventId in excludedSyncedEventIds) continue

                    val customPkg = cursor.getString(customPkgIdx).orEmpty()
                    val description = cursor.getString(descIdx).orEmpty()
                    val rawTitle = cursor.getString(titleIdx).orEmpty()
                    val beginMillis = cursor.getLong(beginIdx)
                    val endMillis = cursor.getLong(endIdx)

                    // 3-layer anti-recursion guard so exported shifts (stored as normal Google Calendar events)
                    // are never pulled back into FamigliAB as duplicate regular calendar events:
                    if (customPkg == context.packageName || description.contains(SHIFT_SYNC_MARKER)) {
                        continue
                    }
                    if (
                        targetSyncCalendarId != null &&
                        calendarId == targetSyncCalendarId &&
                        ExportedShiftFingerprint(
                            startMillis = beginMillis,
                            endMillis = endMillis,
                            normalizedTitle = rawTitle.trim().lowercase()
                        ) in exportedShiftFingerprints
                    ) {
                        continue
                    }

                    val color = when {
                        !cursor.isNull(displayColorIdx) -> cursor.getInt(displayColorIdx)
                        !cursor.isNull(calColorIdx) -> cursor.getInt(calColorIdx)
                        else -> 0xFF1E88E5.toInt()
                    }

                    val accessLevel = if (!cursor.isNull(accessIdx)) cursor.getInt(accessIdx) else 0
                    val isWritable = accessLevel >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR

                    results.add(
                        DeviceCalendarEvent(
                            eventId = eventId,
                            calendarId = calendarId,
                            calendarName = cursor.getString(calNameIdx).orEmpty(),
                            accountName = cursor.getString(accNameIdx).orEmpty(),
                            accountType = cursor.getString(accTypeIdx).orEmpty(),
                            title = rawTitle.takeIf { it.isNotBlank() }
                                ?: context.getString(R.string.calendar_untitled_event),
                            description = description,
                            location = cursor.getString(locIdx).orEmpty(),
                            startMillis = beginMillis,
                            endMillis = endMillis,
                            allDay = cursor.getInt(allDayIdx) == 1,
                            colorArgb = color,
                            isWritable = isWritable,
                            rrule = cursor.getString(rruleIdx)?.takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }

        if (results.isEmpty()) return@withContext results

        val remindersByEventId = queryRemindersForEvents(context, results.map { it.eventId }.toSet())
        results.map { event ->
            val reminders = remindersByEventId[event.eventId].orEmpty()
            if (reminders.isEmpty()) event else event.copy(reminderMinutes = reminders)
        }
    }

    private fun queryRemindersForEvents(
        context: Context,
        eventIds: Set<Long>
    ): Map<Long, List<Int>> {
        if (eventIds.isEmpty() || !hasReadPermission(context)) return emptyMap()
        val grouped = mutableMapOf<Long, MutableSet<Int>>()
        eventIds.chunked(200).forEach { chunk ->
            val placeholders = chunk.joinToString(",") { "?" }
            val args = chunk.map { it.toString() }.toTypedArray()
            runCatching {
                context.contentResolver.query(
                    CalendarContract.Reminders.CONTENT_URI,
                    arrayOf(
                        CalendarContract.Reminders.EVENT_ID,
                        CalendarContract.Reminders.MINUTES
                    ),
                    "${CalendarContract.Reminders.EVENT_ID} IN ($placeholders)",
                    args,
                    "${CalendarContract.Reminders.MINUTES} ASC"
                )?.use { cursor ->
                    val evIdx = cursor.getColumnIndexOrThrow(CalendarContract.Reminders.EVENT_ID)
                    val minIdx = cursor.getColumnIndexOrThrow(CalendarContract.Reminders.MINUTES)
                    while (cursor.moveToNext()) {
                        val evId = cursor.getLong(evIdx)
                        val mins = cursor.getInt(minIdx)
                        if (mins >= 0) {
                            grouped.getOrPut(evId) { linkedSetOf() }.add(mins)
                        }
                    }
                }
            }
        }
        return grouped.mapValues { (_, set) -> set.sorted() }
    }

    private fun replaceEventReminders(
        context: Context,
        eventId: Long,
        reminderMinutesList: List<Int>
    ) {
        runCatching {
            context.contentResolver.delete(
                CalendarContract.Reminders.CONTENT_URI,
                "${CalendarContract.Reminders.EVENT_ID} = ?",
                arrayOf(eventId.toString())
            )
            reminderMinutesList
                .filter { it >= 0 }
                .distinct()
                .sorted()
                .forEach { minutes ->
                    val values = ContentValues().apply {
                        put(CalendarContract.Reminders.EVENT_ID, eventId)
                        put(CalendarContract.Reminders.MINUTES, minutes)
                        put(CalendarContract.Reminders.METHOD, CalendarContract.Reminders.METHOD_ALERT)
                    }
                    context.contentResolver.insert(CalendarContract.Reminders.CONTENT_URI, values)
                }
        }
    }

    suspend fun insertUserCalendarEvent(
        context: Context,
        calendarId: Long,
        title: String,
        description: String,
        location: String,
        startDateTime: LocalDateTime,
        endDateTime: LocalDateTime,
        allDay: Boolean,
        rrule: String? = null,
        reminderMinutes: List<Int> = emptyList()
    ): Long? = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext null
        val zone = if (allDay) ZoneId.of("UTC") else ZoneId.systemDefault()
        val startMillis = if (allDay) {
            startDateTime.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            startDateTime.atZone(zone).toInstant().toEpochMilli()
        }
        val endMillis = if (allDay) {
            val endDayInclusive = if (endDateTime.toLocalDate().isBefore(startDateTime.toLocalDate())) {
                startDateTime.toLocalDate()
            } else {
                endDateTime.toLocalDate()
            }
            endDayInclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            val candidate = endDateTime.atZone(zone).toInstant().toEpochMilli()
            if (candidate <= startMillis) startMillis + 3_600_000L else candidate
        }
        val normalizedRrule = rrule?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedReminders = reminderMinutes.filter { it >= 0 }.distinct().sorted()

        val insertedId = runCatching {
            enableCalendarSyncAndVisibility(context, calendarId)
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, title.trim())
                put(CalendarContract.Events.DESCRIPTION, description.trim())
                put(CalendarContract.Events.EVENT_LOCATION, location.trim())
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
                put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
                put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
                put(CalendarContract.Events.HAS_ALARM, if (normalizedReminders.isNotEmpty()) 1 else 0)
                if (normalizedRrule != null) {
                    put(CalendarContract.Events.RRULE, normalizedRrule)
                    put(CalendarContract.Events.DURATION, buildRfc5545Duration(startMillis, endMillis, allDay))
                } else {
                    put(CalendarContract.Events.DTEND, endMillis)
                }
            }
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                ?.lastPathSegment
                ?.toLongOrNull()
        }.getOrNull()

        if (insertedId != null) {
            replaceEventReminders(context, insertedId, normalizedReminders)
            EventReminderScheduler.scheduleReminders(
                context = context,
                eventId = insertedId,
                title = title.trim(),
                location = location.trim(),
                startDateTime = startDateTime,
                allDay = allDay,
                reminderMinutesList = normalizedReminders
            )
            requestImmediateGoogleSync(context, calendarId)
        }
        insertedId
    }

    suspend fun updateUserCalendarEvent(
        context: Context,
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
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext false
        val zone = if (allDay) ZoneId.of("UTC") else ZoneId.systemDefault()
        val startMillis = if (allDay) {
            startDateTime.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            startDateTime.atZone(zone).toInstant().toEpochMilli()
        }
        val endMillis = if (allDay) {
            val endDayInclusive = if (endDateTime.toLocalDate().isBefore(startDateTime.toLocalDate())) {
                startDateTime.toLocalDate()
            } else {
                endDateTime.toLocalDate()
            }
            endDayInclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            val candidate = endDateTime.atZone(zone).toInstant().toEpochMilli()
            if (candidate <= startMillis) startMillis + 3_600_000L else candidate
        }
        val normalizedRrule = rrule?.trim()?.takeIf { it.isNotEmpty() }
        val normalizedReminders = reminderMinutes.filter { it >= 0 }.distinct().sorted()

        val updated = runCatching {
            val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, newCalendarId)
                put(CalendarContract.Events.TITLE, title.trim())
                put(CalendarContract.Events.DESCRIPTION, description.trim())
                put(CalendarContract.Events.EVENT_LOCATION, location.trim())
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.ALL_DAY, if (allDay) 1 else 0)
                put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
                put(CalendarContract.Events.HAS_ALARM, if (normalizedReminders.isNotEmpty()) 1 else 0)
                if (normalizedRrule != null) {
                    put(CalendarContract.Events.RRULE, normalizedRrule)
                    putNull(CalendarContract.Events.DTEND)
                    put(CalendarContract.Events.DURATION, buildRfc5545Duration(startMillis, endMillis, allDay))
                } else {
                    putNull(CalendarContract.Events.RRULE)
                    putNull(CalendarContract.Events.RDATE)
                    put(CalendarContract.Events.DTEND, endMillis)
                    putNull(CalendarContract.Events.DURATION)
                }
            }
            context.contentResolver.update(eventUri, values, null, null) > 0
        }.getOrDefault(false)

        if (updated) {
            replaceEventReminders(context, eventId, normalizedReminders)
            EventReminderScheduler.scheduleReminders(
                context = context,
                eventId = eventId,
                title = title.trim(),
                location = location.trim(),
                startDateTime = startDateTime,
                allDay = allDay,
                reminderMinutesList = normalizedReminders
            )
            val syncCalId = if (previousCalendarId == newCalendarId) newCalendarId else null
            requestImmediateGoogleSync(context, syncCalId)
        }
        updated
    }

    private fun buildRfc5545Duration(startMillis: Long, endMillis: Long, allDay: Boolean): String {
        return if (allDay) {
            val days = ((endMillis - startMillis) / 86_400_000L).coerceAtLeast(1L)
            "P${days}D"
        } else {
            val seconds = ((endMillis - startMillis) / 1000L).coerceAtLeast(60L)
            "PT${seconds}S"
        }
    }

    suspend fun deleteUserCalendarEvent(
        context: Context,
        eventId: Long,
        calendarId: Long
    ): Boolean = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext false
        val deleted = runCatching {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            context.contentResolver.delete(uri, null, null) > 0
        }.getOrDefault(false)

        if (deleted) {
            EventReminderScheduler.cancelReminders(context, eventId)
            requestImmediateGoogleSync(context, calendarId)
        }
        deleted
    }

    suspend fun upsertSyncedAssignedShift(
        context: Context,
        calendarId: Long,
        shift: AssignedShift,
        triggerSyncNow: Boolean = true
    ): Long? = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext shift.syncedGoogleEventId

        val zone = ZoneId.systemDefault()
        val startMillis = shift.startDateTime.atZone(zone).toInstant().toEpochMilli()
        val endMillis = shift.endDateTime.atZone(zone).toInstant().toEpochMilli().let {
            if (it <= startMillis) startMillis + 3_600_000L else it
        }

        val statusPrefix = when (shift.statusTag) {
            ShiftStatusTag.WORKED -> ""
            ShiftStatusTag.HOLIDAY -> "[${context.getString(R.string.shift_tag_holiday)}] "
            ShiftStatusTag.SICK_DAY -> "[${context.getString(R.string.shift_tag_sick)}] "
        }
        val baseTitle = if (shift.name.equals(shift.shortCode, ignoreCase = true)) {
            shift.name
        } else {
            "${shift.name} (${shift.shortCode})"
        }
        val title = "$statusPrefix$baseTitle"
        val description = buildString {
            if (shift.notes.isNotBlank()) {
                appendLine(shift.notes.trim())
            }
            appendLine(
                "${context.getString(R.string.calendar_work_shift)}: ${shift.formattedTimeRange()} (${
                    formatDurationHoursMinutes(shift.durationMinutes)
                })"
            )
            append("$SHIFT_SYNC_MARKER shiftId=${shift.id}")
        }

        // Export shift as a 100% standard normal Google Calendar event (no CUSTOM_APP_PACKAGE)
        // so everyone sharing the Google Calendar sees it just like any manually created event.
        val values = ContentValues().apply {
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.EVENT_LOCATION, "")
            put(CalendarContract.Events.DTSTART, startMillis)
            put(CalendarContract.Events.DTEND, endMillis)
            put(CalendarContract.Events.ALL_DAY, 0)
            put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
            put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
            put(CalendarContract.Events.ACCESS_LEVEL, CalendarContract.Events.ACCESS_DEFAULT)
            put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
            putNull(CalendarContract.Events.CUSTOM_APP_PACKAGE)
            putNull(CalendarContract.Events.CUSTOM_APP_URI)
        }

        val resultId = runCatching {
            enableCalendarSyncAndVisibility(context, calendarId)
            val existingId = shift.syncedGoogleEventId
            if (existingId != null) {
                val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingId)
                // If an older build created this row with CUSTOM_APP_PACKAGE set, delete and recreate cleanly as a normal event
                var hadLegacyCustomPkg = false
                context.contentResolver.query(
                    updateUri,
                    arrayOf(CalendarContract.Events.CUSTOM_APP_PACKAGE),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst() && !c.getString(0).isNullOrBlank()) {
                        hadLegacyCustomPkg = true
                    }
                }
                if (hadLegacyCustomPkg) {
                    context.contentResolver.delete(updateUri, null, null)
                } else {
                    val updatedRows = context.contentResolver.update(
                        updateUri,
                        values,
                        "${CalendarContract.Events.DELETED} = 0",
                        null
                    )
                    if (updatedRows > 0) return@runCatching existingId
                }
            }
            context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                ?.lastPathSegment
                ?.toLongOrNull()
        }.getOrNull()

        if (triggerSyncNow && resultId != null) {
            requestImmediateGoogleSync(context, calendarId)
        }
        resultId
    }

    suspend fun upsertSyncedOnCallShift(
        context: Context,
        calendarId: Long,
        onCallShift: OnCallShift,
        triggerSyncNow: Boolean = true
    ): List<Long> = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext onCallShift.syncedGoogleEventIds

        // Remove previous event instances first because interval count may change
        deleteSyncedEvents(context, onCallShift.syncedGoogleEventIds, triggerSyncNow = false)

        val zone = ZoneId.systemDefault()
        val label = onCallShift.title.ifBlank { context.getString(R.string.shift_on_call_default_title) }
        val anchorFormatted = onCallShift.anchorDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        val createdIds = mutableListOf<Long>()

        if (onCallShift.intervals.isEmpty()) {
            val startMillis = onCallShift.anchorDate.atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
            val endMillis = onCallShift.anchorDate.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, "[$label]")
                put(
                    CalendarContract.Events.DESCRIPTION,
                    buildString {
                        if (onCallShift.notes.isNotBlank()) appendLine(onCallShift.notes.trim())
                        append("$SHIFT_SYNC_MARKER onCallId=${onCallShift.id}")
                    }
                )
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.DTEND, endMillis)
                put(CalendarContract.Events.ALL_DAY, 0)
                put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
                put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
                put(CalendarContract.Events.ACCESS_LEVEL, CalendarContract.Events.ACCESS_DEFAULT)
                put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
            }
            runCatching {
                context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                    ?.lastPathSegment
                    ?.toLongOrNull()
            }.getOrNull()?.let { createdIds.add(it) }
        } else {
            onCallShift.intervals.forEachIndexed { idx, interval ->
                val startDt = interval.resolveStart(onCallShift.anchorDate)
                val endDt = interval.resolveEnd(onCallShift.anchorDate)
                val startMillis = startDt.atZone(zone).toInstant().toEpochMilli()
                val endMillis = endDt.atZone(zone).toInstant().toEpochMilli()
                val title = if (onCallShift.intervals.size > 1) {
                    "$label (${idx + 1}/${onCallShift.intervals.size} · $anchorFormatted)"
                } else {
                    "$label ($anchorFormatted)"
                }
                val values = ContentValues().apply {
                    put(CalendarContract.Events.CALENDAR_ID, calendarId)
                    put(CalendarContract.Events.TITLE, title)
                    put(
                        CalendarContract.Events.DESCRIPTION,
                        buildString {
                            if (onCallShift.notes.isNotBlank()) appendLine(onCallShift.notes.trim())
                            append("$SHIFT_SYNC_MARKER onCallId=${onCallShift.id}")
                        }
                    )
                    put(CalendarContract.Events.DTSTART, startMillis)
                    put(CalendarContract.Events.DTEND, endMillis)
                    put(CalendarContract.Events.ALL_DAY, 0)
                    put(CalendarContract.Events.EVENT_TIMEZONE, zone.id)
                    put(CalendarContract.Events.STATUS, CalendarContract.Events.STATUS_CONFIRMED)
                    put(CalendarContract.Events.ACCESS_LEVEL, CalendarContract.Events.ACCESS_DEFAULT)
                    put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
                }
                runCatching {
                    context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
                        ?.lastPathSegment
                        ?.toLongOrNull()
                }.getOrNull()?.let { createdIds.add(it) }
            }
        }
        if (triggerSyncNow && createdIds.isNotEmpty()) {
            requestImmediateGoogleSync(context, calendarId)
        }
        createdIds
    }

    suspend fun deleteSyncedEvents(
        context: Context,
        eventIds: Collection<Long>,
        triggerSyncNow: Boolean = true
    ) = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context) || eventIds.isEmpty()) return@withContext
        eventIds.forEach { id ->
            runCatching {
                val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id)
                context.contentResolver.delete(uri, null, null)
            }
        }
        if (triggerSyncNow) {
            requestImmediateGoogleSync(context, calendarId = null)
        }
    }

    suspend fun purgeAllAppSyncedShiftEventsInCalendar(context: Context, calendarId: Long) =
        withContext(Dispatchers.IO) {
            if (!hasWritePermission(context)) return@withContext
            runCatching {
                val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND " +
                    "${CalendarContract.Events.DELETED} = 0 AND (" +
                    "${CalendarContract.Events.CUSTOM_APP_PACKAGE} = ? OR " +
                    "${CalendarContract.Events.DESCRIPTION} LIKE ?)"
                val args = arrayOf(
                    calendarId.toString(),
                    context.packageName,
                    "%$SHIFT_SYNC_MARKER%"
                )
                context.contentResolver.delete(CalendarContract.Events.CONTENT_URI, selection, args)
            }
            requestImmediateGoogleSync(context, calendarId)
        }

    suspend fun purgeOrphanAppSyncedShiftEventsInCalendar(
        context: Context,
        calendarId: Long,
        keepEventIds: Set<Long>
    ) = withContext(Dispatchers.IO) {
        if (!hasWritePermission(context)) return@withContext
        runCatching {
            val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND " +
                "${CalendarContract.Events.DELETED} = 0 AND (" +
                "${CalendarContract.Events.CUSTOM_APP_PACKAGE} = ? OR " +
                "${CalendarContract.Events.DESCRIPTION} LIKE ?)"
            val args = arrayOf(
                calendarId.toString(),
                context.packageName,
                "%$SHIFT_SYNC_MARKER%"
            )
            val orphanIds = mutableListOf<Long>()
            context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                arrayOf(CalendarContract.Events._ID),
                selection,
                args,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIdx)
                    if (id !in keepEventIds) {
                        orphanIds.add(id)
                    }
                }
            }
            orphanIds.forEach { orphanId ->
                val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, orphanId)
                context.contentResolver.delete(uri, null, null)
            }
        }
    }

    /**
     * Immediately wakes Android's CalendarSyncAdapter (`com.android.calendar`) to upload local
     * `CalendarProvider2` mutations to Google's servers without the 2-minute JobScheduler delay,
     * and then triggers `com.google.android.calendar` so the Google Calendar Android app refreshes
     * its internal UI datastore right away.
     */
    fun requestImmediateGoogleSync(context: Context, calendarId: Long? = null) {
        val appCtx = context.applicationContext
        runCatching {
            appCtx.contentResolver.notifyChange(
                CalendarContract.Events.CONTENT_URI,
                null,
                ContentResolver.NOTIFY_SYNC_TO_NETWORK
            )
        }

        debouncedSyncJob?.cancel()
        debouncedSyncJob = syncScope.launch {
            delay(350)
            val accounts = resolveGoogleAccountsToSync(appCtx, calendarId)
            if (accounts.isEmpty()) return@launch

            // Stage 1: Expedited upload from Android CalendarProvider2 -> Google Calendar cloud servers
            val uploadExtras = Bundle().apply {
                putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
                putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
                putBoolean(ContentResolver.SYNC_EXTRAS_UPLOAD, true)
            }
            accounts.forEach { account ->
                runCatching {
                    ContentResolver.requestSync(account, CalendarContract.AUTHORITY, uploadExtras)
                }
            }

            // Stage 2: Once upload completes (~2.5s), tell Google Calendar app's internal datastore
            // and Android CalendarProvider2 to run an expedited bidirectional sync
            delay(2500)
            triggerGoogleCalendarAppAndProviderRefresh(accounts)

            delay(4000)
            triggerGoogleCalendarAppAndProviderRefresh(accounts)
        }
    }

    fun requestPullFromGoogleCalendars(context: Context) {
        val appCtx = context.applicationContext
        syncScope.launch {
            val accounts = resolveGoogleAccountsToSync(appCtx, calendarId = null)
            triggerGoogleCalendarAppAndProviderRefresh(accounts)
        }
    }

    private fun triggerGoogleCalendarAppAndProviderRefresh(accounts: Set<Account>) {
        val fullSyncExtras = Bundle().apply {
            putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
            putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
        }
        accounts.forEach { account ->
            runCatching {
                ContentResolver.requestSync(account, CalendarContract.AUTHORITY, fullSyncExtras)
            }
        }
    }

    fun buildExportedShiftFingerprints(
        context: Context,
        store: PersonalCalendarStoreData
    ): Set<ExportedShiftFingerprint> {
        val zone = ZoneId.systemDefault()
        val set = HashSet<ExportedShiftFingerprint>()
        store.assignedShifts.forEach { shift ->
            val startMillis = shift.startDateTime.atZone(zone).toInstant().toEpochMilli()
            val endMillis = shift.endDateTime.atZone(zone).toInstant().toEpochMilli().let {
                if (it <= startMillis) startMillis + 3_600_000L else it
            }
            val statusPrefix = when (shift.statusTag) {
                ShiftStatusTag.WORKED -> ""
                ShiftStatusTag.HOLIDAY -> "[${context.getString(R.string.shift_tag_holiday)}] "
                ShiftStatusTag.SICK_DAY -> "[${context.getString(R.string.shift_tag_sick)}] "
            }
            val baseTitle = if (shift.name.equals(shift.shortCode, ignoreCase = true)) {
                shift.name
            } else {
                "${shift.name} (${shift.shortCode})"
            }
            set.add(
                ExportedShiftFingerprint(
                    startMillis = startMillis,
                    endMillis = endMillis,
                    normalizedTitle = "$statusPrefix$baseTitle".trim().lowercase()
                )
            )
        }
        val anchorFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")
        store.onCallShifts.forEach { onCall ->
            val label = onCall.title.ifBlank { context.getString(R.string.shift_on_call_default_title) }
            val anchorFormatted = onCall.anchorDate.format(anchorFmt)
            if (onCall.intervals.isEmpty()) {
                val s = onCall.anchorDate.atTime(8, 0).atZone(zone).toInstant().toEpochMilli()
                val e = onCall.anchorDate.atTime(20, 0).atZone(zone).toInstant().toEpochMilli()
                set.add(ExportedShiftFingerprint(s, e, "[$label]".trim().lowercase()))
            } else {
                onCall.intervals.forEachIndexed { idx, interval ->
                    val s = interval.resolveStart(onCall.anchorDate).atZone(zone).toInstant().toEpochMilli()
                    val e = interval.resolveEnd(onCall.anchorDate).atZone(zone).toInstant().toEpochMilli()
                    val t = if (onCall.intervals.size > 1) {
                        "$label (${idx + 1}/${onCall.intervals.size} · $anchorFormatted)"
                    } else {
                        "$label ($anchorFormatted)"
                    }
                    set.add(ExportedShiftFingerprint(s, e, t.trim().lowercase()))
                }
            }
        }
        return set
    }

    private fun resolveGoogleAccountsToSync(context: Context, calendarId: Long?): Set<Account> {
        if (!hasReadPermission(context)) return emptySet()
        val accounts = linkedSetOf<Account>()
        runCatching {
            val uri = if (calendarId != null) {
                ContentUris.withAppendedId(CalendarContract.Calendars.CONTENT_URI, calendarId)
            } else {
                CalendarContract.Calendars.CONTENT_URI
            }
            context.contentResolver.query(
                uri,
                arrayOf(
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.ACCOUNT_TYPE
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_TYPE)
                while (cursor.moveToNext()) {
                    val accName = cursor.getString(nameIdx).orEmpty()
                    val accType = cursor.getString(typeIdx).orEmpty()
                    if (accName.isNotBlank() && accType == GOOGLE_ACCOUNT_TYPE) {
                        accounts.add(Account(accName, accType))
                    }
                }
            }
        }
        return accounts
    }
}
