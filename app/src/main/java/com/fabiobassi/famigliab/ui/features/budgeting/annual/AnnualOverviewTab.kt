package com.fabiobassi.famigliab.ui.features.budgeting.annual

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.Payment
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.ui.components.AdaptiveTwoColumnBlock
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun positiveSemanticColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF81D8A0) else Color(0xFF0E6031)

@Composable
internal fun positiveContainerColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFF163824) else Color(0xFFD6F5E3)

@Composable
internal fun onPositiveContainerColor(): Color =
    if (isSystemInDarkTheme()) Color(0xFFA6F2C0) else Color(0xFF0A4723)

@Composable
internal fun rememberMonthShortNames(): List<String> {
    val raw = listOf(
        stringResource(R.string.jan),
        stringResource(R.string.feb),
        stringResource(R.string.mar),
        stringResource(R.string.apr),
        stringResource(R.string.may),
        stringResource(R.string.jun),
        stringResource(R.string.jul),
        stringResource(R.string.aug),
        stringResource(R.string.sep),
        stringResource(R.string.oct),
        stringResource(R.string.nov),
        stringResource(R.string.dec)
    )
    return remember(raw) {
        raw.map { it.replaceFirstChar { c -> c.titlecase(Locale.getDefault()) } }
    }
}

@Composable
fun AnnualOverviewTab(
    report: AnnualBudgetReport,
    fabColor: Color,
    sabColor: Color,
    categoryColors: Map<String, Color>,
    onNavigateToCategories: () -> Unit,
    onNavigateToMonths: () -> Unit
) {
    val months = rememberMonthShortNames()

    AdaptiveTwoColumnBlock(
        horizontalSpacing = 16.dp,
        verticalSpacing = 16.dp,
        leftWeight = 0.5f,
        rightWeight = 0.5f,
        leftContent = {
            HeroFinancialHealthCard(report = report)

            PersonSplitCard(
                report = report,
                fabColor = fabColor,
                sabColor = sabColor
            )
        },
        rightContent = {
            HighlightsGridSection(
                report = report,
                months = months,
                categoryColors = categoryColors,
                onNavigateToCategories = onNavigateToCategories,
                onNavigateToMonths = onNavigateToMonths
            )

            if (report.voucherStats.hasVouchers) {
                AnnualVouchersCard(
                    voucherStats = report.voucherStats,
                    filter = report.filter,
                    fabColor = fabColor,
                    sabColor = sabColor
                )
            }

            if (report.largestPayments.isNotEmpty()) {
                LargestExpensesCard(
                    payments = report.largestPayments,
                    fabColor = fabColor,
                    sabColor = sabColor,
                    categoryColors = categoryColors
                )
            }
        }
    )
}

