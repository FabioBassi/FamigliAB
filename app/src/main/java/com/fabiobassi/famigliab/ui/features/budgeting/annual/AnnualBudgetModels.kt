package com.fabiobassi.famigliab.ui.features.budgeting.annual

import com.fabiobassi.famigliab.data.Category
import com.fabiobassi.famigliab.data.Payment
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.data.Voucher
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

enum class AnnualPersonFilter {
    ALL,
    FAB,
    SAB
}

enum class AnnualBudgetTab {
    OVERVIEW,
    TRENDS,
    CATEGORIES,
    MONTHS
}

enum class AnnualChartMode {
    CASHFLOW,
    NET,
    CUMULATIVE
}

enum class CategorySortMode {
    TOTAL,
    COUNT,
    AVG_PER_TX
}

data class PreviousYearTotals(
    val year: Int,
    val fabIncome: Double = 0.0,
    val sabIncome: Double = 0.0,
    val fabExpenses: Double = 0.0,
    val sabExpenses: Double = 0.0
) {
    val totalIncome: Double get() = fabIncome + sabIncome
    val totalExpenses: Double get() = fabExpenses + sabExpenses
    val hasData: Boolean get() = totalIncome > 0.0 || totalExpenses > 0.0

    fun incomeFor(filter: AnnualPersonFilter): Double = when (filter) {
        AnnualPersonFilter.ALL -> totalIncome
        AnnualPersonFilter.FAB -> fabIncome
        AnnualPersonFilter.SAB -> sabIncome
    }

    fun expensesFor(filter: AnnualPersonFilter): Double = when (filter) {
        AnnualPersonFilter.ALL -> totalExpenses
        AnnualPersonFilter.FAB -> fabExpenses
        AnnualPersonFilter.SAB -> sabExpenses
    }
}

data class MonthlyBreakdown(
    val monthIndex: Int, // 0..11
    val income: Double,
    val expenses: Double,
    val net: Double,
    val savingsRate: Double?,
    val cumulativeNet: Double,
    val fabIncome: Double,
    val fabExpenses: Double,
    val fabNet: Double,
    val sabIncome: Double,
    val sabExpenses: Double,
    val sabNet: Double,
    val transactionCount: Int,
    val vouchersCount: Int,
    val vouchersValue: Double,
    val topCategories: List<Pair<Category, Double>>,
    val hasData: Boolean
)

data class QuarterlyBreakdown(
    val quarterNumber: Int, // 1..4
    val income: Double,
    val expenses: Double,
    val net: Double,
    val savingsRate: Double?,
    val transactionCount: Int,
    val hasData: Boolean
)

data class CategoryAnnualBreakdown(
    val category: Category,
    val total: Double,
    val percentage: Double,
    val monthlyAvg: Double,
    val transactionCount: Int,
    val avgPerTransaction: Double,
    val fabTotal: Double,
    val sabTotal: Double,
    val monthlyTotals: List<Double>,
    val peakMonthIndex: Int?,
    val peakMonthAmount: Double,
    val topPayments: List<Payment>
)

data class PersonAnnualStats(
    val fabIncome: Double,
    val fabExpenses: Double,
    val fabNet: Double,
    val fabSavingsRate: Double?,
    val fabTxCount: Int,
    val sabIncome: Double,
    val sabExpenses: Double,
    val sabNet: Double,
    val sabSavingsRate: Double?,
    val sabTxCount: Int
) {
    val totalIncome: Double get() = fabIncome + sabIncome
    val totalExpenses: Double get() = fabExpenses + sabExpenses
    val fabIncomeShare: Float get() = if (totalIncome > 0.0) (fabIncome / totalIncome).toFloat() else 0.5f
    val sabIncomeShare: Float get() = if (totalIncome > 0.0) (sabIncome / totalIncome).toFloat() else 0.5f
    val fabExpenseShare: Float get() = if (totalExpenses > 0.0) (fabExpenses / totalExpenses).toFloat() else 0.5f
    val sabExpenseShare: Float get() = if (totalExpenses > 0.0) (sabExpenses / totalExpenses).toFloat() else 0.5f
}

data class AnnualVoucherStats(
    val totalCount: Int,
    val totalValue: Double,
    val fabCount: Int,
    val fabValue: Double,
    val sabCount: Int,
    val sabValue: Double,
    val activeVoucherMonths: Int
) {
    val hasVouchers: Boolean get() = totalCount > 0 || totalValue > 0.0
    val avgMonthlyValue: Double get() = if (activeVoucherMonths > 0) totalValue / activeVoucherMonths else 0.0
}

