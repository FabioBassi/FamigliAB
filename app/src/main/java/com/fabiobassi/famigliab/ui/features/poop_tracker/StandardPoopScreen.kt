package com.fabiobassi.famigliab.ui.features.poop_tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.data.PoopEntry
import com.fabiobassi.famigliab.ui.components.AdaptiveTwoPane
import com.fabiobassi.famigliab.ui.features.poop_tracker.charts.MonthPoopChartCard
import com.fabiobassi.famigliab.ui.features.poop_tracker.dialogs.AddPoopDialog
import com.fabiobassi.famigliab.ui.theme.FamigliABTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StandardPoopScreen(
    paddingValues: PaddingValues,
    onSwitchToStatistics: () -> Unit,
) {
    val viewModel: PoopTrackerViewModel = viewModel(factory = PoopTrackerViewModel.Factory)
    val filteredEntries by viewModel.filteredEntries.collectAsState()
    val displayedMonth by viewModel.displayedMonth.collectAsState()
    val personColors by viewModel.personColors.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    StandardPoopScreenContent(
        paddingValues = paddingValues,
        entries = filteredEntries,
        displayedMonth = displayedMonth,
        personColors = personColors,
        onPreviousMonth = { viewModel.updateDisplayedMonth(displayedMonth.minusMonths(1)) },
        onNextMonth = { viewModel.updateDisplayedMonth(displayedMonth.plusMonths(1)) },
        onSwitchToStatistics = onSwitchToStatistics,
        onAddClick = { showDialog = true },
        onDeleteEntry = { viewModel.deletePoopEntry(it) }
    )

    if (showDialog) {
        AddPoopDialog(
            onDismiss = { showDialog = false },
            onSave = { date, hour, quality, person ->
                viewModel.addPoopEntry(date, hour, quality, person)
                showDialog = false
            }
        )
    }
}

@Composable
fun StandardPoopScreenContent(
    paddingValues: PaddingValues,
    entries: List<PoopEntry>,
    displayedMonth: YearMonth,
    personColors: PersonColors?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSwitchToStatistics: () -> Unit,
    onAddClick: () -> Unit,
    onDeleteEntry: (PoopEntry) -> Unit
) {
    val fabColor = personColors?.fabColor ?: MaterialTheme.colorScheme.primary
    val sabColor = personColors?.sabColor ?: MaterialTheme.colorScheme.tertiary

    val fabEntries = remember(entries) { entries.filter { it.person == Person.FAB } }
    val sabEntries = remember(entries) { entries.filter { it.person == Person.SAB } }

    val now = remember { YearMonth.now() }
    val daysToConsider = remember(displayedMonth, now) {
        when {
            displayedMonth == now -> LocalDate.now().dayOfMonth
            displayedMonth.isBefore(now) -> displayedMonth.lengthOfMonth()
            else -> 0
        }
    }

    val monthTitle = remember(displayedMonth) {
        displayedMonth
            .format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Header: Month switcher + Stats pill in one bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous month"
                        )
                    }

                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        onClick = onSwitchToStatistics,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.poop_statistics_short),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next month"
                        )
                    }
                }
            }

            val fabGoodPct = if (fabEntries.isNotEmpty()) {
                (fabEntries.count { it.quality == "Good" } * 100) / fabEntries.size
            } else null
            val sabGoodPct = if (sabEntries.isNotEmpty()) {
                (sabEntries.count { it.quality == "Good" } * 100) / sabEntries.size
            } else null

            AdaptiveTwoPane(
                modifier = Modifier.weight(1f),
                leftWeight = 0.52f,
                rightWeight = 0.48f,
                paneSpacing = 16.dp,
                compactContent = {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PersonPoopKpiCard(
                                    modifier = Modifier.weight(1f),
                                    label = "Fab",
                                    count = fabEntries.size,
                                    average = if (daysToConsider > 0) fabEntries.size.toDouble() / daysToConsider else null,
                                    goodPct = fabGoodPct,
                                    accentColor = fabColor
                                )
                                PersonPoopKpiCard(
                                    modifier = Modifier.weight(1f),
                                    label = "Sab",
                                    count = sabEntries.size,
                                    average = if (daysToConsider > 0) sabEntries.size.toDouble() / daysToConsider else null,
                                    goodPct = sabGoodPct,
                                    accentColor = sabColor
                                )
                            }
                        }

                        item {
                            MonthPoopChartCard(
                                entries = entries,
                                month = displayedMonth,
                                personColors = personColors
                            )
                        }

                        item {
                            PoopEntriesHeader(count = entries.size)
                        }

                        if (entries.isEmpty()) {
                            item { PoopEmptyEntriesCard() }
                        } else {
                            items(entries) { entry ->
                                PoopEntryItem(entry = entry, onDelete = onDeleteEntry)
                            }
                        }
                    }
                },
                leftPane = {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 4.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PersonPoopKpiCard(
                                    modifier = Modifier.weight(1f),
                                    label = "Fab",
                                    count = fabEntries.size,
                                    average = if (daysToConsider > 0) fabEntries.size.toDouble() / daysToConsider else null,
                                    goodPct = fabGoodPct,
                                    accentColor = fabColor
                                )
                                PersonPoopKpiCard(
                                    modifier = Modifier.weight(1f),
                                    label = "Sab",
                                    count = sabEntries.size,
                                    average = if (daysToConsider > 0) sabEntries.size.toDouble() / daysToConsider else null,
                                    goodPct = sabGoodPct,
                                    accentColor = sabColor
                                )
                            }
                        }

                        item {
                            MonthPoopChartCard(
                                entries = entries,
                                month = displayedMonth,
                                personColors = personColors
                            )
                        }
                    }
                },
                rightPane = {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(end = 16.dp, top = 4.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            PoopEntriesHeader(count = entries.size)
                        }
                        if (entries.isEmpty()) {
                            item { PoopEmptyEntriesCard() }
                        } else {
                            items(entries) { entry ->
                                PoopEntryItem(entry = entry, onDelete = onDeleteEntry)
                            }
                        }
                    }
                }
            )
        }

        FloatingActionButton(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = onAddClick
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add poop")
        }
    }
}

