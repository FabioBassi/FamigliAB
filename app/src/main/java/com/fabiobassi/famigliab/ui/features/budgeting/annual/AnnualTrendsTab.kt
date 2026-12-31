package com.fabiobassi.famigliab.ui.features.budgeting.annual

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.ui.components.AdaptiveTwoColumnBlock
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun AnnualTrendsTab(
    report: AnnualBudgetReport,
    fabColor: Color,
    sabColor: Color
) {
    val months = rememberMonthShortNames()
    var chartMode by rememberSaveable { mutableStateOf(AnnualChartMode.CASHFLOW) }

    AdaptiveTwoColumnBlock(
        horizontalSpacing = 16.dp,
        verticalSpacing = 16.dp,
        leftWeight = 0.56f,
        rightWeight = 0.44f,
        leftContent = {
            InteractiveAnnualChartCard(
                report = report,
                months = months,
                chartMode = chartMode,
                onChartModeChange = { chartMode = it },
                fabColor = fabColor,
                sabColor = sabColor
            )

            SpendingConsistencyCard(report = report)
        },
        rightContent = {
            QuarterlyBreakdownCard(report = report)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InteractiveAnnualChartCard(
    report: AnnualBudgetReport,
    months: List<String>,
    chartMode: AnnualChartMode,
    onChartModeChange: (AnnualChartMode) -> Unit,
    fabColor: Color,
    sabColor: Color
) {
    val incomeColor = positiveSemanticColor()
    val expenseColor = MaterialTheme.colorScheme.error
    val totalNetColor = MaterialTheme.colorScheme.primary
    val cumulativeColor = MaterialTheme.colorScheme.tertiary

    var selectedMonthIndex by rememberSaveable(report.year, report.filter, chartMode) {
        mutableStateOf<Int?>(null)
    }

    val modeOptions = listOf(
        AnnualChartMode.CASHFLOW to stringResource(R.string.annual_chart_cashflow),
        AnnualChartMode.NET to stringResource(R.string.annual_chart_net),
        AnnualChartMode.CUMULATIVE to stringResource(R.string.annual_chart_cumulative)
    )

    val chartTitle = when (chartMode) {
        AnnualChartMode.CASHFLOW -> stringResource(R.string.annual_chart_title_cashflow)
        AnnualChartMode.NET -> stringResource(R.string.annual_chart_title_net)
        AnnualChartMode.CUMULATIVE -> stringResource(R.string.annual_chart_title_cumulative)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = chartTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                modeOptions.forEachIndexed { index, (mode, label) ->
                    SegmentedButton(
                        selected = chartMode == mode,
                        onClick = { onChartModeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = modeOptions.size
                        ),
                        icon = {}
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (chartMode) {
                    AnnualChartMode.CASHFLOW -> {
                        ChartLegendDot(color = incomeColor, label = stringResource(R.string.income))
                        ChartLegendDot(color = expenseColor, label = stringResource(R.string.expenses))
                    }
                    AnnualChartMode.NET -> {
                        if (report.filter == AnnualPersonFilter.ALL) {
                            ChartLegendDot(color = totalNetColor, label = stringResource(R.string.total))
                            ChartLegendDot(color = fabColor, label = "Fab")
                            ChartLegendDot(color = sabColor, label = "Sab")
                        } else {
                            val color = if (report.filter == AnnualPersonFilter.FAB) fabColor else sabColor
                            val label = if (report.filter == AnnualPersonFilter.FAB) "Fab" else "Sab"
                            ChartLegendDot(color = color, label = label)
                        }
                    }
                    AnnualChartMode.CUMULATIVE -> {
                        ChartLegendDot(color = cumulativeColor, label = stringResource(R.string.annual_chart_cumulative))
                    }
                }
            }

            // Selected month callout pill when tapped
            selectedMonthIndex?.let { idx ->
                report.monthlyBreakdowns.getOrNull(idx)?.let { m ->
                    SelectedMonthCallout(
                        monthLabel = months.getOrElse(idx) { "" },
                        monthData = m,
                        chartMode = chartMode,
                        positiveColor = incomeColor
                    )
                }
            }

            // Interactive Material 3 Chart Canvas
            when (chartMode) {
                AnnualChartMode.CASHFLOW -> {
                    CashflowGroupedBarChart(
                        monthlyBreakdowns = report.monthlyBreakdowns,
                        months = months,
                        incomeColor = incomeColor,
                        expenseColor = expenseColor,
                        selectedMonthIndex = selectedMonthIndex,
                        onSelectMonth = { idx ->
                            selectedMonthIndex = if (selectedMonthIndex == idx) null else idx
                        }
                    )
                }
                AnnualChartMode.NET -> {
                    val isAll = report.filter == AnnualPersonFilter.ALL
                    val series = remember(report, totalNetColor, fabColor, sabColor) {
                        if (isAll) {
                            listOf(
                                LineChartSeries(report.monthlyBreakdowns.map { it.net }, totalNetColor, strokeDp = 3f),
                                LineChartSeries(report.monthlyBreakdowns.map { it.fabNet }, fabColor, strokeDp = 2f),
                                LineChartSeries(report.monthlyBreakdowns.map { it.sabNet }, sabColor, strokeDp = 2f)
                            )
                        } else {
                            val c = if (report.filter == AnnualPersonFilter.FAB) fabColor else sabColor
                            listOf(
                                LineChartSeries(report.monthlyBreakdowns.map { it.net }, c, strokeDp = 3f)
                            )
                        }
                    }
                    MultiSeriesLineChart(
                        series = series,
                        months = months,
                        selectedMonthIndex = selectedMonthIndex,
                        onSelectMonth = { idx ->
                            selectedMonthIndex = if (selectedMonthIndex == idx) null else idx
                        },
                        fillArea = false
                    )
                }
                AnnualChartMode.CUMULATIVE -> {
                    val series = remember(report, cumulativeColor) {
                        listOf(
                            LineChartSeries(
                                values = report.monthlyBreakdowns.map { it.cumulativeNet },
                                color = cumulativeColor,
                                strokeDp = 3f
                            )
                        )
                    }
                    MultiSeriesLineChart(
                        series = series,
                        months = months,
                        selectedMonthIndex = selectedMonthIndex,
                        onSelectMonth = { idx ->
                            selectedMonthIndex = if (selectedMonthIndex == idx) null else idx
                        },
                        fillArea = true
                    )
                }
            }

            // Summary strip under the chart
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            val active = report.monthlyBreakdowns.filter { it.hasData }
            val (peakLabel, peakVal, lowLabel, lowVal, avgVal) = remember(report, chartMode, months) {
                when (chartMode) {
                    AnnualChartMode.CASHFLOW -> {
                        val peak = active.maxByOrNull { it.expenses }
                        val low = active.filter { it.expenses > 0.0 }.minByOrNull { it.expenses }
                        ChartSummaryStats(
                            peakLabel = peak?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                            peakValue = peak?.let { formatCompactCurrency(it.expenses) } ?: "—",
                            lowLabel = low?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                            lowValue = low?.let { formatCompactCurrency(it.expenses) } ?: "—",
                            avgValue = formatCompactCurrency(report.avgMonthlyExpense)
                        )
                    }
                    AnnualChartMode.NET -> {
                        val peak = active.maxByOrNull { it.net }
                        val low = active.minByOrNull { it.net }
                        ChartSummaryStats(
                            peakLabel = peak?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                            peakValue = peak?.let { formatCompactCurrency(it.net, showSign = true) } ?: "—",
                            lowLabel = low?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                            lowValue = low?.let { formatCompactCurrency(it.net, showSign = true) } ?: "—",
                            avgValue = formatCompactCurrency(report.avgMonthlyNet, showSign = true)
                        )
                    }
                    AnnualChartMode.CUMULATIVE -> {
                        val peak = active.maxByOrNull { it.cumulativeNet }
                        val low = active.minByOrNull { it.cumulativeNet }
                        ChartSummaryStats(
                            peakLabel = peak?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                            peakValue = peak?.let { formatCompactCurrency(it.cumulativeNet, showSign = true) } ?: "—",
                            lowLabel = low?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                            lowValue = low?.let { formatCompactCurrency(it.cumulativeNet, showSign = true) } ?: "—",
                            avgValue = formatCompactCurrency(report.netBalance, showSign = true)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ChartStatColumn(
                    label = "${stringResource(R.string.annual_peak)} ($peakLabel)",
                    value = peakVal,
                    modifier = Modifier.weight(1f)
                )
                ChartStatColumn(
                    label = "${stringResource(R.string.annual_lowest)} ($lowLabel)",
                    value = lowVal,
                    modifier = Modifier.weight(1f)
                )
                ChartStatColumn(
                    label = if (chartMode == AnnualChartMode.CUMULATIVE) {
                        stringResource(R.string.total)
                    } else {
                        stringResource(R.string.annual_average)
                    },
                    value = avgVal,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SelectedMonthCallout(
    monthLabel: String,
    monthData: MonthlyBreakdown,
    chartMode: AnnualChartMode,
    positiveColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            when (chartMode) {
                AnnualChartMode.CASHFLOW -> {
                    Text(
                        text = "+${formatCompactCurrency(monthData.income)}  ·  -${formatCompactCurrency(monthData.expenses)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                AnnualChartMode.NET -> {
                    Text(
                        text = formatCurrency(monthData.net, showSign = true),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (monthData.net >= 0.0) positiveColor else MaterialTheme.colorScheme.error
                    )
                }
                AnnualChartMode.CUMULATIVE -> {
                    Text(
                        text = formatCurrency(monthData.cumulativeNet, showSign = true),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (monthData.cumulativeNet >= 0.0) positiveColor else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

private data class LineChartSeries(
    val values: List<Double>,
    val color: Color,
    val strokeDp: Float = 2.5f
)

@Composable
private fun CashflowGroupedBarChart(
    monthlyBreakdowns: List<MonthlyBreakdown>,
    months: List<String>,
    incomeColor: Color,
    expenseColor: Color,
    selectedMonthIndex: Int?,
    onSelectMonth: (Int) -> Unit
) {
    val maxVal = remember(monthlyBreakdowns) {
        monthlyBreakdowns.maxOfOrNull { max(it.income, it.expenses) }?.coerceAtLeast(100.0) ?: 100.0
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatAxisAmount(maxVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = formatAxisAmount(maxVal / 2.0),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = "0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Grouped Bars Canvas
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(monthlyBreakdowns) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width) * 12).toInt().coerceIn(0, 11)
                            onSelectMonth(idx)
                        }
                    }
            ) {
                val topPad = 8.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val chartHeight = size.height - topPad - bottomPad
                val slotWidth = size.width / 12f
                val innerGap = 2.dp.toPx()
                val barWidth = ((slotWidth * 0.72f) - innerGap) / 2f
                val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                // Gridlines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + chartHeight * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                for (i in 0 until 12) {
                    val slotLeft = i * slotWidth
                    if (selectedMonthIndex == i) {
                        drawRoundRect(
                            color = highlightBg,
                            topLeft = Offset(slotLeft + 1.dp.toPx(), topPad),
                            size = Size(slotWidth - 2.dp.toPx(), chartHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    val m = monthlyBreakdowns[i]
                    val groupWidth = barWidth * 2f + innerGap
                    val groupLeft = slotLeft + (slotWidth - groupWidth) / 2f
                    val alphaMult = if (selectedMonthIndex == null || selectedMonthIndex == i) 1f else 0.4f

                    if (m.income > 0.0) {
                        val h = ((m.income / maxVal).toFloat() * chartHeight).coerceAtLeast(3.dp.toPx())
                        drawRoundRect(
                            color = incomeColor.copy(alpha = alphaMult),
                            topLeft = Offset(groupLeft, topPad + chartHeight - h),
                            size = Size(barWidth, h),
                            cornerRadius = radius
                        )
                    }
                    if (m.expenses > 0.0) {
                        val h = ((m.expenses / maxVal).toFloat() * chartHeight).coerceAtLeast(3.dp.toPx())
                        drawRoundRect(
                            color = expenseColor.copy(alpha = alphaMult),
                            topLeft = Offset(groupLeft + barWidth + innerGap, topPad + chartHeight - h),
                            size = Size(barWidth, h),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }

        // X-axis month initials
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp)
        ) {
            months.forEachIndexed { index, label ->
                val isSelected = selectedMonthIndex == index
                Text(
                    text = label.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MultiSeriesLineChart(
    series: List<LineChartSeries>,
    months: List<String>,
    selectedMonthIndex: Int?,
    onSelectMonth: (Int) -> Unit,
    fillArea: Boolean
) {
    val allValues = remember(series) { series.flatMap { it.values } }
    val rawMax = allValues.maxOrNull() ?: 100.0
    val rawMin = allValues.minOrNull() ?: 0.0
    val maxVal = max(rawMax, 0.0).let { if (it == 0.0 && rawMin == 0.0) 100.0 else it }
    val minVal = min(rawMin, 0.0)
    val range = (maxVal - minVal).coerceAtLeast(1.0)

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val zeroLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val highlightLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatAxisAmount(maxVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = formatAxisAmount((maxVal + minVal) / 2.0),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = formatAxisAmount(minVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Lines Canvas
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(series) {
                        detectTapGestures { offset ->
                            val idx = ((offset.x / size.width) * 12).toInt().coerceIn(0, 11)
                            onSelectMonth(idx)
                        }
                    }
            ) {
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartHeight = size.height - topPad - bottomPad
                val slotWidth = size.width / 12f

                fun yFor(value: Double): Float {
                    val normalized = ((value - minVal) / range).toFloat()
                    return topPad + chartHeight * (1f - normalized)
                }

                // Gridlines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + chartHeight * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Dashed zero reference line if chart crosses zero
                if (minVal < 0.0 && maxVal > 0.0) {
                    val zeroY = yFor(0.0)
                    drawLine(
                        color = zeroLineColor,
                        start = Offset(0f, zeroY),
                        end = Offset(size.width, zeroY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                }

                // Vertical selection indicator
                selectedMonthIndex?.let { idx ->
                    val selX = idx * slotWidth + slotWidth / 2f
                    drawLine(
                        color = highlightLineColor,
                        start = Offset(selX, topPad),
                        end = Offset(selX, topPad + chartHeight),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                series.forEach { s ->
                    if (s.values.size < 2) return@forEach
                    val points = s.values.mapIndexed { i, v ->
                        Offset(i * slotWidth + slotWidth / 2f, yFor(v))
                    }

                    if (fillArea) {
                        val baselineY = yFor(0.0).coerceIn(topPad, topPad + chartHeight)
                        val fillPath = Path().apply {
                            moveTo(points.first().x, baselineY)
                            points.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(points.last().x, baselineY)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            color = s.color.copy(alpha = 0.16f)
                        )
                    }

                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = s.color,
                        style = Stroke(
                            width = s.strokeDp.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    points.forEachIndexed { idx, pt ->
                        val isSel = selectedMonthIndex == idx
                        drawCircle(
                            color = s.color,
                            radius = if (isSel) 5.dp.toPx() else 2.8.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }
        }

        // X-axis month initials
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp)
        ) {
            months.forEachIndexed { index, label ->
                val isSelected = selectedMonthIndex == index
                Text(
                    text = label.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private data class ChartSummaryStats(
    val peakLabel: String,
    val peakValue: String,
    val lowLabel: String,
    val lowValue: String,
    val avgValue: String
)

@Composable
private fun ChartStatColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatAxisAmount(value: Double): String {
    val absVal = abs(value)
    val sign = if (value < -0.5) "-" else ""
    return when {
        absVal >= 1000.0 -> "$sign${"%.1f".format(Locale.getDefault(), absVal / 1000.0)}k"
        else -> "$sign${absVal.toInt()}"
    }
}

@Composable
private fun QuarterlyBreakdownCard(report: AnnualBudgetReport) {
    val quarterLabels = listOf(
        stringResource(R.string.annual_quarter_1),
        stringResource(R.string.annual_quarter_2),
        stringResource(R.string.annual_quarter_3),
        stringResource(R.string.annual_quarter_4)
    )
    val maxQuarterVal = remember(report.quarterlyBreakdowns) {
        report.quarterlyBreakdowns.maxOfOrNull { maxOf(it.income, it.expenses) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val positiveColor = positiveSemanticColor()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarViewMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.annual_quarterly_breakdown),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            report.quarterlyBreakdowns.forEachIndexed { idx, q ->
                val alpha = if (q.hasData) 1f else 0.45f
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = quarterLabels[idx],
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            q.savingsRate?.let { rate ->
                                Text(
                                    text = "${"%.0f".format(Locale.getDefault(), rate)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatCurrency(q.net, showSign = true),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (!q.hasData) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                } else if (q.net >= 0.0) {
                                    positiveColor
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }

                    // Dual mini bars for quarter income & expenses
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val incFraction = (q.income / maxQuarterVal).toFloat().coerceIn(0f, 1f)
                        val expFraction = (q.expenses / maxQuarterVal).toFloat().coerceIn(0f, 1f)

                        QuarterMiniBar(
                            fraction = incFraction,
                            barColor = positiveColor.copy(alpha = 0.85f),
                            valueText = formatCompactCurrency(q.income)
                        )
                        QuarterMiniBar(
                            fraction = expFraction,
                            barColor = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            valueText = formatCompactCurrency(q.expenses)
                        )
                    }
                }

                if (idx < 3) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        thickness = 0.5.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun QuarterMiniBar(
    fraction: Float,
    barColor: Color,
    valueText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (fraction > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(barColor)
                )
            }
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(62.dp)
        )
    }
}

@Composable
private fun SpendingConsistencyCard(report: AnnualBudgetReport) {
    val positiveColor = positiveSemanticColor()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.annual_spending_consistency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            InsightMetricRow(
                label = stringResource(R.string.annual_median_monthly_spend),
                value = formatCurrency(report.medianMonthlyExpense)
            )
            InsightMetricRow(
                label = stringResource(R.string.annual_avg_per_tx),
                value = formatCurrency(report.avgTransactionAmount)
            )
            InsightMetricRow(
                label = stringResource(R.string.annual_surplus_vs_deficit),
                value = stringResource(
                    R.string.annual_surplus_deficit_value,
                    report.surplusMonthsCount,
                    report.deficitMonthsCount
                )
            )

            if (report.investedTotal > 0.0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Savings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.annual_invested_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "${stringResource(R.string.annual_effective_savings)}: ${
                                        formatCurrency(report.effectiveSavings, showSign = true)
                                    }" + (report.effectiveSavingsRate?.let {
                                        " (${"%.1f".format(Locale.getDefault(), it)}%)"
                                    } ?: ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        Text(
                            text = formatCompactCurrency(report.investedTotal),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = positiveColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetricRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
