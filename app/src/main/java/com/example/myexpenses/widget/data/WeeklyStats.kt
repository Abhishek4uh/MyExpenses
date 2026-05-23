package com.example.myexpenses.widget.data

import java.time.LocalDate

data class DayStats(
    val date: LocalDate,
    val dayLabel: String,
    val expense: Long,
    val income: Long,
)

data class WeeklyStats(
    val rangeStart: LocalDate,
    val rangeEnd: LocalDate,
    val daily: List<DayStats>,
    val totalExpense: Long,
    val totalIncome: Long,
    val netBalance: Long,
    val expenseDeltaPct: Int?,
    val streakDays: Int,
    val todayIndex: Int,
    val hasAnyTransactions: Boolean,
) {
    companion object {
        fun empty(): WeeklyStats {
            val today = LocalDate.now()
            val start = today.minusDays(6)
            val daily = (0..6).map { i ->
                val d = start.plusDays(i.toLong())
                DayStats(d, d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.titlecase() }, 0L, 0L)
            }
            return WeeklyStats(
                rangeStart = start,
                rangeEnd = today,
                daily = daily,
                totalExpense = 0,
                totalIncome = 0,
                netBalance = 0,
                expenseDeltaPct = null,
                streakDays = 0,
                todayIndex = 6,
                hasAnyTransactions = false,
            )
        }
    }
}
