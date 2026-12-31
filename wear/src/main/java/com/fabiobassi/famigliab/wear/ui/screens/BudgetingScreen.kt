package com.fabiobassi.famigliab.wear.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LinearProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.fabiobassi.famigliab.wear.BudgetUiState
import com.fabiobassi.famigliab.wear.PaymentUiItem
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme
import com.fabiobassi.famigliab.wear.theme.WearPositiveColor
import com.fabiobassi.famigliab.wear.ui.categoryColor
import com.fabiobassi.famigliab.wear.ui.categoryDisplayName

@Composable
fun BudgetingScreen(
    monthHeader: String,
    budget: BudgetUiState,
    fabColor: Color?,
    sabColor: Color?,
    onAddExpense: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val resolvedFabColor = fabColor ?: MaterialTheme.colorScheme.primary
    val resolvedSabColor = sabColor ?: MaterialTheme.colorScheme.tertiary

    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = {
            if (!LocalScrollCaptureInProgress.current) {
                ScrollIndicator(state = listState)
            }
        },
        edgeButton = {
            EdgeButton(
                onClick = onAddExpense,
                buttonSize = EdgeButtonSize.Medium,
                modifier = Modifier.scrollable(
                    listState,
                    orientation = Orientation.Vertical,
                    reverseDirection = true,
                    overscrollEffect = rememberOverscrollEffect(),
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                    )
                    Text(
                        text = stringResource(R.string.add_expense),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header", contentType = "header") {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(
                            ListHeaderDefaults.minimumTopListContentPadding,
                            ListHeaderDefaults.minimumBottomListContentPadding,
                        ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.budgeting),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (monthHeader.isNotEmpty()) {
                            Text(
                                text = monthHeader,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Generic income / expense summary card (pre-computed on phone)
            item(key = "summary", contentType = "summary_card") {
                TitleCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    title = {
                        Text(
                            text = budget.netFormatted,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (budget.isNetPositive) WearPositiveColor else MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    time = {
                        Text(
                            text = stringResource(R.string.monthly_net),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { budget.spendRatio },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "↑ ${budget.incomeCompact}",
                                style = MaterialTheme.typography.labelMedium,
                                color = WearPositiveColor,
                                maxLines = 1,
                            )
                            Text(
                                text = "↓ ${budget.expensesCompact}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            PersonDotAmount("Fab", budget.fabExpensesCompact, resolvedFabColor)
                            PersonDotAmount("Sab", budget.sabExpensesCompact, resolvedSabColor)
                        }
                    }
                }
            }

            // Current month payments list
            item(key = "payments_header", contentType = "subheader") {
                ListSubHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(
                            ListHeaderDefaults.minimumTopListContentPadding,
                            ListHeaderDefaults.minimumBottomListContentPadding,
                        ),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(stringResource(R.string.month_payments))
                }
            }

            if (budget.payments.isEmpty()) {
                item(key = "empty_payments", contentType = "empty") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                    ) {
                        Text(
                            text = stringResource(R.string.no_payments_recorded),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(
                    items = budget.payments,
                    key = { it.id },
                    contentType = { "payment_card" },
                ) { payment ->
                    PaymentCardItem(
                        payment = payment,
                        transformation = SurfaceTransformation(transformationSpec),
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    )
                }
            }
        }
    }
}

@Composable
private fun PaymentCardItem(
    payment: PaymentUiItem,
    transformation: SurfaceTransformation,
    modifier: Modifier = Modifier,
) {
    val categoryName = categoryDisplayName(payment.category)
    TitleCard(
        modifier = modifier,
        transformation = transformation,
        title = {
            Text(
                text = payment.description.ifBlank { categoryName },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        time = {
            Text(
                text = payment.dateFormatted,
                maxLines = 1,
            )
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(categoryColor(payment.category)),
                )
                Text(
                    text = "${payment.paidByLabel} · $categoryName",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = payment.amountFormatted,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PersonDotAmount(
    label: String,
    amountFormatted: String,
    dotColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = "$label $amountFormatted",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun BudgetingScreenPreview() {
    FamigliABWearTheme(useDynamicColor = false) {
        AppScaffold {
            BudgetingScreen(
                monthHeader = "Dec 2026",
                budget = BudgetUiState(
                    netFormatted = "+2549.50 €",
                    isNetPositive = true,
                    incomeCompact = "4.2k€",
                    expensesCompact = "1.7k€",
                    fabExpensesCompact = "980.25€",
                    sabExpensesCompact = "670.25€",
                    spendRatio = 0.39f,
                    payments = listOf(
                        PaymentUiItem("1", "Esselunga", "30 Dec", "64.20 €", "Fab", "CIBO"),
                        PaymentUiItem("2", "Pizzeria", "29 Dec", "38.00 €", "Sab", "RISTORAZIONE"),
                    ),
                ),
                fabColor = null,
                sabColor = null,
                onAddExpense = {},
            )
        }
    }
}
