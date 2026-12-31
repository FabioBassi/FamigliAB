package com.fabiobassi.famigliab.ui.features.budgeting

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fabiobassi.famigliab.data.Category
import com.fabiobassi.famigliab.data.Income
import com.fabiobassi.famigliab.data.Person
import com.fabiobassi.famigliab.data.Payment
import com.fabiobassi.famigliab.data.Voucher
import com.fabiobassi.famigliab.file.CsvFileManager
import com.fabiobassi.famigliab.file.CsvFileType
import com.fabiobassi.famigliab.ui.features.budgeting.annual.PreviousYearTotals
import com.fabiobassi.famigliab.wearsync.WearSyncEvent
import com.fabiobassi.famigliab.wearsync.WearSyncEventBus
import com.fabiobassi.famigliab.wearsync.WearSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class BudgetingViewModel(application: Application) : AndroidViewModel(application) {

    private val csvFileManager = CsvFileManager(application.applicationContext)

    private val _payments = MutableStateFlow<List<Payment>>(emptyList())
    val payments: StateFlow<List<Payment>> = _payments
    private val _incomes = MutableStateFlow<List<Income>>(emptyList())
    val incomes: StateFlow<List<Income>> = _incomes
    private val _vouchers = MutableStateFlow<List<Voucher>>(emptyList())
    val vouchers: StateFlow<List<Voucher>> = _vouchers

    private val _currentDate = MutableStateFlow(Date())
    val currentDate: StateFlow<Date> = _currentDate

    private val _isAnnualReport = MutableStateFlow(false)
    val isAnnualReport: StateFlow<Boolean> = _isAnnualReport

    private val _fabAnnualIncomes = MutableStateFlow<List<Double>>(List(12) { 0.0 })
    val fabAnnualIncomes: StateFlow<List<Double>> = _fabAnnualIncomes

    private val _sabAnnualIncomes = MutableStateFlow<List<Double>>(List(12) { 0.0 })
    val sabAnnualIncomes: StateFlow<List<Double>> = _sabAnnualIncomes

    private val _annualVouchersByMonth = MutableStateFlow<List<List<Voucher>>>(List(12) { emptyList() })
    val annualVouchersByMonth: StateFlow<List<List<Voucher>>> = _annualVouchersByMonth

    private val _previousYearTotals = MutableStateFlow<PreviousYearTotals?>(null)
    val previousYearTotals: StateFlow<PreviousYearTotals?> = _previousYearTotals

    init {
        loadDataForMonth(_currentDate.value)
        viewModelScope.launch {
            WearSyncEventBus.events.collect { event ->
                if (event == WearSyncEvent.BUDGETING) {
                    if (_isAnnualReport.value) {
                        loadDataForYear(_currentDate.value)
                    } else {
                        loadDataForMonth(_currentDate.value)
                    }
                }
            }
        }
    }

    private fun loadDataForMonth(date: Date) {
        val paymentsList = mutableListOf<Payment>()
        val proxy = csvFileManager.readData(CsvFileType.PAYMENTS, date, Payment::fromCsvRow)
        for (payment in proxy) {
            paymentsList.add(payment)
        }
        _payments.value = paymentsList

        val incomesList = mutableListOf<Income>()
        for (income in csvFileManager.readData(CsvFileType.INCOMES, date, Income::fromCsvRow)) {
            incomesList.add(income)
        }
        _incomes.value = incomesList

        val vouchersList = mutableListOf<Voucher>()
        for (voucher in csvFileManager.readData(CsvFileType.VOUCHERS, date, Voucher::fromCsvRow)) {
            vouchersList.add(voucher)
        }
        _vouchers.value = vouchersList
    }

    private fun loadDataForYear(date: Date) {
        val calendar = Calendar.getInstance()
        calendar.time = date
        val year = calendar.get(Calendar.YEAR)

        val allPayments = mutableListOf<Payment>()
        val allIncomes = mutableListOf<Income>()
        val allVouchers = mutableListOf<Voucher>()
        val vouchersPerMonth = MutableList<List<Voucher>>(12) { emptyList() }
        val fabIncomes = MutableList(12) { 0.0 }
        val sabIncomes = MutableList(12) { 0.0 }

        for (month in 0..11) {
            calendar.set(year, month, 1)
            val monthDate = calendar.time
            val monthPayments = csvFileManager.readData(CsvFileType.PAYMENTS, monthDate, Payment::fromCsvRow)
            val monthIncomes = csvFileManager.readData(CsvFileType.INCOMES, monthDate, Income::fromCsvRow)
            val monthVouchers = csvFileManager.readData(CsvFileType.VOUCHERS, monthDate, Voucher::fromCsvRow)

            allPayments.addAll(monthPayments)
            allIncomes.addAll(monthIncomes)
            allVouchers.addAll(monthVouchers)
            vouchersPerMonth[month] = monthVouchers

            fabIncomes[month] = monthIncomes.filter { it.paidTo == Person.FAB }.sumOf { it.amount }
            sabIncomes[month] = monthIncomes.filter { it.paidTo == Person.SAB }.sumOf { it.amount }
        }

        // Load previous year aggregates for Year-over-Year comparisons
        val prevYear = year - 1
        var prevFabIncome = 0.0
        var prevSabIncome = 0.0
        var prevFabExpenses = 0.0
        var prevSabExpenses = 0.0
        for (month in 0..11) {
            calendar.set(prevYear, month, 1)
            val prevMonthDate = calendar.time
            val prevPayments = csvFileManager.readData(CsvFileType.PAYMENTS, prevMonthDate, Payment::fromCsvRow)
            val prevIncomes = csvFileManager.readData(CsvFileType.INCOMES, prevMonthDate, Income::fromCsvRow)
            prevFabExpenses += prevPayments.filter { it.paidBy == Person.FAB }.sumOf { it.amount }
            prevSabExpenses += prevPayments.filter { it.paidBy == Person.SAB }.sumOf { it.amount }
            prevFabIncome += prevIncomes.filter { it.paidTo == Person.FAB }.sumOf { it.amount }
            prevSabIncome += prevIncomes.filter { it.paidTo == Person.SAB }.sumOf { it.amount }
        }
        val prevTotals = PreviousYearTotals(
            year = prevYear,
            fabIncome = prevFabIncome,
            sabIncome = prevSabIncome,
            fabExpenses = prevFabExpenses,
            sabExpenses = prevSabExpenses
        )

        _payments.value = allPayments
        _incomes.value = allIncomes
        _vouchers.value = allVouchers
        _fabAnnualIncomes.value = fabIncomes
        _sabAnnualIncomes.value = sabIncomes
        _annualVouchersByMonth.value = vouchersPerMonth
        _previousYearTotals.value = if (prevTotals.hasData) prevTotals else null
    }

    fun toggleAnnualReport() {
        _isAnnualReport.value = !_isAnnualReport.value
        if (_isAnnualReport.value) {
            loadDataForYear(_currentDate.value)
        } else {
            loadDataForMonth(_currentDate.value)
        }
    }

    fun addPayment(date: Date, description: String, amount: Double, category: Category, paidBy: Person) {
        val newPayment = Payment(
            date = date,
            description = description,
            amount = amount,
            paidBy = paidBy,
            category = category,
        )

        val paymentCalendar = Calendar.getInstance().apply { time = date }
        val currentCalendar = Calendar.getInstance().apply { time = _currentDate.value }

        if (!_isAnnualReport.value &&
            paymentCalendar.get(Calendar.MONTH) == currentCalendar.get(Calendar.MONTH) &&
            paymentCalendar.get(Calendar.YEAR) == currentCalendar.get(Calendar.YEAR)) {
            val updatedPayments = _payments.value + newPayment
            _payments.value = updatedPayments
            csvFileManager.writeData(CsvFileType.PAYMENTS, _currentDate.value, updatedPayments)
        } else {
            val otherMonthPayments = csvFileManager.readData(CsvFileType.PAYMENTS, date, Payment::fromCsvRow)
            val updatedOtherMonthPayments = otherMonthPayments + newPayment
            csvFileManager.writeData(CsvFileType.PAYMENTS, date, updatedOtherMonthPayments)
        }

        if (_isAnnualReport.value) loadDataForYear(_currentDate.value)
        WearSyncManager.pushSnapshotAsync(getApplication())
    }

    fun updatePayment(oldPayment: Payment, newPayment: Payment) {
        val oldDate = oldPayment.date
        val newDate = newPayment.date

        val oldCal = Calendar.getInstance().apply { time = oldDate }
        val newCal = Calendar.getInstance().apply { time = newDate }

        val sameMonth = oldCal.get(Calendar.MONTH) == newCal.get(Calendar.MONTH) &&
                oldCal.get(Calendar.YEAR) == newCal.get(Calendar.YEAR)

        if (sameMonth) {
            val monthPayments = csvFileManager.readData(CsvFileType.PAYMENTS, oldDate, Payment::fromCsvRow).toMutableList()
            val index = monthPayments.indexOfFirst { it.id == oldPayment.id }
            if (index != -1) {
                monthPayments[index] = newPayment
                csvFileManager.writeData(CsvFileType.PAYMENTS, oldDate, monthPayments)
            }
        } else {
            val oldMonthPayments = csvFileManager.readData(CsvFileType.PAYMENTS, oldDate, Payment::fromCsvRow).filter { it.id != oldPayment.id }
            csvFileManager.writeData(CsvFileType.PAYMENTS, oldDate, oldMonthPayments)

            val newMonthPayments = csvFileManager.readData(CsvFileType.PAYMENTS, newDate, Payment::fromCsvRow) + newPayment
            csvFileManager.writeData(CsvFileType.PAYMENTS, newDate, newMonthPayments)
        }

        if (_isAnnualReport.value) {
            loadDataForYear(_currentDate.value)
        } else {
            loadDataForMonth(_currentDate.value)
        }
        WearSyncManager.pushSnapshotAsync(getApplication())
    }

    fun deletePayment(paymentId: String) {
        val updatedPayments = _payments.value.filter { it.id != paymentId }
        _payments.value = updatedPayments
        csvFileManager.writeData(CsvFileType.PAYMENTS, _currentDate.value, updatedPayments)
        if (_isAnnualReport.value) loadDataForYear(_currentDate.value)
        WearSyncManager.pushSnapshotAsync(getApplication())
    }

    fun addIncome(description: String, amount: Double, paidTo: Person) {
        val newIncome = Income(
            description = description,
            amount = amount,
            paidTo = paidTo,
        )
        val updatedIncomes = _incomes.value + newIncome
        _incomes.value = updatedIncomes
        csvFileManager.writeData(CsvFileType.INCOMES, _currentDate.value, updatedIncomes)
        if (_isAnnualReport.value) loadDataForYear(_currentDate.value)
        WearSyncManager.pushSnapshotAsync(getApplication())
    }

    fun deleteIncome(income: Income) {
        val updatedIncomes = _incomes.value.filter { it != income }
        _incomes.value = updatedIncomes
        csvFileManager.writeData(CsvFileType.INCOMES, _currentDate.value, updatedIncomes)
        if (_isAnnualReport.value) loadDataForYear(_currentDate.value)
        WearSyncManager.pushSnapshotAsync(getApplication())
    }

    fun updateVouchers(fabVouchers: Int, sabVouchers: Int, fabVoucherValue: Double, sabVoucherValue: Double) {
        val fabVoucher = _vouchers.value.firstOrNull { it.whose == Person.FAB }
        val sabVoucher = _vouchers.value.firstOrNull { it.whose == Person.SAB }

        val updatedVouchers = mutableListOf<Voucher>()

        if (fabVoucher != null) {
            updatedVouchers.add(fabVoucher.copy(numberUsed = fabVouchers, value = fabVoucherValue))
        } else {
            updatedVouchers.add(Voucher(value = fabVoucherValue, numberUsed = fabVouchers, whose = Person.FAB))
        }

        if (sabVoucher != null) {
            updatedVouchers.add(sabVoucher.copy(numberUsed = sabVouchers, value = sabVoucherValue))
        } else {
            updatedVouchers.add(Voucher(value = sabVoucherValue, numberUsed = sabVouchers, whose = Person.SAB))
        }

        _vouchers.value = updatedVouchers
        csvFileManager.writeData(CsvFileType.VOUCHERS, _currentDate.value, updatedVouchers)
        WearSyncManager.pushSnapshotAsync(getApplication())
    }

    fun nextMonth() {
        val calendar = Calendar.getInstance()
        calendar.time = _currentDate.value
        calendar.add(Calendar.MONTH, 1)
        _currentDate.value = calendar.time
        loadDataForMonth(_currentDate.value)
    }

    fun previousMonth() {
        val calendar = Calendar.getInstance()
        calendar.time = _currentDate.value
        calendar.add(Calendar.MONTH, -1)
        _currentDate.value = calendar.time
        loadDataForMonth(_currentDate.value)
    }

    fun nextYear() {
        val calendar = Calendar.getInstance()
        calendar.time = _currentDate.value
        calendar.add(Calendar.YEAR, 1)
        _currentDate.value = calendar.time
        if (_isAnnualReport.value) {
            loadDataForYear(_currentDate.value)
        } else {
            loadDataForMonth(_currentDate.value)
        }
    }

    fun previousYear() {
        val calendar = Calendar.getInstance()
        calendar.time = _currentDate.value
        calendar.add(Calendar.YEAR, -1)
        _currentDate.value = calendar.time
        if (_isAnnualReport.value) {
            loadDataForYear(_currentDate.value)
        } else {
            loadDataForMonth(_currentDate.value)
        }
    }

    fun setMonth(year: Int, month: Int) {
        _isAnnualReport.value = false
        val calendar = Calendar.getInstance()
        calendar.time = _currentDate.value
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month)
        _currentDate.value = calendar.time
        loadDataForMonth(_currentDate.value)
    }
}
