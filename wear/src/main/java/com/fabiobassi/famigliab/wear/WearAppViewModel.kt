package com.fabiobassi.famigliab.wear

import android.app.Application
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fabiobassi.famigliab.wear.sync.SyncDeliveryResult
import com.fabiobassi.famigliab.wear.sync.WearLocalStore
import com.fabiobassi.famigliab.wear.sync.WearSyncClient
import com.fabiobassi.famigliab.wearsync.AddPaymentRequest
import com.fabiobassi.famigliab.wearsync.AddPoopRequest
import com.fabiobassi.famigliab.wearsync.BudgetSnapshot
import com.fabiobassi.famigliab.wearsync.CalendarItemDto
import com.fabiobassi.famigliab.wearsync.CalendarSnapshot
import com.fabiobassi.famigliab.wearsync.ChrSnapshot
import com.fabiobassi.famigliab.wearsync.PaymentDto
import com.fabiobassi.famigliab.wearsync.PoopEntryDto
import com.fabiobassi.famigliab.wearsync.PoopSnapshot
import com.fabiobassi.famigliab.wearsync.UpdateChrKmRequest
import com.fabiobassi.famigliab.wearsync.WearSyncPaths
import com.fabiobassi.famigliab.wearsync.WearSyncSnapshot
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import java.util.UUID

sealed interface WearSyncFeedback {
    data object Synced : WearSyncFeedback
    data object SavedOffline : WearSyncFeedback
    data object Failed : WearSyncFeedback
}

@Immutable
data class PaymentUiItem(
    val id: String,
    val description: String,
    val dateFormatted: String,
    val amountFormatted: String,
    val paidByLabel: String,
    val category: String,
)

@Immutable
data class BudgetUiState(
    val netFormatted: String = "0.00 €",
    val isNetPositive: Boolean = true,
    val incomeCompact: String = "0€",
    val expensesCompact: String = "0€",
    val fabExpensesCompact: String = "0€",
    val sabExpensesCompact: String = "0€",
    val spendRatio: Float = 0f,
    val payments: List<PaymentUiItem> = emptyList(),
)

@Immutable
data class PoopUiItem(
    val key: String,
    val date: String,
    val hour: String,
    val isGood: Boolean,
    val personLabel: String,
)

@Immutable
data class PoopUiState(
    val monthTotal: Int = 0,
    val monthFabCount: Int = 0,
    val monthSabCount: Int = 0,
    val yearTotal: Int = 0,
    val goodQualityPercent: Int = 0,
    val goodQualityRatio: Float = 0f,
    val recentEntries: List<PoopUiItem> = emptyList(),
)

@Immutable
data class ChrUiState(
    val hasData: Boolean = false,
    val latestWeek: Int? = null,
    val latestDate: String? = null,
    val latestKmFormatted: String = "",
    val expectedKmFormatted: String = "—",
    val deltaKmFormatted: String? = null,
    val isUnderOrOnPlan: Boolean = true,
    val progressRatio: Float = 0f,
    val nextPendingWeek: Int? = null,
    val nextPendingDate: String? = null,
    val nextPendingExpectedKmFormatted: String? = null,
    val initialInputKm: String = "",
)

@Immutable
data class CalendarItemUi(
    val id: String,
    val dateLabel: String,
    val isToday: Boolean,
    val title: String,
    val timeRange: String,
    val color: Color?,
    val isShift: Boolean,
    val badge: String,
)

@Immutable
data class CalendarUiState(
    val todaySummary: String = "",
    val todayCount: Int = 0,
    val upcomingItems: List<CalendarItemUi> = emptyList(),
)

@Immutable
data class WearUiState(
    val updatedAtMillis: Long = 0L,
    val updatedAtFormatted: String = "",
    val monthHeader: String = "",
    val fabColor: Color? = null,
    val sabColor: Color? = null,
    val budget: BudgetUiState = BudgetUiState(),
    val poopTracker: PoopUiState = PoopUiState(),
    val chrUsage: ChrUiState = ChrUiState(),
    val calendar: CalendarUiState = CalendarUiState(),
    val isPhoneConnected: Boolean = false,
    val isSyncing: Boolean = false,
    val pendingCount: Int = 0,
    val feedback: WearSyncFeedback? = null,
)

class WearAppViewModel(application: Application) : AndroidViewModel(application) {

