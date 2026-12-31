package com.fabiobassi.famigliab.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

@Composable
fun appPositiveColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF81D8A0) else Color(0xFF0E6031)

@Composable
fun appPositiveContainerColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF163824) else Color(0xFFD6F5E3)

@Composable
fun appOnPositiveContainerColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFFA6F2C0) else Color(0xFF0A4723)

data class M3LineSeries(
    val label: String,
    val values: List<Double?>,
    val color: Color,
    val strokeWidthDp: Float = 2.6f,
    val dashed: Boolean = false,
    val fillArea: Boolean = false,
    val showDots: Boolean = true
)

data class M3BarSeries(
    val label: String,
    val values: List<Double>,
    val color: Color
)

data class M3DonutSlice(
    val key: String,
    val value: Double,
    val color: Color
)

@Composable
fun M3ChartLegendRow(
    items: List<Pair<Color, String>>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (color, label) ->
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun M3ChartCalloutBanner(
    title: String,
    detail: String,
    modifier: Modifier = Modifier,
    detailColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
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
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = detailColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive Material 3 multi-series line/area chart.
 * Supports nullable points (gaps or incomplete future points), dashed reference lines,
 * optional area fills, zero baseline, and tap-to-select x-index inspection.
 */
@Composable
fun M3LineChart(
    series: List<M3LineSeries>,
    xLabels: List<String>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 180.dp,
    yAxisWidth: Dp = 42.dp,
    yLabelFormatter: (Double) -> String = { it.toInt().toString() },
    xLabelStep: Int = 1,
    forceZeroMin: Boolean = true,
    selectedIndex: Int? = null,
    onSelectIndex: ((Int) -> Unit)? = null
) {
    val count = xLabels.size
    if (count == 0) return

    val allValues = remember(series) {
        series.flatMap { s -> s.values.filterNotNull() }
    }
    val rawMax = allValues.maxOrNull() ?: 1.0
    val rawMin = allValues.minOrNull() ?: 0.0
    val minVal = if (forceZeroMin) min(0.0, rawMin) else rawMin
    val maxVal = max(rawMax, if (forceZeroMin) 1.0 else minVal + 1.0)
    val paddingRange = if (forceZeroMin) 0.0 else (maxVal - minVal) * 0.08
    val displayMin = minVal - paddingRange
    val displayMax = maxVal + paddingRange
    val range = (displayMax - displayMin).coerceAtLeast(1e-6)

    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val zeroLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val highlightLineColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = yLabelFormatter(displayMax),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = yLabelFormatter((displayMax + displayMin) / 2.0),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = yLabelFormatter(displayMin),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            val tapModifier = if (onSelectIndex != null) {
                Modifier.pointerInput(count) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * count).toInt().coerceIn(0, count - 1)
                        onSelectIndex(idx)
                    }
                }
            } else {
                Modifier
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(tapModifier)
            ) {
                val topPad = 10.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val h = size.height - topPad - bottomPad
                val slotWidth = size.width / count.toFloat()

                fun xFor(i: Int): Float = i * slotWidth + slotWidth / 2f
                fun yFor(v: Double): Float {
                    val norm = ((v - displayMin) / range).toFloat().coerceIn(0f, 1f)
                    return topPad + h * (1f - norm)
                }

                // Gridlines
                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (displayMin < 0.0 && displayMax > 0.0) {
                    val zeroY = yFor(0.0)
                    drawLine(
                        color = zeroLineColor,
                        start = Offset(0f, zeroY),
                        end = Offset(size.width, zeroY),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                }

                selectedIndex?.takeIf { it in 0 until count }?.let { idx ->
                    val selX = xFor(idx)
                    drawLine(
                        color = highlightLineColor,
                        start = Offset(selX, topPad),
                        end = Offset(selX, topPad + h),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }

                series.forEach { s ->
                    val segments = mutableListOf<MutableList<Pair<Int, Offset>>>()
                    var currentSeg = mutableListOf<Pair<Int, Offset>>()

                    for (i in 0 until min(count, s.values.size)) {
                        val v = s.values[i]
                        if (v != null) {
                            currentSeg.add(i to Offset(xFor(i), yFor(v)))
                        } else if (currentSeg.isNotEmpty()) {
                            segments.add(currentSeg)
                            currentSeg = mutableListOf()
                        }
                    }
                    if (currentSeg.isNotEmpty()) {
                        segments.add(currentSeg)
                    }

                    val pathEffect = if (s.dashed) {
                        PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                    } else null

                    segments.forEach { seg ->
                        if (seg.size >= 2) {
                            if (s.fillArea) {
                                val baselineY = yFor(max(displayMin, 0.0)).coerceIn(topPad, topPad + h)
                                val fillPath = Path().apply {
                                    moveTo(seg.first().second.x, baselineY)
                                    seg.forEach { (_, pt) -> lineTo(pt.x, pt.y) }
                                    lineTo(seg.last().second.x, baselineY)
                                    close()
                                }
                                drawPath(path = fillPath, color = s.color.copy(alpha = 0.14f))
                            }

                            val linePath = Path().apply {
                                moveTo(seg.first().second.x, seg.first().second.y)
                                for (k in 1 until seg.size) {
                                    lineTo(seg[k].second.x, seg[k].second.y)
                                }
                            }
                            drawPath(
                                path = linePath,
                                color = s.color,
                                style = Stroke(
                                    width = s.strokeWidthDp.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = pathEffect
                                )
                            )
                        }

                        if (s.showDots || seg.size == 1) {
                            seg.forEach { (idx, pt) ->
                                val isSel = selectedIndex == idx
                                val dotR = when {
                                    isSel -> 5.dp.toPx()
                                    count > 20 -> 2.dp.toPx()
                                    else -> 3.dp.toPx()
                                }
                                drawCircle(color = s.color, radius = dotR, center = pt)
                            }
                        }
                    }
                }
            }
        }

        // X-axis labels: only lay out visible ticks so multi-character labels never clip
        val visibleTicks = remember(xLabels, xLabelStep) {
            if (xLabelStep <= 1) {
                xLabels.indices.toList()
            } else {
                buildList {
                    var i = 0
                    while (i < count) {
                        add(i)
                        i += xLabelStep
                    }
                    if (lastOrNull() != count - 1) {
                        if (count - 1 - (lastOrNull() ?: 0) < (xLabelStep / 2).coerceAtLeast(1) && size > 1) {
                            removeAt(lastIndex)
                        }
                        add(count - 1)
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth),
            horizontalArrangement = if (xLabelStep <= 1) Arrangement.Start else Arrangement.SpaceBetween
        ) {
            visibleTicks.forEach { idx ->
                val isSelected = selectedIndex == idx
                Text(
                    text = xLabels[idx],
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = if (xLabelStep <= 1) Modifier.weight(1f) else Modifier
                )
            }
        }
    }
}

/**
 * Interactive Material 3 grouped column/bar chart with tap-to-inspect slots.
 */
@Composable
fun M3GroupedBarChart(
    series: List<M3BarSeries>,
    xLabels: List<String>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 180.dp,
    yAxisWidth: Dp = 36.dp,
    yLabelFormatter: (Double) -> String = { "%.1f".format(it) },
    xLabelStep: Int = 1,
    minYMax: Double = 1.0,
    selectedIndex: Int? = null,
    onSelectIndex: ((Int) -> Unit)? = null
) {
    val count = xLabels.size
    if (count == 0 || series.isEmpty()) return

    val maxVal = remember(series, minYMax) {
        series.flatMap { it.values }.maxOrNull()?.coerceAtLeast(minYMax) ?: minYMax
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .width(yAxisWidth)
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = yLabelFormatter(maxVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = yLabelFormatter(maxVal / 2.0),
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

            val tapModifier = if (onSelectIndex != null) {
                Modifier.pointerInput(count) {
                    detectTapGestures { offset ->
                        val idx = ((offset.x / size.width) * count).toInt().coerceIn(0, count - 1)
                        onSelectIndex(idx)
                    }
                }
            } else {
                Modifier
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(tapModifier)
            ) {
                val topPad = 8.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val h = size.height - topPad - bottomPad
                val slotWidth = size.width / count.toFloat()
                val seriesCount = series.size
                val innerGap = if (seriesCount > 1) 2.dp.toPx() else 0f
                val barWidth = (((slotWidth * 0.72f) - innerGap * (seriesCount - 1)) / seriesCount)
                    .coerceAtLeast(2.dp.toPx())
                val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

                listOf(0f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + h * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                for (i in 0 until count) {
                    val slotLeft = i * slotWidth
                    if (selectedIndex == i) {
                        drawRoundRect(
                            color = highlightBg,
                            topLeft = Offset(slotLeft + 1.dp.toPx(), topPad),
                            size = Size(slotWidth - 2.dp.toPx(), h),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    val groupWidth = barWidth * seriesCount + innerGap * (seriesCount - 1)
                    val groupLeft = slotLeft + (slotWidth - groupWidth) / 2f
                    val alphaMult = if (selectedIndex == null || selectedIndex == i) 1f else 0.4f

                    series.forEachIndexed { sIdx, s ->
                        val value = s.values.getOrElse(i) { 0.0 }
                        if (value > 0.0) {
                            val barH = ((value / maxVal).toFloat() * h).coerceAtLeast(3.dp.toPx())
                            drawRoundRect(
                                color = s.color.copy(alpha = alphaMult),
                                topLeft = Offset(
                                    groupLeft + sIdx * (barWidth + innerGap),
                                    topPad + h - barH
                                ),
                                size = Size(barWidth, barH),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }

        val visibleTicks = remember(xLabels, xLabelStep) {
            if (xLabelStep <= 1) {
                xLabels.indices.toList()
            } else {
                buildList {
                    var i = 0
                    while (i < count) {
                        add(i)
                        i += xLabelStep
                    }
                    if (lastOrNull() != count - 1) {
                        if (count - 1 - (lastOrNull() ?: 0) < (xLabelStep / 2).coerceAtLeast(1) && size > 1) {
                            removeAt(lastIndex)
                        }
                        add(count - 1)
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = yAxisWidth),
            horizontalArrangement = if (xLabelStep <= 1) Arrangement.Start else Arrangement.SpaceBetween
        ) {
            visibleTicks.forEach { idx ->
                val isSelected = selectedIndex == idx
                Text(
                    text = xLabels[idx],
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = if (xLabelStep <= 1) Modifier.weight(1f) else Modifier
                )
            }
        }
    }
}

/**
 * Animated, preview-safe Material 3 Donut Chart with customizable center content.
 */
@Composable
fun M3DonutChart(
    slices: List<M3DonutSlice>,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp,
    strokeWidth: Dp = 20.dp,
    selectedKey: String? = null,
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    val total = remember(slices) { slices.sumOf { it.value.coerceAtLeast(0.0) } }
    val isPreview = LocalInspectionMode.current
    val progress = remember { Animatable(if (isPreview) 1f else 0f) }

    LaunchedEffect(total, slices.size) {
        if (!isPreview) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 750))
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val diameter = this.size.minDimension - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            if (total > 0.0) {
                val totalAngle = 360f * progress.value
                var startAngle = -90f
                var drawn = 0f

                slices.forEach { slice ->
                    if (drawn >= totalAngle || slice.value <= 0.0) return@forEach
                    val sweep = (slice.value / total).toFloat() * 360f
                    val drawSweep = min(sweep, totalAngle - drawn)
                    val isSelected = selectedKey == null || selectedKey == slice.key
                    val width = if (selectedKey == slice.key) strokePx + 3.dp.toPx() else strokePx
                    drawArc(
                        color = if (isSelected) slice.color else slice.color.copy(alpha = 0.25f),
                        startAngle = startAngle,
                        sweepAngle = (drawSweep - 1.2f).coerceAtLeast(0.5f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = width, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                    drawn += sweep
                }
            }
        }
        centerContent()
    }
}