data class AnnualBudgetReport(
    val year: Int,
    val filter: AnnualPersonFilter,
    val totalIncome: Double,
    val totalExpenses: Double,
    val netBalance: Double,
    val savingsRate: Double?,
    val expenseToIncomeRatio: Float,
    val activeMonthsCount: Int,
    val avgMonthlyIncome: Double,
    val avgMonthlyExpense: Double,
    val avgMonthlyNet: Double,
    val avgDailyExpense: Double,
    val medianMonthlyExpense: Double,
    val transactionCount: Int,
    val avgTransactionAmount: Double,
    val surplusMonthsCount: Int,
    val deficitMonthsCount: Int,
    val previousYear: Int?,
    val yoyIncomeDeltaPct: Double?,
    val yoyExpenseDeltaPct: Double?,
    val yoyNetDelta: Double?,
    val personStats: PersonAnnualStats,
    val investedTotal: Double,
    val effectiveSavings: Double,
    val effectiveSavingsRate: Double?,
    val voucherStats: AnnualVoucherStats,
    val bestNetMonth: MonthlyBreakdown?,
    val worstNetMonth: MonthlyBreakdown?,
    val highestExpenseMonth: MonthlyBreakdown?,
    val lowestExpenseMonth: MonthlyBreakdown?,
    val topCategory: CategoryAnnualBreakdown?,
    val largestPayments: List<Payment>,
    val monthlyBreakdowns: List<MonthlyBreakdown>,
    val quarterlyBreakdowns: List<QuarterlyBreakdown>,
    val categoryBreakdowns: List<CategoryAnnualBreakdown>
) {
    val hasAnyData: Boolean
        get() = totalIncome > 0.0 || totalExpenses > 0.0 || transactionCount > 0 || voucherStats.hasVouchers
}

