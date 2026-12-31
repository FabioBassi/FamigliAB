package com.fabiobassi.famigliab.ui.features.settings.dialogs

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarInfo
import com.fabiobassi.famigliab.data.calendar.ShiftPresetColors
import com.fabiobassi.famigliab.data.calendar.ShiftTemplate
import com.fabiobassi.famigliab.data.calendar.contrastingContentColor
import com.fabiobassi.famigliab.data.calendar.formatDurationHoursMinutes
import com.fabiobassi.famigliab.data.calendar.formatMinutesAsHoursInput
import com.fabiobassi.famigliab.data.calendar.parseHexColor
import com.fabiobassi.famigliab.data.calendar.parseHoursToMinutes
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.ColorEnvelope
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import java.util.UUID

private fun formatHhMm(hour: Int, minute: Int): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

@Composable
fun ManageShiftTemplatesDialog(
    templates: List<ShiftTemplate>,
    onUpsertTemplate: (ShiftTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onAddPresets: () -> Unit,
    onDismissRequest: () -> Unit
) {
    var editingTemplate by remember { mutableStateOf<ShiftTemplate?>(null) }
    var creatingNew by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(R.string.settings_manage_standard_shifts),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { creatingNew = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_add_standard_shift),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (templates.isEmpty()) {
                    FilledTonalButton(
                        onClick = onAddPresets,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_add_preset_shifts))
                    }
                }

                if (templates.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(templates, key = { it.id }) { template ->
                            val shiftColor = parseHexColor(template.colorHex)
                            val contentColor = contrastingContentColor(shiftColor)
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CutCornerShape(6.dp),
                                        color = shiftColor,
                                        contentColor = contentColor,
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = template.shortCode,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (template.isOnCall) {
                                                Icon(
                                                    imageVector = Icons.Default.PhoneInTalk,
                                                    contentDescription = stringResource(R.string.shift_is_on_call_label),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = template.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        val dayBadgeSuffix = when {
                                            template.spansPastMidnightIntoNextDay ->
                                                " (${stringResource(R.string.shift_next_day_badge)})"
                                            template.spansFromPreviousDay ->
                                                " (${stringResource(R.string.shift_prev_day_badge)})"
                                            else -> ""
                                        }
                                        Text(
                                            text = "${template.formattedTimeRange()}$dayBadgeSuffix · ${
                                                formatDurationHoursMinutes(template.durationMinutes)
                                            }",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(
                                        onClick = { editingTemplate = template },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = stringResource(R.string.settings_edit_standard_shift),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteTemplate(template.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.delete),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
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

    if (creatingNew || editingTemplate != null) {
        EditShiftTemplateDialog(
            initial = editingTemplate,
            onConfirm = { saved ->
                onUpsertTemplate(saved)
                creatingNew = false
                editingTemplate = null
            },
            onDismissRequest = {
                creatingNew = false
                editingTemplate = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditShiftTemplateDialog(
    initial: ShiftTemplate?,
    onConfirm: (ShiftTemplate) -> Unit,
    onDismissRequest: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var shortCode by remember(initial) { mutableStateOf(initial?.shortCode.orEmpty()) }
    var shortCodeManuallyEdited by remember(initial) { mutableStateOf(initial != null) }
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
    var startsOnPreviousDay by remember(initial) { mutableStateOf(initial?.startsOnPreviousDay ?: false) }

    var pickingStartTime by remember { mutableStateOf(false) }
    var pickingEndTime by remember { mutableStateOf(false) }
    var showCustomColorPicker by remember { mutableStateOf(false) }

    val parsedOnCallMinutes = if (isOnCall) parseHoursToMinutes(countedHoursText) ?: 0 else null
    val previewTemplate = ShiftTemplate(
        id = initial?.id ?: UUID.randomUUID().toString(),
        name = name.ifBlank { "Shift" },
        shortCode = shortCode.ifBlank {
            name.trim().take(2).uppercase().ifBlank { "S" }
        }.take(4),
        startHour = startHour,
        startMinute = startMinute,
        endHour = endHour,
        endMinute = endMinute,
        breakMinutes = if (isOnCall) 0 else (breakText.toIntOrNull()?.coerceAtLeast(0) ?: 0),
        colorHex = colorHex,
        isOnCall = isOnCall,
        countedMinutesOverride = parsedOnCallMinutes,
        startsOnPreviousDay = startsOnPreviousDay
    )

    val previewColor = parseHexColor(colorHex)
    val previewContentColor = contrastingContentColor(previewColor)

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(
                    if (initial == null) R.string.settings_add_standard_shift else R.string.settings_edit_standard_shift
                ),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Supershift-style chamfered badge preview
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CutCornerShape(6.dp),
                            color = previewColor,
                            contentColor = previewContentColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isOnCall) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneInTalk,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = "${previewTemplate.shortCode}  ${
                                        formatHhMm(startHour, startMinute)
                                    }${if (previewTemplate.spansCrossMidnight) "→" else "–"}${
                                        formatHhMm(endHour, endMinute)
                                    }",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = formatDurationHoursMinutes(previewTemplate.durationMinutes) +
                                when {
                                    previewTemplate.spansPastMidnightIntoNextDay ->
                                        " (${stringResource(R.string.shift_next_day_badge)})"
                                    previewTemplate.spansFromPreviousDay ->
                                        " (${stringResource(R.string.shift_prev_day_badge)})"
                                    else -> ""
                                },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (!shortCodeManuallyEdited) {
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
                        shortCodeManuallyEdited = true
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
                            if (previewTemplate.spansFromPreviousDay) {
                                " (${stringResource(R.string.shift_prev_day_badge)})"
                            } else {
                                ""
                            },
                        hour = startHour,
                        minute = startMinute,
                        onClick = { pickingStartTime = true },
                        modifier = Modifier.weight(1f)
                    )
                    TimeSelectorCard(
                        label = stringResource(R.string.settings_shift_end_time) +
                            if (previewTemplate.spansPastMidnightIntoNextDay) {
                                " (${stringResource(R.string.shift_next_day_badge)})"
                            } else {
                                ""
                            },
                        hour = endHour,
                        minute = endMinute,
                        onClick = { pickingEndTime = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (previewTemplate.spansCrossMidnight) {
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
                        onValueChange = { input ->
                            if (input.all { it.isDigit() } && input.length <= 3) {
                                breakText = input
                            }
                        },
                        label = { Text(stringResource(R.string.shift_break_minutes)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = stringResource(R.string.settings_shift_color),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                ColorSwatchSelector(
                    selectedHex = colorHex,
                    onSelectHex = { colorHex = it },
                    onOpenCustomPicker = { showCustomColorPicker = true }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val finalCode = shortCode.trim().ifBlank {
                        name.trim().take(2).uppercase().ifBlank { "S" }
                    }.take(4)
                    onConfirm(
                        previewTemplate.copy(
                            name = name.trim(),
                            shortCode = finalCode,
                            startsOnPreviousDay = startsOnPreviousDay && previewTemplate.spansCrossMidnight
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

    if (pickingStartTime) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.settings_shift_start_time),
            initialHour = startHour,
            initialMinute = startMinute,
            onConfirm = { h, m ->
                startHour = h
                startMinute = m
                pickingStartTime = false
            },
            onDismiss = { pickingStartTime = false }
        )
    }

    if (pickingEndTime) {
        MaterialTimePickerDialog(
            title = stringResource(R.string.settings_shift_end_time),
            initialHour = endHour,
            initialMinute = endMinute,
            onConfirm = { h, m ->
                endHour = h
                endMinute = m
                pickingEndTime = false
            },
            onDismiss = { pickingEndTime = false }
        )
    }

    if (showCustomColorPicker) {
        CustomShiftColorPickerDialog(
            initialHex = colorHex,
            onColorSelected = {
                colorHex = it
                showCustomColorPicker = false
            },
            onDismiss = { showCustomColorPicker = false }
        )
    }
}

@Composable
fun TimeSelectorCard(
    label: String,
    hour: Int,
    minute: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = formatHhMm(hour, minute),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSwatchSelector(
    selectedHex: String,
    onSelectHex: (String) -> Unit,
    onOpenCustomPicker: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ShiftPresetColors.forEach { preset ->
                val color = parseHexColor(preset)
                val isSelected = preset.equals(selectedHex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            shape = CircleShape
                        )
                        .clickable { onSelectHex(preset) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = contrastingContentColor(color),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenCustomPicker,
            shape = RoundedCornerShape(50)
        ) {
            Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.settings_shift_custom_color))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialTimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(state = pickerState)
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(pickerState.hour, pickerState.minute) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun CustomShiftColorPickerDialog(
    initialHex: String,
    onColorSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedHex by remember { mutableStateOf(initialHex) }
    var selectedColor by remember { mutableStateOf(parseHexColor(initialHex)) }
    val controller = rememberColorPickerController()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_shift_color)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HsvColorPicker(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(8.dp),
                    controller = controller,
                    onColorChanged = { env: ColorEnvelope ->
                        if (env.fromUser) {
                            selectedColor = env.color
                            selectedHex = "#${env.hexCode.takeLast(6)}"
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                BrightnessSlider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .height(32.dp),
                    controller = controller
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(selectedColor)
                    )
                    Text(
                        text = selectedHex.uppercase(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onColorSelected(selectedHex) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun SelectGoogleSyncCalendarDialog(
    calendars: List<DeviceCalendarInfo>,
    selectedCalendarId: Long?,
    onSelectCalendar: (DeviceCalendarInfo) -> Unit,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    val writableGoogleCalendars = remember(calendars) {
        calendars.filter { it.isGoogleAccount && it.isWritable }
    }
    val fallbackWritableCalendars = remember(calendars) {
        calendars.filter { !it.isGoogleAccount && it.isWritable }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = stringResource(R.string.settings_select_sync_calendar),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (writableGoogleCalendars.isEmpty() && fallbackWritableCalendars.isEmpty()) {
                    Text(
                        text = stringResource(R.string.calendar_no_google_calendars),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (writableGoogleCalendars.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.calendar_google_calendars_header),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(writableGoogleCalendars, key = { it.id }) { cal ->
                                SyncTargetCalendarRow(
                                    calendar = cal,
                                    selected = cal.id == selectedCalendarId,
                                    onClick = { onSelectCalendar(cal) }
                                )
                            }
                        }
                        if (fallbackWritableCalendars.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = stringResource(R.string.calendar_other_calendars_header),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            items(fallbackWritableCalendars, key = { it.id }) { cal ->
                                SyncTargetCalendarRow(
                                    calendar = cal,
                                    selected = cal.id == selectedCalendarId,
                                    onClick = { onSelectCalendar(cal) }
                                )
                            }
                        }
                    }
                }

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
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun SyncTargetCalendarRow(
    calendar: DeviceCalendarInfo,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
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
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}
