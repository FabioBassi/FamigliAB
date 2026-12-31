package com.fabiobassi.famigliab.wear.ui.screens

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.DatePicker
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimePicker
import androidx.wear.compose.material3.TimePickerType
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme
import com.fabiobassi.famigliab.wear.ui.components.PersonSelectorGroup
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private enum class PoopStep {
    FORM,
    DATE_PICKER,
    TIME_PICKER,
}

/**
 * Fast Material 3 poop log screen: Person + Quality toggles at the top,
 * optional Time & Date overrides below, and a bottom Save EdgeButton.
 */
@Composable
fun AddPoopScreen(
    onSave: (date: String, hour: String, quality: String, person: String) -> Unit,
) {
    var step by remember { mutableStateOf(PoopStep.FORM) }
    var person by remember { mutableStateOf("FAB") }
    var quality by remember { mutableStateOf("Good") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var time by remember { mutableStateOf(LocalTime.now()) }

    val csvDateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val csvTimeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }

    when (step) {
        PoopStep.DATE_PICKER -> {
            DatePicker(
                initialDate = date,
                onDatePicked = { picked ->
                    date = picked
                    step = PoopStep.FORM
                },
            )
        }

        PoopStep.TIME_PICKER -> {
            TimePicker(
                initialTime = time,
                timePickerType = TimePickerType.HoursMinutes24H,
                onTimePicked = { picked ->
                    time = picked
                    step = PoopStep.FORM
                },
            )
        }

        PoopStep.FORM -> {
            val listState = rememberTransformingLazyColumnState()
            val transformationSpec = rememberTransformationSpec()

            ScreenScaffold(
                scrollState = listState,
                scrollIndicator = {
                    if (!LocalScrollCaptureInProgress.current) {
                        ScrollIndicator(state = listState)
                    }
                },
                edgeButton = {
                    EdgeButton(
                        onClick = {
                            onSave(
                                date.format(csvDateFormatter),
                                time.format(csvTimeFormatter),
                                quality,
                                person,
                            )
                        },
                        buttonSize = EdgeButtonSize.Medium,
                        modifier = Modifier.scrollable(
                            listState,
                            orientation = Orientation.Vertical,
                            reverseDirection = true,
                            overscrollEffect = rememberOverscrollEffect(),
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                            )
                            Text(
                                text = stringResource(R.string.save),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
            ) { contentPadding ->
                TransformingLazyColumn(
                    state = listState,
                    contentPadding = contentPadding,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "header", contentType = "header") {
                        ListHeader(
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(
                                    ListHeaderDefaults.minimumTopListContentPadding,
                                    ListHeaderDefaults.minimumBottomListContentPadding,
                                ),
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            Text(
                                text = stringResource(R.string.add_poop),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Person selector (Fab / Sab)
                    item(key = "person", contentType = "person_group") {
                        PersonSelectorGroup(
                            selectedPerson = person,
                            onSelect = { person = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        )
                    }

                    // Quality selector (Good / Bad)
                    item(key = "quality", contentType = "quality_group") {
                        val goodInteraction = remember { MutableInteractionSource() }
                        val badInteraction = remember { MutableInteractionSource() }

                        ButtonGroup(
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        ) {
                            val goodContent: @Composable () -> Unit = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SentimentSatisfied,
                                        contentDescription = null,
                                        modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = stringResource(R.string.poop_good),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            val badContent: @Composable () -> Unit = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SentimentDissatisfied,
                                        contentDescription = null,
                                        modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = stringResource(R.string.poop_bad),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (quality == "Good") {
                                Button(
                                    onClick = { quality = "Good" },
                                    interactionSource = goodInteraction,
                                    modifier = Modifier.animateWidth(goodInteraction),
                                ) { goodContent() }
                            } else {
                                FilledTonalButton(
                                    onClick = { quality = "Good" },
                                    interactionSource = goodInteraction,
                                    modifier = Modifier.animateWidth(goodInteraction),
                                ) { goodContent() }
                            }

                            if (quality == "Bad") {
                                Button(
                                    onClick = { quality = "Bad" },
                                    interactionSource = badInteraction,
                                    modifier = Modifier.animateWidth(badInteraction),
                                ) { badContent() }
                            } else {
                                FilledTonalButton(
                                    onClick = { quality = "Bad" },
                                    interactionSource = badInteraction,
                                    modifier = Modifier.animateWidth(badInteraction),
                                ) { badContent() }
                            }
                        }
                    }

                    // Time (defaults to now)
                    item(key = "time", contentType = "field_button") {
                        FilledTonalButton(
                            onClick = { step = PoopStep.TIME_PICKER },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize),
                                )
                            },
                            label = { Text(time.format(csvTimeFormatter), maxLines = 1) },
                            secondaryLabel = { Text(stringResource(R.string.time), maxLines = 1) },
                        )
                    }

                    // Date (defaults to today)
                    item(key = "date", contentType = "field_button") {
                        FilledTonalButton(
                            onClick = { step = PoopStep.DATE_PICKER },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize),
                                )
                            },
                            label = {
                                Text(
                                    text = if (date == LocalDate.now()) {
                                        stringResource(R.string.today)
                                    } else {
                                        date.format(csvDateFormatter)
                                    },
                                    maxLines = 1,
                                )
                            },
                            secondaryLabel = { Text(stringResource(R.string.date), maxLines = 1) },
                        )
                    }
                }
            }
        }
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun AddPoopScreenPreview() {
    FamigliABWearTheme(useDynamicColor = false) {
        AppScaffold {
            AddPoopScreen(onSave = { _, _, _, _ -> })
        }
    }
}
