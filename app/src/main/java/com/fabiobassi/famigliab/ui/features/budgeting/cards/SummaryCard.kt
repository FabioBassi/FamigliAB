package com.fabiobassi.famigliab.ui.features.budgeting.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.SettingsDataStore
import com.fabiobassi.famigliab.ui.components.appOnPositiveContainerColor
import com.fabiobassi.famigliab.ui.components.appPositiveColor
import com.fabiobassi.famigliab.ui.components.appPositiveContainerColor
import com.fabiobassi.famigliab.ui.features.budgeting.annual.formatCompactCurrency
import com.fabiobassi.famigliab.ui.features.budgeting.annual.formatCurrency
import kotlin.math.abs

@Composable
fun SummaryCard(
    totalIncomes: List<Double>,
    totalExpenses: List<Double>,
    onIncomeCardClick: () -> Unit,
) {
    val context = LocalContext.current
    val settingsDataStore = remember(context) { SettingsDataStore(context) }
    val fabColorHex by settingsDataStore.getColorFor("FAB").collectAsState(initial = "")
    val sabColorHex by settingsDataStore.getColorFor("SAB").collectAsState(initial = "")

    val fabColor = if (fabColorHex.isNotEmpty()) {
        runCatching { Color(fabColorHex.toColorInt()) }.getOrElse { MaterialTheme.colorScheme.primary }
    } else {
        MaterialTheme.colorScheme.primary
    }
    val sabColor = if (sabColorHex.isNotEmpty()) {
        runCatching { Color(sabColorHex.toColorInt()) }.getOrElse { MaterialTheme.colorScheme.tertiary }
    } else {
        MaterialTheme.colorScheme.tertiary
    }

    val incomeTotal = totalIncomes.getOrElse(0) { 0.0 }
    val expenseTotal = totalExpenses.getOrElse(0) { 0.0 }
    val net = incomeTotal - expenseTotal
    val isPositive = net >= 0.0
    val positiveColor = appPositiveColor()
    val savingsRate = if (incomeTotal > 0.0) (net / incomeTotal) * 100.0 else null
    val ratio = if (incomeTotal > 0.0) (expenseTotal / incomeTotal).toFloat().coerceIn(0f, 1f) else 0f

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact Monthly Net Hero Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.monthly_net),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatCurrency(net, showSign = true),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPositive) positiveColor else MaterialTheme.colorScheme.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                savingsRate?.let { rate ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (rate >= 0.0) appPositiveContainerColor() else MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = if (rate >= 0.0) {
                                stringResource(R.string.annual_savings_rate, rate)
                            } else {
                                stringResource(R.string.annual_deficit_rate, abs(rate))
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (rate >= 0.0) appOnPositiveContainerColor() else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (incomeTotal > 0.0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (expenseTotal > incomeTotal) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                    )
                }
            }

            // Side-by-side Income & Expense Tonal Tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonthlyMetricTile(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.incomes),
                    totalValue = incomeTotal,
                    fabValue = totalIncomes.getOrElse(1) { 0.0 },
                    sabValue = totalIncomes.getOrElse(2) { 0.0 },
                    fabColor = fabColor,
                    sabColor = sabColor,
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    iconBadgeBg = appPositiveContainerColor(),
                    iconTint = appOnPositiveContainerColor(),
                    onClick = onIncomeCardClick
                )
                MonthlyMetricTile(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.expenses),
                    totalValue = expenseTotal,
                    fabValue = totalExpenses.getOrElse(1) { 0.0 },
                    sabValue = totalExpenses.getOrElse(2) { 0.0 },
                    fabColor = fabColor,
                    sabColor = sabColor,
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    iconBadgeBg = MaterialTheme.colorScheme.errorContainer,
                    iconTint = MaterialTheme.colorScheme.onErrorContainer,
                    onClick = null
                )
            }
        }
    }
}

@Composable
private fun MonthlyMetricTile(
    modifier: Modifier = Modifier,
    title: String,
    totalValue: Double,
    fabValue: Double,
    sabValue: Double,
    fabColor: Color,
    sabColor: Color,
    icon: ImageVector,
    iconBadgeBg: Color,
    iconTint: Color,
    onClick: (() -> Unit)?
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(iconBadgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = formatCurrency(totalValue),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                PersonAmountMiniRow(label = "Fab", value = fabValue, dotColor = fabColor)
                PersonAmountMiniRow(label = "Sab", value = sabValue, dotColor = sabColor)
            }
        }
    }
}

@Composable
private fun PersonAmountMiniRow(
    label: String,
    value: Double,
    dotColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatCompactCurrency(value),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