    private val localStore = WearLocalStore(application.applicationContext)
    private val syncClient = WearSyncClient(application.applicationContext, localStore)
    private val dataClient by lazy { Wearable.getDataClient(application.applicationContext) }
    private val capabilityClient by lazy { Wearable.getCapabilityClient(application.applicationContext) }

    private val _isPhoneConnected = MutableStateFlow(false)
    private val _isSyncing = MutableStateFlow(false)
    private val _feedback = MutableStateFlow<WearSyncFeedback?>(null)
    val feedback: StateFlow<WearSyncFeedback?> = _feedback.asStateFlow()

    private val syncMutex = Mutex()
    @Volatile
    private var lastSyncTriggerMs = 0L

    val uiState: StateFlow<WearUiState> = combine(
        localStore.snapshotFlow,
        localStore.pendingActionsFlow,
        _isPhoneConnected,
        _isSyncing,
    ) { snapshot, pending, connected, syncing ->
        snapshot.toUiState(
            isPhoneConnected = connected,
            isSyncing = syncing,
            pendingCount = pending.size,
            feedback = null,
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WearUiState(),
        )

    private val dataChangedListener = DataClient.OnDataChangedListener { dataEvents ->
        var rawJson: String? = null
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearSyncPaths.DATA_SNAPSHOT_PATH
            ) {
                val json = DataMapItem.fromDataItem(event.dataItem).dataMap
                    .getString(WearSyncPaths.KEY_SNAPSHOT_JSON)
                if (!json.isNullOrBlank()) {
                    rawJson = json
                }
            }
        }
        val jsonPayload = rawJson ?: return@OnDataChangedListener
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { localStore.saveSnapshotJson(jsonPayload) }
                .onSuccess { _isSyncing.value = false }
                .onFailure { Log.e(TAG, "Failed saving snapshot update", it) }
        }
    }

    private val capabilityListener = CapabilityClient.OnCapabilityChangedListener { info ->
        val connected = info.nodes.isNotEmpty()
        _isPhoneConnected.value = connected
        if (connected) {
            refreshConnectionAndSync(force = false)
        }
    }

    init {
        registerWearListeners()
    }

    private fun registerWearListeners() {
        runCatching {
            dataClient.addListener(dataChangedListener)
            capabilityClient.addListener(capabilityListener, WearSyncPaths.CAPABILITY_PHONE_APP)
        }.onFailure { e ->
            Log.w(TAG, "Wearable listeners unavailable", e)
        }
    }

    fun refreshConnectionAndSync(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastSyncTriggerMs < MIN_AUTO_SYNC_INTERVAL_MS) return
        if (!syncMutex.tryLock()) return
        lastSyncTriggerMs = now

        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isSyncing.value = true
                val phoneNode = syncClient.findPhoneNodeId()
                _isPhoneConnected.value = phoneNode != null
                syncClient.requestSyncFromPhone(phoneNode)
            } finally {
                _isSyncing.value = false
                syncMutex.unlock()
            }
        }
    }

    fun syncNow() = refreshConnectionAndSync(force = true)

    fun addExpense(
        amount: Double,
        description: String,
        category: String,
        paidBy: String,
        dateMillis: Long,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                syncClient.addPayment(
                    AddPaymentRequest(
                        id = UUID.randomUUID().toString(),
                        dateMillis = dateMillis,
                        description = description.trim(),
                        amount = amount,
                        paidBy = paidBy,
                        category = category,
                    )
                )
            }.onSuccess { result ->
                _feedback.value = when (result) {
                    SyncDeliveryResult.SYNCED -> WearSyncFeedback.Synced
                    SyncDeliveryResult.QUEUED_OFFLINE -> WearSyncFeedback.SavedOffline
                }
            }.onFailure {
                _feedback.value = WearSyncFeedback.Failed
            }
        }
    }

    fun addPoop(
        date: String,
        hour: String,
        quality: String,
        person: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                syncClient.addPoop(
                    AddPoopRequest(
                        date = date,
                        hour = hour,
                        quality = quality,
                        person = person,
                    )
                )
            }.onSuccess { result ->
                _feedback.value = when (result) {
                    SyncDeliveryResult.SYNCED -> WearSyncFeedback.Synced
                    SyncDeliveryResult.QUEUED_OFFLINE -> WearSyncFeedback.SavedOffline
                }
            }.onFailure {
                _feedback.value = WearSyncFeedback.Failed
            }
        }
    }

    fun updateChrKm(week: Int, actualKm: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                syncClient.updateChrKm(
                    UpdateChrKmRequest(week = week, actualKm = actualKm)
                )
            }.onSuccess { result ->
                _feedback.value = when (result) {
                    SyncDeliveryResult.SYNCED -> WearSyncFeedback.Synced
                    SyncDeliveryResult.QUEUED_OFFLINE -> WearSyncFeedback.SavedOffline
                }
            }.onFailure {
                _feedback.value = WearSyncFeedback.Failed
            }
        }
    }

    fun dismissFeedback() {
        _feedback.value = null
    }

    override fun onCleared() {
        runCatching {
            dataClient.removeListener(dataChangedListener)
            capabilityClient.removeListener(capabilityListener)
        }
    }

    companion object {
        private const val TAG = "WearAppViewModel"
        private const val MIN_AUTO_SYNC_INTERVAL_MS = 5_000L
    }
}

