package com.fabiobassi.famigliab.ui.features.calendar

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabiobassi.famigliab.R
import com.fabiobassi.famigliab.data.calendar.AssignedShift
import com.fabiobassi.famigliab.data.calendar.DayScheduleSnapshot
import com.fabiobassi.famigliab.data.calendar.DeviceCalendarEvent
import com.fabiobassi.famigliab.data.calendar.GoogleCalendarBridge
import com.fabiobassi.famigliab.data.calendar.LinkedOnCallInterval
import com.fabiobassi.famigliab.data.calendar.MonthlyHoursRecap
import com.fabiobassi.famigliab.data.calendar.OnCallShift
import com.fabiobassi.famigliab.data.calendar.PersonalCalendarStoreData
import com.fabiobassi.famigliab.data.calendar.ShiftStatusTag
import com.fabiobassi.famigliab.data.calendar.ShiftTemplate
import com.fabiobassi.famigliab.data.calendar.borderColorOrNull
import com.fabiobassi.famigliab.data.calendar.contrastingContentColor
import com.fabiobassi.famigliab.data.calendar.formatDurationHoursMinutes
import com.fabiobassi.famigliab.data.calendar.parseHexColor
import com.fabiobassi.famigliab.ui.features.budgeting.dialogs.MonthSelectionPickerDialog
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PersonalCalendarScreen(
    paddingValues: PaddingValues,
    viewModel: PersonalCalendarViewModel = viewModel()
) {
    val storeState by viewModel.storeState.collectAsState()
    val displayedYearMonth by viewModel.displayedYearMonth.collectAsState()
    val hasCalendarPermission by viewModel.hasCalendarPermission.collectAsState()
    val calendars by viewModel.calendars.collectAsState()
    val loadedEvents by viewModel.loadedEvents.collectAsState()
    val monthlyRecap by viewModel.monthlyRecap.collectAsState()
    val isQuickStampMode by viewModel.isQuickStampMode.collectAsState()
    val selectedQuickTemplateId by viewModel.selectedQuickTemplateId.collectAsState()

    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = PersonalCalendarViewModel.INITIAL_MONTH_PAGE,
        pageCount = { PersonalCalendarViewModel.TOTAL_MONTH_PAGES }
    )

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var peekSelectedKey by remember { mutableStateOf<Pair<Int, LocalDate>?>(null) } // (page, date)
    var selectedDayForDetails by remember { mutableStateOf<LocalDate?>(null) }
    var showMonthPickerDialog by remember { mutableStateOf(false) }
    var showHoursRecapDialog by remember { mutableStateOf(false) }
    var showAddCalendarDialog by remember { mutableStateOf(false) }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var addEventInitialDate by remember { mutableStateOf(LocalDate.now()) }
    var openAddEventAfterPermission by remember { mutableStateOf(false) }

    val writableCalendars = remember(calendars) {
        calendars.filter { it.isWritable }
    }

    val resolveInitialEventDate: () -> LocalDate = {
        peekSelectedKey?.second
            ?: if (displayedYearMonth == YearMonth.now()) LocalDate.now() else displayedYearMonth.atDay(1)
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val readGranted = result[Manifest.permission.READ_CALENDAR] == true
        val writeGranted = result[Manifest.permission.WRITE_CALENDAR] == true
        viewModel.refreshPermissionAndCalendars()
        if (readGranted && writeGranted && openAddEventAfterPermission) {
            addEventInitialDate = resolveInitialEventDate()
            peekSelectedKey = null
            showAddEventDialog = true
        }
        openAddEventAfterPermission = false
    }

    // Refresh calendars & events whenever user returns to the app (e.g. after adding a Google Account)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionAndCalendars(pullFromCloud = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Sync VerticalPager settled page -> ViewModel displayedYearMonth
    LaunchedEffect(pagerState.settledPage) {
        val ym = viewModel.yearMonthForPage(pagerState.settledPage)
        viewModel.setDisplayedYearMonth(ym)
    }

    // Dismiss small day peek popover when swiping months or activating Quick Assign mode
    LaunchedEffect(pagerState.isScrollInProgress, isQuickStampMode) {
        if (pagerState.isScrollInProgress || isQuickStampMode) {
            peekSelectedKey = null
        }
    }

    val onDayTapped: (Int, LocalDate) -> Unit = { page, date ->
        if (isQuickStampMode) {
            viewModel.handleQuickStampOnDay(date)
        } else {
            val key = page to date
            peekSelectedKey = if (peekSelectedKey == key) null else key
        }
    }

    val onDayLongPressed: (LocalDate) -> Unit = { date ->
        peekSelectedKey = null
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedDayForDetails = date
    }

    val scrollToYearMonth: (YearMonth) -> Unit = { targetYm ->
        val targetPage = viewModel.pageForYearMonth(targetYm)
        scope.launch {
            if (kotlin.math.abs(targetPage - pagerState.currentPage) <= 3) {
                pagerState.animateScrollToPage(targetPage)
            } else {
                pagerState.scrollToPage(targetPage)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalendarTopNavigationBar(
                displayedYearMonth = displayedYearMonth,
                monthlyRecap = monthlyRecap,
                onMonthTitleClick = { showMonthPickerDialog = true },
                onPreviousMonthClick = { scrollToYearMonth(displayedYearMonth.minusMonths(1)) },
                onNextMonthClick = { scrollToYearMonth(displayedYearMonth.plusMonths(1)) },
                onOpenRecapClick = { showHoursRecapDialog = true },
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp)
            )

            if (!hasCalendarPermission) {
                CalendarPermissionBanner(
                    onGrantClick = {
                        calendarPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_CALENDAR,
                                Manifest.permission.WRITE_CALENDAR
                            )
                        )
                    },
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Full-bleed vertical-swiping month grid occupying almost the entire section screen
            VerticalSwipingMonthCalendar(
                pagerState = pagerState,
                yearMonthForPage = viewModel::yearMonthForPage,
                storeState = storeState,
                loadedEvents = loadedEvents,
                peekSelectedKey = peekSelectedKey,
                onDismissPeek = { peekSelectedKey = null },
                onOpenFullDetailsFromPeek = { date ->
                    peekSelectedKey = null
                    selectedDayForDetails = date
                },
                onDayClick = onDayTapped,
                onDayLongClick = onDayLongPressed,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
            )
        }

        // Floating controls at BottomEnd: Quick Assign Mode FAB + Add Calendar (+) FAB
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = isQuickStampMode,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                FloatingQuickShiftPalette(
                    templates = storeState.templates,
                    selectedTemplateId = selectedQuickTemplateId,
                    onSelectTemplate = viewModel::selectQuickStampTemplate
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isQuickStampMode) {
                    FloatingActionButton(
                        onClick = viewModel::toggleQuickStampMode,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(R.string.calendar_quick_stamp_Done)
                        )
                    }
                } else {
                    SmallFloatingActionButton(
                        onClick = viewModel::toggleQuickStampMode,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditCalendar,
                            contentDescription = stringResource(R.string.calendar_quick_stamp_mode)
                        )
                    }
                    FloatingActionButton(
                        onClick = {
                            if (!GoogleCalendarBridge.hasFullCalendarPermission(context)) {
                                openAddEventAfterPermission = true
                                calendarPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_CALENDAR,
                                        Manifest.permission.WRITE_CALENDAR
                                    )
                                )
                            } else {
                                viewModel.refreshPermissionAndCalendars()
                                addEventInitialDate = resolveInitialEventDate()
                                peekSelectedKey = null
                                showAddEventDialog = true
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.day_details_add_event)
                        )
                    }
                }
            }
        }
    }

    // Monthly Worked Hours Recap Dialog (called from the top bar pill)
    if (showHoursRecapDialog) {
        MonthlyHoursRecapDialog(
            recap = monthlyRecap,
            onDismissRequest = { showHoursRecapDialog = false }
        )
    }

    // Month/Year Jump Dialog
    if (showMonthPickerDialog) {
        MonthSelectionPickerDialog(
            onDismissRequest = { showMonthPickerDialog = false },
            onConfirm = { year, monthZeroBased ->
                val target = YearMonth.of(year, (monthZeroBased + 1).coerceIn(1, 12))
                scrollToYearMonth(target)
                showMonthPickerDialog = false
            }
        )
    }

    // Add Calendar Event Dialog (triggered by + FAB)
    if (showAddEventDialog) {
        AddUserCalendarEventDialog(
            date = addEventInitialDate,
            writableCalendars = writableCalendars,
            onManageCalendarsRequest = {
                showAddEventDialog = false
                showAddCalendarDialog = true
            },
            onConfirm = { calId, title, desc, loc, startDt, endDt, allDay, rrule, reminders ->
                viewModel.addUserCalendarEvent(calId, title, desc, loc, startDt, endDt, allDay, rrule, reminders)
                showAddEventDialog = false
            },
            onDismissRequest = { showAddEventDialog = false }
        )
    }

    // Add / Manage Google Account & Local Calendars Dialog
    if (showAddCalendarDialog) {
        AddOrManageCalendarsDialog(
            calendars = calendars,
            hiddenCalendarIds = storeState.syncConfig.hiddenCalendarIds,
            onToggleCalendarVisible = viewModel::setCalendarVisible,
            onCreateNewCalendar = viewModel::createNewCalendar,
            onDismissRequest = { showAddCalendarDialog = false }
        )
    }

    // Day Details Dialog (triggered by long-pressing any day on the calendar)
    selectedDayForDetails?.let { activeDate ->
        val daySnapshot = remember(activeDate, displayedYearMonth, storeState, loadedEvents) {
            buildSingleDaySnapshot(
                date = activeDate,
                displayedMonth = displayedYearMonth,
                store = storeState,
                events = loadedEvents
            )
        }

        DayDetailsDialog(
            snapshot = daySnapshot,
            templates = storeState.templates,
            writableCalendars = writableCalendars,
            onAssignTemplate = { tpl ->
                viewModel.assignTemplateToDate(activeDate, tpl, replaceExisting = false)
            },
            onUpsertShift = viewModel::upsertAssignedShift,
            onUpdateShiftTag = viewModel::updateShiftStatusTag,
            onDeleteShift = viewModel::deleteAssignedShift,
            onAddCalendarEvent = viewModel::addUserCalendarEvent,
            onUpdateCalendarEvent = viewModel::updateUserCalendarEvent,
            onDeleteCalendarEvent = viewModel::deleteUserCalendarEvent,
            onDismissRequest = { selectedDayForDetails = null }
        )
    }
}

