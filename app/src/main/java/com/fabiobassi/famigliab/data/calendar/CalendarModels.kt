package com.fabiobassi.famigliab.data.calendar

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import kotlinx.serialization.Serializable
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID

@Serializable
enum class ShiftStatusTag {
    WORKED,
    HOLIDAY,
    SICK_DAY
}

@Serializable
data class ShiftTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val shortCode: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val breakMinutes: Int = 0,
    val colorHex: String = "#1E88E5",
    val isOnCall: Boolean = false,
    val countedMinutesOverride: Int? = null,
    val startsOnPreviousDay: Boolean = false
) {
    val spansOvernight: Boolean
        get() = (endHour * 60 + endMinute) <= (startHour * 60 + startMinute)

    val spansCrossMidnight: Boolean
        get() = spansOvernight && !(endHour == 0 && endMinute == 0)

    val spansToNextDay: Boolean
        get() = spansOvernight && !startsOnPreviousDay

    val spansPastMidnightIntoNextDay: Boolean
        get() = spansCrossMidnight && !startsOnPreviousDay

    val spansFromPreviousDay: Boolean
        get() = spansCrossMidnight && startsOnPreviousDay

    val durationMinutes: Int
        get() {
            if (isOnCall && countedMinutesOverride != null) {
                return countedMinutesOverride.coerceAtLeast(0)
            }
            val startTotal = startHour * 60 + startMinute
            val endTotal = endHour * 60 + endMinute
            val raw = if (spansOvernight) {
                (24 * 60 - startTotal) + endTotal
            } else {
                endTotal - startTotal
            }
            return (raw - breakMinutes).coerceAtLeast(0)
        }

    fun formattedTimeRange(): String =
        String.format(Locale.getDefault(), "%02d:%02d – %02d:%02d", startHour, startMinute, endHour, endMinute)
}

@Serializable
data class AssignedShift(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val templateId: String? = null,
    val name: String,
    val shortCode: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val breakMinutes: Int = 0,
    val colorHex: String,
    val statusTag: ShiftStatusTag = ShiftStatusTag.WORKED,
    val notes: String = "",
    val syncedGoogleEventId: Long? = null,
    val isOnCall: Boolean = false,
    val countedMinutesOverride: Int? = null,
    val startsOnPreviousDay: Boolean = false
) {
    val localDate: LocalDate
        get() = LocalDate.parse(dateIso)

    val spansOvernight: Boolean
        get() = (endHour * 60 + endMinute) <= (startHour * 60 + startMinute)

    val spansCrossMidnight: Boolean
        get() = spansOvernight && !(endHour == 0 && endMinute == 0)

    val spansToNextDay: Boolean
        get() = spansOvernight && !startsOnPreviousDay

    val spansPastMidnightIntoNextDay: Boolean
        get() = spansCrossMidnight && !startsOnPreviousDay

    val spansFromPreviousDay: Boolean
        get() = spansCrossMidnight && startsOnPreviousDay

    val startDate: LocalDate
        get() = if (spansFromPreviousDay) localDate.minusDays(1) else localDate

    val endDate: LocalDate
        get() = if (spansToNextDay) localDate.plusDays(1) else localDate

    val startDateTime: LocalDateTime
        get() = startDate.atTime(startHour, startMinute)

    val endDateTime: LocalDateTime
        get() = endDate.atTime(endHour, endMinute)

    val durationMinutes: Int
        get() {
            if (isOnCall && countedMinutesOverride != null) {
                return countedMinutesOverride.coerceAtLeast(0)
            }
            val startTotal = startHour * 60 + startMinute
            val endTotal = endHour * 60 + endMinute
            val raw = if (spansOvernight) {
                (24 * 60 - startTotal) + endTotal
            } else {
                endTotal - startTotal
            }
            return (raw - breakMinutes).coerceAtLeast(0)
        }

    fun formattedStartTime(): String =
        String.format(Locale.getDefault(), "%02d:%02d", startHour, startMinute)

    fun formattedEndTime(): String =
        String.format(Locale.getDefault(), "%02d:%02d", endHour, endMinute)

    fun formattedTimeRange(): String =
        "${formattedStartTime()} – ${formattedEndTime()}"
}

