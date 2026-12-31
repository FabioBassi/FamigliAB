package com.fabiobassi.famigliab.ui.features.miscellaneus.toyota_chr

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.ChrUsage
import com.fabiobassi.famigliab.ui.components.appOnPositiveContainerColor
import com.fabiobassi.famigliab.ui.components.appPositiveContainerColor

private enum class UsageFilter { ALL, LOGGED, UPCOMING }

@Composable
fun UsageTable(
    entries: List<ChrUsage>,
    onEntryClick: (ChrUsage) -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by rememberSaveable { mutableStateOf(UsageFilter.ALL) }
    val filteredEntries = remember(entries, filter) {
        when (filter) {
            UsageFilter.ALL -> entries
            UsageFilter.LOGGED -> entries.filter { it.actualKm != null }
            UsageFilter.UPCOMING -> entries.filter { it.actualKm == null }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filter == UsageFilter.ALL,
                onClick = { filter = UsageFilter.ALL },
                label = { Text(stringResource(R.string.chr_filter_all)) }
            )
            FilterChip(
                selected = filter == UsageFilter.LOGGED,
                onClick = { filter = UsageFilter.LOGGED },
                label = { Text(stringResource(R.string.chr_filter_logged)) }
            )
            FilterChip(
                selected = filter == UsageFilter.UPCOMING,
                onClick = { filter = UsageFilter.UPCOMING },
                label = { Text(stringResource(R.string.chr_filter_upcoming)) }
            )
        }

        Text(
            text = stringResource(R.string.chr_tap_week_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderText(text = "W", modifier = Modifier.weight(0.55f))
                    TableHeaderText(text = stringResource(R.string.date), modifier = Modifier.weight(1.1f))
                    TableHeaderText(text = stringResource(R.string.chr_expected), modifier = Modifier.weight(1.05f))
                    TableHeaderText(
                        text = stringResource(R.string.chr_actual),
                        modifier = Modifier.weight(1.05f),
                        color = MaterialTheme.colorScheme.primary
                    )
                    TableHeaderText(text = "Diff", modifier = Modifier.weight(1.15f))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                filteredEntries.forEachIndexed { idx, entry ->
                    val diff = entry.actualKm?.minus(entry.expectedKm)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEntryClick(entry) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableCellText(
                            text = entry.week.toString(),
                            modifier = Modifier.weight(0.55f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TableCellText(
                            text = entry.date,
                            modifier = Modifier.weight(1.1f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        TableCellText(
                            text = "${entry.expectedKm}",
                            modifier = Modifier.weight(1.05f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TableCellText(
                            text = entry.actualKm?.toString() ?: "—",
                            modifier = Modifier.weight(1.05f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (entry.actualKm != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (diff != null) {
                            val isOver = diff > 0
                            val badgeBg = if (isOver) MaterialTheme.colorScheme.errorContainer else appPositiveContainerColor()
                            val badgeFg = if (isOver) MaterialTheme.colorScheme.onErrorContainer else appOnPositiveContainerColor()
                            Surface(
                                modifier = Modifier
                                    .weight(1.15f)
                                    .padding(horizontal = 2.dp),
                                shape = RoundedCornerShape(50),
                                color = badgeBg
                            ) {
                                Text(
                                    text = if (isOver) "+$diff" else "$diff",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        } else {
                            TableCellText(
                                text = "—",
                                modifier = Modifier.weight(1.15f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (idx < filteredEntries.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TableHeaderText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = color
    )
}

@Composable
fun TableCellText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    fontWeight: FontWeight? = null,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        textAlign = TextAlign.Center,
        fontWeight = fontWeight,
        color = color
    )
}
