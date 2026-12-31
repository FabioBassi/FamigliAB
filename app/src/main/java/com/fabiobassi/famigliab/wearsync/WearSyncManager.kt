package com.fabiobassi.famigliab.wearsync

import android.content.Context
import android.util.Log
import androidx.core.graphics.toColorInt
import com.fabiobassi.famigliab.data.Category
import com.fabiobassi.famigliab.data.ChrUsage
import com.fabiobassi.famigliab.data.Income
import com.fabiobassi.famigliab.data.Payment
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.data.PoopEntry
import com.fabiobassi.famigliab.data.SettingsDataStore
import com.fabiobassi.famigliab.data.calendar.GoogleCalendarBridge
import com.fabiobassi.famigliab.data.calendar.PersonalCalendarRepository
import com.fabiobassi.famigliab.data.populateFile
import com.fabiobassi.famigliab.file.CsvFileManager
import com.fabiobassi.famigliab.file.CsvFileType
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class WearSyncEvent {
    BUDGETING,
    POOP_TRACKER,
    CHR_USAGE,
}

object WearSyncEventBus {
    private val _events = MutableSharedFlow<WearSyncEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<WearSyncEvent> = _events.asSharedFlow()

    fun emit(event: WearSyncEvent) {
        _events.tryEmit(event)
    }
}