@Serializable
data class OnCallInterval(
    val id: String = UUID.randomUUID().toString(),
    val startDayOffset: Int = 0,
    val startHour: Int = 20,
    val startMinute: Int = 0,
    val endDayOffset: Int = 0,
    val endHour: Int = 23,
    val endMinute: Int = 0
) {
    fun resolveStart(anchorDate: LocalDate): LocalDateTime =
        anchorDate.plusDays(startDayOffset.toLong()).atTime(startHour, startMinute)

    fun resolveEnd(anchorDate: LocalDate): LocalDateTime {
        val start = resolveStart(anchorDate)
        val candidate = anchorDate.plusDays(endDayOffset.toLong()).atTime(endHour, endMinute)
        return if (!candidate.isAfter(start)) candidate.plusDays(1) else candidate
    }

    fun durationMinutes(anchorDate: LocalDate): Int =
        Duration.between(resolveStart(anchorDate), resolveEnd(anchorDate)).toMinutes().toInt().coerceAtLeast(0)

    fun overlapsDate(anchorDate: LocalDate, targetDate: LocalDate): Boolean {
        val intervalStart = resolveStart(anchorDate)
        val intervalEnd = resolveEnd(anchorDate)
        val dayStart = targetDate.atStartOfDay()
        val dayEnd = targetDate.plusDays(1).atStartOfDay()
        return intervalStart.isBefore(dayEnd) && intervalEnd.isAfter(dayStart)
    }

    fun formattedStartTime(): String =
        String.format(Locale.getDefault(), "%02d:%02d", startHour, startMinute)

    fun formattedEndTime(): String =
        String.format(Locale.getDefault(), "%02d:%02d", endHour, endMinute)
}

@Serializable
data class OnCallShift(
    val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val title: String = "",
    val colorHex: String = "#EF6C00",
    val intervals: List<OnCallInterval> = emptyList(),
    val notes: String = "",
    val syncedGoogleEventIds: List<Long> = emptyList()
) {
    val anchorDate: LocalDate
        get() = LocalDate.parse(dateIso)

    val totalDurationMinutes: Int
        get() = intervals.sumOf { it.durationMinutes(anchorDate) }
}

@Serializable
data class CalendarSyncConfig(
    val syncShiftsToGoogle: Boolean = false,
    val targetGoogleCalendarId: Long? = null,
    val targetGoogleCalendarName: String = "",
    val targetGoogleAccountName: String = "",
    val hiddenCalendarIds: Set<Long> = emptySet()
)

@Serializable
data class PersonalCalendarStoreData(
    val templates: List<ShiftTemplate> = emptyList(),
    val assignedShifts: List<AssignedShift> = emptyList(),
    val onCallShifts: List<OnCallShift> = emptyList(),
    val syncConfig: CalendarSyncConfig = CalendarSyncConfig()
)

data class DeviceCalendarInfo(
    val id: Long,
    val displayName: String,
    val accountName: String,
    val accountType: String,
    val colorArgb: Int,
    val isVisibleInSystem: Boolean,
    val syncEvents: Boolean,
    val isWritable: Boolean
) {
    val isGoogleAccount: Boolean
        get() = accountType == "com.google"
}

enum class EventRecurrenceFrequency(val rruleFreq: String?) {
    NONE(null),
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY"),
    YEARLY("YEARLY")
}

enum class EventRecurrenceEndMode {
    NEVER,
    UNTIL_DATE,
    COUNT
}

