package com.fabiobassi.famigliab.wear.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AirlineSeatLegroomNormal
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppCard
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.CardDefaults
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.LinearProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.fabiobassi.famigliab.wear.BudgetUiState
import com.fabiobassi.famigliab.wear.ChrUiState
import com.fabiobassi.famigliab.wear.PoopUiState
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.WearUiState
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme
import com.fabiobassi.famigliab.wear.theme.WearPositiveColor

@Composable
fun HomeScreen(
    uiState: WearUiState,
    onOpenBudgeting: () -> Unit,
    onOpenPoopTracker: () -> Unit,
    onOpenChrUsage: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddPoop: () -> Unit,
    onSyncNow: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        scrollIndicator = {
            if (!LocalScrollCaptureInProgress.current) {
                ScrollIndicator(state = listState)
            }
        },
        edgeButton = {
            EdgeButton(
                onClick = onSyncNow,
                buttonSize = EdgeButtonSize.Small,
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
                        imageVector = Icons.Default.Sync,
                        contentDescription = stringResource(R.string.sync_now),
                        modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                    )
                    Text(
                        text = if (uiState.isSyncing) {
                            stringResource(R.string.sync_syncing)
                        } else {
                            stringResource(R.string.sync_now)
                        },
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
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        SyncStatusRow(
                            isPhoneConnected = uiState.isPhoneConnected,
                            pendingCount = uiState.pendingCount,
                            updatedAtFormatted = uiState.updatedAtFormatted,
                        )
                    }
                }
            }

            // 1. Budgeting hero summary card
            item(key = "budget_card", contentType = "app_card") {
                val budget = uiState.budget
                AppCard(
                    onClick = onOpenBudgeting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    appImage = {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(CardDefaults.AppImageSize),
                        )
                    },
                    appName = {
                        Text(
                            text = stringResource(R.string.budgeting),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    time = {
                        if (uiState.monthHeader.isNotEmpty()) {
                            Text(text = uiState.monthHeader, maxLines = 1)
                        }
                    },
                    title = {
                        Text(
                            text = budget.netFormatted,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (budget.isNetPositive) WearPositiveColor else MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${budget.expensesCompact} / ${budget.incomeCompact}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        LinearProgressIndicator(
                            progress = { budget.spendRatio },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Quick Add Expressive ButtonGroup
            item(key = "quick_add_group", contentType = "button_group") {
                val expenseInteraction = remember { MutableInteractionSource() }
                val poopInteraction = remember { MutableInteractionSource() }
                ButtonGroup(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                ) {
                    Button(
                        onClick = onQuickAddExpense,
                        interactionSource = expenseInteraction,
                        modifier = Modifier
                            .weight(1.15f)
                            .animateWidth(expenseInteraction),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = stringResource(R.string.expenses),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = onQuickAddPoop,
                        interactionSource = poopInteraction,
                        modifier = Modifier
                            .weight(0.85f)
                            .animateWidth(poopInteraction),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(R.string.add_poop_short),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            // 2. Poop Tracker glance card
            item(key = "poop_card", contentType = "app_card") {
                val poop = uiState.poopTracker
                AppCard(
                    onClick = onOpenPoopTracker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    appImage = {
                        Icon(
                            imageVector = Icons.Default.AirlineSeatLegroomNormal,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(CardDefaults.AppImageSize),
                        )
                    },
                    appName = {
                        Text(
                            text = stringResource(R.string.poop_tracker),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    time = {
                        Text(
                            text = stringResource(R.string.poop_good_pct, poop.goodQualityPercent),
                            maxLines = 1,
                        )
                    },
                    title = {
                        Text(
                            text = "Fab ${poop.monthFabCount} · Sab ${poop.monthSabCount}",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                ) {
                    Text(
                        text = "${stringResource(R.string.poop_this_year)}: ${poop.yearTotal}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 3. Toyota C-HR glance card
            item(key = "chr_card", contentType = "app_card") {
                val chr = uiState.chrUsage
                val kmText = if (chr.hasData) chr.latestKmFormatted else stringResource(R.string.chr_no_data)
                AppCard(
                    onClick = onOpenChrUsage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    appImage = {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(CardDefaults.AppImageSize),
                        )
                    },
                    appName = {
                        Text(
                            text = stringResource(R.string.chr_usage),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    title = {
                        Text(
                            text = kmText,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                ) {
                    val delta = chr.deltaKmFormatted
                    if (delta != null) {
                        Text(
                            text = "$delta ${stringResource(R.string.chr_vs_plan)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatusRow(
    isPhoneConnected: Boolean,
    pendingCount: Int,
    updatedAtFormatted: String,
) {
    val dotColor = when {
        pendingCount > 0 -> MaterialTheme.colorScheme.tertiary
        isPhoneConnected -> WearPositiveColor
        else -> MaterialTheme.colorScheme.outline
    }
    val statusText = when {
        pendingCount > 0 -> stringResource(R.string.sync_pending, pendingCount)
        updatedAtFormatted.isNotEmpty() -> stringResource(R.string.sync_updated_at, updatedAtFormatted)
        isPhoneConnected -> stringResource(R.string.sync_connected)
        else -> stringResource(R.string.sync_never)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun HomeScreenPreview() {
    FamigliABWearTheme(useDynamicColor = false) {
        AppScaffold {
            HomeScreen(
                uiState = WearUiState(
                    updatedAtMillis = 1L,
                    updatedAtFormatted = "10:05",
                    monthHeader = "Dec 2026",
                    budget = BudgetUiState(
                        netFormatted = "+2549.50 €",
                        isNetPositive = true,
                        incomeCompact = "4.2k€",
                        expensesCompact = "1.7k€",
                        fabExpensesCompact = "980.25€",
                        sabExpensesCompact = "670.25€",
                        spendRatio = 0.39f,
                    ),
                    poopTracker = PoopUiState(
                        monthTotal = 43,
                        monthFabCount = 24,
                        monthSabCount = 19,
                        yearTotal = 590,
                        goodQualityPercent = 88,
                        goodQualityRatio = 0.88f,
                    ),
                    chrUsage = ChrUiState(
                        hasData = true,
                        latestWeek = 58,
                        latestDate = "26/12/26",
                        latestKmFormatted = "23,450 km",
                        expectedKmFormatted = "24,428 km",
                        deltaKmFormatted = "-978 km",
                        isUnderOrOnPlan = true,
                        progressRatio = 0.26f,
                    ),
                    isPhoneConnected = true,
                ),
                onOpenBudgeting = {},
                onOpenPoopTracker = {},
                onOpenChrUsage = {},
                onQuickAddExpense = {},
                onQuickAddPoop = {},
                onSyncNow = {},
            )
        }
    }
}