@Composable
private fun CalendarTopNavigationBar(
    displayedYearMonth: YearMonth,
    monthlyRecap: MonthlyHoursRecap,
    onMonthTitleClick: () -> Unit,
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onOpenRecapClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val locale: Locale = configuration.locales[0] ?: Locale.US
    val monthTitle = remember(displayedYearMonth, locale) {
        displayedYearMonth.format(DateTimeFormatter.ofPattern("MMMM", locale))
            .replaceFirstChar { it.titlecase(locale) }
    }
    val yearTitle = remember(displayedYearMonth) {
        displayedYearMonth.year.toString()
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onPreviousMonthClick,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Previous month"
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(onClick = onMonthTitleClick)
                    .padding(vertical = 6.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = monthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = yearTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            // Monthly Hours Recap dialog trigger pill
            Surface(
                onClick = onOpenRecapClick,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.calendar_recap_button_label,
                            formatDurationHoursMinutes(monthlyRecap.totalCountedMinutes)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            IconButton(
                onClick = onNextMonthClick,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Next month"
                )
            }
        }
    }
}

@Composable
private fun FloatingQuickShiftPalette(
    templates: List<ShiftTemplate>,
    selectedTemplateId: String?,
    onSelectTemplate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        if (templates.isEmpty()) {
            Text(
                text = stringResource(R.string.calendar_quick_stamp_empty),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(templates, key = { it.id }) { tpl ->
                    val shiftColor = parseHexColor(tpl.colorHex)
                    val isSelected = tpl.id == selectedTemplateId
                    Surface(
                        onClick = { onSelectTemplate(tpl.id) },
                        shape = CutCornerShape(6.dp),
                        color = shiftColor,
                        contentColor = contrastingContentColor(shiftColor),
                        border = if (isSelected) {
                            BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = tpl.shortCode,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = tpl.name,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                item {
                    val isEraser = selectedTemplateId == PersonalCalendarViewModel.ERASER_TEMPLATE_ID
                    Surface(
                        onClick = { onSelectTemplate(PersonalCalendarViewModel.ERASER_TEMPLATE_ID) },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        border = if (isEraser) {
                            BorderStroke(2.dp, MaterialTheme.colorScheme.error)
                        } else {
                            null
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.calendar_quick_stamp_eraser),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarPermissionBanner(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.calendar_permission_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = stringResource(R.string.calendar_permission_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
            Button(
                onClick = onGrantClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.calendar_grant_permission),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun VerticalSwipingMonthCalendar(
    pagerState: PagerState,
    yearMonthForPage: (Int) -> YearMonth,
    storeState: PersonalCalendarStoreData,
    loadedEvents: List<DeviceCalendarEvent>,
    peekSelectedKey: Pair<Int, LocalDate>?,
    onDismissPeek: () -> Unit,
    onOpenFullDetailsFromPeek: (LocalDate) -> Unit,
    onDayClick: (page: Int, date: LocalDate) -> Unit,
    onDayLongClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val daysOfWeek = stringArrayResource(R.array.days_of_week)

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Weekday header (Mon..Sun / Lun..Dom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            ) {
                daysOfWeek.forEachIndexed { index, dayLabel ->
                    val isSunday = index == 6
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSunday) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Vertically swipeable Month Pager
            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val pageYearMonth = yearMonthForPage(page)
                val gridDays = remember(pageYearMonth, storeState, loadedEvents) {
                    buildMonthGridSnapshots(
                        yearMonth = pageYearMonth,
                        store = storeState,
                        events = loadedEvents
                    )
                }
                val peekDateOnThisPage = if (peekSelectedKey?.first == page) {
                    peekSelectedKey.second
                } else {
                    null
                }

                MonthSixWeekGrid(
                    days = gridDays,
                    peekSelectedDate = peekDateOnThisPage,
                    onDismissPeek = onDismissPeek,
                    onOpenFullDetailsFromPeek = onOpenFullDetailsFromPeek,
                    onDayClick = { date -> onDayClick(page, date) },
                    onDayLongClick = onDayLongClick,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun MonthSixWeekGrid(
    days: List<DayScheduleSnapshot>,
    peekSelectedDate: LocalDate?,
    onDismissPeek: () -> Unit,
    onOpenFullDetailsFromPeek: (LocalDate) -> Unit,
    onDayClick: (LocalDate) -> Unit,
    onDayLongClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val configuration = LocalConfiguration.current
    val locale: Locale = configuration.locales[0] ?: Locale.US
    val shortMonthFmt = remember(locale) { DateTimeFormatter.ofPattern("MMM", locale) }

    Column(
        modifier = modifier.padding(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (weekIdx in 0 until 6) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (dayIdx in 0 until 7) {
                    val snapshot = days[weekIdx * 7 + dayIdx]
                    CalendarDayCell(
                        snapshot = snapshot,
                        isToday = snapshot.date == today,
                        isPeekSelected = snapshot.date == peekSelectedDate,
                        isSunday = dayIdx == 6,
                        shortMonthFmt = shortMonthFmt,
                        onClick = { onDayClick(snapshot.date) },
                        onLongClick = { onDayLongClick(snapshot.date) },
                        onDismissPeek = onDismissPeek,
                        onOpenFullDetails = { onOpenFullDetailsFromPeek(snapshot.date) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarDayCell(
    snapshot: DayScheduleSnapshot,
    isToday: Boolean,
    isPeekSelected: Boolean,
    isSunday: Boolean,
    shortMonthFmt: DateTimeFormatter,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDismissPeek: () -> Unit,
    onOpenFullDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMarginal = !snapshot.isInDisplayedMonth
    val cellBg = when {
        isPeekSelected -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        isMarginal -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surface
    }
    val cellShape = RoundedCornerShape(8.dp)

    Box(
        modifier = modifier
            .alpha(if (isMarginal && !isPeekSelected) 0.52f else 1f)
            .clip(cellShape)
            .background(cellBg)
            .border(
                width = when {
                    isPeekSelected -> 2.dp
                    isToday -> 1.5.dp
                    else -> 0.5.dp
                },
                color = when {
                    isPeekSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                },
                shape = cellShape
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        if (isPeekSelected) {
            DayPeekPopup(
                snapshot = snapshot,
                onOpenFullDetails = onOpenFullDetails,
                onDismiss = onDismissPeek
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Day number row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val dayLabel = if (snapshot.date.dayOfMonth == 1 && isMarginal) {
                    "1 ${snapshot.date.format(shortMonthFmt)}"
                } else {
                    snapshot.date.dayOfMonth.toString()
                }

                Box(
                    modifier = if (isToday) {
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    } else {
                        Modifier.padding(horizontal = 2.dp)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayLabel,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = if (isToday || !isMarginal) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isToday -> MaterialTheme.colorScheme.onPrimary
                            isSunday -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1
                    )
                }
            }

            // Collect visual badges in priority order:
            // 1) Overnight morning continuation from yesterday (unambiguous left-docked strip)
            // 2) Work shifts starting today (distinct CutCornerShape chamfered blocks, right-docked if spanning past midnight)
            // 3) On-call shifts & linked previous/next day intervals
            // 4) Google/device calendar events (distinct soft rounded pills with leading circular dot)
            val maxBadges = 3
            var renderedCount = 0
            val totalItems = snapshot.overnightShiftsEndingToday.size +
                snapshot.shiftsStartingToday.size +
                snapshot.overnightShiftsStartingTodayForTomorrow.size +
                snapshot.onCallShiftsAnchoredToday.size +
                snapshot.externalOnCallIntervalsToday.size +
                snapshot.calendarEvents.size

            for (overnight in snapshot.overnightShiftsEndingToday) {
                if (renderedCount >= maxBadges) break
                OvernightContinuationCellBadge(shift = overnight)
                renderedCount++
            }

            for (shift in snapshot.shiftsStartingToday) {
                if (renderedCount >= maxBadges) break
                WorkShiftCellBadge(shift = shift)
                renderedCount++
            }

            for (upcoming in snapshot.overnightShiftsStartingTodayForTomorrow) {
                if (renderedCount >= maxBadges) break
                OvernightLeadInCellBadge(shift = upcoming)
                renderedCount++
            }

            for (onCall in snapshot.onCallShiftsAnchoredToday) {
                if (renderedCount >= maxBadges) break
                OnCallCellBadge(onCall = onCall)
                renderedCount++
            }

            for (linked in snapshot.externalOnCallIntervalsToday) {
                if (renderedCount >= maxBadges) break
                ExternalOnCallCellBadge(linked = linked)
                renderedCount++
            }

            for (event in snapshot.calendarEvents) {
                if (renderedCount >= maxBadges) break
                CalendarEventCellPill(event = event)
                renderedCount++
            }

            val remaining = totalItems - renderedCount
            if (remaining > 0) {
                Text(
                    text = "+$remaining",
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    }
}

/**
 * Left-docked chamfered continuation badge shown on Day D+1 when a shift from Day D
 * spans past midnight into Day D+1 (e.g. 23:00 → 07:00).
 */
@Composable
private fun OvernightContinuationCellBadge(shift: AssignedShift) {
    val shiftColor = parseHexColor(shift.colorHex)
    val statusBorder = shift.statusTag.borderColorOrNull()
    val shape = CutCornerShape(
        topStart = 0.dp,
        bottomStart = 0.dp,
        topEnd = 4.dp,
        bottomEnd = 4.dp
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(shiftColor.copy(alpha = 0.22f))
            .border(
                width = if (statusBorder != null) 1.8.dp else 1.dp,
                color = statusBorder ?: shiftColor.copy(alpha = 0.75f),
                shape = shape
            )
            .padding(horizontal = 3.dp, vertical = 1.dp)
    ) {
        Text(
            text = "↳${shift.formattedEndTime()}",
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Right-docked chamfered lead-in badge shown on Day D-1 when a shift placed on Day D
 * begins on the previous evening (e.g. 23:00 → 07:00 anchored on Day D).
 */
@Composable
private fun OvernightLeadInCellBadge(shift: AssignedShift) {
    val shiftColor = parseHexColor(shift.colorHex)
    val statusBorder = shift.statusTag.borderColorOrNull()
    val shape = CutCornerShape(
        topStart = 4.dp,
        bottomStart = 4.dp,
        topEnd = 0.dp,
        bottomEnd = 0.dp
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(shiftColor.copy(alpha = 0.22f))
            .border(
                width = if (statusBorder != null) 1.8.dp else 1.dp,
                color = statusBorder ?: shiftColor.copy(alpha = 0.75f),
                shape = shape
            )
            .padding(horizontal = 3.dp, vertical = 1.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = "${shift.formattedStartTime()}→",
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Distinct chamfered/cut-corner shape for Work Shifts (Supershift style), contrasting sharply
 * with rounded pill Calendar Events.
 * - Overnight shifts ending next day dock flush to the right cell edge with an arrow (`23→7`).
 * - Overnight shifts starting the previous day dock flush to the left cell edge (`23→7`).
 * - Holidays ("Ferie") and Sick days ("Malattia") are marked via a bold colored border around the shift shape.
 */
@Composable
private fun WorkShiftCellBadge(shift: AssignedShift) {
    val shiftColor = parseHexColor(shift.colorHex)
    val contentColor = contrastingContentColor(shiftColor)
    val statusBorderColor = shift.statusTag.borderColorOrNull()
    val shape = when {
        shift.spansPastMidnightIntoNextDay ->
            CutCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 0.dp, bottomEnd = 0.dp)
        shift.spansFromPreviousDay ->
            CutCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 5.dp, bottomEnd = 5.dp)
        else ->
            CutCornerShape(5.dp)
    }

    val labelText = if (shift.spansPastMidnightIntoNextDay || shift.spansFromPreviousDay) {
        "${shift.shortCode} ${shift.startHour}→${shift.endHour}"
    } else {
        shift.shortCode
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(shiftColor)
            .then(
                if (statusBorderColor != null) {
                    Modifier.border(width = 2.dp, color = statusBorderColor, shape = shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (shift.isOnCall) {
            Icon(
                imageVector = Icons.Default.PhoneInTalk,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(9.dp)
            )
        }
        Text(
            text = labelText,
            fontSize = 9.sp,
            lineHeight = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OnCallCellBadge(onCall: OnCallShift) {
    val accent = parseHexColor(onCall.colorHex, Color(0xFFEF6C00))
    val shape = CutCornerShape(4.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent, shape)
            .padding(horizontal = 3.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.PhoneInTalk,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(8.5.dp)
        )
        Text(
            text = stringResource(R.string.shift_on_call_short),
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
private fun ExternalOnCallCellBadge(linked: LinkedOnCallInterval) {
    val accent = parseHexColor(linked.parentShift.colorHex, Color(0xFFEF6C00))
    val shape = CutCornerShape(4.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.10f))
            .border(0.8.dp, accent.copy(alpha = 0.65f), shape)
            .padding(horizontal = 2.5.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = Icons.Default.PhoneInTalk,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(8.dp)
        )
        Text(
            text = linked.interval.formattedStartTime(),
            fontSize = 8.sp,
            lineHeight = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

/**
 * Fully-rounded pill badge with a circular color dot for Google Account & device Calendar Events,
 * visually distinct in shape and fill from chamfered Work Shifts.
 */
@Composable
private fun CalendarEventCellPill(event: DeviceCalendarEvent) {
    val eventColor = Color(event.colorArgb)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(eventColor.copy(alpha = 0.18f))
            .padding(horizontal = 4.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(eventColor)
        )
        Text(
            text = event.title,
            fontSize = 8.5.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Positions the compact Day Peek popover directly BELOW the tapped day cell when space allows
 * (upper calendar rows), or flips it directly ABOVE the tapped day cell (lower calendar rows),
 * clamped horizontally inside screen margins.
 */
private class DayPeekPopupPositionProvider(
    private val verticalGapPx: Int,
    private val horizontalMarginPx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val idealX = anchorBounds.center.x - (popupContentSize.width / 2)
        val minX = horizontalMarginPx
        val maxX = (windowSize.width - popupContentSize.width - horizontalMarginPx).coerceAtLeast(minX)
        val x = idealX.coerceIn(minX, maxX)

        val spaceBelow = windowSize.height - anchorBounds.bottom - verticalGapPx
        val spaceAbove = anchorBounds.top - verticalGapPx
        val placeBelow = spaceBelow >= popupContentSize.height + horizontalMarginPx || spaceBelow >= spaceAbove

        val y = if (placeBelow) {
            (anchorBounds.bottom + verticalGapPx)
                .coerceAtMost((windowSize.height - popupContentSize.height - verticalGapPx).coerceAtLeast(verticalGapPx))
        } else {
            (anchorBounds.top - popupContentSize.height - verticalGapPx)
                .coerceAtLeast(verticalGapPx)
        }
        return IntOffset(x, y)
    }
}

@Composable
private fun DayPeekPopup(
    snapshot: DayScheduleSnapshot,
    onOpenFullDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val density = LocalDensity.current
    val verticalGapPx = with(density) { 6.dp.roundToPx() }
    val horizontalMarginPx = with(density) { 12.dp.roundToPx() }
    val positionProvider = remember(verticalGapPx, horizontalMarginPx) {
        DayPeekPopupPositionProvider(
            verticalGapPx = verticalGapPx,
            horizontalMarginPx = horizontalMarginPx
        )
    }

    val configuration = LocalConfiguration.current
    val locale: Locale = configuration.locales[0] ?: Locale.US
    val headerFmt = remember(locale) { DateTimeFormatter.ofPattern("EEE d MMMM", locale) }
    val shortDayFmt = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val allDayLabel = stringResource(R.string.calendar_all_day)

    val hasAnyContent = snapshot.overnightShiftsEndingToday.isNotEmpty() ||
        snapshot.shiftsStartingToday.isNotEmpty() ||
        snapshot.overnightShiftsStartingTodayForTomorrow.isNotEmpty() ||
        snapshot.onCallShiftsAnchoredToday.isNotEmpty() ||
        snapshot.externalOnCallIntervalsToday.isNotEmpty() ||
        snapshot.calendarEvents.isNotEmpty()

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 8.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .widthIn(min = 215.dp, max = 280.dp)
                .heightIn(max = 260.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = snapshot.date.format(headerFmt).replaceFirstChar { it.titlecase(locale) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onOpenFullDetails,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                if (!hasAnyContent) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.day_peek_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.day_peek_long_press_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 1. Overnight continuations ending this morning
                        snapshot.overnightShiftsEndingToday.forEach { prevShift ->
                            val shiftColor = parseHexColor(prevShift.colorHex)
                            val borderColor = prevShift.statusTag.borderColorOrNull() ?: shiftColor
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = borderColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${prevShift.name} · → ${prevShift.formattedEndTime()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 2. Work shifts starting today
                        snapshot.shiftsStartingToday.forEach { shift ->
                            val shiftColor = parseHexColor(shift.colorHex)
                            val contentColor = contrastingContentColor(shiftColor)
                            val statusBorder = shift.statusTag.borderColorOrNull()
                            val statusLabel = when (shift.statusTag) {
                                ShiftStatusTag.WORKED -> null
                                ShiftStatusTag.HOLIDAY -> stringResource(R.string.shift_tag_holiday)
                                ShiftStatusTag.SICK_DAY -> stringResource(R.string.shift_tag_sick)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = CutCornerShape(5.dp),
                                    color = shiftColor,
                                    contentColor = contentColor,
                                    border = statusBorder?.let { BorderStroke(2.dp, it) }
                                ) {
                                    Text(
                                        text = shift.shortCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = shift.name,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (statusLabel != null && statusBorder != null) {
                                            Text(
                                                text = "($statusLabel)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = statusBorder,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    val dayBadge = when {
                                        shift.spansPastMidnightIntoNextDay ->
                                            " (${stringResource(R.string.shift_next_day_badge)})"
                                        shift.spansFromPreviousDay ->
                                            " (${stringResource(R.string.shift_prev_day_badge)})"
                                        else -> ""
                                    }
                                    Text(
                                        text = "${shift.formattedTimeRange()}$dayBadge",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 2b. Overnight shifts starting tonight that belong to tomorrow
                        snapshot.overnightShiftsStartingTodayForTomorrow.forEach { nextShift ->
                            val shiftColor = parseHexColor(nextShift.colorHex)
                            val borderColor = nextShift.statusTag.borderColorOrNull() ?: shiftColor
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = borderColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${nextShift.name} · ${nextShift.formattedStartTime()} →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 3. On-call shifts & call windows
                        snapshot.onCallShiftsAnchoredToday.forEach { onCall ->
                            val accent = parseHexColor(onCall.colorHex, Color(0xFFEF6C00))
                            val title = onCall.title.ifBlank { stringResource(R.string.shift_on_call_default_title) }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhoneInTalk,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                onCall.intervals.forEach { iv ->
                                    val s = iv.resolveStart(onCall.anchorDate)
                                    val e = iv.resolveEnd(onCall.anchorDate)
                                    Text(
                                        text = "${s.toLocalDate().format(shortDayFmt)} ${s.format(timeFmt)} – ${e.toLocalDate().format(shortDayFmt)} ${e.format(timeFmt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 20.dp)
                                    )
                                }
                            }
                        }

                        snapshot.externalOnCallIntervalsToday.forEach { linked ->
                            val accent = parseHexColor(linked.parentShift.colorHex, Color(0xFFEF6C00))
                            val s = linked.interval.resolveStart(linked.parentShift.anchorDate)
                            val e = linked.interval.resolveEnd(linked.parentShift.anchorDate)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhoneInTalk,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${s.format(timeFmt)} – ${e.format(timeFmt)} (${linked.parentShift.anchorDate.format(shortDayFmt)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 4. Calendar Events (rounded pill style with leading dot, no email)
                        snapshot.calendarEvents.forEach { event ->
                            val eventColor = Color(event.colorArgb)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(eventColor)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = event.formattedTimeForDate(snapshot.date, allDayLabel),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
