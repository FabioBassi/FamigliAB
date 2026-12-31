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
import com.fabiobassi.famigliab.ui.components.M3ChartCalloutBanner
import com.fabiobassi.famigliab.ui.components.M3ChartLegendRow
import com.fabiobassi.famigliab.ui.components.M3LineChart
import com.fabiobassi.famigliab.ui.components.M3LineSeries
import com.fabiobassi.famigliab.ui.features.poop_tracker.PersonColors
import com.fabiobassi.famigliab.ui.features.poop_tracker.TimeDistribution
import java.util.Locale

@Composable
fun TimeDistributionLineChartCard(
    timeDistribution: TimeDistribution,
    personColors: PersonColors? = null
) {
    val fabColor = personColors?.fabColor ?: MaterialTheme.colorScheme.primary
    val sabColor = personColors?.sabColor ?: MaterialTheme.colorScheme.tertiary
    var selectedHour by rememberSaveable { mutableStateOf<Int?>(null) }

    val fabValues = remember(timeDistribution) {
        (0..23).map { (timeDistribution.fabDistribution[it] ?: 0).toDouble() }
    }
    val sabValues = remember(timeDistribution) {
        (0..23).map { (timeDistribution.sabDistribution[it] ?: 0).toDouble() }
    }
    val xLabels = remember { (0..23).map { String.format(Locale.getDefault(), "%02d", it) } }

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
                    text = stringResource(R.string.poop_time_distribution_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.poop_tap_hour_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            M3ChartLegendRow(
                items = listOf(fabColor to "Fab", sabColor to "Sab")
            )

            selectedHour?.let { hour ->
                val f = fabValues[hour].toInt()
                val s = sabValues[hour].toInt()
                M3ChartCalloutBanner(
                    title = String.format(Locale.getDefault(), "%02d:00 – %02d:59", hour, hour),
                    detail = "Fab: $f  ·  Sab: $s"
                )
            }

            M3LineChart(
                series = listOf(
                    M3LineSeries("Fab", fabValues, fabColor, strokeWidthDp = 2.5f, fillArea = true, showDots = false),
                    M3LineSeries("Sab", sabValues, sabColor, strokeWidthDp = 2.5f, fillArea = true, showDots = false)
                ),
                xLabels = xLabels,
                chartHeight = 175.dp,
                yAxisWidth = 30.dp,
                yLabelFormatter = { it.toInt().toString() },
                xLabelStep = 4,
                selectedIndex = selectedHour,
                onSelectIndex = { hour ->
                    selectedHour = if (selectedHour == hour) null else hour
                }
            )
        }
    }
}
