package com.fabiobassi.famigliab.ui.features.miscellaneus.toyota_chr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.ChrUsage
import com.fabiobassi.famigliab.ui.components.AdaptiveTwoPane
import com.fabiobassi.famigliab.ui.components.appPositiveColor
import com.fabiobassi.famigliab.ui.theme.FamigliABTheme

@Composable
fun ChrUsageScreen(
    paddingValues: PaddingValues,
    onBackToSelection: () -> Unit,
    viewModel: ChrUsageViewModel = viewModel(factory = ChrUsageViewModel.Factory)
) {
    val entries by viewModel.entries.collectAsState()
    var selectedEntry by remember { mutableStateOf<ChrUsage?>(null) }

    ChrUsageScreenContent(
        paddingValues = paddingValues,
        entries = entries,
        onBackToSelection = onBackToSelection,
        onEntryClick = { selectedEntry = it }
    )

    selectedEntry?.let { entry ->
        EditKmDialog(
            entry = entry,
            onDismiss = { selectedEntry = null },
            onConfirm = { updatedEntry ->
                viewModel.updateEntry(updatedEntry)
                selectedEntry = null
            }
        )
    }
}

@Composable
fun ChrUsageScreenContent(
    paddingValues: PaddingValues,
    entries: List<ChrUsage>,
    onBackToSelection: () -> Unit,
    onEntryClick: (ChrUsage) -> Unit
) {
    val latestActual = remember(entries) { entries.lastOrNull { it.actualKm != null } }
    val firstActual = remember(entries) { entries.firstOrNull { it.actualKm != null } }
    val diff = remember(latestActual) {
        latestActual?.actualKm?.minus(latestActual.expectedKm)
    }
    val weeklyPace = remember(firstActual, latestActual) {
        if (firstActual?.actualKm != null && latestActual?.actualKm != null && latestActual.week > firstActual.week) {
            (latestActual.actualKm - firstActual.actualKm) / (latestActual.week - firstActual.week)
        } else {
            null
        }
    }
    val positiveColor = appPositiveColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        // Compact Unified Back + Title Bar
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBackToSelection,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.go_back)
                    )
                }
                Text(
                    text = stringResource(R.string.mileage),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AdaptiveTwoPane(
            modifier = Modifier.weight(1f),
            leftWeight = 0.48f,
            rightWeight = 0.52f,
            paneSpacing = 16.dp,
            compactContent = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (latestActual != null) {
                        item {
                            ChrKpiSummaryStrip(
                                latestKm = latestActual.actualKm ?: 0,
                                diff = diff ?: 0,
                                weeklyPace = weeklyPace,
                                positiveColor = positiveColor
                            )
                        }
                    }

                    if (entries.isNotEmpty()) {
                        item { UsageChartCard(entries = entries) }
                    }

                    item {
                        UsageTable(
                            entries = entries,
                            onEntryClick = onEntryClick
                        )
                    }
                }
            },
            leftPane = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (latestActual != null) {
                        item {
                            ChrKpiSummaryStrip(
                                latestKm = latestActual.actualKm ?: 0,
                                diff = diff ?: 0,
                                weeklyPace = weeklyPace,
                                positiveColor = positiveColor
                            )
                        }
                    }

                    if (entries.isNotEmpty()) {
                        item { UsageChartCard(entries = entries) }
                    }
                }
            },
            rightPane = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        UsageTable(
                            entries = entries,
                            onEntryClick = onEntryClick
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun ChrKpiSummaryStrip(
    latestKm: Int,
    diff: Int,
    weeklyPace: Int?,
    positiveColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.chr_latest_odometer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$latestKm km",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.chr_schedule_status),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (diff > 0) "+$diff km" else "$diff km",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (diff > 0) MaterialTheme.colorScheme.error else positiveColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = stringResource(R.string.chr_weekly_pace),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = weeklyPace?.let { "$it km" } ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(name = "C-HR Phone", showBackground = true, heightDp = 820)
@Preview(name = "C-HR Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 600)
@Composable
fun ChrUsageScreenPreview() {
    val sample = (1..12).map { w ->
        ChrUsage(
            week = w,
            date = "%02d/0%d/26".format(w * 2, ((w - 1) / 4) + 1),
            expectedKm = 10000 + w * 280,
            actualKm = if (w <= 8) 10000 + w * 255 + (w % 3) * 40 else null
        )
    }
    FamigliABTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ChrUsageScreenContent(
                paddingValues = PaddingValues(),
                entries = sample,
                onBackToSelection = {},
                onEntryClick = {}
            )
        }
    }
}