fun computeAnnualReport(
    year: Int,
    filter: AnnualPersonFilter,
    payments: List<Payment>,
    fabMonthlyIncomes: List<Double>,
    sabMonthlyIncomes: List<Double>,
    vouchersByMonth: List<List<Voucher>>,
    previousYearTotals: PreviousYearTotals?
): AnnualBudgetReport {
    val cal = Calendar.getInstance()
    val yearPayments = payments.filter {
        cal.time = it.date
        cal.get(Calendar.YEAR) == year
    }

    val filteredPayments = when (filter) {
        AnnualPersonFilter.ALL -> yearPayments
        AnnualPersonFilter.FAB -> yearPayments.filter { it.paidBy == Person.FAB }
        AnnualPersonFilter.SAB -> yearPayments.filter { it.paidBy == Person.SAB }
    }

    // Group payments by month index (0..11)
    val allPaymentsByMonth = Array<MutableList<Payment>>(12) { mutableListOf() }
    val filteredPaymentsByMonth = Array<MutableList<Payment>>(12) { mutableListOf() }

    yearPayments.forEach { payment ->
        cal.time = payment.date
        val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
        allPaymentsByMonth[month].add(payment)
        if (filter == AnnualPersonFilter.ALL ||
            (filter == AnnualPersonFilter.FAB && payment.paidBy == Person.FAB) ||
            (filter == AnnualPersonFilter.SAB && payment.paidBy == Person.SAB)
        ) {
            filteredPaymentsByMonth[month].add(payment)
        }
    }

    // Build 12 monthly breakdowns
    var runningCumulativeNet = 0.0
    val monthlyBreakdowns = (0 until 12).map { monthIndex ->
        val fabInc = fabMonthlyIncomes.getOrElse(monthIndex) { 0.0 }
        val sabInc = sabMonthlyIncomes.getOrElse(monthIndex) { 0.0 }
        val monthAllPayments = allPaymentsByMonth[monthIndex]
        val monthFilteredPayments = filteredPaymentsByMonth[monthIndex]

        val fabExp = monthAllPayments.filter { it.paidBy == Person.FAB }.sumOf { it.amount }
        val sabExp = monthAllPayments.filter { it.paidBy == Person.SAB }.sumOf { it.amount }

        val scopedIncome = when (filter) {
            AnnualPersonFilter.ALL -> fabInc + sabInc
            AnnualPersonFilter.FAB -> fabInc
            AnnualPersonFilter.SAB -> sabInc
        }
        val scopedExpenses = when (filter) {
            AnnualPersonFilter.ALL -> fabExp + sabExp
            AnnualPersonFilter.FAB -> fabExp
            AnnualPersonFilter.SAB -> sabExp
        }
        val scopedNet = scopedIncome - scopedExpenses
        val hasData = scopedIncome > 0.0 || scopedExpenses > 0.0 || monthFilteredPayments.isNotEmpty()
        if (hasData) {
            runningCumulativeNet += scopedNet
        }

        val monthVouchers = vouchersByMonth.getOrElse(monthIndex) { emptyList() }.filter {
            when (filter) {
                AnnualPersonFilter.ALL -> true
                AnnualPersonFilter.FAB -> it.whose == Person.FAB
                AnnualPersonFilter.SAB -> it.whose == Person.SAB
            }
        }
        val vCount = monthVouchers.sumOf { it.numberUsed }
        val vValue = monthVouchers.sumOf { it.value * it.numberUsed }

        val topCats = monthFilteredPayments
            .groupBy { it.category }
            .map { (cat, list) -> cat to list.sumOf { it.amount } }
            .sortedByDescending { it.second }
            .take(3)

        MonthlyBreakdown(
            monthIndex = monthIndex,
            income = scopedIncome,
            expenses = scopedExpenses,
            net = scopedNet,
            savingsRate = if (scopedIncome > 0.0) (scopedNet / scopedIncome) * 100.0 else null,
            cumulativeNet = runningCumulativeNet,
            fabIncome = fabInc,
            fabExpenses = fabExp,
            fabNet = fabInc - fabExp,
            sabIncome = sabInc,
            sabExpenses = sabExp,
            sabNet = sabInc - sabExp,
            transactionCount = monthFilteredPayments.size,
            vouchersCount = vCount,
            vouchersValue = vValue,
            topCategories = topCats,
            hasData = hasData
        )
    }

    val activeMonths = monthlyBreakdowns.filter { it.hasData }
    val activeMonthsCount = activeMonths.size
    val divisorMonths = if (activeMonthsCount > 0) activeMonthsCount.toDouble() else 1.0

    val totalIncome = monthlyBreakdowns.sumOf { it.income }
    val totalExpenses = monthlyBreakdowns.sumOf { it.expenses }
    val netBalance = totalIncome - totalExpenses
    val savingsRate = if (totalIncome > 0.0) (netBalance / totalIncome) * 100.0 else null
    val expenseToIncomeRatio = if (totalIncome > 0.0) {
        (totalExpenses / totalIncome).toFloat().coerceIn(0f, 1f)
    } else if (totalExpenses > 0.0) {
        1f
    } else {
        0f
    }

    // Active days estimate for daily burn rate
    val activeDays = activeMonths.sumOf { mb ->
        val c = Calendar.getInstance()
        c.set(year, mb.monthIndex, 1)
        c.getActualMaximum(Calendar.DAY_OF_MONTH)
    }.coerceAtLeast(1)

    val activeExpenseList = activeMonths.map { it.expenses }.sorted()
    val medianMonthlyExpense = when {
        activeExpenseList.isEmpty() -> 0.0
        activeExpenseList.size % 2 == 1 -> activeExpenseList[activeExpenseList.size / 2]
        else -> (activeExpenseList[activeExpenseList.size / 2 - 1] + activeExpenseList[activeExpenseList.size / 2]) / 2.0
    }

    val txCount = filteredPayments.size
    val avgTxAmount = if (txCount > 0) totalExpenses / txCount else 0.0
    val surplusMonths = activeMonths.count { it.net >= 0.0 }
    val deficitMonths = activeMonths.count { it.net < 0.0 }

    // Previous year comparison
    val prevIncome = previousYearTotals?.incomeFor(filter) ?: 0.0
    val prevExpenses = previousYearTotals?.expensesFor(filter) ?: 0.0
    val hasPrevData = prevIncome > 0.0 || prevExpenses > 0.0
    val yoyIncomeDeltaPct = if (prevIncome > 0.0 && totalIncome > 0.0) {
        ((totalIncome - prevIncome) / prevIncome) * 100.0
    } else null
    val yoyExpenseDeltaPct = if (prevExpenses > 0.0 && totalExpenses > 0.0) {
        ((totalExpenses - prevExpenses) / prevExpenses) * 100.0
    } else null
    val yoyNetDelta = if (hasPrevData && (totalIncome > 0.0 || totalExpenses > 0.0)) {
        netBalance - (prevIncome - prevExpenses)
    } else null

    // Full-family person comparison
    val fabIncTotal = fabMonthlyIncomes.sum()
    val sabIncTotal = sabMonthlyIncomes.sum()
    val fabExpTotal = yearPayments.filter { it.paidBy == Person.FAB }.sumOf { it.amount }
    val sabExpTotal = yearPayments.filter { it.paidBy == Person.SAB }.sumOf { it.amount }
    val fabNetTotal = fabIncTotal - fabExpTotal
    val sabNetTotal = sabIncTotal - sabExpTotal
    val personStats = PersonAnnualStats(
        fabIncome = fabIncTotal,
        fabExpenses = fabExpTotal,
        fabNet = fabNetTotal,
        fabSavingsRate = if (fabIncTotal > 0.0) (fabNetTotal / fabIncTotal) * 100.0 else null,
        fabTxCount = yearPayments.count { it.paidBy == Person.FAB },
        sabIncome = sabIncTotal,
        sabExpenses = sabExpTotal,
        sabNet = sabNetTotal,
        sabSavingsRate = if (sabIncTotal > 0.0) (sabNetTotal / sabIncTotal) * 100.0 else null,
        sabTxCount = yearPayments.count { it.paidBy == Person.SAB }
    )

    // Investments
    val investedTotal = filteredPayments
        .filter { it.category == Category.INVESTIMENTI }
        .sumOf { it.amount }
    val effectiveSavings = netBalance + investedTotal
    val effectiveSavingsRate = if (totalIncome > 0.0) (effectiveSavings / totalIncome) * 100.0 else null

    // Vouchers
    val allVouchersFlat = vouchersByMonth.flatten()
    val scopedVouchers = when (filter) {
        AnnualPersonFilter.ALL -> allVouchersFlat
        AnnualPersonFilter.FAB -> allVouchersFlat.filter { it.whose == Person.FAB }
        AnnualPersonFilter.SAB -> allVouchersFlat.filter { it.whose == Person.SAB }
    }
    val fabVouchers = allVouchersFlat.filter { it.whose == Person.FAB }
    val sabVouchers = allVouchersFlat.filter { it.whose == Person.SAB }
    val activeVoucherMonths = vouchersByMonth.count { monthList ->
        monthList.any { v ->
            val matchesFilter = when (filter) {
                AnnualPersonFilter.ALL -> true
                AnnualPersonFilter.FAB -> v.whose == Person.FAB
                AnnualPersonFilter.SAB -> v.whose == Person.SAB
            }
            matchesFilter && v.numberUsed > 0
        }
    }
    val voucherStats = AnnualVoucherStats(
        totalCount = scopedVouchers.sumOf { it.numberUsed },
        totalValue = scopedVouchers.sumOf { it.value * it.numberUsed },
        fabCount = fabVouchers.sumOf { it.numberUsed },
        fabValue = fabVouchers.sumOf { it.value * it.numberUsed },
        sabCount = sabVouchers.sumOf { it.numberUsed },
        sabValue = sabVouchers.sumOf { it.value * it.numberUsed },
        activeVoucherMonths = activeVoucherMonths
    )

    // Quarterly breakdowns
    val quarterlyBreakdowns = (0 until 4).map { q ->
        val monthsInQ = monthlyBreakdowns.subList(q * 3, q * 3 + 3)
        val qIncome = monthsInQ.sumOf { it.income }
        val qExpenses = monthsInQ.sumOf { it.expenses }
        val qNet = qIncome - qExpenses
        QuarterlyBreakdown(
            quarterNumber = q + 1,
            income = qIncome,
            expenses = qExpenses,
            net = qNet,
            savingsRate = if (qIncome > 0.0) (qNet / qIncome) * 100.0 else null,
            transactionCount = monthsInQ.sumOf { it.transactionCount },
            hasData = monthsInQ.any { it.hasData }
        )
    }

    // Category breakdowns
    val groupedByCategory = filteredPayments.groupBy { it.category }
    val categoryBreakdowns = groupedByCategory.map { (category, catPayments) ->
        val catTotal = catPayments.sumOf { it.amount }
        val catFab = catPayments.filter { it.paidBy == Person.FAB }.sumOf { it.amount }
        val catSab = catPayments.filter { it.paidBy == Person.SAB }.sumOf { it.amount }
        val monthlyTotals = DoubleArray(12)
        catPayments.forEach { p ->
            cal.time = p.date
            val m = cal.get(Calendar.MONTH).coerceIn(0, 11)
            monthlyTotals[m] += p.amount
        }
        val monthlyList = monthlyTotals.toList()
        var peakIdx: Int? = null
        var peakAmt = 0.0
        monthlyList.forEachIndexed { idx, amt ->
            if (amt > peakAmt) {
                peakAmt = amt
                peakIdx = idx
            }
        }
        CategoryAnnualBreakdown(
            category = category,
            total = catTotal,
            percentage = if (totalExpenses > 0.0) (catTotal / totalExpenses) * 100.0 else 0.0,
            monthlyAvg = if (activeMonthsCount > 0) catTotal / divisorMonths else 0.0,
            transactionCount = catPayments.size,
            avgPerTransaction = if (catPayments.isNotEmpty()) catTotal / catPayments.size else 0.0,
            fabTotal = catFab,
            sabTotal = catSab,
            monthlyTotals = monthlyList,
            peakMonthIndex = peakIdx,
            peakMonthAmount = peakAmt,
            topPayments = catPayments.sortedByDescending { it.amount }.take(3)
        )
    }.sortedByDescending { it.total }

    return AnnualBudgetReport(
        year = year,
        filter = filter,
        totalIncome = totalIncome,
        totalExpenses = totalExpenses,
        netBalance = netBalance,
        savingsRate = savingsRate,
        expenseToIncomeRatio = expenseToIncomeRatio,
        activeMonthsCount = activeMonthsCount,
        avgMonthlyIncome = if (activeMonthsCount > 0) totalIncome / divisorMonths else 0.0,
        avgMonthlyExpense = if (activeMonthsCount > 0) totalExpenses / divisorMonths else 0.0,
        avgMonthlyNet = if (activeMonthsCount > 0) netBalance / divisorMonths else 0.0,
        avgDailyExpense = if (activeMonthsCount > 0) totalExpenses / activeDays else 0.0,
        medianMonthlyExpense = medianMonthlyExpense,
        transactionCount = txCount,
        avgTransactionAmount = avgTxAmount,
        surplusMonthsCount = surplusMonths,
        deficitMonthsCount = deficitMonths,
        previousYear = if (hasPrevData) previousYearTotals?.year else null,
        yoyIncomeDeltaPct = yoyIncomeDeltaPct,
        yoyExpenseDeltaPct = yoyExpenseDeltaPct,
        yoyNetDelta = yoyNetDelta,
        personStats = personStats,
        investedTotal = investedTotal,
        effectiveSavings = effectiveSavings,
        effectiveSavingsRate = effectiveSavingsRate,
        voucherStats = voucherStats,
        bestNetMonth = activeMonths.maxByOrNull { it.net },
        worstNetMonth = activeMonths.minByOrNull { it.net },
        highestExpenseMonth = activeMonths.filter { it.expenses > 0.0 }.maxByOrNull { it.expenses },
        lowestExpenseMonth = activeMonths.filter { it.expenses > 0.0 }.minByOrNull { it.expenses },
        topCategory = categoryBreakdowns.firstOrNull(),
        largestPayments = filteredPayments.sortedByDescending { it.amount }.take(5),
        monthlyBreakdowns = monthlyBreakdowns,
        quarterlyBreakdowns = quarterlyBreakdowns,
        categoryBreakdowns = categoryBreakdowns
    )
}

fun formatCurrency(amount: Double, showSign: Boolean = false): String {
    val formatter = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val absFormatted = formatter.format(abs(amount))
    return when {
        amount < -0.005 -> "-$absFormatted €"
        showSign && amount > 0.005 -> "+$absFormatted €"
        else -> "$absFormatted €"
    }
}

fun formatCompactCurrency(amount: Double, showSign: Boolean = false): String {
    val absVal = abs(amount)
    val sign = when {
        amount < -0.005 -> "-"
        showSign && amount > 0.005 -> "+"
        else -> ""
    }
    return when {
        absVal >= 10000.0 -> "${sign}${"%.1f".format(Locale.getDefault(), absVal / 1000.0)}k €"
        absVal >= 1000.0 -> {
            val formatter = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            }
            "${sign}${formatter.format(absVal)} €"
        }
        else -> {
            val formatter = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            }
            "${sign}${formatter.format(absVal)} €"
        }
    }
}

fun Category.displayName(): String =
    name.lowercase(Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) }
