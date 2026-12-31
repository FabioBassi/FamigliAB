package com.fabiobassi.famigliab.ui.features.poop_tracker.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.ui.components.M3BarSeries
import com.fabiobassi.famigliab.ui.components.M3ChartCalloutBanner
import com.fabiobassi.famigliab.ui.components.M3ChartLegendRow
import com.fabiobassi.famigliab.ui.components.M3GroupedBarChart
import com.fabiobassi.famigliab.ui.features.poop_tracker.MonthlyStats
import com.fabiobassi.famigliab.ui.features.poop_tracker.PersonColors
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MonthAveragePoopGraphCard(
    recapData: List<Pair<Month, MonthlyStats>>,
    personColors: PersonColors? = null
) {
    val fabColor = personColors?.fabColor ?: MaterialTheme.colorScheme.primary
    val sabColor = personColors?.sabColor ?: MaterialTheme.colorScheme.tertiary
    var selectedIdx by rememberSaveable { mutableStateOf<Int?>(null) }

    val orderedData = remember(recapData) {
        val map = recapData.toMap()
        Month.entries.map { m -> m to (map[m] ?: MonthlyStats()) }
    }
    val xLabels = remember {
        Month.entries.map {
            it.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                .replaceFirstChar { c -> c.titlecase(Locale.getDefault()) }
        }
    }
    val monthFullNames = remember {
        Month.entries.map {
            it.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                .replaceFirstChar { c -> c.titlecase(Locale.getDefault()) }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.monthly_average),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.poop_tap_month_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            M3ChartLegendRow(
                items = listOf(fabColor to "Fab", sabColor to "Sab")
            )

            selectedIdx?.let { idx ->
                val stats = orderedData[idx].second
                M3ChartCalloutBanner(
                    title = monthFullNames[idx],
                    detail = String.format(
                        Locale.getDefault(),
                        "Fab: %.2f/d (%d)  ·  Sab: %.2f/d (%d)",
                        stats.fabAvg,
                        stats.fabCount,
                        stats.sabAvg,
                        stats.sabCount
                    )
                )
            }

            M3GroupedBarChart(
                series = listOf(
                    M3BarSeries("Fab", orderedData.map { it.second.fabAvg }, fabColor),
                    M3BarSeries("Sab", orderedData.map { it.second.sabAvg }, sabColor)
                ),
                xLabels = xLabels,
                chartHeight = 175.dp,
                yAxisWidth = 34.dp,
                yLabelFormatter = { String.format(Locale.getDefault(), "%.1f", it) },
                selectedIndex = selectedIdx,
                onSelectIndex = { idx ->
                    selectedIdx = if (selectedIdx == idx) null else idx
                }
            )
        }
    }
}
