package com.fabiobassi.famigliab.ui.features.settings

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatLegroomNormal
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.fabiobassi.famigliab.BuildConfig
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.SettingsDataStore
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ColorSettingDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ConfirmDeletePoopTrackerDataDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ConfirmImportPoopEntriesDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.DeleteAllBudgetingDataDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ImportPaymentsDialog
import com.fabiobassi.famigliab.file.ZipUtils
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ShareAppDataDialog
import com.github.doyaaaaaken.kotlincsv.dsl.csvWriter
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsScreen(
    paddingValues: PaddingValues
) {
    val context = LocalContext.current
    val settingsDataStore = remember { SettingsDataStore(context) }
    val fabColor by settingsDataStore.getColorFor("Fab").collectAsState(initial = "")
    val sabColor by settingsDataStore.getColorFor("Sab").collectAsState(initial = "")

    val versionName = BuildConfig.VERSION_NAME

    var showColorSettingDialog by remember { mutableStateOf(false) }
    var personToSetColorFor by remember { mutableStateOf<String?>(null) }
    var showImportPaymentCsvDialog by remember { mutableStateOf(false) }
    var showDeleteAllBudgetingDataDialog by remember { mutableStateOf(false) }
    var showImportPoopEntriesDialog by remember { mutableStateOf(false) }
    var showDeletePoopTrackerCsvDialog by remember { mutableStateOf(false) }
    var showDeleteDreamsCsvDialog by remember { mutableStateOf(false) }
    var showShareAppDataDialog by remember { mutableStateOf(false) }

    val errorSavingFileText: String = stringResource(R.string.error_saving_file)

    val saveAppDataLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        uri?.let { outputUri ->
            val sourceDir = File(context.getExternalFilesDir(null), "FamigliAB")
            val zipFile = File(context.cacheDir, "FamigliAB_backup.zip")
            if (ZipUtils.zipFolder(sourceDir, zipFile)) {
                try {
                    context.contentResolver.openOutputStream(outputUri)?.use { outputStream ->
                        zipFile.inputStream().copyTo(outputStream)
                    }
                    Toast.makeText(context, R.string.app_data_saved_successfully, Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, errorSavingFileText.format(e.message), Toast.LENGTH_LONG).show()
                } finally {
                    zipFile.delete()
                }
            } else {
                Toast.makeText(context, R.string.error_creating_zip_file, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importPoopEntriesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(it)
            var fileName: String? = null
            contentResolver.query(it, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val displayNameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (displayNameIndex != -1) {
                        fileName = cursor.getString(displayNameIndex)
                    }
                }
            }

            if (mimeType == "text/csv" || mimeType == "text/comma-separated-values" || fileName?.endsWith(".csv", ignoreCase = true) == true) {
                try {
                    context.contentResolver.openInputStream(it)?.use { inputStream ->
                        val poopFile =
                            File(context.getExternalFilesDir("FamigliAB/PoopTracker"), "poop_entries.csv")
                        FileOutputStream(poopFile).use { outputStream ->
                            inputStream.copyTo(outputStream)
                        }
                        Toast.makeText(context, "Poop entries imported successfully!", Toast.LENGTH_SHORT)
                            .show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Error importing poop entries: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                    e.printStackTrace()
                }
            } else {
                Toast.makeText(context, "Invalid file type. Please select a CSV file.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentPadding = PaddingValues(16.dp)
    ) {
        item {
            SettingsSection(title = "General", icon = Icons.Default.Settings) {
                PreferenceItem(
                    title = "Set Fab color",
                    icon = Icons.Default.ColorLens,
                    onClick = {
                        personToSetColorFor = "Fab"
                        showColorSettingDialog = true
                    },
                    trailing = { ColorPreview(fabColor) }
                )
                PreferenceDivider()
                PreferenceItem(
                    title = "Set Sab color",
                    icon = Icons.Default.ColorLens,
                    onClick = {
                        personToSetColorFor = "Sab"
                        showColorSettingDialog = true
                    },
                    trailing = { ColorPreview(sabColor) }
                )
                PreferenceDivider()
                PreferenceItem(
                    title = stringResource(R.string.share_app_data_zip),
                    icon = Icons.Default.Share,
                    onClick = { showShareAppDataDialog = true }
                )
            }
        }

        item {
            SettingsSection(title = "Budgeting", icon = Icons.Default.Analytics) {
                PreferenceItem(
                    title = "Import payment csv",
                    icon = Icons.Default.FileUpload,
                    onClick = { showImportPaymentCsvDialog = true }
                )
                PreferenceDivider()
                PreferenceItem(
                    title = "Delete all budgeting data",
                    titleColor = MaterialTheme.colorScheme.error,
                    icon = Icons.Default.DeleteForever,
                    iconColor = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteAllBudgetingDataDialog = true }
                )
            }
        }

        item {
            SettingsSection(title = "Poop tracker", icon = Icons.Default.AirlineSeatLegroomNormal) {
                PreferenceItem(
                    title = "Import poop_entries.csv",
                    icon = Icons.Default.FileUpload,
                    onClick = { showImportPoopEntriesDialog = true }
                )
                PreferenceDivider()
                PreferenceItem(
                    title = "Delete all data",
                    titleColor = MaterialTheme.colorScheme.error,
                    icon = Icons.Default.DeleteForever,
                    iconColor = MaterialTheme.colorScheme.error,
                    onClick = { showDeletePoopTrackerCsvDialog = true }
                )
            }
        }

        item {
            SettingsSection(title = "Dreams", icon = Icons.Default.Cloud) {
                PreferenceItem(
                    title = "Delete all dream data",
                    titleColor = MaterialTheme.colorScheme.error,
                    icon = Icons.Default.DeleteForever,
                    iconColor = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteDreamsCsvDialog = true }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Version $versionName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }

    // Dialogs logic
    if (showShareAppDataDialog) {
        val intentTitle = stringResource(R.string.share_file)
        ShareAppDataDialog(
            onDismissRequest = { showShareAppDataDialog = false },
            onShare = {
                val sourceDir = File(context.getExternalFilesDir(null), "FamigliAB")
                val zipFile = File(context.cacheDir, "FamigliAB_backup.zip")
                if (ZipUtils.zipFolder(sourceDir, zipFile)) {
                    val uri = FileProvider.getUriForFile(context, "com.fabiobassi.famigliab.fileprovider", zipFile)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                    }
                    context.startActivity(Intent.createChooser(intent, intentTitle))
                } else {
                    Toast.makeText(context, R.string.error_creating_zip_file, Toast.LENGTH_SHORT).show()
                }
            },
            onSaveToFiles = {
                saveAppDataLauncher.launch("FamigliAB_backup.zip")
            }
        )
    }

    if (showImportPoopEntriesDialog) {
        ConfirmImportPoopEntriesDialog(
            onDismissRequest = { showImportPoopEntriesDialog = false },
            onConfirm = {
                importPoopEntriesLauncher.launch(arrayOf("text/csv", "text/comma-separated-values"))
            },
        )
    }

    if (showImportPaymentCsvDialog) {
        ImportPaymentsDialog(onDismissRequest = { showImportPaymentCsvDialog = false })
    }

    if (showDeleteAllBudgetingDataDialog) {
        DeleteAllBudgetingDataDialog(onDismissRequest = {
            showDeleteAllBudgetingDataDialog = false
        })
    }

    if (showDeletePoopTrackerCsvDialog) {
        ConfirmDeletePoopTrackerDataDialog(
            onDismissRequest = { showDeletePoopTrackerCsvDialog = false },
            onConfirm = {
                try {
                    val poopFile = File(context.getExternalFilesDir("FamigliAB/PoopTracker"), "poop_entries.csv")
                    if (poopFile.exists()) {
                        poopFile.delete()
                        Toast.makeText(context, "Poop tracker data deleted successfully!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "No poop tracker data found.", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Error deleting poop tracker data: ${e.message}", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                }
            },
        )
    }

    if (showDeleteDreamsCsvDialog) {
        // We can reuse ConfirmDeletePoopTrackerDataDialog if we make it generic, 
        // or just use a simple one here. For now, I'll just implement it inline.
        AlertDialog(
            onDismissRequest = { showDeleteDreamsCsvDialog = false },
            title = { Text("Delete dream data?") },
            text = { Text("Are you sure you want to delete all dream entries? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    try {
                        val dreamsFile = File(context.getExternalFilesDir("FamigliAB/Dreams"), "dreams.csv")
                        if (dreamsFile.exists()) {
                            dreamsFile.delete()
                            Toast.makeText(context, "Dream data deleted successfully!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "No dream data found.", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error deleting dream data: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                    showDeleteDreamsCsvDialog = false
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDreamsCsvDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showColorSettingDialog) {
        personToSetColorFor?.let {
            ColorSettingDialog(
                person = it,
                onDismissRequest = { showColorSettingDialog = false },
            )
        }
    }
}
