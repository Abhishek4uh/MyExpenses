package com.example.myexpenses.feature.export.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myexpenses.core.common.ExpenseCategory
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.data.PreferencesRepository
import com.example.myexpenses.core.data.TransactionRepository
import com.example.myexpenses.feature.analytics.domain.InsightsRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** Per-category breakdown row for the report (replaces analytics' GroupAmount,
 *  which rolls categories up to 6 groups — for the export we want every
 *  individual category visible). */
data class CategoryAmount(
    val category: ExpenseCategory,
    val amount: Double,
    val pct: Float,           // 0..1 of section total
    val transactionCount: Int,
)

data class ReportTotals(
    val income: Double,
    val expense: Double,
    val saved: Double,
    val savingsRate: Float,   // 0..1; 0 when income == 0
)

data class ExportReportState(
    val range: InsightsRange = InsightsRange.Week(LocalDate.now()),
    val periodLabel: String = "",
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val userName: String = "",
    val totals: ReportTotals = ReportTotals(0.0, 0.0, 0.0, 0f),
    val expenseBreakdown: List<CategoryAmount> = emptyList(),
    val incomeBreakdown: List<CategoryAmount> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
)

@HiltViewModel
class ExportReportViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    preferencesRepository: PreferencesRepository,
) : ViewModel() {

    private val _range = MutableStateFlow<InsightsRange>(InsightsRange.Week(LocalDate.now()))
    val range: StateFlow<InsightsRange> = _range.asStateFlow()

    val state: StateFlow<ExportReportState> = combine(
        _range,
        transactionRepository.getAllTransactions(),
        preferencesRepository.getUserPreferences(),
        preferencesRepository.getRegistrationEpochMs(),
    ) { range, all, prefs, epochMs ->
        val onboardingDate = if (epochMs > 0L) {
            Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).toLocalDate()
        } else {
            LocalDate.now().minusYears(1)
        }
        buildState(range, all, prefs.name, LocalDate.now(), onboardingDate)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExportReportState(),
    )

    fun onRangeChange(newRange: InsightsRange) {
        // Tab switches don't support Custom for the export feature
        if (newRange is InsightsRange.Custom) return
        _range.value = newRange
    }

    fun navigatePeriod(forward: Boolean) {
        if (_range.value is InsightsRange.Custom) return
        _range.value = if (forward) _range.value.navigateForward() else _range.value.navigateBack()
    }
}

private fun buildState(
    range: InsightsRange,
    all: List<Transaction>,
    userName: String,
    today: LocalDate,
    onboardingDate: LocalDate,
): ExportReportState {
    val (start, end) = range.bounds()

    val inRange = all.filter {
        val d = it.dateTime.toLocalDate()
        !d.isBefore(start) && !d.isAfter(end)
    }

    val expenses = inRange.filter { it.type == TransactionType.EXPENSE }
    val incomes  = inRange.filter { it.type == TransactionType.INCOME }
    val totalExpense = expenses.sumOf { it.amount }
    val totalIncome  = incomes.sumOf  { it.amount }
    val saved = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0.0) (saved / totalIncome).toFloat() else 0f

    return ExportReportState(
        range = range,
        periodLabel = range.displayLabel(),
        canGoBack = range.canGoBack(onboardingDate),
        canGoForward = range.canGoForward(today),
        userName = userName,
        totals = ReportTotals(
            income = totalIncome,
            expense = totalExpense,
            saved = saved,
            savingsRate = savingsRate,
        ),
        expenseBreakdown = breakdownFor(expenses, totalExpense),
        incomeBreakdown  = breakdownFor(incomes,  totalIncome),
        transactions = inRange.sortedByDescending { it.dateTime },
    )
}

private fun breakdownFor(txs: List<Transaction>, total: Double): List<CategoryAmount> {
    if (total <= 0.0) return emptyList()
    return txs.groupBy { it.category }
        .map { (cat, list) ->
            val amt = list.sumOf { it.amount }
            CategoryAmount(
                category = cat,
                amount = amt,
                pct = (amt / total).toFloat(),
                transactionCount = list.size,
            )
        }
        .sortedByDescending { it.amount }
}
