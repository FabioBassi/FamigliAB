package com.fabiobassi.famigliab.ui.features.poop_tracker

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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.ui.components.AdaptiveTwoColumnBlock
import com.fabiobassi.famigliab.ui.features.poop_tracker.charts.MonthAveragePoopGraphCard
import com.fabiobassi.famigliab.ui.features.poop_tracker.charts.MonthRecapTable
import com.fabiobassi.famigliab.ui.features.poop_tracker.charts.TimeDistributionLineChartCard
import com.fabiobassi.famigliab.ui.theme.FamigliABTheme
import java.time.Month
import java.util.Locale

@Composable
fun StatisticsPoopScreen(
    paddingValues: PaddingValues,
    onSwitchToStandard: () -> Unit,
    viewModel: PoopTrackerViewModel = viewModel(factory = PoopTrackerViewModel.Factory),
) {
    val recapData by viewModel.recapData.collectAsState()
    val timeDistribution by viewModel.timeDistribution.collectAsState()
    val selectedYear by viewModel.selectedYear.collectAsState()
    val personColors by viewModel.personColors.collectAsState()

    StatisticsPoopScreenContent(
        paddingValues = paddingValues,
        recapData = recapData,
        timeDistribution = timeDistribution,
        selectedYear = selectedYear,
        personColors = personColors,
        onSwitchToStandard = onSwitchToStandard,
        onPreviousYear = { viewModel.updateSelectedYear(selectedYear - 1) },
        onNextYear = { viewModel.updateSelectedYear(selectedYear + 1) }
    )
}

@Composable
fun StatisticsPoopScreenContent(
    paddingValues: PaddingValues,
    recapData: List<Pair<Month, MonthlyStats>>,
    timeDistribution: TimeDistribution,
    selectedYear: Int,
    personColors: PersonColors?,
    onSwitchToStandard: () -> Unit,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit
) {
    val fabColor = personColors?.fabColor ?: MaterialTheme.colorScheme.primary
    val sabColor = personColors?.sabColor ?: MaterialTheme.colorScheme.tertiary

    val totalFab = remember(recapData) { recapData.sumOf { it.second.fabCount } }
    val totalSab = remember(recapData) { recapData.sumOf { it.second.sabCount } }
    val peakHour = remember(timeDistribution) {
        val combined = (0..23).associateWith { h ->
            (timeDistribution.fabDistribution[h] ?: 0) + (timeDistribution.sabDistribution[h] ?: 0)
        }
        val best = combined.maxByOrNull { it.value }
        if (best != null && best.value > 0) best.key else null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        // Unified Back + Year Switcher Header Bar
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSwitchToStandard,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.go_back)
                    )
                }

                IconButton(
                    onClick = onPreviousYear,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous year"
                    )
                }

                Text(
                    text = selectedYear.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onNextYear,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next year"
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Annual KPI Summary Strip
            item {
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
                                text = "Fab",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = totalFab.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = fabColor
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sab",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = totalSab.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = sabColor
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = stringResource(R.string.poop_peak_hour),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = peakHour?.let { String.format(Locale.getDefault(), "%02d:00", it) } ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item {
                AdaptiveTwoColumnBlock(
                    horizontalSpacing = 16.dp,
                    verticalSpacing = 14.dp,
                    leftWeight = 0.54f,
                    rightWeight = 0.46f,
                    leftContent = {
                        MonthAveragePoopGraphCard(
                            recapData = recapData,
                            personColors = personColors
                        )
                        TimeDistributionLineChartCard(
                            timeDistribution = timeDistribution,
                            personColors = personColors
                        )
                    },
                    rightContent = {
                        MonthRecapTable(
                            recapData = recapData,
                            personColors = personColors
                        )
                    }
                )
            }
        }
    }
}

@Preview(name = "Poop Stats Phone", showBackground = true, heightDp = 880)
@Preview(name = "Poop Stats Foldable 4:3", showBackground = true, widthDp = 800, heightDp = 600)
@Composable
fun StatisticsPoopScreenPreview() {
    val sampleRecap = Month.entries.mapIndexed { idx, month ->
        month to MonthlyStats(
            fabCount = 24 + (idx % 5) * 3,
            fabAvg = 0.85 + (idx % 4) * 0.15,
            sabCount = 18 + (idx % 3) * 4,
            sabAvg = 0.65 + (idx % 3) * 0.18
        )
    }
    val sampleDist = TimeDistribution(
        fabDistribution = mapOf(7 to 12, 8 to 35, 9 to 28, 13 to 14, 19 to 18, 21 to 10),
        sabDistribution = mapOf(8 to 18, 9 to 24, 14 to 20, 18 to 15, 22 to 9)
    )
    FamigliABTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            StatisticsPoopScreenContent(
                paddingValues = PaddingValues(),
                recapData = sampleRecap,
                timeDistribution = sampleDist,
                selectedYear = 2026,
                personColors = null,
                onSwitchToStandard = {},
                onPreviousYear = {},
                onNextYear = {}
            )
        }
    }
}
