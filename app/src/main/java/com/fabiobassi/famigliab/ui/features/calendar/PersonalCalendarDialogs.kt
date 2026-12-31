package com.fabiobassi.famigliab.ui.features.calendar

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.calendar.AssignedShift
import com.fabiobassi.famigliab.data.calendar.DayScheduleSnapshot
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarEvent
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarInfo
import com.fabiobassi.famigliab.data.calendar.EventRecurrenceEndMode
import com.fabiobassi.famigliab.data.calendar.EventRecurrenceFrequency
import com.fabiobassi.famigliab.data.calendar.EventRecurrenceRule
import com.fabiobassi.famigliab.data.calendar.EventReminderUnit
import com.fabiobassi.famigliab.data.calendar.HolidayStatusBorderColor
import com.fabiobassi.famigliab.data.calendar.LinkedOnCallInterval
import com.fabiobassi.famigliab.data.calendar.MonthlyHoursRecap
import com.fabiobassi.famigliab.data.calendar.OnCallInterval
import com.fabiobassi.famigliab.data.calendar.OnCallShift
import com.fabiobassi.famigliab.data.calendar.ShiftPresetColors
import com.fabiobassi.famigliab.data.calendar.ShiftStatusTag
import com.fabiobassi.famigliab.data.calendar.ShiftTemplate
import com.fabiobassi.famigliab.data.calendar.SickStatusBorderColor
import com.fabiobassi.famigliab.data.calendar.borderColorOrNull
import com.fabiobassi.famigliab.data.calendar.contrastingContentColor
import com.fabiobassi.famigliab.data.calendar.formatDurationHoursMinutes
import com.fabiobassi.famigliab.data.calendar.formatMinutesAsHoursInput
import com.fabiobassi.famigliab.data.calendar.parseHexColor
import com.fabiobassi.famigliab.data.calendar.parseHoursToMinutes
import com.fabiobassi.famigliab.data.calendar.reminderAmountToMinutes
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ColorSwatchSelector
import com.fabiobassi.famigliab.ui.features.settings.dialogs.CustomShiftColorPickerDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.MaterialTimePickerDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.TimeSelectorCard
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayDetailsDialog(
    snapshot: DayScheduleSnapshot,
    templates: List<ShiftTemplate>,
    writableCalendars: List<DeviceCalendarInfo>,
    onAssignTemplate: (ShiftTemplate) -> Unit,
    onUpsertShift: (AssignedShift) -> Unit,
    onUpdateShiftTag: (String, ShiftStatusTag) -> Unit,
    onDeleteShift: (String) -> Unit,
    onAddCalendarEvent: (
        calendarId: Long,
        title: String,
        description: String,
        location: String,
        startDt: LocalDateTime,
        endDt: LocalDateTime,
        allDay: Boolean,
        rrule: String?,
        reminderMinutes: List<Int>
    ) -> Unit,
    onUpdateCalendarEvent: (
        eventId: Long,
        previousCalendarId: Long,
        newCalendarId: Long,
        title: String,
        description: String,
        location: String,
        startDt: LocalDateTime,
        endDt: LocalDateTime,
        allDay: Boolean,
        rrule: String?,
        reminderMinutes: List<Int>
    ) -> Unit,
    onDeleteCalendarEvent: (DeviceCalendarEvent) -> Unit,
    onDismissRequest: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val locale: Locale = configuration.locales[0] ?: Locale.US
    val fullDateStr = remember(snapshot.date, locale) {
        snapshot.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
            .replaceFirstChar { it.titlecase(locale) }
    }
    val shortDayMonthFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("d MMM", locale)
    }

    var editingCustomShift by remember { mutableStateOf<AssignedShift?>(null) }
    var creatingCustomShift by remember { mutableStateOf(false) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var editingCalendarEvent by remember { mutableStateOf<DeviceCalendarEvent?>(null) }
    var deletingCalendarEvent by remember { mutableStateOf<DeviceCalendarEvent?>(null) }

    val isToday = snapshot.date == LocalDate.now()

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = fullDateStr,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (isToday) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Text(
                            text = stringResource(R.string.calendar_today),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. WORK SHIFTS SECTION
                SectionTitleRow(
                    title = stringResource(R.string.calendar_work_shifts),
                    trailingAction = {
                        TextButton(
                            onClick = { creatingCustomShift = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.day_details_add_custom_shift),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                )

                // Overnight shifts continuing from yesterday into this morning
                snapshot.overnightShiftsEndingToday.forEach { prevShift ->
                    val shiftColor = parseHexColor(prevShift.colorHex)
                    Surface(
                        shape = CutCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 10.dp, bottomEnd = 10.dp),
                        color = shiftColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, shiftColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = shiftColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.shift_overnight_from_prev_day,
                                    prevShift.localDate.format(shortDayMonthFormatter),
                                    prevShift.name,
                                    prevShift.formattedEndTime()
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (snapshot.shiftsStartingToday.isEmpty() &&
                    snapshot.overnightShiftsEndingToday.isEmpty() &&
                    snapshot.overnightShiftsStartingTodayForTomorrow.isEmpty()
                ) {
                    Text(
                        text = stringResource(R.string.day_details_no_shifts),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                snapshot.shiftsStartingToday.forEach { shift ->
                    AssignedShiftDetailCard(
                        shift = shift,
                        shortDayMonthFormatter = shortDayMonthFormatter,
                        onStatusChange = { newTag -> onUpdateShiftTag(shift.id, newTag) },
                        onEdit = { editingCustomShift = shift },
                        onDelete = { onDeleteShift(shift.id) }
                    )
                }

                // Overnight shifts starting tonight that are anchored on tomorrow
                snapshot.overnightShiftsStartingTodayForTomorrow.forEach { nextShift ->
                    val shiftColor = parseHexColor(nextShift.colorHex)
                    Surface(
                        shape = CutCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 0.dp, bottomEnd = 0.dp),
                        color = shiftColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, shiftColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallMade,
                                contentDescription = null,
                                tint = shiftColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.shift_overnight_for_next_day,
                                    nextShift.formattedStartTime(),
                                    nextShift.localDate.format(shortDayMonthFormatter),
                                    nextShift.name
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Quick standard shift assignment chips (Supershift style)
                if (templates.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.day_details_assign_standard_shift),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        templates.forEach { tpl ->
                            val bg = parseHexColor(tpl.colorHex)
                            val fg = contrastingContentColor(bg)
                            Surface(
                                onClick = { onAssignTemplate(tpl) },
                                shape = CutCornerShape(6.dp),
                                color = bg,
                                contentColor = fg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (tpl.isOnCall) {
                                        Icon(
                                            imageVector = Icons.Default.PhoneInTalk,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = tpl.shortCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = tpl.name,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // 2. GOOGLE & DEVICE CALENDAR EVENTS SECTION
                SectionTitleRow(
                    title = stringResource(R.string.calendar_events_title),
                    trailingAction = if (writableCalendars.isNotEmpty()) {
                        {
                            TextButton(
                                onClick = { showAddEventDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.day_details_add_event),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    } else {
                        null
                    }
                )

                if (snapshot.calendarEvents.isEmpty()) {
                    Text(
                        text = stringResource(R.string.day_details_no_events),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    snapshot.calendarEvents.forEach { event ->
                        val canModifyEvent = event.isWritable && writableCalendars.isNotEmpty()
                        CalendarEventDetailCard(
                            event = event,
                            date = snapshot.date,
                            canModify = canModifyEvent,
                            onEdit = { editingCalendarEvent = event },
                            onDelete = { deletingCalendarEvent = event }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        }
    )

    if (creatingCustomShift || editingCustomShift != null) {
        CustomAssignedShiftEditorDialog(
            date = snapshot.date,
            initial = editingCustomShift,
            onConfirm = { saved ->
                onUpsertShift(saved)
                creatingCustomShift = false
                editingCustomShift = null
            },
            onDismissRequest = {
                creatingCustomShift = false
                editingCustomShift = null
            }
        )
    }

    if ((showAddEventDialog || editingCalendarEvent != null) && writableCalendars.isNotEmpty()) {
        val targetEvent = editingCalendarEvent
        AddUserCalendarEventDialog(
            date = snapshot.date,
            writableCalendars = writableCalendars,
            initialEvent = targetEvent,
            onConfirm = { calId, title, desc, loc, startDt, endDt, allDay, rrule, reminders ->
                if (targetEvent != null) {
                    onUpdateCalendarEvent(
                        targetEvent.eventId,
                        targetEvent.calendarId,
                        calId,
                        title,
                        desc,
                        loc,
                        startDt,
                        endDt,
                        allDay,
                        rrule,
                        reminders
                    )
                } else {
                    onAddCalendarEvent(calId, title, desc, loc, startDt, endDt, allDay, rrule, reminders)
                }
                showAddEventDialog = false
                editingCalendarEvent = null
            },
            onDismissRequest = {
                showAddEventDialog = false
                editingCalendarEvent = null
            }
        )
    }

    deletingCalendarEvent?.let { eventToDelete ->
        AlertDialog(
            onDismissRequest = { deletingCalendarEvent = null },
            title = {
                Text(
                    text = stringResource(R.string.day_details_delete_event),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.day_details_delete_event_confirm, eventToDelete.title),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCalendarEvent(eventToDelete)
                        deletingCalendarEvent = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCalendarEvent = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionTitleRow(
    title: String,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        trailingAction?.invoke()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssignedShiftDetailCard(
    shift: AssignedShift,
    shortDayMonthFormatter: DateTimeFormatter,
    onStatusChange: (ShiftStatusTag) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val shiftColor = parseHexColor(shift.colorHex)
    val shiftContentColor = contrastingContentColor(shiftColor)
    val statusBorderColor = shift.statusTag.borderColorOrNull()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (statusBorderColor != null) 2.dp else 1.5.dp,
            color = statusBorderColor ?: shiftColor.copy(alpha = 0.65f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Distinct chamfered shape for work shifts, with colored border for Holiday / Sick day
                Surface(
                    shape = CutCornerShape(6.dp),
                    color = shiftColor,
                    contentColor = shiftContentColor,
                    border = statusBorderColor?.let { BorderStroke(2.5.dp, it) }
                ) {
                    Text(
                        text = shift.shortCode,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (shift.isOnCall) {
                            Icon(
                                imageVector = Icons.Default.PhoneInTalk,
                                contentDescription = stringResource(R.string.shift_is_on_call_label),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = shift.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${shift.formattedTimeRange()} · ${formatDurationHoursMinutes(shift.durationMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (shift.spansPastMidnightIntoNextDay) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CallMade,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.shift_overnight_ends_next_day,
                                    shift.endDate.format(shortDayMonthFormatter),
                                    shift.formattedEndTime()
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else if (shift.spansFromPreviousDay) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SubdirectoryArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.shift_overnight_starts_prev_day,
                                    shift.startDate.format(shortDayMonthFormatter),
                                    shift.formattedStartTime()
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (shift.notes.isNotBlank()) {
                Text(
                    text = shift.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Status Tag Chips: Worked | Holiday ("Ferie") | Sick day ("Malattia") using bordered shift swatches
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = shift.statusTag == ShiftStatusTag.WORKED,
                    onClick = { onStatusChange(ShiftStatusTag.WORKED) },
                    label = { Text(stringResource(R.string.shift_tag_worked)) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 10.dp)
                                .clip(CutCornerShape(3.dp))
                                .background(shiftColor)
                        )
                    }
                )
                FilterChip(
                    selected = shift.statusTag == ShiftStatusTag.HOLIDAY,
                    onClick = { onStatusChange(ShiftStatusTag.HOLIDAY) },
                    label = { Text(stringResource(R.string.shift_tag_holiday)) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 10.dp)
                                .clip(CutCornerShape(3.dp))
                                .background(shiftColor)
                                .border(2.dp, HolidayStatusBorderColor, CutCornerShape(3.dp))
                        )
                    }
                )
                FilterChip(
                    selected = shift.statusTag == ShiftStatusTag.SICK_DAY,
                    onClick = { onStatusChange(ShiftStatusTag.SICK_DAY) },
                    label = { Text(stringResource(R.string.shift_tag_sick)) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 10.dp)
                                .clip(CutCornerShape(3.dp))
                                .background(shiftColor)
                                .border(2.dp, SickStatusBorderColor, CutCornerShape(3.dp))
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun OnCallShiftDetailCard(
    onCallShift: OnCallShift,
    shortDayMonthFormatter: DateTimeFormatter,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = parseHexColor(onCallShift.colorHex, Color(0xFFEF6C00))
    val title = onCallShift.title.ifBlank { stringResource(R.string.shift_on_call_default_title) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    Surface(
        shape = CutCornerShape(10.dp),
        color = accent.copy(alpha = 0.12f),
        border = BorderStroke(1.5.dp, accent),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneInTalk,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (onCallShift.intervals.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                R.string.shift_duration_label,
                                formatDurationHoursMinutes(onCallShift.totalDurationMinutes)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            onCallShift.intervals.forEach { interval ->
                val startDt = interval.resolveStart(onCallShift.anchorDate)
                val endDt = interval.resolveEnd(onCallShift.anchorDate)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                ) {
                    Text(
                        text = "${startDt.toLocalDate().format(shortDayMonthFormatter)} ${startDt.format(timeFmt)}  →  " +
                            "${endDt.toLocalDate().format(shortDayMonthFormatter)} ${endDt.format(timeFmt)}  " +
                            "(${formatDurationHoursMinutes(interval.durationMinutes(onCallShift.anchorDate))})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (onCallShift.notes.isNotBlank()) {
                Text(
                    text = onCallShift.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExternalOnCallIntervalCard(
    linked: LinkedOnCallInterval,
    shortDayMonthFormatter: DateTimeFormatter
) {
    val accent = parseHexColor(linked.parentShift.colorHex, Color(0xFFEF6C00))
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val startDt = linked.interval.resolveStart(linked.parentShift.anchorDate)
    val endDt = linked.interval.resolveEnd(linked.parentShift.anchorDate)

    Surface(
        shape = CutCornerShape(8.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PhoneInTalk,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = stringResource(
                        R.string.shift_on_call_linked_from,
                        linked.parentShift.anchorDate.format(shortDayMonthFormatter)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${startDt.toLocalDate().format(shortDayMonthFormatter)} ${startDt.format(timeFmt)} – " +
                        "${endDt.toLocalDate().format(shortDayMonthFormatter)} ${endDt.format(timeFmt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CalendarEventDetailCard(
    event: DeviceCalendarEvent,
    date: LocalDate,
    canModify: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val eventColor = Color(event.colorArgb)
    val allDayLabel = stringResource(R.string.calendar_all_day)

    // Rounded pill-inspired card to contrast clearly with chamfered work shifts
    Surface(
        onClick = { if (canModify) onEdit() },
        enabled = canModify,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(eventColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val showCalendarLabel = event.calendarName.isNotBlank() &&
                    !event.calendarName.equals(event.accountName, ignoreCase = true) &&
                    !event.calendarName.contains("@")
                val timeAndCalText = if (showCalendarLabel) {
                    "${event.formattedTimeForDate(date, allDayLabel)} · ${event.calendarName}"
                } else {
                    event.formattedTimeForDate(date, allDayLabel)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = timeAndCalText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (event.isRecurring) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = stringResource(R.string.event_repeat_label),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (event.reminderMinutes.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = stringResource(R.string.event_reminders_label),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                if (event.location.isNotBlank()) {
                    val context = LocalContext.current
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { openLocationInGoogleMaps(context, event.location) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = stringResource(R.string.day_details_open_in_maps),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = event.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (event.description.isNotBlank()) {
                    Text(
                        text = event.description.trim(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canModify) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.day_details_edit_event),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.day_details_delete_event),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomAssignedShiftEditorDialog(
    date: LocalDate,
    initial: AssignedShift?,
    onConfirm: (AssignedShift) -> Unit,
    onDismissRequest: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var shortCode by remember(initial) { mutableStateOf(initial?.shortCode.orEmpty()) }
    var shortCodeEdited by remember(initial) { mutableStateOf(initial != null) }
    var startHour by remember(initial) { mutableIntStateOf(initial?.startHour ?: 8) }
    var startMinute by remember(initial) { mutableIntStateOf(initial?.startMinute ?: 0) }
    var endHour by remember(initial) { mutableIntStateOf(initial?.endHour ?: 16) }
    var endMinute by remember(initial) { mutableIntStateOf(initial?.endMinute ?: 0) }
    var breakText by remember(initial) { mutableStateOf((initial?.breakMinutes ?: 0).toString()) }
    var isOnCall by remember(initial) { mutableStateOf(initial?.isOnCall ?: false) }
    var countedHoursText by remember(initial) {
        mutableStateOf(
            initial?.countedMinutesOverride?.let(::formatMinutesAsHoursInput) ?: "0"
        )
    }
    var colorHex by remember(initial) { mutableStateOf(initial?.colorHex ?: ShiftPresetColors.first()) }
    var statusTag by remember(initial) { mutableStateOf(initial?.statusTag ?: ShiftStatusTag.WORKED) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var startsOnPreviousDay by remember(initial) { mutableStateOf(initial?.startsOnPreviousDay ?: false) }

    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }
    var showCustomColor by remember { mutableStateOf(false) }

    val spansCrossMidnight = (endHour * 60 + endMinute) <= (startHour * 60 + startMinute) &&
        !(endHour == 0 && endMinute == 0)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(
                    if (initial == null) R.string.day_details_add_custom_shift else R.string.day_details_edit_shift
                ),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!shortCodeEdited) {
                            shortCode = it.trim().take(2).uppercase()
                        }
                    },
                    label = { Text(stringResource(R.string.settings_shift_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = shortCode,
                    onValueChange = {
                        shortCodeEdited = true
                        shortCode = it.take(4).uppercase()
                    },
                    label = { Text(stringResource(R.string.settings_shift_short_code)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimeSelectorCard(
                        label = stringResource(R.string.settings_shift_start_time) +
                            if (spansCrossMidnight && startsOnPreviousDay) {
                                " (${stringResource(R.string.shift_prev_day_badge)})"
                            } else {
                                ""
                            },
                        hour = startHour,
                        minute = startMinute,
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f)
                    )
                    TimeSelectorCard(
                        label = stringResource(R.string.settings_shift_end_time) +
                            if (spansCrossMidnight && !startsOnPreviousDay) {
                                " (${stringResource(R.string.shift_next_day_badge)})"
                            } else {
                                ""
                            },
                        hour = endHour,
                        minute = endMinute,
                        onClick = { pickingEnd = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (spansCrossMidnight) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.shift_overnight_anchor_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = !startsOnPreviousDay,
                                onClick = { startsOnPreviousDay = false },
                                label = { Text(stringResource(R.string.shift_overnight_anchor_ends_next_day)) }
                            )
                            FilterChip(
                                selected = startsOnPreviousDay,
                                onClick = { startsOnPreviousDay = true },
                                label = { Text(stringResource(R.string.shift_overnight_anchor_starts_prev_day)) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneInTalk,
                        contentDescription = null,
                        tint = if (isOnCall) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.shift_is_on_call_label),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.shift_is_on_call_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isOnCall,
                        onCheckedChange = { isOnCall = it }
                    )
                }

                if (isOnCall) {
                    OutlinedTextField(
                        value = countedHoursText,
                        onValueChange = { input ->
                            if (input.length <= 6 && input.all { it.isDigit() || it == '.' || it == ',' }) {
                                countedHoursText = input
                            }
                        },
                        label = { Text(stringResource(R.string.shift_on_call_counted_hours)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = breakText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) breakText = it },
                        label = { Text(stringResource(R.string.shift_break_minutes)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                val previewShiftColor = parseHexColor(colorHex)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = statusTag == ShiftStatusTag.WORKED,
                        onClick = { statusTag = ShiftStatusTag.WORKED },
                        label = { Text(stringResource(R.string.shift_tag_worked)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(width = 14.dp, height = 10.dp)
                                    .clip(CutCornerShape(3.dp))
                                    .background(previewShiftColor)
                            )
                        }
                    )
                    FilterChip(
                        selected = statusTag == ShiftStatusTag.HOLIDAY,
                        onClick = { statusTag = ShiftStatusTag.HOLIDAY },
                        label = { Text(stringResource(R.string.shift_tag_holiday)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(width = 14.dp, height = 10.dp)
                                    .clip(CutCornerShape(3.dp))
                                    .background(previewShiftColor)
                                    .border(2.dp, HolidayStatusBorderColor, CutCornerShape(3.dp))
                            )
                        }
                    )
                    FilterChip(
                        selected = statusTag == ShiftStatusTag.SICK_DAY,
                        onClick = { statusTag = ShiftStatusTag.SICK_DAY },
                        label = { Text(stringResource(R.string.shift_tag_sick)) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(width = 14.dp, height = 10.dp)
                                    .clip(CutCornerShape(3.dp))
                                    .background(previewShiftColor)
                                    .border(2.dp, SickStatusBorderColor, CutCornerShape(3.dp))
                            )
                        }
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.day_details_notes)) },
                    modifier = Modifier.fillMaxWidth()
                )

                ColorSwatchSelector(
                    selectedHex = colorHex,
                    onSelectHex = { colorHex = it },
                    onOpenCustomPicker = { showCustomColor = true }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val code = shortCode.trim().ifBlank {
                        name.trim().take(2).uppercase().ifBlank { "S" }
                    }.take(4)
                    onConfirm(
                        AssignedShift(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            dateIso = initial?.dateIso ?: date.toString(),
                            templateId = initial?.templateId,
                            name = name.trim(),
                            shortCode = code,
                            startHour = startHour,
                            startMinute = startMinute,
                            endHour = endHour,
                            endMinute = endMinute,
                            breakMinutes = if (isOnCall) 0 else (breakText.toIntOrNull()?.coerceAtLeast(0) ?: 0),
                            colorHex = colorHex,
                            statusTag = statusTag,
                            notes = notes.trim(),
                            syncedGoogleEventId = initial?.syncedGoogleEventId,
                            isOnCall = isOnCall,
                            countedMinutesOverride = if (isOnCall) parseHoursToMinutes(countedHoursText) ?: 0 else null,
                            startsOnPreviousDay = startsOnPreviousDay && spansCrossMidnight
                        )
                    )
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (pickingStart) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.settings_shift_start_time),
            initialHour = startHour,
            initialMinute = startMinute,
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                pickingStart = false
            },
            onDismiss = { pickingStart = false }
        )
    }

    if (pickingEnd) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.settings_shift_end_time),
            initialHour = endHour,
            initialMinute = endMinute,
            onConfirm = { h, m ->
                endHour = h
                endMinute = m
                pickingEnd = false
            },
            onDismiss = { pickingEnd = false }
        )
    }

    if (showCustomColor) {
        CustomShiftColorPickerDialog(
            initialHex = colorHex,
            onColorSelected = {
                colorHex = it
                showCustomColor = false
            },
            onDismiss = { showCustomColor = false }
        )
    }
}

@Composable
fun OnCallShiftEditorDialog(
    anchorDate: LocalDate,
    initial: OnCallShift?,
    onConfirm: (OnCallShift) -> Unit,
    onDismissRequest: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val locale: Locale = configuration.locales[0] ?: Locale.US
    val shortDayFmt = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }

    val defaultTitle = stringResource(R.string.shift_on_call_default_title)
    var title by remember(initial) { mutableStateOf(initial?.title ?: defaultTitle) }
    var colorHex by remember(initial) { mutableStateOf(initial?.colorHex ?: "#EF6C00") }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    val intervals = remember(initial) {
        mutableStateListOf<OnCallInterval>().apply {
            if (initial != null && initial.intervals.isNotEmpty()) {
                addAll(initial.intervals)
            } else {
                add(OnCallInterval(startDayOffset = 0, startHour = 20, startMinute = 0, endDayOffset = 0, endHour = 23, endMinute = 0))
            }
        }
    }

    var showCustomColor by remember { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf<Pair<Int, Boolean>?>(null) } // (index, isStart)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(
                    if (initial == null) R.string.shift_add_on_call else R.string.shift_edit_on_call
                ) + " · ${anchorDate.format(shortDayFmt)}",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.shift_on_call_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.shift_on_call_intervals_header),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FilledTonalButton(
                        onClick = {
                            intervals.add(
                                OnCallInterval(
                                    startDayOffset = 0,
                                    startHour = 20,
                                    startMinute = 0,
                                    endDayOffset = 0,
                                    endHour = 23,
                                    endMinute = 0
                                )
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.shift_on_call_add_interval))
                    }
                }

                intervals.forEachIndexed { index, interval ->
                    OnCallIntervalEditorCard(
                        anchorDate = anchorDate,
                        interval = interval,
                        shortDayFmt = shortDayFmt,
                        canDelete = intervals.size > 1,
                        onUpdate = { updated -> intervals[index] = updated },
                        onPickStartTime = { timePickerTarget = index to true },
                        onPickEndTime = { timePickerTarget = index to false },
                        onDelete = { intervals.removeAt(index) }
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.day_details_notes)) },
                    modifier = Modifier.fillMaxWidth()
                )

                ColorSwatchSelector(
                    selectedHex = colorHex,
                    onSelectHex = { colorHex = it },
                    onOpenCustomPicker = { showCustomColor = true }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        OnCallShift(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            dateIso = initial?.dateIso ?: anchorDate.toString(),
                            title = title.trim().ifBlank { defaultTitle },
                            colorHex = colorHex,
                            intervals = intervals.toList(),
                            notes = notes.trim(),
                            syncedGoogleEventIds = initial?.syncedGoogleEventIds.orEmpty()
                        )
                    )
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    timePickerTarget?.let { (idx, isStart) ->
        val currentInterval = intervals.getOrNull(idx)
        if (currentInterval != null) {
            MaterialTimePickerDialog(
                title = stringResource(
                    if (isStart) R.string.shift_on_call_start_label else R.string.shift_on_call_end_label
                ),
                initialHour = if (isStart) currentInterval.startHour else currentInterval.endHour,
                initialMinute = if (isStart) currentInterval.startMinute else currentInterval.endMinute,
                onConfirm = { h, m ->
                    intervals[idx] = if (isStart) {
                        currentInterval.copy(startHour = h, startMinute = m)
                    } else {
                        currentInterval.copy(endHour = h, endMinute = m)
                    }
                    timePickerTarget = null
                },
                onDismiss = { timePickerTarget = null }
            )
        }
    }

    if (showCustomColor) {
        CustomShiftColorPickerDialog(
            initialHex = colorHex,
            onColorSelected = {
                colorHex = it
                showCustomColor = false
            },
            onDismiss = { showCustomColor = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OnCallIntervalEditorCard(
    anchorDate: LocalDate,
    interval: OnCallInterval,
    shortDayFmt: DateTimeFormatter,
    canDelete: Boolean,
    onUpdate: (OnCallInterval) -> Unit,
    onPickStartTime: () -> Unit,
    onPickEndTime: () -> Unit,
    onDelete: () -> Unit
) {
    val prevDateStr = anchorDate.minusDays(1).format(shortDayFmt)
    val sameDateStr = anchorDate.format(shortDayFmt)
    val nextDateStr = anchorDate.plusDays(1).format(shortDayFmt)
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }

    val resolvedStart = interval.resolveStart(anchorDate)
    val resolvedEnd = interval.resolveEnd(anchorDate)

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${resolvedStart.toLocalDate().format(shortDayFmt)} ${resolvedStart.format(timeFmt)} → " +
                        "${resolvedEnd.toLocalDate().format(shortDayFmt)} ${resolvedEnd.format(timeFmt)} " +
                        "(${formatDurationHoursMinutes(interval.durationMinutes(anchorDate))})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                if (canDelete) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // START DAY & TIME (Supports Previous Day -1, Shift Day 0, Next Day +1)
            Text(
                text = stringResource(R.string.shift_on_call_start_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    -1 to stringResource(R.string.shift_on_call_day_prev, prevDateStr),
                    0 to stringResource(R.string.shift_on_call_day_same, sameDateStr),
                    1 to stringResource(R.string.shift_on_call_day_next, nextDateStr)
                ).forEach { (offset, label) ->
                    FilterChip(
                        selected = interval.startDayOffset == offset,
                        onClick = {
                            val adjustedEndOffset = if (interval.endDayOffset < offset) offset else interval.endDayOffset
                            onUpdate(interval.copy(startDayOffset = offset, endDayOffset = adjustedEndOffset))
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            TimeSelectorCard(
                label = stringResource(R.string.shift_on_call_start_label),
                hour = interval.startHour,
                minute = interval.startMinute,
                onClick = onPickStartTime,
                modifier = Modifier.fillMaxWidth()
            )

            // END DAY & TIME
            Text(
                text = stringResource(R.string.shift_on_call_end_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    -1 to stringResource(R.string.shift_on_call_day_prev, prevDateStr),
                    0 to stringResource(R.string.shift_on_call_day_same, sameDateStr),
                    1 to stringResource(R.string.shift_on_call_day_next, nextDateStr)
                ).forEach { (offset, label) ->
                    FilterChip(
                        selected = interval.endDayOffset == offset,
                        enabled = offset >= interval.startDayOffset,
                        onClick = { onUpdate(interval.copy(endDayOffset = offset)) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            TimeSelectorCard(
                label = stringResource(R.string.shift_on_call_end_label),
                hour = interval.endHour,
                minute = interval.endMinute,
                onClick = onPickEndTime,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun AddOrManageCalendarsDialog(
    calendars: List<DeviceCalendarInfo>,
    hiddenCalendarIds: Set<Long>,
    onToggleCalendarVisible: (DeviceCalendarInfo, Boolean) -> Unit,
    onCreateNewCalendar: (name: String, colorHex: String, onDone: (Boolean) -> Unit) -> Unit,
    onDismissRequest: () -> Unit,
    initialTab: Int = 0
) {
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0 = Add / New calendar, 1 = My calendars
    var newCalendarName by remember { mutableStateOf("") }
    var newCalendarColorHex by remember { mutableStateOf(ShiftPresetColors.first()) }
    var showCustomColor by remember { mutableStateOf(false) }

    val googleCalendars = remember(calendars) { calendars.filter { it.isGoogleAccount } }
    val otherCalendars = remember(calendars) { calendars.filter { !it.isGoogleAccount } }
    val createdToastTemplate = stringResource(R.string.calendar_created_toast)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(R.string.calendar_manage_calendars_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Pill Tab Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text(stringResource(R.string.calendar_create_new_tab)) },
                        leadingIcon = if (selectedTab == 0) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = {
                            Text("${stringResource(R.string.calendar_select_existing_tab)} (${calendars.size})")
                        },
                        leadingIcon = if (selectedTab == 1) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            { Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (selectedTab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = newCalendarName,
                            onValueChange = { newCalendarName = it },
                            label = { Text(stringResource(R.string.calendar_new_calendar_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = stringResource(R.string.calendar_new_calendar_color),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        ColorSwatchSelector(
                            selectedHex = newCalendarColorHex,
                            onSelectHex = { newCalendarColorHex = it },
                            onOpenCustomPicker = { showCustomColor = true }
                        )

                        Button(
                            enabled = newCalendarName.isNotBlank(),
                            onClick = {
                                val createdName = newCalendarName.trim()
                                onCreateNewCalendar(createdName, newCalendarColorHex) { ok ->
                                    if (ok) {
                                        Toast.makeText(
                                            context,
                                            createdToastTemplate.format(createdName),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        newCalendarName = ""
                                        selectedTab = 1
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.calendar_create_button))
                        }

                        HorizontalDivider()

                        OutlinedButton(
                            onClick = {
                                val addAccountIntent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                                    putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
                                }
                                runCatching { context.startActivity(addAccountIntent) }
                                    .onFailure {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_SYNC_SETTINGS))
                                        }
                                    }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.calendar_add_google_account))
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Text(
                                text = stringResource(R.string.calendar_google_calendars_header),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (googleCalendars.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.calendar_no_google_calendars),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(googleCalendars, key = { it.id }) { cal ->
                                val isVisible = cal.id !in hiddenCalendarIds
                                CalendarVisibilityRow(
                                    calendar = cal,
                                    checked = isVisible,
                                    onCheckedChange = { onToggleCalendarVisible(cal, it) }
                                )
                            }
                        }

                        if (otherCalendars.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.calendar_other_calendars_header),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(otherCalendars, key = { it.id }) { cal ->
                                val isVisible = cal.id !in hiddenCalendarIds
                                CalendarVisibilityRow(
                                    calendar = cal,
                                    checked = isVisible,
                                    onCheckedChange = { onToggleCalendarVisible(cal, it) }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        }
    )

    if (showCustomColor) {
        CustomShiftColorPickerDialog(
            initialHex = newCalendarColorHex,
            onColorSelected = {
                newCalendarColorHex = it
                showCustomColor = false
            },
            onDismiss = { showCustomColor = false }
        )
    }
}

@Composable
private fun CalendarVisibilityRow(
    calendar: DeviceCalendarInfo,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(Color(calendar.colorArgb))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = calendar.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = calendar.accountName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddUserCalendarEventDialog(
    date: LocalDate,
    writableCalendars: List<DeviceCalendarInfo>,
    initialEvent: DeviceCalendarEvent? = null,
    onManageCalendarsRequest: (() -> Unit)? = null,
    onConfirm: (
        calendarId: Long,
        title: String,
        description: String,
        location: String,
        startDt: LocalDateTime,
        endDt: LocalDateTime,
        allDay: Boolean,
        rrule: String?,
        reminderMinutes: List<Int>
    ) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val locale: Locale = configuration.locales[0] ?: Locale.US
    val dateFmt = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    val geocoderAvailable = remember { Geocoder.isPresent() }

    val initialZone = ZoneId.systemDefault()
    val initialStartLocal = remember(initialEvent, date) {
        if (initialEvent == null) {
            date.atTime(9, 0)
        } else if (initialEvent.allDay) {
            Instant.ofEpochMilli(initialEvent.startMillis).atZone(ZoneOffset.UTC).toLocalDate().atTime(9, 0)
        } else {
            Instant.ofEpochMilli(initialEvent.startMillis).atZone(initialZone).toLocalDateTime()
        }
    }
    val initialEndLocal = remember(initialEvent, date) {
        if (initialEvent == null) {
            date.atTime(10, 0)
        } else if (initialEvent.allDay) {
            val startD = Instant.ofEpochMilli(initialEvent.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val endExcl = Instant.ofEpochMilli(initialEvent.endMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val endIncl = if (endExcl.isAfter(startD)) endExcl.minusDays(1) else startD
            endIncl.atTime(10, 0)
        } else {
            Instant.ofEpochMilli(initialEvent.endMillis).atZone(initialZone).toLocalDateTime()
        }
    }
    val initialRecurrence = remember(initialEvent) {
        EventRecurrenceRule.fromRrule(initialEvent?.rrule)
    }

    var selectedCalendar by remember(writableCalendars, initialEvent) {
        mutableStateOf(
            writableCalendars.firstOrNull { it.id == initialEvent?.calendarId }
                ?: writableCalendars.firstOrNull { it.isGoogleAccount }
                ?: writableCalendars.firstOrNull()
        )
    }
    var calendarMenuExpanded by remember { mutableStateOf(false) }
    var startDate by remember(initialEvent, date) { mutableStateOf(initialStartLocal.toLocalDate()) }
    var endDate by remember(initialEvent, date) {
        val initialEnd = initialEndLocal.toLocalDate()
        mutableStateOf(if (initialEnd.isBefore(initialStartLocal.toLocalDate())) initialStartLocal.toLocalDate() else initialEnd)
    }
    var title by remember(initialEvent) { mutableStateOf(initialEvent?.title.orEmpty()) }
    var location by remember(initialEvent) { mutableStateOf(initialEvent?.location.orEmpty()) }
    var locationSuggestions by remember { mutableStateOf<List<LocationSuggestion>>(emptyList()) }
    var isSearchingLocation by remember { mutableStateOf(false) }
    var locationSearchNoResults by remember { mutableStateOf(false) }
    var skipNextAutoSearch by remember { mutableStateOf(initialEvent?.location?.isNotBlank() == true) }
    var description by remember(initialEvent) { mutableStateOf(initialEvent?.description.orEmpty()) }
    var allDay by remember(initialEvent) { mutableStateOf(initialEvent?.allDay ?: false) }
    var startHour by remember(initialEvent) { mutableIntStateOf(initialStartLocal.hour) }
    var startMinute by remember(initialEvent) { mutableIntStateOf(initialStartLocal.minute) }
    var endHour by remember(initialEvent) { mutableIntStateOf(initialEndLocal.hour) }
    var endMinute by remember(initialEvent) { mutableIntStateOf(initialEndLocal.minute) }

    var recurrenceRule by remember(initialEvent) { mutableStateOf(initialRecurrence) }
    var repeatMenuExpanded by remember { mutableStateOf(false) }
    var repeatCountText by remember(initialEvent) {
        mutableStateOf((initialRecurrence.count ?: 10).toString())
    }

    val reminderMinutesList = remember(initialEvent) {
        mutableStateListOf<Int>().apply {
            addAll(initialEvent?.reminderMinutes.orEmpty().distinct().sorted())
        }
    }
    var reminderMenuExpanded by remember { mutableStateOf(false) }
    var showCustomReminderDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val ensureNotificationPermissionIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val addReminderMinutes: (Int) -> Unit = { mins ->
        val safe = mins.coerceAtLeast(0)
        if (safe !in reminderMinutesList) {
            reminderMinutesList.add(safe)
            reminderMinutesList.sort()
        }
        ensureNotificationPermissionIfNeeded()
    }

    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }
    var pickingUntilDate by remember { mutableStateOf(false) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    LaunchedEffect(location, geocoderAvailable) {
        if (!geocoderAvailable) return@LaunchedEffect
        val trimmed = location.trim()
        if (skipNextAutoSearch) {
            skipNextAutoSearch = false
            return@LaunchedEffect
        }
        if (trimmed.length < 3) {
            locationSuggestions = emptyList()
            locationSearchNoResults = false
            isSearchingLocation = false
            return@LaunchedEffect
        }
        delay(450)
        isSearchingLocation = true
        val results = searchLocationsWithGeocoder(context, trimmed, locale)
        locationSuggestions = results
        locationSearchNoResults = false
        isSearchingLocation = false
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(
                    if (initialEvent == null) R.string.day_details_add_event else R.string.day_details_edit_event
                ),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (writableCalendars.isEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.day_details_no_writable_calendars),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (onManageCalendarsRequest != null) {
                                FilledTonalButton(onClick = onManageCalendarsRequest) {
                                    Text(stringResource(R.string.day_details_manage_calendars_action))
                                }
                            }
                        }
                    }
                } else {
                    val activeCalendar = selectedCalendar ?: writableCalendars.first()
                    ExposedDropdownMenuBox(
                        expanded = calendarMenuExpanded,
                        onExpandedChange = { calendarMenuExpanded = !calendarMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = activeCalendar.displayName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(stringResource(R.string.day_details_target_calendar)) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeCalendar.colorArgb))
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = calendarMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = calendarMenuExpanded,
                            onDismissRequest = { calendarMenuExpanded = false }
                        ) {
                            writableCalendars.forEach { cal ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(cal.colorArgb))
                                        )
                                    },
                                    text = {
                                        Column {
                                            Text(
                                                text = cal.displayName,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (cal.accountName.isNotBlank() &&
                                                !cal.accountName.equals(cal.displayName, ignoreCase = true)
                                            ) {
                                                Text(
                                                    text = cal.accountName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        selectedCalendar = cal
                                        calendarMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Start & End Date cards (supports single-day and multi-day events)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { pickingStartDate = true },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.event_start_date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = startDate.format(dateFmt),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { pickingEndDate = true },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.event_end_date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = endDate.format(dateFmt),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.calendar_all_day),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = allDay, onCheckedChange = { allDay = it })
                }

                if (!allDay) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeSelectorCard(
                            label = stringResource(R.string.settings_shift_start_time),
                            hour = startHour,
                            minute = startMinute,
                            onClick = { pickingStart = true },
                            modifier = Modifier.weight(1f)
                        )
                        TimeSelectorCard(
                            label = stringResource(R.string.settings_shift_end_time),
                            hour = endHour,
                            minute = endMinute,
                            onClick = { pickingEnd = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Recurrence ("Repeat") selector
                val currentRepeatLabel = if (!recurrenceRule.customRrule.isNullOrBlank()) {
                    stringResource(R.string.event_repeat_custom, recurrenceRule.customRrule.orEmpty())
                } else {
                    recurrenceFrequencyLabel(recurrenceRule.frequency)
                }

                ExposedDropdownMenuBox(
                    expanded = repeatMenuExpanded,
                    onExpandedChange = { repeatMenuExpanded = !repeatMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = currentRepeatLabel,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text(stringResource(R.string.event_repeat_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = repeatMenuExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = repeatMenuExpanded,
                        onDismissRequest = { repeatMenuExpanded = false }
                    ) {
                        EventRecurrenceFrequency.entries.forEach { freq ->
                            DropdownMenuItem(
                                text = { Text(recurrenceFrequencyLabel(freq)) },
                                onClick = {
                                    recurrenceRule = if (freq == EventRecurrenceFrequency.NONE) {
                                        EventRecurrenceRule()
                                    } else {
                                        recurrenceRule.copy(
                                            frequency = freq,
                                            customRrule = null,
                                            untilDate = recurrenceRule.untilDate ?: startDate.plusMonths(1),
                                            count = recurrenceRule.count ?: 10
                                        )
                                    }
                                    repeatMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                if (recurrenceRule.frequency != EventRecurrenceFrequency.NONE && recurrenceRule.customRrule.isNullOrBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.event_repeat_every_label),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (recurrenceRule.interval > 1) {
                                                recurrenceRule = recurrenceRule.copy(interval = recurrenceRule.interval - 1)
                                            }
                                        },
                                        enabled = recurrenceRule.interval > 1,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "${recurrenceRule.interval} ${recurrenceUnitLabel(recurrenceRule.frequency)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    IconButton(
                                        onClick = {
                                            if (recurrenceRule.interval < 99) {
                                                recurrenceRule = recurrenceRule.copy(interval = recurrenceRule.interval + 1)
                                            }
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = stringResource(R.string.event_repeat_ends_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilterChip(
                                    selected = recurrenceRule.endMode == EventRecurrenceEndMode.NEVER,
                                    onClick = {
                                        recurrenceRule = recurrenceRule.copy(endMode = EventRecurrenceEndMode.NEVER)
                                    },
                                    label = { Text(stringResource(R.string.event_repeat_ends_never)) }
                                )
                                FilterChip(
                                    selected = recurrenceRule.endMode == EventRecurrenceEndMode.UNTIL_DATE,
                                    onClick = {
                                        val defaultUntil = recurrenceRule.untilDate
                                            ?.takeIf { !it.isBefore(startDate) }
                                            ?: startDate.plusMonths(1)
                                        recurrenceRule = recurrenceRule.copy(
                                            endMode = EventRecurrenceEndMode.UNTIL_DATE,
                                            untilDate = defaultUntil
                                        )
                                    },
                                    label = { Text(stringResource(R.string.event_repeat_ends_on_date)) }
                                )
                                FilterChip(
                                    selected = recurrenceRule.endMode == EventRecurrenceEndMode.COUNT,
                                    onClick = {
                                        val parsed = repeatCountText.toIntOrNull()?.coerceAtLeast(1) ?: 10
                                        repeatCountText = parsed.toString()
                                        recurrenceRule = recurrenceRule.copy(
                                            endMode = EventRecurrenceEndMode.COUNT,
                                            count = parsed
                                        )
                                    },
                                    label = { Text(stringResource(R.string.event_repeat_ends_after)) }
                                )
                            }

                            when (recurrenceRule.endMode) {
                                EventRecurrenceEndMode.UNTIL_DATE -> {
                                    val untilDate = recurrenceRule.untilDate ?: startDate.plusMonths(1)
                                    Surface(
                                        onClick = { pickingUntilDate = true },
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "${stringResource(R.string.event_repeat_until_date)}: ${untilDate.format(dateFmt)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                EventRecurrenceEndMode.COUNT -> {
                                    OutlinedTextField(
                                        value = repeatCountText,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }.take(3)
                                            repeatCountText = digits
                                            val parsed = digits.toIntOrNull()?.coerceAtLeast(1)
                                            if (parsed != null) {
                                                recurrenceRule = recurrenceRule.copy(count = parsed)
                                            }
                                        },
                                        label = { Text(stringResource(R.string.event_repeat_occurrences)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                EventRecurrenceEndMode.NEVER -> Unit
                            }
                        }
                    }
                }

                // Reminders section (presets + custom reminder notification)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.event_reminders_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Box {
                            TextButton(
                                onClick = { reminderMenuExpanded = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.event_reminder_add),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            DropdownMenu(
                                expanded = reminderMenuExpanded,
                                onDismissRequest = { reminderMenuExpanded = false }
                            ) {
                                listOf(0, 5, 10, 15, 30, 60, 1440).forEach { presetMinutes ->
                                    DropdownMenuItem(
                                        text = { Text(formatReminderLabel(presetMinutes)) },
                                        onClick = {
                                            addReminderMinutes(presetMinutes)
                                            reminderMenuExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.event_reminder_custom_option),
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        reminderMenuExpanded = false
                                        showCustomReminderDialog = true
                                    }
                                )
                            }
                        }
                    }

                    if (reminderMinutesList.isEmpty()) {
                        Text(
                            text = stringResource(R.string.event_reminder_none),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            reminderMinutesList.forEach { mins ->
                                InputChip(
                                    selected = true,
                                    onClick = { reminderMinutesList.remove(mins) },
                                    label = {
                                        Text(
                                            text = formatReminderLabel(mins),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.delete),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = {
                        location = it
                        locationSearchNoResults = false
                    },
                    label = { Text(stringResource(R.string.day_details_location)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSearchingLocation) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp)
                                        .size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (geocoderAvailable && location.trim().length >= 2) {
                                IconButton(
                                    onClick = {
                                        val query = location.trim()
                                        scope.launch {
                                            isSearchingLocation = true
                                            val results = searchLocationsWithGeocoder(context, query, locale)
                                            locationSuggestions = results
                                            locationSearchNoResults = results.isEmpty()
                                            isSearchingLocation = false
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = stringResource(R.string.day_details_search_location),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (location.isNotBlank()) {
                                IconButton(
                                    onClick = { openLocationInGoogleMaps(context, location.trim()) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Map,
                                        contentDescription = stringResource(R.string.day_details_open_in_maps),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (locationSuggestions.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            locationSuggestions.forEachIndexed { index, suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            skipNextAutoSearch = true
                                            location = suggestion.formattedAddress
                                            locationSuggestions = emptyList()
                                            locationSearchNoResults = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.primaryTitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (suggestion.subtitle.isNotBlank()) {
                                            Text(
                                                text = suggestion.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (index < locationSuggestions.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                } else if (locationSearchNoResults) {
                    Text(
                        text = stringResource(R.string.day_details_location_no_results),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.description)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && selectedCalendar != null,
                onClick = {
                    val targetCalendar = selectedCalendar ?: return@Button
                    val startDt = startDate.atTime(startHour, startMinute)
                    val safeEndDate = if (endDate.isBefore(startDate)) startDate else endDate
                    val rawEndDt = safeEndDate.atTime(endHour, endMinute)
                    val endDt = when {
                        allDay -> rawEndDt
                        rawEndDt.isAfter(startDt) -> rawEndDt
                        safeEndDate == startDate -> rawEndDt.plusDays(1)
                        else -> startDt.plusHours(1)
                    }
                    val finalRecurrence = if (recurrenceRule.endMode == EventRecurrenceEndMode.COUNT) {
                        val parsedCount = repeatCountText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                        recurrenceRule.copy(count = parsedCount)
                    } else {
                        recurrenceRule
                    }
                    onConfirm(
                        targetCalendar.id,
                        title.trim(),
                        description.trim(),
                        location.trim(),
                        startDt,
                        endDt,
                        allDay,
                        finalRecurrence.toRrule(allDay),
                        reminderMinutesList.toList()
                    )
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )

    if (pickingStartDate) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            val spanDays = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(0L)
                            startDate = picked
                            endDate = picked.plusDays(spanDays)
                            if (recurrenceRule.untilDate != null && recurrenceRule.untilDate!!.isBefore(picked)) {
                                recurrenceRule = recurrenceRule.copy(untilDate = picked.plusMonths(1))
                            }
                        }
                        pickingStartDate = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartDate = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (pickingEndDate) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            endDate = picked
                            if (picked.isBefore(startDate)) {
                                startDate = picked
                            }
                        }
                        pickingEndDate = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingEndDate = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (pickingUntilDate) {
        val currentUntil = recurrenceRule.untilDate ?: startDate.plusMonths(1)
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = currentUntil.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingUntilDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            recurrenceRule = recurrenceRule.copy(
                                untilDate = if (picked.isBefore(startDate)) startDate else picked
                            )
                        }
                        pickingUntilDate = false
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingUntilDate = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (pickingStart) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.settings_shift_start_time),
            initialHour = startHour,
            initialMinute = startMinute,
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                pickingStart = false
            },
            onDismiss = { pickingStart = false }
        )
    }

    if (pickingEnd) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.settings_shift_end_time),
            initialHour = endHour,
            initialMinute = endMinute,
            onConfirm = { h, m ->
                endHour = h
                endMinute = m
                pickingEnd = false
            },
            onDismiss = { pickingEnd = false }
        )
    }

    if (showCustomReminderDialog) {
        CustomEventReminderDialog(
            onConfirm = { totalMinutes ->
                addReminderMinutes(totalMinutes)
                showCustomReminderDialog = false
            },
            onDismissRequest = { showCustomReminderDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomEventReminderDialog(
    onConfirm: (Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    var amountText by remember { mutableStateOf("15") }
    var selectedUnit by remember { mutableStateOf(EventReminderUnit.MINUTES) }

    val parsedAmount = amountText.toIntOrNull()
    val isValid = parsedAmount != null && parsedAmount >= 0

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(R.string.event_reminder_custom_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        amountText = digits
                    },
                    label = { Text(stringResource(R.string.event_reminder_custom_value)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EventReminderUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = { selectedUnit = unit },
                            label = { Text(reminderUnitLabel(unit)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = isValid,
                onClick = {
                    val amount = parsedAmount ?: return@Button
                    onConfirm(reminderAmountToMinutes(amount, selectedUnit))
                }
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun reminderUnitLabel(unit: EventReminderUnit): String = when (unit) {
    EventReminderUnit.MINUTES -> stringResource(R.string.event_reminder_unit_minutes)
    EventReminderUnit.HOURS -> stringResource(R.string.event_reminder_unit_hours)
    EventReminderUnit.DAYS -> stringResource(R.string.event_reminder_unit_days)
    EventReminderUnit.WEEKS -> stringResource(R.string.event_reminder_unit_weeks)
}

@Composable
private fun formatReminderLabel(minutes: Int): String = when {
    minutes <= 0 -> stringResource(R.string.event_reminder_at_time)
    minutes % 10080 == 0 -> stringResource(R.string.event_reminder_weeks_before, minutes / 10080)
    minutes % 1440 == 0 -> stringResource(R.string.event_reminder_days_before, minutes / 1440)
    minutes % 60 == 0 -> stringResource(R.string.event_reminder_hours_before, minutes / 60)
    else -> stringResource(R.string.event_reminder_minutes_before, minutes)
}

@Composable
private fun recurrenceFrequencyLabel(frequency: EventRecurrenceFrequency): String = when (frequency) {
    EventRecurrenceFrequency.NONE -> stringResource(R.string.event_repeat_none)
    EventRecurrenceFrequency.DAILY -> stringResource(R.string.event_repeat_daily)
    EventRecurrenceFrequency.WEEKLY -> stringResource(R.string.event_repeat_weekly)
    EventRecurrenceFrequency.MONTHLY -> stringResource(R.string.event_repeat_monthly)
    EventRecurrenceFrequency.YEARLY -> stringResource(R.string.event_repeat_yearly)
}

@Composable
private fun recurrenceUnitLabel(frequency: EventRecurrenceFrequency): String = when (frequency) {
    EventRecurrenceFrequency.NONE, EventRecurrenceFrequency.DAILY -> stringResource(R.string.event_repeat_unit_days)
    EventRecurrenceFrequency.WEEKLY -> stringResource(R.string.event_repeat_unit_weeks)
    EventRecurrenceFrequency.MONTHLY -> stringResource(R.string.event_repeat_unit_months)
    EventRecurrenceFrequency.YEARLY -> stringResource(R.string.event_repeat_unit_years)
}

private data class LocationSuggestion(
    val primaryTitle: String,
    val subtitle: String,
    val formattedAddress: String
)

private suspend fun searchLocationsWithGeocoder(
    context: Context,
    query: String,
    locale: Locale,
    maxResults: Int = 5
): List<LocationSuggestion> {
    if (!Geocoder.isPresent() || query.isBlank()) return emptyList()
    return runCatching {
        val geocoder = Geocoder(context, locale)
        val addresses: List<Address> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocationName(
                    query,
                    maxResults,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (cont.isActive) cont.resume(addresses)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    }
                )
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, maxResults).orEmpty()
            }
        }
        addresses.mapNotNull { addr ->
            val fullLine = (0..addr.maxAddressLineIndex)
                .mapNotNull { idx -> addr.getAddressLine(idx)?.trim()?.takeIf { it.isNotEmpty() } }
                .joinToString(", ")
                .ifBlank {
                    listOfNotNull(
                        addr.featureName,
                        addr.thoroughfare,
                        addr.locality,
                        addr.adminArea,
                        addr.countryName
                    ).distinct().joinToString(", ")
                }
            if (fullLine.isBlank()) return@mapNotNull null
            val primary = addr.featureName
                ?.takeIf { it.isNotBlank() && !it.equals(addr.subThoroughfare, ignoreCase = true) }
                ?: fullLine.substringBefore(",").trim()
            val subtitle = if (fullLine.equals(primary, ignoreCase = true)) "" else fullLine
            LocationSuggestion(
                primaryTitle = primary,
                subtitle = subtitle,
                formattedAddress = fullLine
            )
        }.distinctBy { it.formattedAddress }
    }.getOrDefault(emptyList())
}

private fun openLocationInGoogleMaps(context: Context, query: String) {
    if (query.isBlank()) return
    val encoded = Uri.encode(query)
    val mapsAppIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
        setPackage("com.google.android.apps.maps")
    }
    val webMapsIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
    )
    runCatching {
        context.startActivity(mapsAppIntent)
    }.onFailure {
        runCatching {
            context.startActivity(webMapsIntent)
        }
    }
}

@Composable
fun MonthlyHoursRecapDialog(
    recap: MonthlyHoursRecap,
    onDismissRequest: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val locale: Locale = configuration.locales[0] ?: Locale.US
    val monthYearTitle = remember(recap.yearMonth, locale) {
        recap.yearMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
            .replaceFirstChar { it.titlecase(locale) }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        icon = {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.calendar_recap_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = monthYearTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Hero Total Card (Worked + Holidays/Ferie + Sick/Malattia)
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatDurationHoursMinutes(recap.totalCountedMinutes),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = stringResource(R.string.calendar_recap_shifts_count, recap.totalShiftCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.calendar_recap_subtitle_included),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                // Detailed category breakdown rows matching the shift border colors
                RecapBreakdownRow(
                    leadingBadge = {
                        Box(
                            modifier = Modifier
                                .size(width = 20.dp, height = 14.dp)
                                .clip(CutCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    },
                    label = stringResource(R.string.shift_tag_worked),
                    shiftCount = recap.regularShiftCount,
                    durationText = formatDurationHoursMinutes(recap.regularWorkedMinutes),
                    accentColor = MaterialTheme.colorScheme.primary
                )
                RecapBreakdownRow(
                    leadingBadge = {
                        Box(
                            modifier = Modifier
                                .size(width = 20.dp, height = 14.dp)
                                .clip(CutCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(2.2.dp, HolidayStatusBorderColor, CutCornerShape(4.dp))
                        )
                    },
                    label = stringResource(R.string.shift_tag_holiday),
                    shiftCount = recap.holidayShiftCount,
                    durationText = formatDurationHoursMinutes(recap.holidayMinutes),
                    accentColor = HolidayStatusBorderColor
                )
                RecapBreakdownRow(
                    leadingBadge = {
                        Box(
                            modifier = Modifier
                                .size(width = 20.dp, height = 14.dp)
                                .clip(CutCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(2.2.dp, SickStatusBorderColor, CutCornerShape(4.dp))
                        )
                    },
                    label = stringResource(R.string.shift_tag_sick),
                    shiftCount = recap.sickShiftCount,
                    durationText = formatDurationHoursMinutes(recap.sickMinutes),
                    accentColor = SickStatusBorderColor
                )

                if (recap.onCallShiftCount > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    RecapBreakdownRow(
                        leadingBadge = {
                            Icon(
                                imageVector = Icons.Default.PhoneInTalk,
                                contentDescription = null,
                                tint = Color(0xFFEF6C00),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = stringResource(R.string.shift_on_call_section),
                        shiftCount = recap.onCallShiftCount,
                        durationText = formatDurationHoursMinutes(recap.onCallIntervalMinutes),
                        accentColor = Color(0xFFEF6C00)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Compact visual shape legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 10.dp)
                                .clip(CutCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = stringResource(R.string.calendar_legend_shift),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 14.dp, height = 10.dp)
                                .border(1.2.dp, Color(0xFFEF6C00), CutCornerShape(3.dp))
                        )
                        Text(
                            text = stringResource(R.string.calendar_legend_on_call),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 16.dp, height = 10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                        }
                        Text(
                            text = stringResource(R.string.calendar_legend_event),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun RecapBreakdownRow(
    leadingBadge: @Composable () -> Unit,
    label: String,
    shiftCount: Int,
    durationText: String,
    accentColor: Color
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    leadingBadge()
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.calendar_recap_shifts_count, shiftCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = durationText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
