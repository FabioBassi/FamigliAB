package com.fabiobassi.famigliab.wear.ui.screens

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ButtonDefaults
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
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import com.fabiobassi.famigliab.wear.ChrUiState
import com.fabiobassi.famigliab.wear.R
import com.fabiobassi.famigliab.wear.theme.FamigliABWearTheme
import com.fabiobassi.famigliab.wear.theme.WearPositiveColor

/**
 * Distilled Toyota C-HR odometer view: latest km & plan delta hero card,
 * optional next pending week action button, and an EdgeButton to log km.
 */
@Composable
fun ChrUsageScreen(
    chr: ChrUiState,
    onLogKm: () -> Unit,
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
                onClick = onLogKm,
                buttonSize = EdgeButtonSize.Medium,
                enabled = chr.nextPendingWeek != null || chr.latestWeek != null,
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
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(CompactButtonDefaults.SmallIconSize),
                    )
                    Text(
                        text = stringResource(R.string.chr_log_km),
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
                    Text(
                        text = stringResource(R.string.chr_usage),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            item(key = "summary", contentType = "summary_card") {
                val delta = chr.deltaKmFormatted
                TitleCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(CardDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    title = {
                        Text(
                            text = if (chr.hasData) chr.latestKmFormatted else stringResource(R.string.chr_no_data),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    },
                    time = if (delta != null) {
                        {
                            Text(
                                text = delta,
                                color = if (chr.isUnderOrOnPlan) WearPositiveColor else MaterialTheme.colorScheme.error,
                                maxLines = 1,
                            )
                        }
                    } else {
                        null
                    },
                    subtitle = {
                        Text(
                            text = if (chr.latestWeek != null && chr.latestDate != null) {
                                stringResource(R.string.chr_week_label, chr.latestWeek, chr.latestDate)
                            } else {
                                stringResource(R.string.chr_latest_km)
                            },
                            maxLines = 1,
                        )
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { chr.progressRatio },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(R.string.chr_expected_km, chr.expectedKmFormatted),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (chr.nextPendingWeek != null && chr.nextPendingDate != null) {
                item(key = "next_week", contentType = "next_week_button") {
                    FilledTonalButton(
                        onClick = onLogKm,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.chr_next_week, chr.nextPendingWeek),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        secondaryLabel = {
                            Text(
                                text = chr.nextPendingExpectedKmFormatted
                                    ?.let { "${chr.nextPendingDate} · $it" }
                                    ?: chr.nextPendingDate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
private fun ChrUsageScreenPreview() {
    FamigliABWearTheme(useDynamicColor = false) {
        AppScaffold {
            ChrUsageScreen(
                chr = ChrUiState(
                    hasData = true,
                    latestWeek = 58,
                    latestDate = "26/12/26",
                    latestKmFormatted = "23,450 km",
                    expectedKmFormatted = "24,428 km",
                    deltaKmFormatted = "-978 km",
                    isUnderOrOnPlan = true,
                    progressRatio = 0.26f,
                    nextPendingWeek = 59,
                    nextPendingDate = "02/01/27",
                    nextPendingExpectedKmFormatted = "24,857 km",
                    initialInputKm = "23450",
                ),
                onLogKm = {},
            )
        }
    }
}