object WearSyncManager {
    private const val TAG = "WearSyncManager"
    private const val CHR_TARGET_KM = 90_000
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun pushSnapshotAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            pushSnapshot(appContext)
        }
    }

    suspend fun pushSnapshot(context: Context) {
        runCatching {
            val snapshot = buildSnapshot(context.applicationContext)
            val payload = WearSyncJson.encodeToString(snapshot)
            val request = PutDataMapRequest.create(WearSyncPaths.DATA_SNAPSHOT_PATH).apply {
                dataMap.putString(WearSyncPaths.KEY_SNAPSHOT_JSON, payload)
                dataMap.putLong(WearSyncPaths.KEY_UPDATED_AT, snapshot.updatedAtMillis)
            }.asPutDataRequest().setUrgent()

            Wearable.getDataClient(context.applicationContext).putDataItem(request).await()
            Log.d(TAG, "Pushed pre-computed Wear snapshot (${payload.length} bytes)")
        }.onFailure { e ->
            Log.w(TAG, "Unable to push Wear snapshot (Wearable API may be unavailable)", e)
        }
    }

    suspend fun buildSnapshot(context: Context): WearSyncSnapshot {
        val csvFileManager = CsvFileManager(context)
        val settingsDataStore = SettingsDataStore(context)
        val now = Date()
        val nowMillis = now.time
        val locale = Locale.getDefault()
        val cal = Calendar.getInstance().apply { time = now }
        val year = cal.get(Calendar.YEAR)
        val monthIndex = cal.get(Calendar.MONTH) + 1 // 1..12

        val shortDateFormatter = SimpleDateFormat("dd MMM", locale)
        val syncTimeFormatter = SimpleDateFormat("HH:mm", locale)
        val monthName = Month.of(monthIndex)
            .getDisplayName(TextStyle.SHORT, locale)
            .replaceFirstChar { it.titlecase(locale) }
        val monthHeader = "$monthName $year"

        // Budgeting (current month only: generic income/expense summary + current month payments)
        val payments = csvFileManager.readData(CsvFileType.PAYMENTS, now, Payment::fromCsvRow)
        val incomes = csvFileManager.readData(CsvFileType.INCOMES, now, Income::fromCsvRow)

        val totalIncome = incomes.sumOf { it.amount }
        val fabExpenses = payments.filter { it.paidBy == Person.FAB }.sumOf { it.amount }
        val sabExpenses = payments.filter { it.paidBy == Person.SAB }.sumOf { it.amount }
        val totalExpenses = fabExpenses + sabExpenses
        val net = totalIncome - totalExpenses
        val spendRatio = if (totalIncome > 0.0) {
            (totalExpenses / totalIncome).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        val currentMonthPayments = payments
            .sortedByDescending { it.date.time }
            .take(5)
            .map { payment ->
                PaymentDto(
                    id = payment.id,
                    description = payment.description,
                    dateFormatted = shortDateFormatter.format(payment.date),
                    amountFormatted = formatEuro(payment.amount, locale = locale),
                    paidByLabel = formatPerson(payment.paidBy),
                    category = payment.category.name,
                )
            }

        val budgetSnapshot = BudgetSnapshot(
            netFormatted = formatEuro(net, showSign = true, locale = locale),
            isNetPositive = net >= 0.0,
            incomeCompact = formatCompactEuro(totalIncome, locale),
            expensesCompact = formatCompactEuro(totalExpenses, locale),
            fabExpensesCompact = formatCompactEuro(fabExpenses, locale),
            sabExpensesCompact = formatCompactEuro(sabExpenses, locale),
            spendRatio = spendRatio,
            payments = currentMonthPayments,
        )

        // Poop Tracker (pre-computed stats & formatted recent entries)
        val allPoops = csvFileManager.readData(CsvFileType.POOP_ENTRIES, now, PoopEntry.Companion::fromCsvRow)
        val ddMmYyyyFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US)
        val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
        val sortedPoops = allPoops.sortedByDescending {
            runCatching { dateTimeFormat.parse("${it.date} ${it.hour}")?.time ?: 0L }.getOrDefault(0L)
        }
        val monthPoops = sortedPoops.filter { entry ->
            runCatching {
                val parsed = LocalDate.parse(entry.date, ddMmYyyyFormatter)
                parsed.year == year && parsed.monthValue == monthIndex
            }.getOrDefault(false)
        }
        val yearPoops = sortedPoops.filter { entry ->
            runCatching {
                LocalDate.parse(entry.date, ddMmYyyyFormatter).year == year
            }.getOrDefault(false)
        }
        val monthFabCount = monthPoops.count { it.person == Person.FAB }
        val monthSabCount = monthPoops.count { it.person == Person.SAB }
        val goodPct = if (monthPoops.isNotEmpty()) {
            ((monthPoops.count { it.quality.equals("Good", ignoreCase = true) } * 100.0) / monthPoops.size).toInt()
        } else {
            0
        }
        val poopSnapshot = PoopSnapshot(
            monthTotal = monthFabCount + monthSabCount,
            monthFabCount = monthFabCount,
            monthSabCount = monthSabCount,
            yearTotal = yearPoops.size,
            goodQualityPercent = goodPct,
            goodQualityRatio = (goodPct / 100f).coerceIn(0f, 1f),
            recentEntries = sortedPoops.take(5).mapIndexed { index, entry ->
                PoopEntryDto(
                    key = "${index}_${entry.date}_${entry.hour}_${entry.person.name}",
                    date = entry.date,
                    hour = entry.hour,
                    isGood = entry.quality.equals("Good", ignoreCase = true),
                    personLabel = formatPerson(entry.person),
                )
            },
        )

        // Toyota C-HR Usage (pre-computed km, delta, progress)
        val chrFile = csvFileManager.getFileForMonth(CsvFileType.CHR_USAGE, now)
        if (!chrFile.exists()) {
            runCatching {
                chrFile.createNewFile()
                populateFile(chrFile)
            }
        }
        val chrEntries = csvFileManager.readData(CsvFileType.CHR_USAGE, now, ChrUsage.Companion::fromCsvRow)
        val latestLogged = chrEntries.lastOrNull { it.actualKm != null }
        val nextPending = chrEntries.firstOrNull { it.actualKm == null }
        val intFormatter = NumberFormat.getIntegerInstance(locale)
        val latestActual = latestLogged?.actualKm
        val latestExpected = latestLogged?.expectedKm
        val delta = if (latestActual != null && latestExpected != null) latestActual - latestExpected else null

        val chrSnapshot = ChrSnapshot(
            hasData = latestActual != null,
            latestWeek = latestLogged?.week,
            latestDate = latestLogged?.date,
            latestKmFormatted = latestActual?.let { "${intFormatter.format(it)} km" } ?: "",
            expectedKmFormatted = latestExpected?.let { "${intFormatter.format(it)} km" } ?: "—",
            deltaKmFormatted = delta?.let { "${if (it >= 0) "+" else ""}$it km" },
            isUnderOrOnPlan = (delta ?: 0) <= 0,
            progressRatio = ((latestActual ?: 0).toFloat() / CHR_TARGET_KM).coerceIn(0f, 1f),
            nextPendingWeek = nextPending?.week,
            nextPendingDate = nextPending?.date,
            nextPendingExpectedKmFormatted = nextPending?.expectedKm?.let { "${intFormatter.format(it)} km" },
            initialInputKm = (latestActual ?: nextPending?.expectedKm)?.toString() ?: "",
        )

        val fabColorHex = runCatching { settingsDataStore.getColorFor(Person.FAB.name).first() }.getOrDefault("")
        val sabColorHex = runCatching { settingsDataStore.getColorFor(Person.SAB.name).first() }.getOrDefault("")
        val fabColorArgb = fabColorHex.takeIf { it.isNotBlank() }?.let { runCatching { it.toColorInt() }.getOrNull() }
        val sabColorArgb = sabColorHex.takeIf { it.isNotBlank() }?.let { runCatching { it.toColorInt() }.getOrNull() }

        val calendarSnapshot = buildCalendarSnapshot(context = context, locale = locale)

        return WearSyncSnapshot(
            updatedAtMillis = nowMillis,
            updatedAtFormatted = syncTimeFormatter.format(now),
            monthHeader = monthHeader,
            budget = budgetSnapshot,
            poopTracker = poopSnapshot,
            chrUsage = chrSnapshot,
            calendar = calendarSnapshot,
            fabColorArgb = fabColorArgb,
            sabColorArgb = sabColorArgb,
        )
    }

    private suspend fun buildCalendarSnapshot(
        context: Context,
        locale: Locale,
    ): CalendarSnapshot {
        val today = LocalDate.now()
        val endDate = today.plusDays(6)
        val dayFormatter = DateTimeFormatter.ofPattern("EEE dd MMM", locale)
        val calendarStore = PersonalCalendarRepository.getInstance(context).storeState.value

        val excludedEventIds = buildSet {
            calendarStore.assignedShifts.mapNotNullTo(this) { it.syncedGoogleEventId }
            calendarStore.onCallShifts.flatMapTo(this) { it.syncedGoogleEventIds }
        }

        val deviceEvents = runCatching {
            GoogleCalendarBridge.queryEventsInRange(
                context = context,
                startDate = today,
                endDate = endDate,
                hiddenCalendarIds = calendarStore.syncConfig.hiddenCalendarIds,
                excludedSyncedEventIds = excludedEventIds,
                targetSyncCalendarId = calendarStore.syncConfig.targetGoogleCalendarId,
            )
        }.getOrDefault(emptyList())

        val items = mutableListOf<CalendarItemDto>()
        var todayCount = 0

        for (offset in 0L..6L) {
            val day = today.plusDays(offset)
            val dateIso = day.toString()
            val isToday = offset == 0L
            val dateLabel = day.format(dayFormatter).replaceFirstChar { it.titlecase(locale) }

            val dayShifts = calendarStore.assignedShifts
                .filter { it.dateIso == dateIso }
                .sortedBy { it.startHour * 60 + it.startMinute }

            for (shift in dayShifts) {
                if (isToday) todayCount++
                items += CalendarItemDto(
                    id = "shift_${shift.id}",
                    dateLabel = dateLabel,
                    isToday = isToday,
                    title = shift.name,
                    timeRange = shift.formattedTimeRange(),
                    colorArgb = runCatching { shift.colorHex.toColorInt() }.getOrNull(),
                    isShift = true,
                    badge = shift.shortCode,
                )
            }

            val dayOnCalls = calendarStore.onCallShifts.filter { it.dateIso == dateIso }
            for (onCall in dayOnCalls) {
                if (isToday) todayCount++
                val timeStr = onCall.intervals.firstOrNull()?.let {
                    "${it.formattedStartTime()} – ${it.formattedEndTime()}"
                } ?: ""
                items += CalendarItemDto(
                    id = "oncall_${onCall.id}",
                    dateLabel = dateLabel,
                    isToday = isToday,
                    title = onCall.title.ifBlank { "On-call" },
                    timeRange = timeStr,
                    colorArgb = runCatching { onCall.colorHex.toColorInt() }.getOrNull(),
                    isShift = true,
                    badge = "OC",
                )
            }

            val dayEvents = deviceEvents
                .filter { it.occursOnDate(day) }
                .sortedWith(compareBy<com.fabiobassi.famigliab.data.calendar.DeviceCalendarEvent> { !it.allDay }.thenBy { it.startMillis })

            for (event in dayEvents) {
                if (isToday) todayCount++
                val timeStr = if (event.allDay) "" else event.formattedTimeForDate(day, "")
                items += CalendarItemDto(
                    id = "ev_${event.eventId}_$dateIso",
                    dateLabel = dateLabel,
                    isToday = isToday,
                    title = event.title.ifBlank { event.calendarName },
                    timeRange = timeStr,
                    colorArgb = event.colorArgb,
                    isShift = false,
                )
            }
        }

        val cappedItems = items.take(8)
        val firstToday = cappedItems.firstOrNull { it.isToday }
        val firstUpcoming = cappedItems.firstOrNull()
        val todaySummary = when {
            firstToday != null && firstToday.timeRange.isNotEmpty() -> "${firstToday.title} · ${firstToday.timeRange}"
            firstToday != null -> firstToday.title
            firstUpcoming != null -> "${firstUpcoming.dateLabel}: ${firstUpcoming.title}"
            else -> ""
        }

        return CalendarSnapshot(
            todaySummary = todaySummary,
            todayCount = todayCount,
            upcomingItems = cappedItems,
        )
    }

    suspend fun handleAddPayment(context: Context, request: AddPaymentRequest) {
        val csvFileManager = CsvFileManager(context.applicationContext)
        val paymentDate = Date(request.dateMillis)
        val paidBy = runCatching { Person.valueOf(request.paidBy) }.getOrDefault(Person.FAB)
        val category = runCatching { Category.valueOf(request.category) }.getOrDefault(Category.VARIE)

        val existing = csvFileManager.readData(CsvFileType.PAYMENTS, paymentDate, Payment::fromCsvRow)
        if (existing.none { it.id == request.id }) {
            val newPayment = Payment(
                id = request.id,
                date = paymentDate,
                description = request.description,
                amount = request.amount,
                paidBy = paidBy,
                category = category,
            )
            csvFileManager.writeData(CsvFileType.PAYMENTS, paymentDate, existing + newPayment)
            WearSyncEventBus.emit(WearSyncEvent.BUDGETING)
        }
        pushSnapshot(context)
    }

    suspend fun handleAddPoop(context: Context, request: AddPoopRequest) {
        val csvFileManager = CsvFileManager(context.applicationContext)
        val person = runCatching { Person.valueOf(request.person) }.getOrDefault(Person.FAB)
        val newEntry = PoopEntry(
            date = request.date,
            hour = request.hour,
            quality = request.quality,
            person = person,
        )
        val existing = csvFileManager.readData(CsvFileType.POOP_ENTRIES, Date(), PoopEntry.Companion::fromCsvRow)
        if (existing.none {
                it.date == newEntry.date &&
                    it.hour == newEntry.hour &&
                    it.quality == newEntry.quality &&
                    it.person == newEntry.person
            }
        ) {
            val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
            val sorted = (existing + newEntry).sortedByDescending {
                runCatching { dateTimeFormat.parse("${it.date} ${it.hour}") }.getOrNull() ?: Date(0)
            }
            csvFileManager.writeData(CsvFileType.POOP_ENTRIES, Date(), sorted)
            WearSyncEventBus.emit(WearSyncEvent.POOP_TRACKER)
        }
        pushSnapshot(context)
    }

    suspend fun handleUpdateChrKm(context: Context, request: UpdateChrKmRequest) {
        val csvFileManager = CsvFileManager(context.applicationContext)
        val now = Date()
        val file = csvFileManager.getFileForMonth(CsvFileType.CHR_USAGE, now)
        if (!file.exists()) {
            file.createNewFile()
            populateFile(file)
        }
        val entries = csvFileManager.readData(CsvFileType.CHR_USAGE, now, ChrUsage.Companion::fromCsvRow).toMutableList()
        val index = entries.indexOfFirst { it.week == request.week }
        if (index != -1) {
            entries[index] = entries[index].copy(actualKm = request.actualKm)
            csvFileManager.writeData(CsvFileType.CHR_USAGE, now, entries)
            WearSyncEventBus.emit(WearSyncEvent.CHR_USAGE)
        }
        pushSnapshot(context)
    }

    private fun formatPerson(person: Person): String = when (person) {
        Person.FAB -> "Fab"
        Person.SAB -> "Sab"
    }

    private fun formatEuro(amount: Double, showSign: Boolean = false, locale: Locale): String {
        val absFormatted = String.format(locale, "%.2f €", abs(amount))
        return when {
            amount < 0 -> "-$absFormatted"
            showSign && amount > 0 -> "+$absFormatted"
            else -> absFormatted
        }
    }

    private fun formatCompactEuro(amount: Double, locale: Locale): String {
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1000.0 -> String.format(locale, "%s%.1fk€", sign, absVal / 1000.0)
            absVal == absVal.toLong().toDouble() -> String.format(locale, "%s%.0f€", sign, absVal)
            else -> String.format(locale, "%s%.2f€", sign, absVal)
        }
    }
}
