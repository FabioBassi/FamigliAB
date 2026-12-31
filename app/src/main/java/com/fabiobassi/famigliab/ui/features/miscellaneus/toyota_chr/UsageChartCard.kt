package com.fabiobassi.famigliab.ui.features.miscellaneus.toyota_chr

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.ChrUsage
import com.fabiobassi.famigliab.ui.components.M3ChartCalloutBanner
import com.fabiobassi.famigliab.ui.components.M3ChartLegendRow
import com.fabiobassi.famigliab.ui.components.M3LineChart
import com.fabiobassi.famigliab.ui.components.M3LineSeries
import com.fabiobassi.famigliab.ui.components.appPositiveColor
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UsageChartCard(entries: List<ChrUsage>) {
    var showAllWeeks by rememberSaveable { mutableStateOf(false) }
    var selectedIdx by rememberSaveable(showAllWeeks) { mutableStateOf<Int?>(null) }

    val displayedEntries = remember(entries, showAllWeeks) {
        if (showAllWeeks || entries.size <= 10) {
            entries
        } else {
            val pivotIdx = entries.indexOfLast { it.actualKm != null }.let { if (it == -1) 0 else it }
            val start = (pivotIdx - 4).coerceAtLeast(0)
            val end = (pivotIdx + 5).coerceAtMost(entries.lastIndex)
            entries.subList(start, end + 1)
        }
    }

    val expectedColor = MaterialTheme.colorScheme.outline
    val actualColor = MaterialTheme.colorScheme.primary
    val positiveColor = appPositiveColor()

    val xLabels = remember(displayedEntries) { displayedEntries.map { "W${it.week}" } }
    val expectedSeries = remember(displayedEntries) { displayedEntries.map { it.expectedKm.toDouble() } }
    val actualSeries = remember(displayedEntries) { displayedEntries.map { it.actualKm?.toDouble() } }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !showAllWeeks,
                    onClick = { showAllWeeks = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {}
                ) {
                    Text(
                        text = stringResource(R.string.chr_window_recent),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SegmentedButton(
                    selected = showAllWeeks,
                    onClick = { showAllWeeks = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {}
                ) {
                    Text(
                        text = stringResource(R.string.chr_window_all),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            M3ChartLegendRow(
                items = listOf(
                    actualColor to stringResource(R.string.chr_actual),
                    expectedColor to stringResource(R.string.chr_expected)
                )
            )

            selectedIdx?.let { idx ->
                displayedEntries.getOrNull(idx)?.let { item ->
                    val diff = item.actualKm?.minus(item.expectedKm)
                    val detailText = if (item.actualKm != null && diff != null) {
                        val sign = if (diff > 0) "+" else ""
                        "${item.actualKm} km (${sign}${diff} vs ${item.expectedKm})"
                    } else {
                        "${stringResource(R.string.chr_expected)}: ${item.expectedKm} km"
                    }
                    val detailColor = when {
                        diff == null -> MaterialTheme.colorScheme.onSurface
                        diff > 0 -> MaterialTheme.colorScheme.error
                        else -> positiveColor
                    }
                    M3ChartCalloutBanner(
                        title = "W${item.week} · ${item.date}",
                        detail = detailText,
                        detailColor = detailColor
                    )
                }
            }

            if (displayedEntries.isNotEmpty()) {
                val labelStep = when {
                    displayedEntries.size > 30 -> 6
                    displayedEntries.size > 16 -> 3
                    displayedEntries.size > 10 -> 2
                    else -> 1
                }
                M3LineChart(
                    series = listOf(
                        M3LineSeries(
                            label = stringResource(R.string.chr_expected),
                            values = expectedSeries,
                            color = expectedColor,
                            strokeWidthDp = 2f,
                            dashed = true,
                            fillArea = false,
                            showDots = false
                        ),
                        M3LineSeries(
                            label = stringResource(R.string.chr_actual),
                            values = actualSeries,
                            color = actualColor,
                            strokeWidthDp = 2.8f,
                            dashed = false,
                            fillArea = true,
                            showDots = displayedEntries.size <= 20
                        )
                    ),
                    xLabels = xLabels,
                    chartHeight = 185.dp,
                    yAxisWidth = 44.dp,
                    yLabelFormatter = { v ->
                        if (v >= 1000.0) {
                            String.format(Locale.getDefault(), "%.1fk", v / 1000.0)
                        } else {
                            v.toInt().toString()
                        }
                    },
                    xLabelStep = labelStep,
                    forceZeroMin = false,
                    selectedIndex = selectedIdx,
                    onSelectIndex = { idx ->
                        selectedIdx = if (selectedIdx == idx) null else idx
                    }
                )
            }
        }
    }
}
