package com.fabiobassi.famigliab.ui.features.poop_tracker

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.data.PoopEntry
import com.fabiobassi.famigliab.data.SettingsDataStore
import com.fabiobassi.famigliab.ui.components.appOnPositiveContainerColor
import com.fabiobassi.famigliab.ui.components.appPositiveContainerColor
import com.fabiobassi.famigliab.ui.features.poop_tracker.dialogs.DeleteConfirmationDialog
import com.fabiobassi.famigliab.ui.theme.FamigliABTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PoopEntryItem(
    entry: PoopEntry,
    onDelete: (PoopEntry) -> Unit,
) {
    val context = LocalContext.current
    val settingsDataStore = remember(context) { SettingsDataStore(context) }
    val personColorHex by settingsDataStore.getColorFor(entry.person.name)
        .collectAsState(initial = "")
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        DeleteConfirmationDialog(
            onConfirm = {
                onDelete(entry)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }

    val defaultColor = if (entry.person == Person.FAB) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val personColor = if (personColorHex.isNotEmpty()) {
        runCatching { Color(personColorHex.toColorInt()) }.getOrElse { defaultColor }
    } else {
        defaultColor
    }

    val isGood = entry.quality == "Good"
    val qualityBg = if (isGood) appPositiveContainerColor() else MaterialTheme.colorScheme.errorContainer
    val qualityFg = if (isGood) appOnPositiveContainerColor() else MaterialTheme.colorScheme.onErrorContainer
    val personLabel = if (entry.person == Person.FAB) "Fab" else "Sab"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .combinedClickable(
                onClick = {},
                onLongClick = { showDialog = true }
            ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(qualityBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGood) Icons.Default.SentimentSatisfiedAlt else Icons.Default.SentimentDissatisfied,
                    contentDescription = entry.quality,
                    tint = qualityFg,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.hour,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = entry.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                color = personColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(personColor)
                    )
                    Text(
                        text = personLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PoopEntryItemPreview() {
    FamigliABTheme(dynamicColor = false) {
        PoopEntryItem(
            entry = PoopEntry(
                date = "27/10/2025",
                hour = "12:00",
                quality = "Good",
                person = Person.FAB
            ),
            onDelete = {}
        )
    }
}