private fun WearSyncSnapshot.toUiState(
    isPhoneConnected: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    feedback: WearSyncFeedback?,
): WearUiState = WearUiState(
    updatedAtMillis = updatedAtMillis,
    updatedAtFormatted = updatedAtFormatted,
    monthHeader = monthHeader,
    fabColor = fabColorArgb?.let { Color(it) },
    sabColor = sabColorArgb?.let { Color(it) },
    budget = budget.toUiState(),
    poopTracker = poopTracker.toUiState(),
    chrUsage = chrUsage.toUiState(),
    calendar = calendar.toUiState(),
    isPhoneConnected = isPhoneConnected,
    isSyncing = isSyncing,
    pendingCount = pendingCount,
    feedback = feedback,
)

private fun BudgetSnapshot.toUiState(): BudgetUiState = BudgetUiState(
    netFormatted = netFormatted,
    isNetPositive = isNetPositive,
    incomeCompact = incomeCompact,
    expensesCompact = expensesCompact,
    fabExpensesCompact = fabExpensesCompact,
    sabExpensesCompact = sabExpensesCompact,
    spendRatio = spendRatio,
    payments = payments.map(PaymentDto::toUiItem),
)

private fun PaymentDto.toUiItem(): PaymentUiItem = PaymentUiItem(
    id = id,
    description = description,
    dateFormatted = dateFormatted,
    amountFormatted = amountFormatted,
    paidByLabel = paidByLabel,
    category = category,
)

private fun PoopSnapshot.toUiState(): PoopUiState = PoopUiState(
    monthTotal = monthTotal,
    monthFabCount = monthFabCount,
    monthSabCount = monthSabCount,
    yearTotal = yearTotal,
    goodQualityPercent = goodQualityPercent,
    goodQualityRatio = goodQualityRatio,
    recentEntries = recentEntries.map(PoopEntryDto::toUiItem),
)

private fun PoopEntryDto.toUiItem(): PoopUiItem = PoopUiItem(
    key = key,
    date = date,
    hour = hour,
    isGood = isGood,
    personLabel = personLabel,
)

private fun ChrSnapshot.toUiState(): ChrUiState = ChrUiState(
    hasData = hasData,
    latestWeek = latestWeek,
    latestDate = latestDate,
    latestKmFormatted = latestKmFormatted,
    expectedKmFormatted = expectedKmFormatted,
    deltaKmFormatted = deltaKmFormatted,
    isUnderOrOnPlan = isUnderOrOnPlan,
    progressRatio = progressRatio,
    nextPendingWeek = nextPendingWeek,
    nextPendingDate = nextPendingDate,
    nextPendingExpectedKmFormatted = nextPendingExpectedKmFormatted,
    initialInputKm = initialInputKm,
)

private fun CalendarSnapshot.toUiState(): CalendarUiState = CalendarUiState(
    todaySummary = todaySummary,
    todayCount = todayCount,
    upcomingItems = upcomingItems.map(CalendarItemDto::toUiItem),
)

private fun CalendarItemDto.toUiItem(): CalendarItemUi = CalendarItemUi(
    id = id,
    dateLabel = dateLabel,
    isToday = isToday,
    title = title,
    timeRange = timeRange,
    color = colorArgb?.let { Color(it) },
    isShift = isShift,
    badge = badge,
)
