package com.fabiobassi.famigliab.wear.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Euro
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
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
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme
import com.fabiobassi.famigliab.wear.ui.AllExpenseCategories
import com.fabiobassi.famigliab.wear.ui.categoryColor
import com.fabiobassi.famigliab.wear.ui.categoryDisplayName
import com.fabiobassi.famigliab.wear.ui.components.PersonSelectorGroup
import com.fabiobassi.famigliab.wear.ui.components.WearNumericKeypadScreen
import com.fabiobassi.famigliab.wear.ui.components.rememberRemoteTextInput
import com.fabiobassi.famigliab.wear.ui.formatEuroInput
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class ExpenseStep {
    FORM,
    AMOUNT_KEYPAD,
    CATEGORY_PICKER,
    DATE_PICKER,
}

@Composable
fun AddExpenseScreen(
    onSave: (amount: Double, description: String, category: String, paidBy: String, dateMillis: Long) -> Unit,
) {
    var step by remember { mutableStateOf(ExpenseStep.FORM) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CIBO") }
    var paidBy by remember { mutableStateOf("FAB") }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val descriptionSuggestions = stringArrayResource(R.array.expense_suggestions)
    val descriptionPrompt = stringResource(R.string.description)
    val amountPrompt = stringResource(R.string.enter_amount)

    val descriptionInput = rememberRemoteTextInput { typed ->
        description = typed
    }
    val amountKeyboardInput = rememberRemoteTextInput { typed ->
        val parsed = typed.replace(",", ".").filter { it.isDigit() || it == '.' }
        if ((parsed.toDoubleOrNull() ?: 0.0) > 0.0) {
            amountText = parsed
        }
    }

    when (step) {
        ExpenseStep.AMOUNT_KEYPAD -> {
            WearNumericKeypadScreen(
                title = amountPrompt,
                initialValue = amountText,
                suffix = "€",
                allowDecimal = true,
                onConfirm = { value ->
                    amountText = value
                    step = ExpenseStep.FORM
                },
            )
        }

        ExpenseStep.CATEGORY_PICKER -> {
            CategoryPickerScreen(
                selectedCategory = category,
                onSelect = { chosen ->
                    category = chosen
                    step = ExpenseStep.FORM
                },
            )
        }

        ExpenseStep.DATE_PICKER -> {
            DatePicker(
                initialDate = selectedDate,
                onDatePicked = { picked ->
                    selectedDate = picked
                    step = ExpenseStep.FORM
                },
            )
        }

        ExpenseStep.FORM -> {
            val listState = rememberTransformingLazyColumnState()
            val transformationSpec = rememberTransformationSpec()
            val amountValue = amountText.toDoubleOrNull() ?: 0.0
            val canSave = amountValue > 0.0
            val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
            val fallbackCategoryLabel = categoryDisplayName(category)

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
                            if (canSave) {
                                val dateMillis = selectedDate
                                    .atTime(12, 0)
                                    .atZone(ZoneId.systemDefault())
                                    .toInstant()
                                    .toEpochMilli()
                                onSave(
                                    amountValue,
                                    description.ifBlank { fallbackCategoryLabel },
                                    category,
                                    paidBy,
                                    dateMillis,
                                )
                            }
                        },
                        enabled = canSave,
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
                            Text(text = stringResource(R.string.save))
                        }
                    }
                },
            ) { contentPadding ->
                TransformingLazyColumn(
                    state = listState,
                    contentPadding = contentPadding,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item {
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
                                text = stringResource(R.string.add_expense),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // 1. Amount (keypad)
                    item {
                        Button(
                            onClick = { step = ExpenseStep.AMOUNT_KEYPAD },
                            onLongClick = {
                                amountKeyboardInput.launch(
                                    label = amountPrompt,
                                    allowEmojis = false,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Euro,
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize),
                                )
                            },
                            label = {
                                Text(
                                    text = if (amountValue > 0.0) {
                                        formatEuroInput(amountValue)
                                    } else {
                                        stringResource(R.string.enter_amount)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            secondaryLabel = {
                                Text(
                                    text = stringResource(R.string.amount),
                                    maxLines = 1,
                                )
                            },
                        )
                    }

                    // 2. Description (native Wear OS on-display keyboard / voice + quick suggestions)
                    item {
                        FilledTonalButton(
                            onClick = {
                                descriptionInput.launch(
                                    label = descriptionPrompt,
                                    suggestions = descriptionSuggestions.map { it as CharSequence }.toTypedArray(),
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Keyboard,
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize),
                                )
                            },
                            label = {
                                Text(
                                    text = description.ifBlank { stringResource(R.string.tap_to_type) },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            secondaryLabel = {
                                Text(
                                    text = stringResource(R.string.description),
                                    maxLines = 1,
                                )
                            },
                        )
                    }

                    // 3. Category picker
                    item {
                        FilledTonalButton(
                            onClick = { step = ExpenseStep.CATEGORY_PICKER },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            icon = {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor(category)),
                                )
                            },
                            label = {
                                Text(
                                    text = categoryDisplayName(category),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            secondaryLabel = {
                                Text(
                                    text = stringResource(R.string.category),
                                    maxLines = 1,
                                )
                            },
                        )
                    }

                    // 4. Paid by (Fab / Sab expressive ButtonGroup)
                    item {
                        PersonSelectorGroup(
                            selectedPerson = paidBy,
                            onSelect = { paidBy = it },
                            modifier = Modifier
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        )
                    }

                    // 5. Date picker
                    item {
                        FilledTonalButton(
                            onClick = { step = ExpenseStep.DATE_PICKER },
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
                                    text = if (selectedDate == LocalDate.now()) {
                                        stringResource(R.string.today)
                                    } else {
                                        selectedDate.format(dateFormatter)
                                    },
                                    maxLines = 1,
                                )
                            },
                            secondaryLabel = {
                                Text(
                                    text = stringResource(R.string.date),
                                    maxLines = 1,
                                )
                            },
                        )
                    }

                    // Optional direct keyboard entry for amount
                    item {
                        FilledTonalButton(
                            onClick = {
                                amountKeyboardInput.launch(
                                    label = amountPrompt,
                                    allowEmojis = false,
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(ButtonDefaults.IconSize),
                                )
                            },
                            label = {
                                Text(
                                    text = "${stringResource(R.string.amount)} (${stringResource(R.string.keyboard_input)})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryPickerScreen(
    selectedCategory: String,
    onSelect: (String) -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = {
            if (!LocalScrollCaptureInProgress.current) {
                ScrollIndicator(state = listState)
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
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
                    Text(stringResource(R.string.category))
                }
            }

            items(AllExpenseCategories, key = { it }) { cat ->
                val isSelected = cat == selectedCategory
                val dot: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(categoryColor(cat)),
                    )
                }
                if (isSelected) {
                    Button(
                        onClick = { onSelect(cat) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        icon = { dot() },
                    ) {
                        Text(
                            text = categoryDisplayName(cat),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    FilledTonalButton(
                        onClick = { onSelect(cat) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        icon = { dot() },
                    ) {
                        Text(
                            text = categoryDisplayName(cat),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun AddExpenseScreenPreview() {
    FamigliABWearTheme(useDynamicColor = false) {
        AppScaffold {
            AddExpenseScreen(onSave = { _, _, _, _, _ -> })
        }
    }
}