@Composable
private fun PersonPoopKpiCard(
    modifier: Modifier = Modifier,
    label: String,
    count: Int,
    average: Double?,
    goodPct: Int?,
    accentColor: Color
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (average != null) {
                    Text(
                        text = String.format(Locale.getDefault(), "%.2f / d", average),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                if (goodPct != null) {
                    Text(
                        text = stringResource(R.string.poop_quality_good_pct, goodPct),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (goodPct != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((goodPct / 100f).coerceIn(0.02f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(accentColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun PoopEntriesHeader(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.month_entries),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (count > 0) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PoopEmptyEntriesCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Text(
            text = stringResource(R.string.no_entries_month),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp, horizontal = 16.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Preview(name = "Poop Phone", showBackground = true, heightDp = 820)
@Preview(name = "Poop Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 600)
@Composable
fun StandardPoopScreenPreview() {
    val sample = listOf(
        PoopEntry(date = "02/12/2026", hour = "08:30", quality = "Good", person = Person.FAB),
        PoopEntry(date = "02/12/2026", hour = "14:15", quality = "Good", person = Person.SAB),
        PoopEntry(date = "05/12/2026", hour = "09:10", quality = "Bad", person = Person.FAB),
        PoopEntry(date = "08/12/2026", hour = "07:45", quality = "Good", person = Person.FAB),
        PoopEntry(date = "08/12/2026", hour = "19:20", quality = "Good", person = Person.SAB),
        PoopEntry(date = "14/12/2026", hour = "10:05", quality = "Good", person = Person.FAB),
        PoopEntry(date = "18/12/2026", hour = "08:50", quality = "Good", person = Person.SAB)
    )
    FamigliABTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            StandardPoopScreenContent(
                paddingValues = PaddingValues(),
                entries = sample,
                displayedMonth = YearMonth.of(2026, 12),
                personColors = null,
                onPreviousMonth = {},
                onNextMonth = {},
                onSwitchToStatistics = {},
                onAddClick = {},
                onDeleteEntry = {}
            )
        }
    }
}
