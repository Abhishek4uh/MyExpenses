package com.example.myexpenses.feature.analytics.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.data.CategoryRepository
import com.example.myexpenses.core.data.TransactionRepository
import com.example.myexpenses.core.navigation.route.Args
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class CategoryDetailState(
    val category: Category? = null,
    val periodLabel: String = "",
    val totalSpend: Long = 0L,
    val trend: TrendSeries = TrendSeries(emptyList(), emptyList(), emptyList()),
    val transactions: List<Transaction> = emptyList(),
)

@HiltViewModel
class CategoryDetailViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val categoryId: String = savedStateHandle.get<String>(Args.CATEGORY_ID) ?: ""

    val state: StateFlow<CategoryDetailState> = combine(
        transactionRepository.getAllTransactions(),
        categoryRepository.observeById(),
    ) { all, byId ->
        buildState(byId[categoryId], all, LocalDate.now())
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoryDetailState(),
    )
}

private fun buildState(
    category: Category?,
    all: List<Transaction>,
    today: LocalDate,
): CategoryDetailState {
    if (category == null) return CategoryDetailState()

    // Current month bounds
    val first = today.withDayOfMonth(1)
    val last = first.plusMonths(1).minusDays(1)

    val inMonth = all.filter {
        it.category.id == category.id &&
            !it.dateTime.toLocalDate().isBefore(first) &&
            !it.dateTime.toLocalDate().isAfter(last)
    }

    val total = inMonth.sumOf { it.amount }.toLong()

    // Per-day trend buckets
    val days = first.lengthOfMonth()
    val byDate = inMonth.groupBy { it.dateTime.toLocalDate() }
        .mapValues { (_, txs) -> txs.sumOf { it.amount }.toLong() }
    val values = (0 until days).map { offset -> byDate[first.plusDays(offset.toLong())] ?: 0L }
    val labels = (1..days).map { it.toString() }
    val ticks = listOf(0, days / 2, days - 1).distinct()
    val trend = TrendSeries(values, labels, ticks)

    val periodLabel = today.format(DateTimeFormatter.ofPattern("MMMM yyyy"))

    return CategoryDetailState(
        category = category,
        periodLabel = periodLabel,
        totalSpend = total,
        trend = trend,
        transactions = inMonth.sortedByDescending { it.dateTime },
    )
}
