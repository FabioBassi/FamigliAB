package com.fabiobassi.famigliab.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.fabiobassi.famigliab.R
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object EventReminderScheduler {

    private const val MAX_REMINDERS_PER_EVENT = 10

    fun scheduleReminders(
        context: Context,
        eventId: Long,
        title: String,
        location: String,
        startDateTime: LocalDateTime,
        allDay: Boolean,
        reminderMinutesList: List<Int>
    ) {
        cancelReminders(context, eventId)

        val cleaned = reminderMinutesList
            .filter { it >= 0 }
            .distinct()
            .sorted()
            .take(MAX_REMINDERS_PER_EVENT)

        if (cleaned.isEmpty()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        EventReminderReceiver.ensureNotificationChannel(context)

        val zone = ZoneId.systemDefault()
        val eventStartMillis = if (allDay) {
            startDateTime.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            startDateTime.atZone(zone).toInstant().toEpochMilli()
        }

        val now = System.currentTimeMillis()
        val locale = Locale.getDefault()
        val timeLabel = if (allDay) {
            val dateFmt = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
            "${startDateTime.toLocalDate().format(dateFmt)} · ${context.getString(R.string.calendar_all_day)}"
        } else {
            val dateTimeFmt = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
                .withLocale(locale)
            startDateTime.format(dateTimeFmt)
        }

        cleaned.forEachIndexed { index, minutesBefore ->
            val triggerAtMillis = eventStartMillis - minutesBefore * 60_000L
            if (triggerAtMillis <= now) return@forEachIndexed

            val requestCode = buildRequestCode(eventId, index)
            val intent = Intent(context, EventReminderReceiver::class.java).apply {
                putExtra(EventReminderReceiver.EXTRA_EVENT_ID, eventId)
                putExtra(EventReminderReceiver.EXTRA_TITLE, title)
                putExtra(EventReminderReceiver.EXTRA_LOCATION, location)
                putExtra(EventReminderReceiver.EXTRA_TIME_LABEL, timeLabel)
                putExtra(EventReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            runCatching {
                val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
                if (canExact) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            }
        }
    }

    fun cancelReminders(context: Context, eventId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (index in 0 until MAX_REMINDERS_PER_EVENT) {
            val requestCode = buildRequestCode(eventId, index)
            val intent = Intent(context, EventReminderReceiver::class.java)
            val existing = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }

    private fun buildRequestCode(eventId: Long, index: Int): Int {
        val base = ((eventId and 0x7FFFFFFL).toInt()) * MAX_REMINDERS_PER_EVENT
        return base + index
    }
}
