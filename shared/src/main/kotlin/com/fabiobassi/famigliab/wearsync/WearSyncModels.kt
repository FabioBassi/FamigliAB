package com.fabiobassi.famigliab.wearsync

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object WearSyncPaths {
    const val DATA_SNAPSHOT_PATH = "/famigliab/snapshot"
    const val KEY_SNAPSHOT_JSON = "snapshot_json"
    const val KEY_UPDATED_AT = "updated_at"

    const val MSG_REQUEST_SYNC = "/famigliab/request_sync"
    const val MSG_ADD_PAYMENT = "/famigliab/add_payment"
    const val MSG_ADD_POOP = "/famigliab/add_poop"
    const val MSG_UPDATE_CHR_KM = "/famigliab/update_chr_km"

    const val CAPABILITY_PHONE_APP = "famigliab_phone_app"
    const val CAPABILITY_WEAR_APP = "famigliab_wear_app"
}

val WearSyncJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

/**
 * Pre-computed, ready-to-render snapshot computed entirely on the phone (master of data).
 * The watch displays these values directly without running aggregations, sorting, or date/number formatting.
 */
@Serializable
data class WearSyncSnapshot(
    val updatedAtMillis: Long = 0L,
    val updatedAtFormatted: String = "",
    val monthHeader: String = "",
    val budget: BudgetSnapshot = BudgetSnapshot(),
    val poopTracker: PoopSnapshot = PoopSnapshot(),
    val chrUsage: ChrSnapshot = ChrSnapshot(),
    val calendar: CalendarSnapshot = CalendarSnapshot(),
    val fabColorArgb: Int? = null,
    val sabColorArgb: Int? = null,
)

@Serializable
data class CalendarSnapshot(
    val todaySummary: String = "",
    val todayCount: Int = 0,
    val upcomingItems: List<CalendarItemDto> = emptyList(),
)

@Serializable
data class CalendarItemDto(
    val id: String,
    val dateLabel: String,
    val isToday: Boolean = false,
    val title: String,
    val timeRange: String = "",
    val colorArgb: Int? = null,
    val isShift: Boolean = false,
    val badge: String = "",
)

@Serializable
data class BudgetSnapshot(
    val netFormatted: String = "0.00 €",
    val isNetPositive: Boolean = true,
    val incomeCompact: String = "0€",
    val expensesCompact: String = "0€",
    val fabExpensesCompact: String = "0€",
    val sabExpensesCompact: String = "0€",
    val spendRatio: Float = 0f,
    val payments: List<PaymentDto> = emptyList(),
)

@Serializable
data class PaymentDto(
    val id: String,
    val description: String,
    val dateFormatted: String,
    val amountFormatted: String,
    val paidByLabel: String,
    val category: String,
)

@Serializable
data class PoopSnapshot(
    val monthTotal: Int = 0,
    val monthFabCount: Int = 0,
    val monthSabCount: Int = 0,
    val yearTotal: Int = 0,
    val goodQualityPercent: Int = 0,
    val goodQualityRatio: Float = 0f,
    val recentEntries: List<PoopEntryDto> = emptyList(),
)

@Serializable
data class PoopEntryDto(
    val key: String,
    val date: String,
    val hour: String,
    val isGood: Boolean,
    val personLabel: String,
)

@Serializable
data class ChrSnapshot(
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

@Serializable
data class AddPaymentRequest(
    val id: String,
    val dateMillis: Long,
    val description: String,
    val amount: Double,
    val paidBy: String,
    val category: String,
)

@Serializable
data class AddPoopRequest(
    val date: String,
    val hour: String,
    val quality: String,
    val person: String,
)

@Serializable
data class UpdateChrKmRequest(
    val week: Int,
    val actualKm: Int,
)

@Serializable
data class PendingWearAction(
    val id: String,
    val path: String,
    val payloadJson: String,
    val createdAtMillis: Long,
)
