package com.fabiobassi.famigliab.ui.features.poop_tracker.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.data.PoopEntry
import com.fabiobassi.famigliab.ui.components.M3BarSeries
import com.fabiobassi.famigliab.ui.components.M3ChartCalloutBanner
import com.fabiobassi.famigliab.ui.components.M3ChartLegendRow
import com.fabiobassi.famigliab.ui.components.M3GroupedBarChart
import com.fabiobassi.famigliab.ui.features.poop_tracker.PersonColors
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MonthPoopChartCard(
    entries: List<PoopEntry>,
    month: YearMonth,
    personColors: PersonColors? = null
) {
    val fabColor = personColors?.fabColor ?: MaterialTheme.colorScheme.primary
    val sabColor = personColors?.sabColor ?: MaterialTheme.colorScheme.tertiary

    val daysInMonth = month.lengthOfMonth()
    var selectedDayIndex by rememberSaveable(month.toString()) { mutableStateOf<Int?>(null) }

    val (fabCounts, sabCounts) = remember(entries, month) {
        val fab = DoubleArray(daysInMonth)
        val sab = DoubleArray(daysInMonth)
        val formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)

        entries.forEach { entry ->
            runCatching {
                val d = LocalDate.parse(entry.date, formatter)
                val idx = d.dayOfMonth - 1
                if (idx in 0 until daysInMonth) {
                    if (entry.person == Person.FAB) fab[idx] += 1.0 else sab[idx] += 1.0
                }
            }
        }
        fab.toList() to sab.toList()
    }

    val xLabels = remember(daysInMonth) { (1..daysInMonth).map { it.toString() } }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.poop_daily_trend),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.poop_tap_day_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            M3ChartLegendRow(
                items = listOf(fabColor to "Fab", sabColor to "Sab")
            )

            selectedDayIndex?.let { idx ->
                val f = fabCounts.getOrElse(idx) { 0.0 }.toInt()
                val s = sabCounts.getOrElse(idx) { 0.0 }.toInt()
                M3ChartCalloutBanner(
                    title = "${idx + 1} ${month.month.name.take(3).lowercase().replaceFirstChar { it.titlecase() }}",
                    detail = "Fab: $f  ·  Sab: $s"
                )
            }

            M3GroupedBarChart(
                series = listOf(
                    M3BarSeries("Fab", fabCounts, fabColor),
                    M3BarSeries("Sab", sabCounts, sabColor)
                ),
                xLabels = xLabels,
                chartHeight = 155.dp,
                yAxisWidth = 28.dp,
                yLabelFormatter = { it.toInt().toString() },
                xLabelStep = 5,
                minYMax = 2.0,
                selectedIndex = selectedDayIndex,
                onSelectIndex = { idx ->
                    selectedDayIndex = if (selectedDayIndex == idx) null else idx
                }
            )
        }
    }
}
