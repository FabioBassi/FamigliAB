package com.fabiobassi.famigliab.ui.features.budgeting.annual

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.ui.components.AdaptiveTwoPane
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.min

@Composable
fun AnnualCategoriesTab(
    report: AnnualBudgetReport,
    fabColor: Color,
    sabColor: Color,
    categoryColors: Map<String, Color>
) {
    val months = rememberMonthShortNames()
    var sortMode by rememberSaveable { mutableStateOf(CategorySortMode.TOTAL) }
    var expandedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }

    val sortedCategories = remember(report.categoryBreakdowns, sortMode) {
        when (sortMode) {
            CategorySortMode.TOTAL -> report.categoryBreakdowns.sortedByDescending { it.total }
            CategorySortMode.COUNT -> report.categoryBreakdowns.sortedByDescending { it.transactionCount }
            CategorySortMode.AVG_PER_TX -> report.categoryBreakdowns.sortedByDescending { it.avgPerTransaction }
        }
    }

    val selectedCategory = remember(sortedCategories, expandedCategoryName) {
        sortedCategories.firstOrNull { it.category.name == expandedCategoryName }
    }

    if (sortedCategories.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Text(
                text = stringResource(R.string.no_expense_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp)
            )
        }
        return
    }

    AdaptiveTwoPane(
        modifier = Modifier.fillMaxSize(),
        leftWeight = 0.42f,
        rightWeight = 0.58f,
        paneSpacing = 16.dp,
        compactContent = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    DonutCategoryOverviewCard(
                        categories = report.categoryBreakdowns,
                        totalExpenses = report.totalExpenses,
                        selectedCategory = selectedCategory,
                        categoryColors = categoryColors
                    )
                }

                item {
                    CategorySortHeader(
                        sortMode = sortMode,
                        onSortModeChange = { sortMode = it }
                    )
                }

                items(sortedCategories, key = { it.category.name }) { catItem ->
                    val isExpanded = expandedCategoryName == catItem.category.name
                    CategoryAnnualExpandableCard(
                        item = catItem,
                        isExpanded = isExpanded,
                        showPersonSplit = report.filter == AnnualPersonFilter.ALL,
                        categoryColor = categoryColors[catItem.category.name] ?: MaterialTheme.colorScheme.secondary,
                        fabColor = fabColor,
                        sabColor = sabColor,
                        months = months,
                        onToggle = {
                            expandedCategoryName = if (isExpanded) null else catItem.category.name
                        }
                    )
                }
            }
        },
        leftPane = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    DonutCategoryOverviewCard(
                        categories = report.categoryBreakdowns,
                        totalExpenses = report.totalExpenses,
                        selectedCategory = selectedCategory,
                        categoryColors = categoryColors
                    )
                }
                item {
                    CategorySortHeader(
                        sortMode = sortMode,
                        onSortModeChange = { sortMode = it }
                    )
                }
            }
        },
        rightPane = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(end = 16.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(sortedCategories, key = { it.category.name }) { catItem ->
                    val isExpanded = expandedCategoryName == catItem.category.name
                    CategoryAnnualExpandableCard(
                        item = catItem,
                        isExpanded = isExpanded,
                        showPersonSplit = report.filter == AnnualPersonFilter.ALL,
                        categoryColor = categoryColors[catItem.category.name] ?: MaterialTheme.colorScheme.secondary,
                        fabColor = fabColor,
                        sabColor = sabColor,
                        months = months,
                        onToggle = {
                            expandedCategoryName = if (isExpanded) null else catItem.category.name
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun CategorySortHeader(
    sortMode: CategorySortMode,
    onSortModeChange: (CategorySortMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = sortMode == CategorySortMode.TOTAL,
                onClick = { onSortModeChange(CategorySortMode.TOTAL) },
                label = { Text(stringResource(R.string.annual_sort_total)) }
            )
            FilterChip(
                selected = sortMode == CategorySortMode.COUNT,
                onClick = { onSortModeChange(CategorySortMode.COUNT) },
                label = { Text(stringResource(R.string.annual_sort_count)) }
            )
            FilterChip(
                selected = sortMode == CategorySortMode.AVG_PER_TX,
                onClick = { onSortModeChange(CategorySortMode.AVG_PER_TX) },
                label = { Text(stringResource(R.string.annual_sort_avg)) }
            )
        }

        Text(
            text = stringResource(R.string.annual_tap_category_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun DonutCategoryOverviewCard(
    categories: List<CategoryAnnualBreakdown>,
    totalExpenses: Double,
    selectedCategory: CategoryAnnualBreakdown?,
    categoryColors: Map<String, Color>
) {
    val isPreview = LocalInspectionMode.current
    val animationProgress = remember { Animatable(if (isPreview) 1f else 0f) }

    LaunchedEffect(totalExpenses, categories.size) {
        if (!isPreview) {
            animationProgress.snapTo(0f)
            animationProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850)
            )
        }
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(196.dp)
            ) {
                Canvas(modifier = Modifier.size(184.dp)) {
                    val strokeWidth = 24.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    val totalAngleToDraw = 360f * animationProgress.value
                    var startAngle = -90f
                    var drawnAngle = 0f

                    categories.forEach { cat ->
                        if (drawnAngle >= totalAngleToDraw) return@forEach
                        if (cat.total > 0.0 && totalExpenses > 0.0) {
                            val sweep = (cat.total / totalExpenses).toFloat() * 360f
                            val angleToDraw = min(sweep, totalAngleToDraw - drawnAngle)
                            val baseColor = categoryColors[cat.category.name] ?: Color.Gray
                            val isSelected = selectedCategory == null || selectedCategory.category == cat.category
                            val sliceStroke = if (selectedCategory?.category == cat.category) strokeWidth + 4.dp.toPx() else strokeWidth
                            drawArc(
                                color = if (isSelected) baseColor else baseColor.copy(alpha = 0.25f),
                                startAngle = startAngle,
                                sweepAngle = (angleToDraw - 1.2f).coerceAtLeast(0.5f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = sliceStroke, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                            drawnAngle += sweep
                        }
                    }
                }

                // Center Metric inside Donut
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp)
                ) {
                    Text(
                        text = selectedCategory?.category?.displayName()
                            ?: stringResource(R.string.annual_show_all_categories),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatCompactCurrency(selectedCategory?.total ?: totalExpenses),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedCategory != null) {
                            "${"%.1f".format(Locale.getDefault(), selectedCategory.percentage)}%"
                        } else {
                            stringResource(R.string.annual_categories_count, categories.size)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryAnnualExpandableCard(
    item: CategoryAnnualBreakdown,
    isExpanded: Boolean,
    showPersonSplit: Boolean,
    categoryColor: Color,
    fabColor: Color,
    sabColor: Color,
    months: List<String>,
    onToggle: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onToggle),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Color dot + Category name + tx count | Total + Chevron
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(categoryColor)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.category.displayName(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${"%.1f".format(Locale.getDefault(), item.percentage)}% · ${
                                stringResource(R.string.annual_tx_short, item.transactionCount)
                            } · ${stringResource(R.string.annual_avg_per_month, formatCompactCurrency(item.monthlyAvg))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formatCurrency(item.total),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Share Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((item.percentage / 100.0).toFloat().coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(categoryColor)
                )
            }

            // Expanded Drill-Down Details
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Stats pills row: Avg / tx & Peak month
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = stringResource(R.string.annual_avg_per_tx),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatCurrency(item.avgPerTransaction),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = stringResource(R.string.annual_peak_month),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val peakText = item.peakMonthIndex?.let { idx ->
                                    "${months.getOrElse(idx) { "" }} · ${formatCompactCurrency(item.peakMonthAmount)}"
                                } ?: "—"
                                Text(
                                    text = peakText,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Fab vs Sab split inside this category
                    if (showPersonSplit && item.total > 0.0) {
                        DualSplitBarRow(
                            title = stringResource(R.string.annual_expense_share),
                            leftLabel = "Fab",
                            leftValue = item.fabTotal,
                            leftShare = (item.fabTotal / item.total).toFloat(),
                            leftColor = fabColor,
                            rightLabel = "Sab",
                            rightValue = item.sabTotal,
                            rightShare = (item.sabTotal / item.total).toFloat(),
                            rightColor = sabColor
                        )
                    }

                    // Mini 12-Month Sparkbar for this category
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(R.string.annual_monthly_distribution),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        CategoryMonthlySparkbar(
                            monthlyTotals = item.monthlyTotals,
                            barColor = categoryColor,
                            months = months
                        )
                    }

                    // Top 3 Expenses in this Category
                    if (item.topPayments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.annual_top_expenses),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            item.topPayments.forEach { payment ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${dateFormat.format(payment.date)} · ${payment.description}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = formatCurrency(payment.amount),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryMonthlySparkbar(
    monthlyTotals: List<Double>,
    barColor: Color,
    months: List<String>
) {
    val maxVal = remember(monthlyTotals) { monthlyTotals.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0 }
    val emptyBarColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            val count = 12
            val gap = 4.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            for (i in 0 until count) {
                val value = monthlyTotals.getOrElse(i) { 0.0 }
                val x = i * (barWidth + gap)
                // Background track
                drawRoundRect(
                    color = emptyBarColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = radius
                )
                if (value > 0.0) {
                    val h = ((value / maxVal).toFloat() * size.height).coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = radius
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            months.forEach { m ->
                Text(
                    text = m.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
