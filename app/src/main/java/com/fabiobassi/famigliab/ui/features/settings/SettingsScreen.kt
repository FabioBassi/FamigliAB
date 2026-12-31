package com.fabiobassi.famigliab.ui.features.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirlineSeatLegroomNormal
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.fabiobassi.famigliab.BuildConfig
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.SettingsDataStore
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarInfo
import com.fabiobassi.famigliab.data.calendar.GoogleCalendarBridge
import com.fabiobassi.famigliab.data.calendar.PersonalCalendarRepository
import com.fabiobassi.famigliab.data.calendar.parseHexColor
import com.fabiobassi.famigliab.ui.components.AdaptiveTwoColumnBlock
import com.fabiobassi.famigliab.ui.features.calendar.AddOrManageCalendarsDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ColorSettingDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ConfirmDeletePoopTrackerDataDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ConfirmImportPoopEntriesDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.DeleteAllBudgetingDataDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ImportPaymentsDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ManageShiftTemplatesDialog
import com.fabiobassi.famigliab.ui.features.settings.dialogs.SelectGoogleSyncCalendarDialog
import com.fabiobassi.famigliab.file.ZipUtils
import com.fabiobassi.famigliab.ui.features.settings.dialogs.ShareAppDataDialog
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsScreen(
    paddingValues: PaddingValues
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsDataStore = remember { SettingsDataStore(context) }
    val calendarRepository = remember { PersonalCalendarRepository.getInstance(context) }
    val calendarStore by calendarRepository.storeState.collectAsState()
    val fabColor by settingsDataStore.getColorFor("Fab").collectAsState(initial = "")
    val sabColor by settingsDataStore.getColorFor("Sab").collectAsState(initial = "")

    val versionName = BuildConfig.VERSION_NAME

    var showColorSettingDialog by remember { mutableStateOf(false) }
    var personToSetColorFor by remember { mutableStateOf<String?>(null) }
    var showImportPaymentCsvDialog by remember { mutableStateOf(false) }
    var showDeleteAllBudgetingDataDialog by remember { mutableStateOf(false) }
    var showImportPoopEntriesDialog by remember { mutableStateOf(false) }
    var showDeletePoopTrackerCsvDialog by remember { mutableStateOf(false) }
    var showShareAppDataDialog by remember { mutableStateOf(false) }
    var showManageShiftTemplatesDialog by remember { mutableStateOf(false) }
    var showManageCalendarsDialog by remember { mutableStateOf(false) }
    var showSelectSyncCalendarDialog by remember { mutableStateOf(false) }
    var pendingEnableSyncAfterSelection by remember { mutableStateOf(false) }
    var openManageCalendarsAfterPermission by remember { mutableStateOf(false) }
    var availableCalendars by remember { mutableStateOf<List<DeviceCalendarInfo>>(emptyList()) }

    val syncPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val readGranted = result[Manifest.permission.READ_CALENDAR] == true
        val writeGranted = result[Manifest.permission.WRITE_CALENDAR] == true
        if (openManageCalendarsAfterPermission && readGranted) {
            openManageCalendarsAfterPermission = false
            scope.launch {
                availableCalendars = GoogleCalendarBridge.queryCalendars(context)
                showManageCalendarsDialog = true
            }
        } else if (readGranted && writeGranted) {
            openManageCalendarsAfterPermission = false
            scope.launch {
                availableCalendars = GoogleCalendarBridge.queryCalendars(context)
                showSelectSyncCalendarDialog = true
            }
        } else {
            openManageCalendarsAfterPermission = false
        }
    }

    LaunchedEffect(showSelectSyncCalendarDialog, showManageCalendarsDialog) {
        if ((showSelectSyncCalendarDialog || showManageCalendarsDialog) && GoogleCalendarBridge.hasReadPermission(context)) {
            availableCalendars = GoogleCalendarBridge.queryCalendars(context)
        }
    }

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp)
    ) {
        item {
            AdaptiveTwoColumnBlock(
                horizontalSpacing = 16.dp,
                verticalSpacing = 4.dp,
                leftContent = {
                    SettingsSection(
                        title = stringResource(R.string.settings_general),
                        icon = Icons.Default.Settings
                    ) {
                        PreferenceItem(
                            title = stringResource(R.string.settings_set_fab_color),
                            icon = Icons.Default.ColorLens,
                            onClick = {
                                personToSetColorFor = "Fab"
                                showColorSettingDialog = true
                            },
                            trailing = { ColorPreview(fabColor) }
                        )
                        PreferenceDivider()
                        PreferenceItem(
                            title = stringResource(R.string.settings_set_sab_color),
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
                            subtitle = stringResource(R.string.settings_backup_subtitle),
                            icon = Icons.Default.Share,
                            onClick = { showShareAppDataDialog = true }
                        )
                    }

                    SettingsSection(
                        title = stringResource(R.string.settings_calendar_section),
                        icon = Icons.Default.CalendarMonth
                    ) {
                        PreferenceItem(
                            title = stringResource(R.string.settings_manage_standard_shifts),
                            subtitle = stringResource(
                                R.string.settings_manage_standard_shifts_subtitle,
                                calendarStore.templates.size
                            ),
                            icon = Icons.Default.WorkHistory,
                            onClick = { showManageShiftTemplatesDialog = true },
                            trailing = if (calendarStore.templates.isNotEmpty()) {
                                {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        calendarStore.templates.take(4).forEach { tpl ->
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(CutCornerShape(3.dp))
                                                    .background(parseHexColor(tpl.colorHex))
                                            )
                                        }
                                    }
                                }
                            } else {
                                null
                            }
                        )
                        PreferenceDivider()

                        val hiddenCount = calendarStore.syncConfig.hiddenCalendarIds.size
                        PreferenceItem(
                            title = stringResource(R.string.settings_visible_calendars),
                            subtitle = if (hiddenCount > 0) {
                                stringResource(R.string.settings_visible_calendars_subtitle_hidden, hiddenCount)
                            } else {
                                stringResource(R.string.settings_visible_calendars_subtitle_all)
                            },
                            icon = Icons.Default.VisibilityOff,
                            onClick = {
                                if (!GoogleCalendarBridge.hasReadPermission(context)) {
                                    openManageCalendarsAfterPermission = true
                                    syncPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                } else {
                                    showManageCalendarsDialog = true
                                }
                            }
                        )
                        PreferenceDivider()

                        val syncConfig = calendarStore.syncConfig
                        val syncSubtitle = if (syncConfig.syncShiftsToGoogle && syncConfig.targetGoogleCalendarId != null) {
                            stringResource(
                                R.string.settings_sync_shifts_google_subtitle_on,
                                syncConfig.targetGoogleCalendarName.ifBlank { "Google Calendar" },
                                syncConfig.targetGoogleAccountName
                            )
                        } else {
                            stringResource(R.string.settings_sync_shifts_google_subtitle_off)
                        }

                        val toggleSyncAction: (Boolean) -> Unit = { wantEnabled ->
                            if (wantEnabled) {
                                if (!GoogleCalendarBridge.hasFullCalendarPermission(context)) {
                                    pendingEnableSyncAfterSelection = true
                                    syncPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                } else if (syncConfig.targetGoogleCalendarId == null) {
                                    pendingEnableSyncAfterSelection = true
                                    showSelectSyncCalendarDialog = true
                                } else {
                                    scope.launch {
                                        calendarRepository.configureGoogleShiftSync(
                                            enabled = true,
                                            targetCalendar = null
                                        )
                                    }
                                }
                            } else {
                                scope.launch {
                                    calendarRepository.configureGoogleShiftSync(
                                        enabled = false,
                                        targetCalendar = null
                                    )
                                }
                            }
                        }

                        PreferenceItem(
                            title = stringResource(R.string.settings_sync_shifts_google),
                            subtitle = syncSubtitle,
                            icon = Icons.Default.CloudSync,
                            onClick = { toggleSyncAction(!syncConfig.syncShiftsToGoogle) },
                            trailing = {
                                Switch(
                                    checked = syncConfig.syncShiftsToGoogle,
                                    onCheckedChange = toggleSyncAction
                                )
                            }
                        )

                        PreferenceDivider()
                        PreferenceItem(
                            title = stringResource(R.string.settings_select_sync_calendar),
                            subtitle = if (syncConfig.targetGoogleCalendarId != null) {
                                "${syncConfig.targetGoogleCalendarName} (${syncConfig.targetGoogleAccountName})"
                            } else {
                                stringResource(R.string.settings_select_sync_calendar_none)
                            },
                            icon = Icons.Default.EventRepeat,
                            onClick = {
                                pendingEnableSyncAfterSelection = syncConfig.syncShiftsToGoogle
                                if (!GoogleCalendarBridge.hasFullCalendarPermission(context)) {
                                    syncPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                } else {
                                    showSelectSyncCalendarDialog = true
                                }
                            }
                        )

                        if (syncConfig.syncShiftsToGoogle && syncConfig.targetGoogleCalendarId != null) {
                            PreferenceDivider()
                            val syncedToastText = stringResource(R.string.settings_sync_completed)
                            PreferenceItem(
                                title = stringResource(R.string.settings_sync_now),
                                icon = Icons.Default.Sync,
                                onClick = {
                                    scope.launch {
                                        val ok = calendarRepository.syncAllShiftsNow()
                                        if (ok) {
                                            Toast.makeText(context, syncedToastText, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            )
                        }
                    }
                },
                rightContent = {
                    SettingsSection(
                        title = stringResource(R.string.budgeting),
                        icon = Icons.Default.Analytics
                    ) {
                        PreferenceItem(
                            title = stringResource(R.string.settings_import_payments),
                            icon = Icons.Default.FileUpload,
                            onClick = { showImportPaymentCsvDialog = true }
                        )
                        PreferenceDivider()
                        PreferenceItem(
                            title = stringResource(R.string.settings_delete_budgeting),
                            titleColor = MaterialTheme.colorScheme.error,
                            icon = Icons.Default.DeleteForever,
                            iconColor = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteAllBudgetingDataDialog = true }
                        )
                    }

                    SettingsSection(
                        title = stringResource(R.string.poop_tracker),
                        icon = Icons.Default.AirlineSeatLegroomNormal
                    ) {
                        PreferenceItem(
                            title = stringResource(R.string.settings_import_poop),
                            icon = Icons.Default.FileUpload,
                            onClick = { showImportPoopEntriesDialog = true }
                        )
                        PreferenceDivider()
                        PreferenceItem(
                            title = stringResource(R.string.settings_delete_poop),
                            titleColor = MaterialTheme.colorScheme.error,
                            icon = Icons.Default.DeleteForever,
                            iconColor = MaterialTheme.colorScheme.error,
                            onClick = { showDeletePoopTrackerCsvDialog = true }
                        )
                    }
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.settings_version, versionName),
                style = MaterialTheme.typography.labelSmall,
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

    if (showColorSettingDialog) {
        personToSetColorFor?.let {
            ColorSettingDialog(
                person = it,
                onDismissRequest = { showColorSettingDialog = false },
            )
        }
    }

    if (showManageShiftTemplatesDialog) {
        ManageShiftTemplatesDialog(
            templates = calendarStore.templates,
            onUpsertTemplate = { tpl ->
                scope.launch { calendarRepository.upsertTemplate(tpl) }
            },
            onDeleteTemplate = { id ->
                scope.launch { calendarRepository.deleteTemplate(id) }
            },
            onAddPresets = {
                scope.launch { calendarRepository.addDefaultPresetTemplates() }
            },
            onDismissRequest = { showManageShiftTemplatesDialog = false }
        )
    }

    if (showManageCalendarsDialog) {
        AddOrManageCalendarsDialog(
            calendars = availableCalendars,
            hiddenCalendarIds = calendarStore.syncConfig.hiddenCalendarIds,
            onToggleCalendarVisible = { calendar, visible ->
                scope.launch {
                    if (visible && (!calendar.isVisibleInSystem || !calendar.syncEvents)) {
                        GoogleCalendarBridge.enableCalendarSyncAndVisibility(context, calendar.id)
                        availableCalendars = GoogleCalendarBridge.queryCalendars(context)
                    }
                    calendarRepository.setCalendarVisibleInApp(calendar.id, visible)
                }
            },
            onCreateNewCalendar = { name, colorHex, onDone ->
                scope.launch {
                    val argb = parseHexColor(colorHex).toArgb()
                    val newId = GoogleCalendarBridge.createLocalCalendar(context, name, argb)
                    if (newId != null) {
                        calendarRepository.setCalendarVisibleInApp(newId, true)
                        availableCalendars = GoogleCalendarBridge.queryCalendars(context)
                        onDone(true)
                    } else {
                        onDone(false)
                    }
                }
            },
            onDismissRequest = { showManageCalendarsDialog = false },
            initialTab = 1
        )
    }

    if (showSelectSyncCalendarDialog) {
        SelectGoogleSyncCalendarDialog(
            calendars = availableCalendars,
            selectedCalendarId = calendarStore.syncConfig.targetGoogleCalendarId,
            onSelectCalendar = { chosen ->
                scope.launch {
                    val enableSync = pendingEnableSyncAfterSelection || calendarStore.syncConfig.syncShiftsToGoogle
                    calendarRepository.configureGoogleShiftSync(
                        enabled = enableSync,
                        targetCalendar = chosen
                    )
                    pendingEnableSyncAfterSelection = false
                    showSelectSyncCalendarDialog = false
                }
            },
            onDismissRequest = {
                pendingEnableSyncAfterSelection = false
                showSelectSyncCalendarDialog = false
            }
        )
    }
}
