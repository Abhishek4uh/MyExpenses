package com.example.myexpenses.widget.data

import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.data.TransactionDao
import com.example.myexpenses.core.data.TransactionEntity
import com.example.myexpenses.core.domain.GetStreakUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class WeeklyStatsRepository @Inject constructor(
    private val dao: TransactionDao,
    private val getStreak: GetStreakUseCase,
) {

    fun observe(): Flow<WeeklyStats> {
        val today = LocalDate.now()
        val currStart = today.minusDays(6)
        val prevEnd = currStart.minusDays(1)
        val prevStart = prevEnd.minusDays(6)

        val (currStartMs, currEndMs) = currStart.toRangeMillis(today)
        val (prevStartMs, prevEndMs) = prevStart.toRangeMillis(prevEnd)

        return combine(
            dao.getByDateRange(currStartMs, currEndMs),
            dao.getByDateRange(prevStartMs, prevEndMs),
            getStreak.invoke(),
        ) { curr, prev, streak ->
            buildWeeklyStats(
                rangeStart = currStart,
                rangeEnd = today,
                currTxns = curr,
                prevTxns = prev,
                streakDays = streak.currentStreak,
            )
        }
    }

    private fun buildWeeklyStats(
        rangeStart: LocalDate,
        rangeEnd: LocalDate,
        currTxns: List<TransactionEntity>,
        prevTxns: List<TransactionEntity>,
        streakDays: Int,
    ): WeeklyStats {
        val zone = ZoneId.systemDefault()
        val bucketed = currTxns.groupBy {
            Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate()
        }
        val daily = (0..6).map { i ->
            val date = rangeStart.plusDays(i.toLong())
            val bucket = bucketed[date].orEmpty()
            DayStats(
                date = date,
                dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                expense = bucket.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }.toLong(),
                income = bucket.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }.toLong(),
            )
        }

        val totalExpense = daily.sumOf { it.expense }
        val totalIncome = daily.sumOf { it.income }
        val prevExpense = prevTxns.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }.toLong()
        val deltaPct = computeDeltaPct(curr = totalExpense, prev = prevExpense)
        val todayIndex = (rangeEnd.toEpochDay() - rangeStart.toEpochDay()).toInt().coerceIn(0, 6)

        return WeeklyStats(
            rangeStart = rangeStart,
            rangeEnd = rangeEnd,
            daily = daily,
            totalExpense = totalExpense,
            totalIncome = totalIncome,
            netBalance = totalIncome - totalExpense,
            expenseDeltaPct = deltaPct,
            streakDays = streakDays,
            todayIndex = todayIndex,
            hasAnyTransactions = currTxns.isNotEmpty(),
        )
    }

    private fun computeDeltaPct(curr: Long, prev: Long): Int? {
        if (prev == 0L) return null
        return (((curr - prev).toDouble() / prev) * 100).roundToInt()
    }

    private fun LocalDate.toRangeMillis(end: LocalDate): Pair<Long, Long> {
        val zone = ZoneId.systemDefault()
        val startMs = this.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = end.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1L
        return startMs to endMs
    }
}