@Composable
private fun HeroFinancialHealthCard(report: AnnualBudgetReport) {
    val isPositive = report.netBalance >= 0.0
    val positiveColor = positiveSemanticColor()
    val netAccent = if (isPositive) positiveColor else MaterialTheme.colorScheme.error
    val badgeBg = if (isPositive) positiveContainerColor() else MaterialTheme.colorScheme.errorContainer
    val badgeFg = if (isPositive) onPositiveContainerColor() else MaterialTheme.colorScheme.onErrorContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row: Label + Active months badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.annual_net_balance),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (report.activeMonthsCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Text(
                            text = stringResource(R.string.annual_active_months, report.activeMonthsCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Net Hero Figure + Savings rate & YoY pills
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = formatCurrency(report.netBalance, showSign = true),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = netAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    report.savingsRate?.let { rate ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = badgeBg
                        ) {
                            Text(
                                text = if (rate >= 0.0) {
                                    stringResource(R.string.annual_savings_rate, rate)
                                } else {
                                    stringResource(R.string.annual_deficit_rate, abs(rate))
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.annual_avg_per_month,
                            formatCompactCurrency(report.avgMonthlyNet, showSign = true)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (report.previousYear != null && report.yoyNetDelta != null) {
                    val yoyPositive = report.yoyNetDelta >= 0.0
                    Text(
                        text = "${formatCompactCurrency(report.yoyNetDelta, showSign = true)} ${
                            stringResource(R.string.annual_vs_year, report.previousYear)
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (yoyPositive) positiveColor else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Expense-to-Income visual ratio bar
            if (report.totalIncome > 0.0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val ratio = report.expenseToIncomeRatio
                    val spentPct = (report.totalExpenses / report.totalIncome) * 100.0
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.annual_spent_of_income, spentPct),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.annual_transactions_count, report.transactionCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (report.totalExpenses > report.totalIncome) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                        )
                    }
                }
            }

            // Income & Expense side-by-side inner tonal tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.incomes),
                    amount = report.totalIncome,
                    avgPerMonth = report.avgMonthlyIncome,
                    yoyDeltaPct = report.yoyIncomeDeltaPct,
                    previousYear = report.previousYear,
                    higherIsBetter = true,
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    iconBadgeColor = positiveContainerColor(),
                    iconTint = onPositiveContainerColor(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                MetricTile(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.expenses),
                    amount = report.totalExpenses,
                    avgPerMonth = report.avgMonthlyExpense,
                    yoyDeltaPct = report.yoyExpenseDeltaPct,
                    previousYear = report.previousYear,
                    higherIsBetter = false,
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    iconBadgeColor = MaterialTheme.colorScheme.errorContainer,
                    iconTint = MaterialTheme.colorScheme.onErrorContainer,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier = Modifier,
    title: String,
    amount: Double,
    avgPerMonth: Double,
    yoyDeltaPct: Double?,
    previousYear: Int?,
    higherIsBetter: Boolean,
    icon: ImageVector,
    iconBadgeColor: Color,
    iconTint: Color,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(iconBadgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = formatCurrency(amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = stringResource(R.string.annual_avg_per_month, formatCompactCurrency(avgPerMonth)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (yoyDeltaPct != null && previousYear != null) {
                val sign = if (yoyDeltaPct >= 0) "+" else ""
                val isGood = if (higherIsBetter) yoyDeltaPct >= 0 else yoyDeltaPct <= 0
                val deltaColor = if (isGood) positiveSemanticColor() else MaterialTheme.colorScheme.error
                Text(
                    text = "$sign${"%.1f".format(Locale.getDefault(), yoyDeltaPct)}% ${
                        stringResource(R.string.annual_vs_year, previousYear)
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = deltaColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HighlightsGridSection(
    report: AnnualBudgetReport,
    months: List<String>,
    categoryColors: Map<String, Color>,
    onNavigateToCategories: () -> Unit,
    onNavigateToMonths: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.annual_highlights),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val bestMonth = report.bestNetMonth
            HighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.EmojiEvents,
                iconTint = positiveSemanticColor(),
                label = stringResource(R.string.annual_best_month),
                primaryValue = bestMonth?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                secondaryValue = bestMonth?.let { formatCompactCurrency(it.net, showSign = true) } ?: "—",
                onClick = onNavigateToMonths
            )

            val highestSpend = report.highestExpenseMonth
            HighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.LocalFireDepartment,
                iconTint = MaterialTheme.colorScheme.error,
                label = stringResource(R.string.annual_highest_spend),
                primaryValue = highestSpend?.let { months.getOrElse(it.monthIndex) { "" } } ?: "—",
                secondaryValue = highestSpend?.let { formatCompactCurrency(it.expenses) } ?: "—",
                onClick = onNavigateToMonths
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val topCat = report.topCategory
            val topCatColor = topCat?.let { categoryColors[it.category.name] } ?: MaterialTheme.colorScheme.primary
            HighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Category,
                iconTint = topCatColor,
                label = stringResource(R.string.annual_top_category),
                primaryValue = topCat?.category?.displayName() ?: "—",
                secondaryValue = topCat?.let {
                    "${formatCompactCurrency(it.total)} · ${"%.0f".format(Locale.getDefault(), it.percentage)}%"
                } ?: "—",
                onClick = onNavigateToCategories
            )

            HighlightCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.CalendarToday,
                iconTint = MaterialTheme.colorScheme.tertiary,
                label = stringResource(R.string.annual_daily_average),
                primaryValue = formatCurrency(report.avgDailyExpense),
                secondaryValue = stringResource(R.string.annual_transactions_count, report.transactionCount),
                onClick = null
            )
        }
    }
}

@Composable
private fun HighlightCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconTint: Color,
    label: String,
    primaryValue: String,
    secondaryValue: String,
    onClick: (() -> Unit)?
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = secondaryValue,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PersonSplitCard(
    report: AnnualBudgetReport,
    fabColor: Color,
    sabColor: Color
) {
    val stats = report.personStats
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
                    imageVector = Icons.Filled.People,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.annual_family_split),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Proportional Income Share Bar
            if (stats.totalIncome > 0.0) {
                DualSplitBarRow(
                    title = stringResource(R.string.annual_income_share),
                    leftLabel = "Fab",
                    leftValue = stats.fabIncome,
                    leftShare = stats.fabIncomeShare,
                    leftColor = fabColor,
                    rightLabel = "Sab",
                    rightValue = stats.sabIncome,
                    rightShare = stats.sabIncomeShare,
                    rightColor = sabColor
                )
            }

            // Proportional Expense Share Bar
            if (stats.totalExpenses > 0.0) {
                DualSplitBarRow(
                    title = stringResource(R.string.annual_expense_share),
                    leftLabel = "Fab",
                    leftValue = stats.fabExpenses,
                    leftShare = stats.fabExpenseShare,
                    leftColor = fabColor,
                    rightLabel = "Sab",
                    rightValue = stats.sabExpenses,
                    rightShare = stats.sabExpenseShare,
                    rightColor = sabColor
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Side-by-side Net & Savings Rate per person
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PersonNetSummaryPill(
                    modifier = Modifier.weight(1f),
                    name = "Fab",
                    color = fabColor,
                    net = stats.fabNet,
                    savingsRate = stats.fabSavingsRate,
                    txCount = stats.fabTxCount,
                    positiveColor = positiveColor
                )
                PersonNetSummaryPill(
                    modifier = Modifier.weight(1f),
                    name = "Sab",
                    color = sabColor,
                    net = stats.sabNet,
                    savingsRate = stats.sabSavingsRate,
                    txCount = stats.sabTxCount,
                    positiveColor = positiveColor
                )
            }

            // Spending difference callout
            if (stats.totalExpenses > 0.0) {
                val diff = stats.fabExpenses - stats.sabExpenses
                val balanceMessage = when {
                    abs(diff) < 0.01 -> stringResource(R.string.annual_balance_even)
                    diff > 0 -> stringResource(R.string.annual_balance_diff_fab, formatCurrency(abs(diff)))
                    else -> stringResource(R.string.annual_balance_diff_sab, formatCurrency(abs(diff)))
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = balanceMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun DualSplitBarRow(
    title: String,
    leftLabel: String,
    leftValue: Double,
    leftShare: Float,
    leftColor: Color,
    rightLabel: String,
    rightValue: Double,
    rightShare: Float,
    rightColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (leftShare > 0.005f) {
                Box(
                    modifier = Modifier
                        .weight(leftShare.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .background(leftColor)
                )
            }
            if (rightShare > 0.005f) {
                Box(
                    modifier = Modifier
                        .weight(rightShare.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .background(rightColor)
                )
            }
        }
        val leftPct = (leftShare * 100f).roundToInt().coerceIn(0, 100)
        val rightPct = (100 - leftPct).coerceIn(0, 100)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(leftColor)
                )
                Text(
                    text = "$leftLabel: ${formatCompactCurrency(leftValue)} ($leftPct%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "$rightLabel: ${formatCompactCurrency(rightValue)} ($rightPct%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(rightColor)
                )
            }
        }
    }
}

@Composable
private fun PersonNetSummaryPill(
    modifier: Modifier = Modifier,
    name: String,
    color: Color,
    net: Double,
    savingsRate: Double?,
    txCount: Int,
    positiveColor: Color
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                        text = name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = stringResource(R.string.annual_tx_short, txCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatCurrency(net, showSign = true),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (net >= 0.0) positiveColor else MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            savingsRate?.let { rate ->
                Text(
                    text = if (rate >= 0.0) {
                        stringResource(R.string.annual_savings_rate, rate)
                    } else {
                        stringResource(R.string.annual_deficit_rate, abs(rate))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AnnualVouchersCard(
    voucherStats: AnnualVoucherStats,
    filter: AnnualPersonFilter,
    fabColor: Color,
    sabColor: Color
) {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalGroceryStore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.annual_vouchers_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = formatCurrency(voucherStats.totalValue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = pluralStringResource(
                        R.plurals.vouchers_count,
                        voucherStats.totalCount,
                        voucherStats.totalCount,
                        voucherStats.totalValue
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(
                        R.string.annual_avg_per_month,
                        formatCompactCurrency(voucherStats.avgMonthlyValue)
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (filter == AnnualPersonFilter.ALL) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(fabColor)
                        )
                        Text(
                            text = "Fab: ${voucherStats.fabCount} (${formatCompactCurrency(voucherStats.fabValue)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(sabColor)
                        )
                        Text(
                            text = "Sab: ${voucherStats.sabCount} (${formatCompactCurrency(voucherStats.sabValue)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LargestExpensesCard(
    payments: List<Payment>,
    fabColor: Color,
    sabColor: Color,
    categoryColors: Map<String, Color>
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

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
                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.annual_largest_expenses),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            payments.forEachIndexed { index, payment ->
                val catColor = categoryColors[payment.category.name] ?: MaterialTheme.colorScheme.secondary
                val payerColor = if (payment.paidBy == Person.FAB) fabColor else sabColor
                val payerLabel = if (payment.paidBy == Person.FAB) "Fab" else "Sab"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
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
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(catColor)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payment.description,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = dateFormat.format(payment.date),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Text(
                                    text = payment.category.displayName(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                                Text(
                                    text = payerLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = payerColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = formatCurrency(payment.amount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (index < payments.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        thickness = 0.5.dp
                    )
                }
            }
        }
    }
}