data class EventRecurrenceRule(
    val frequency: EventRecurrenceFrequency = EventRecurrenceFrequency.NONE,
    val interval: Int = 1,
    val endMode: EventRecurrenceEndMode = EventRecurrenceEndMode.NEVER,
    val untilDate: LocalDate? = null,
    val count: Int? = null,
    val customRrule: String? = null
) {
    val isRecurring: Boolean
        get() = !customRrule.isNullOrBlank() || frequency != EventRecurrenceFrequency.NONE

    fun toRrule(allDay: Boolean): String? {
        if (!customRrule.isNullOrBlank()) return customRrule
        val freqToken = frequency.rruleFreq ?: return null
        val parts = mutableListOf("FREQ=$freqToken")
        val safeInterval = interval.coerceAtLeast(1)
        if (safeInterval > 1) {
            parts.add("INTERVAL=$safeInterval")
        }
        when (endMode) {
            EventRecurrenceEndMode.NEVER -> Unit
            EventRecurrenceEndMode.UNTIL_DATE -> {
                untilDate?.let { date ->
                    val ymd = String.format(Locale.US, "%04d%02d%02d", date.year, date.monthValue, date.dayOfMonth)
                    parts.add(if (allDay) "UNTIL=$ymd" else "UNTIL=${ymd}T235959Z")
                }
            }
            EventRecurrenceEndMode.COUNT -> {
                val safeCount = (count ?: 1).coerceAtLeast(1)
                parts.add("COUNT=$safeCount")
            }
        }
        return parts.joinToString(";")
    }

    companion object {
        private val SUPPORTED_KEYS = setOf("FREQ", "INTERVAL", "UNTIL", "COUNT", "WKST")

        fun fromRrule(rrule: String?): EventRecurrenceRule {
            val cleaned = rrule?.trim()?.takeIf { it.isNotEmpty() } ?: return EventRecurrenceRule()
            val tokens = cleaned.split(";").mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx).trim().uppercase(Locale.US) to part.substring(idx + 1).trim()
            }.toMap()

            val freqStr = tokens["FREQ"]?.uppercase(Locale.US)
            val frequency = EventRecurrenceFrequency.entries.firstOrNull { it.rruleFreq == freqStr }
            val hasUnsupportedKeys = tokens.keys.any { it !in SUPPORTED_KEYS }
            if (frequency == null || hasUnsupportedKeys) {
                return EventRecurrenceRule(
                    frequency = frequency ?: EventRecurrenceFrequency.NONE,
                    customRrule = cleaned
                )
            }

            val interval = tokens["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
            val count = tokens["COUNT"]?.toIntOrNull()?.takeIf { it > 0 }
            val untilDate = tokens["UNTIL"]?.let(::parseRruleUntilDate)

            val endMode = when {
                untilDate != null -> EventRecurrenceEndMode.UNTIL_DATE
                count != null -> EventRecurrenceEndMode.COUNT
                else -> EventRecurrenceEndMode.NEVER
            }

            return EventRecurrenceRule(
                frequency = frequency,
                interval = interval,
                endMode = endMode,
                untilDate = untilDate,
                count = count
            )
        }

        private fun parseRruleUntilDate(raw: String): LocalDate? {
            val digits = raw.take(8)
            if (digits.length != 8 || !digits.all { it.isDigit() }) return null
            val year = digits.substring(0, 4).toIntOrNull() ?: return null
            val month = digits.substring(4, 6).toIntOrNull() ?: return null
            val day = digits.substring(6, 8).toIntOrNull() ?: return null
            return runCatching { LocalDate.of(year, month, day) }.getOrNull()
        }
    }
}

enum class EventReminderUnit(val minutesMultiplier: Int) {
    MINUTES(1),
    HOURS(60),
    DAYS(1440),
    WEEKS(10080)
}

fun reminderAmountToMinutes(amount: Int, unit: EventReminderUnit): Int =
    (amount.coerceAtLeast(0).toLong() * unit.minutesMultiplier.toLong())
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()

data class DeviceCalendarEvent(
    val eventId: Long,
    val calendarId: Long,
    val calendarName: String,
    val accountName: String,
    val accountType: String,
    val title: String,
    val description: String,
    val location: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val colorArgb: Int,
    val isWritable: Boolean = true,
    val rrule: String? = null,
    val reminderMinutes: List<Int> = emptyList()
) {
    val isRecurring: Boolean
        get() = !rrule.isNullOrBlank()
    fun occursOnDate(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        return if (allDay) {
            // Android CalendarContract stores all-day event boundaries in UTC midnight
            val startDate = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val endExclusive = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val effectiveEndInclusive = if (endExclusive.isAfter(startDate)) {
                endExclusive.minusDays(1)
            } else {
                startDate
            }
            !date.isBefore(startDate) && !date.isAfter(effectiveEndInclusive)
        } else {
            val dayStart = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val dayEnd = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            if (endMillis <= startMillis) {
                startMillis in dayStart until dayEnd
            } else {
                startMillis < dayEnd && endMillis > dayStart
            }
        }
    }

    fun formattedTimeForDate(date: LocalDate, allDayLabel: String, zoneId: ZoneId = ZoneId.systemDefault()): String {
        if (allDay) return allDayLabel
        val startZdt = Instant.ofEpochMilli(startMillis).atZone(zoneId)
        val endZdt = Instant.ofEpochMilli(endMillis).atZone(zoneId)
        val startTimeStr = formatLocalTime(startZdt.toLocalTime())
        val endTimeStr = formatLocalTime(endZdt.toLocalTime())
        val startsBeforeToday = startZdt.toLocalDate().isBefore(date)
        val endsAfterToday = endZdt.toLocalDate().isAfter(date) &&
            !(endZdt.toLocalDate() == date.plusDays(1) && endZdt.toLocalTime() == LocalTime.MIDNIGHT)
        return when {
            startsBeforeToday && endsAfterToday -> allDayLabel
            startsBeforeToday -> "→ $endTimeStr"
            endsAfterToday -> "$startTimeStr →"
            else -> "$startTimeStr – $endTimeStr"
        }
    }
}

