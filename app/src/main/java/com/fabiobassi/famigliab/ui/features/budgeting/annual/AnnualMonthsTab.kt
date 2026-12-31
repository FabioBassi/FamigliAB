package com.fabiobassi.famigliab.ui.features.budgeting.annual

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.ui.components.FOLDABLE_WIDE_BREAKPOINT
import java.util.Locale

@Composable
fun AnnualMonthsTab(
    report: AnnualBudgetReport,
    fabColor: Color,
    sabColor: Color,
    categoryColors: Map<String, Color>,
    onOpenMonth: (Int) -> Unit
) {
    val months = rememberMonthShortNames()
    var expandedMonthIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    val maxMonthValue = remember(report.monthlyBreakdowns) {
        report.monthlyBreakdowns.maxOfOrNull { maxOf(it.income, it.expenses) }?.coerceAtLeast(1.0) ?: 1.0
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Compact Annual Totals Summary Strip
        MonthsTotalsStrip(report = report)

        Text(
            text = stringResource(R.string.annual_tap_month_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // 12 Expandable Month Cards: 2-column grid on unfolded 4:3 foldable, single column on phone
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= FOLDABLE_WIDE_BREAKPOINT
            if (isWide) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    report.monthlyBreakdowns.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            pair.forEach { monthData ->
                                val isExpanded = expandedMonthIndex == monthData.monthIndex
                                Box(modifier = Modifier.weight(1f)) {
                                    MonthRecapExpandableCard(
                                        monthData = monthData,
                                        monthLabel = months.getOrElse(monthData.monthIndex) { "" },
                                        maxScale = maxMonthValue,
                                        isExpanded = isExpanded,
                                        showPersonSplit = report.filter == AnnualPersonFilter.ALL,
                                        fabColor = fabColor,
                                        sabColor = sabColor,
                                        categoryColors = categoryColors,
                                        onToggle = {
                                            expandedMonthIndex = if (isExpanded) null else monthData.monthIndex
                                        },
                                        onOpenMonth = { onOpenMonth(monthData.monthIndex) }
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    report.monthlyBreakdowns.forEach { monthData ->
                        val isExpanded = expandedMonthIndex == monthData.monthIndex
                        MonthRecapExpandableCard(
                            monthData = monthData,
                            monthLabel = months.getOrElse(monthData.monthIndex) { "" },
                            maxScale = maxMonthValue,
                            isExpanded = isExpanded,
                            showPersonSplit = report.filter == AnnualPersonFilter.ALL,
                            fabColor = fabColor,
                            sabColor = sabColor,
                            categoryColors = categoryColors,
                            onToggle = {
                                expandedMonthIndex = if (isExpanded) null else monthData.monthIndex
                            },
                            onOpenMonth = { onOpenMonth(monthData.monthIndex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthsTotalsStrip(report: AnnualBudgetReport) {
    val positiveColor = positiveSemanticColor()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StripMetric(
                label = stringResource(R.string.income),
                value = formatCompactCurrency(report.totalIncome),
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            StripMetric(
                label = stringResource(R.string.expenses),
                value = formatCompactCurrency(report.totalExpenses),
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            StripMetric(
                label = stringResource(R.string.net),
                value = formatCompactCurrency(report.netBalance, showSign = true),
                valueColor = if (report.netBalance >= 0.0) positiveColor else MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StripMetric(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MonthRecapExpandableCard(
    monthData: MonthlyBreakdown,
    monthLabel: String,
    maxScale: Double,
    isExpanded: Boolean,
    showPersonSplit: Boolean,
    fabColor: Color,
    sabColor: Color,
    categoryColors: Map<String, Color>,
    onToggle: () -> Unit,
    onOpenMonth: () -> Unit
) {
    val positiveColor = positiveSemanticColor()
    val contentAlpha = if (monthData.hasData) 1f else 0.5f
    val netColor = when {
        !monthData.hasData -> MaterialTheme.colorScheme.onSurfaceVariant
        monthData.net >= 0.0 -> positiveColor
        else -> MaterialTheme.colorScheme.error
    }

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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Month Badge (fixed width so inline bars align vertically)
                    val uppercaseMonth = remember(monthLabel) {
                        monthLabel.uppercase(Locale.getDefault())
                    }
                    Surface(
                        modifier = Modifier.width(54.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = if (monthData.hasData) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                    ) {
                        Text(
                            text = uppercaseMonth,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = if (monthData.hasData) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )
                    }

                    // Mini Income & Expense visual comparison bars + values
                    if (monthData.hasData) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val incFrac = (monthData.income / maxScale).toFloat().coerceIn(0f, 1f)
                            val expFrac = (monthData.expenses / maxScale).toFloat().coerceIn(0f, 1f)

                            MonthInlineBar(
                                fraction = incFrac,
                                color = positiveColor.copy(alpha = 0.8f),
                                label = "+${formatCompactCurrency(monthData.income)}"
                            )
                            MonthInlineBar(
                                fraction = expFrac,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.75f),
                                label = "-${formatCompactCurrency(monthData.expenses)}"
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.annual_no_month_activity),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Net + Savings Rate + Expand Icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (monthData.hasData) {
                                formatCompactCurrency(monthData.net, showSign = true)
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = netColor
                        )
                        if (monthData.hasData) {
                            val subText = monthData.savingsRate?.let {
                                "${"%.0f".format(Locale.getDefault(), it)}% · ${
                                    stringResource(R.string.annual_tx_short, monthData.transactionCount)
                                }"
                            } ?: stringResource(R.string.annual_tx_short, monthData.transactionCount)
                            Text(
                                text = subText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Expanded Month Details
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    if (monthData.hasData) {
                        // Exact totals row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.income),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatCurrency(monthData.income),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(R.string.expenses),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatCurrency(monthData.expenses),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.net),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatCurrency(monthData.net, showSign = true),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = netColor
                                )
                            }
                        }

                        // Fab vs Sab breakdown inside this month
                        if (showPersonSplit) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MonthPersonMiniTile(
                                    modifier = Modifier.weight(1f),
                                    name = "Fab",
                                    color = fabColor,
                                    income = monthData.fabIncome,
                                    expenses = monthData.fabExpenses,
                                    net = monthData.fabNet,
                                    positiveColor = positiveColor
                                )
                                MonthPersonMiniTile(
                                    modifier = Modifier.weight(1f),
                                    name = "Sab",
                                    color = sabColor,
                                    income = monthData.sabIncome,
                                    expenses = monthData.sabExpenses,
                                    net = monthData.sabNet,
                                    positiveColor = positiveColor
                                )
                            }
                        }

                        // Top categories in this month
                        if (monthData.topCategories.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.annual_month_top_categories),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                monthData.topCategories.forEach { (cat, amt) ->
                                    val catColor = categoryColors[cat.name] ?: MaterialTheme.colorScheme.secondary
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(catColor)
                                            )
                                            Text(
                                                text = cat.displayName(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = formatCurrency(amt),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Vouchers in this month
                        if (monthData.vouchersCount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.vouchers_used),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = pluralStringResource(
                                        R.plurals.vouchers_count,
                                        monthData.vouchersCount,
                                        monthData.vouchersCount,
                                        monthData.vouchersValue
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Direct jump to monthly view for this month
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        FilledTonalButton(onClick = onOpenMonth) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.annual_open_month))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthInlineBar(
    fraction: Float,
    color: Color,
    label: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            if (fraction > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(color)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(62.dp)
        )
    }
}

@Composable
private fun MonthPersonMiniTile(
    modifier: Modifier = Modifier,
    name: String,
    color: Color,
    income: Double,
    expenses: Double,
    net: Double,
    positiveColor: Color
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "+${formatCompactCurrency(income)} / -${formatCompactCurrency(expenses)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatCurrency(net, showSign = true),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (net >= 0.0) positiveColor else MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
