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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AirlineSeatLegroomNormal
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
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
import com.fabiobassi.famigliab.wear.CalendarUiState
import com.fabiobassi.famigliab.wear.ChrUiState
import com.fabiobassi.famigliab.wear.PoopUiState
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.WearUiState
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme
import com.fabiobassi.famigliab.wear.theme.WearPositiveColor

/**
 * Lightweight Wear OS Material 3 sections menu.
 * Displays each app section with a single glanceable metric and a bottom Sync EdgeButton.
 */
@Composable
fun HomeScreen(
    uiState: WearUiState,
    onOpenBudgeting: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenPoopTracker: () -> Unit,
    onOpenChrUsage: () -> Unit,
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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        SyncStatusLine(
                            isPhoneConnected = uiState.isPhoneConnected,
                            pendingCount = uiState.pendingCount,
                            updatedAtFormatted = uiState.updatedAtFormatted,
                        )
                    }
                }
            }

            item(key = "section_budgeting", contentType = "section_button") {
                val budget = uiState.budget
                val secondaryText = if (uiState.updatedAtMillis > 0L) budget.netFormatted else "—"
                val secondaryColor = when {
                    uiState.updatedAtMillis == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                    budget.isNetPositive -> WearPositiveColor
                    else -> MaterialTheme.colorScheme.error
                }
                SectionMenuButton(
                    title = stringResource(R.string.budgeting),
                    summary = secondaryText,
                    summaryColor = secondaryColor,
                    icon = Icons.Default.AccountBalanceWallet,
                    onClick = onOpenBudgeting,
                    transformation = SurfaceTransformation(transformationSpec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                )
            }

            item(key = "section_calendar", contentType = "section_button") {
                val calendar = uiState.calendar
                val summary = when {
                    uiState.updatedAtMillis == 0L -> "—"
                    calendar.todaySummary.isNotBlank() -> calendar.todaySummary
                    else -> stringResource(R.string.calendar_free_today)
                }
                SectionMenuButton(
                    title = stringResource(R.string.calendar),
                    summary = summary,
                    summaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    icon = Icons.Default.CalendarMonth,
                    onClick = onOpenCalendar,
                    transformation = SurfaceTransformation(transformationSpec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                )
            }

            item(key = "section_poop", contentType = "section_button") {
                val poop = uiState.poopTracker
                val summary = if (uiState.updatedAtMillis > 0L) {
                    "${poop.monthTotal} · ${poop.goodQualityPercent}%"
                } else {
                    "—"
                }
                SectionMenuButton(
                    title = stringResource(R.string.poop_tracker),
                    summary = summary,
                    summaryColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    icon = Icons.Default.AirlineSeatLegroomNormal,
                    onClick = onOpenPoopTracker,
                    transformation = SurfaceTransformation(transformationSpec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                )
            }

            item(key = "section_chr", contentType = "section_button") {
                val chr = uiState.chrUsage
                val summary = if (chr.hasData) {
                    chr.deltaKmFormatted?.let { "${chr.latestKmFormatted} ($it)" }
                        ?: chr.latestKmFormatted
                } else {
                    stringResource(R.string.chr_no_data)
                }
                val summaryColor = when {
                    !chr.hasData -> MaterialTheme.colorScheme.onSurfaceVariant
                    chr.isUnderOrOnPlan -> WearPositiveColor
                    else -> MaterialTheme.colorScheme.error
                }
                SectionMenuButton(
                    title = stringResource(R.string.chr_usage),
                    summary = summary,
                    summaryColor = summaryColor,
                    icon = Icons.Default.DirectionsCar,
                    onClick = onOpenChrUsage,
                    transformation = SurfaceTransformation(transformationSpec),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                )
            }
        }
    }
}

@Composable
private fun SectionMenuButton(
    title: String,
    summary: String,
    summaryColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    transformation: SurfaceTransformation,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        transformation = transformation,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        },
        label = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        secondaryLabel = {
            Text(
                text = summary,
                color = summaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun SyncStatusLine(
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
        updatedAtFormatted.isNotEmpty() -> updatedAtFormatted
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
                        netFormatted = "+2,549.50 €",
                        isNetPositive = true,
                    ),
                    calendar = CalendarUiState(
                        todaySummary = "Morning · 07:00 – 15:00",
                        todayCount = 2,
                    ),
                    poopTracker = PoopUiState(
                        monthTotal = 43,
                        goodQualityPercent = 88,
                    ),
                    chrUsage = ChrUiState(
                        hasData = true,
                        latestKmFormatted = "23,450 km",
                        deltaKmFormatted = "-978 km",
                        isUnderOrOnPlan = true,
                    ),
                    isPhoneConnected = true,
                ),
                onOpenBudgeting = {},
                onOpenCalendar = {},
                onOpenPoopTracker = {},
                onOpenChrUsage = {},
                onSyncNow = {},
            )
        }
    }
}
