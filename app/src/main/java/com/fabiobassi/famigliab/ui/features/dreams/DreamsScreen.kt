package com.fabiobassi.famigliab.ui.features.dreams

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.DreamEntry
import com.fabiobassi.famigliab.ui.features.dreams.components.DreamCalendar
import com.fabiobassi.famigliab.ui.features.dreams.components.DreamItem
import com.fabiobassi.famigliab.ui.features.dreams.dialogs.AddEditDreamDialog
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DreamsScreen(
    paddingValues: PaddingValues,
    viewModel: DreamsViewModel = viewModel(factory = DreamsViewModel.Factory)
) {
    val dreamEntries by viewModel.dreamEntries.collectAsState()
    val filteredDreams by viewModel.filteredDreams.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var dreamToEdit by remember { mutableStateOf<DreamEntry?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            item {
                DreamCalendar(
                    selectedDate = selectedDate,
                    onDateSelected = { viewModel.selectDate(it) },
                    hasDreams = { date ->
                        val dateString = SimpleDateFormat("dd/MM/yyyy", Locale.US).format(date)
                        dreamEntries.any { it.date == dateString }
                    }
                )
            }

            item {
                Text(
                    text = stringResource(R.string.dreams),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (filteredDreams.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_dreams_day),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(filteredDreams) { dream ->
                    DreamItem(
                        entry = dream,
                        onEdit = { dreamToEdit = dream },
                        onDelete = { viewModel.deleteDream(dream) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_dream))
        }
    }

    if (showAddDialog) {
        AddEditDreamDialog(
            onDismiss = { showAddDialog = false },
            onSave = {
                viewModel.addOrUpdateDream(it)
                showAddDialog = false
            }
        )
    }

    if (dreamToEdit != null) {
        AddEditDreamDialog(
            entry = dreamToEdit,
            onDismiss = { dreamToEdit = null },
            onSave = {
                viewModel.addOrUpdateDream(it, dreamToEdit)
                dreamToEdit = null
            }
        )
    }
}