data class LinkedOnCallInterval(
    val parentShift: OnCallShift,
    val interval: OnCallInterval
)

data class DayScheduleSnapshot(
    val date: LocalDate,
    val isInDisplayedMonth: Boolean,
    val shiftsStartingToday: List<AssignedShift>,
    val overnightShiftsEndingToday: List<AssignedShift>,
    val overnightShiftsStartingTodayForTomorrow: List<AssignedShift> = emptyList(),
    val onCallShiftsAnchoredToday: List<OnCallShift>,
    val externalOnCallIntervalsToday: List<LinkedOnCallInterval>,
    val calendarEvents: List<DeviceCalendarEvent>
)

data class MonthlyHoursRecap(
    val yearMonth: YearMonth,
    val regularWorkedMinutes: Int,
    val holidayMinutes: Int,
    val sickMinutes: Int,
    val regularShiftCount: Int,
    val holidayShiftCount: Int,
    val sickShiftCount: Int,
    val onCallShiftCount: Int,
    val onCallIntervalMinutes: Int
) {
    /** Total worked hours of the month, including worked shifts, on-call counted hours, holidays ("ferie") and sick days ("malattia"). */
    val totalCountedMinutes: Int
        get() = regularWorkedMinutes + holidayMinutes + sickMinutes + onCallIntervalMinutes

    val totalShiftCount: Int
        get() = regularShiftCount + holidayShiftCount + sickShiftCount + onCallShiftCount
}

val HolidayStatusBorderColor = Color(0xFF00C853)
val SickStatusBorderColor = Color(0xFFFF1744)

fun ShiftStatusTag.borderColorOrNull(): Color? = when (this) {
    ShiftStatusTag.WORKED -> null
    ShiftStatusTag.HOLIDAY -> HolidayStatusBorderColor
    ShiftStatusTag.SICK_DAY -> SickStatusBorderColor
}

val ShiftPresetColors = listOf(
    "#1E88E5", // Blue
    "#43A047", // Green
    "#5E35B1", // Deep Purple (Night)
    "#FB8C00", // Orange
    "#E53935", // Red
    "#00897B", // Teal
    "#D81B60", // Pink
    "#3949AB", // Indigo
    "#FDD835", // Amber/Yellow
    "#6D4C41"  // Brown
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF1E88E5)): Color {
    if (hex.isBlank()) return fallback
    val normalized = if (hex.startsWith("#")) hex else "#$hex"
    return runCatching { Color(normalized.toColorInt()) }.getOrElse { fallback }
}

fun contrastingContentColor(background: Color): Color {
    // Perceived luminance formula
    val luminance = 0.299f * background.red + 0.587f * background.green + 0.114f * background.blue
    return if (luminance > 0.62f) Color(0xFF1A1C1E) else Color.White
}

fun formatDurationHoursMinutes(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (minutes == 0) {
        "${hours}h"
    } else {
        String.format(Locale.getDefault(), "%dh %02dm", hours, minutes)
    }
}

fun parseHoursToMinutes(raw: String): Int? {
    val normalized = raw.trim().replace(',', '.')
    if (normalized.isEmpty()) return null
    val hours = normalized.toDoubleOrNull() ?: return null
    if (hours < 0.0 || hours.isNaN() || hours.isInfinite()) return null
    return kotlin.math.round(hours * 60.0).toInt().coerceAtLeast(0)
}

fun formatMinutesAsHoursInput(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    if (safe % 60 == 0) return (safe / 60).toString()
    val hours = safe / 60.0
    return String.format(Locale.US, "%.2f", hours).trimEnd('0').trimEnd('.')
}

private fun formatLocalTime(time: LocalTime): String =
    String.format(Locale.getDefault(), "%02d:%02d", time.hour, time.minute)
