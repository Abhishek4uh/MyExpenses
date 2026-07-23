package com.example.myexpenses.core.data

import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.CategoryBreakdown
import com.example.myexpenses.core.common.DailyAggregate
import com.example.myexpenses.core.common.DashboardStats
import com.example.myexpenses.core.common.MonthlyAggregate
import com.example.myexpenses.core.common.PendingSmsTransaction
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.widget.WidgetUpdateManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepositoryImpl @Inject constructor(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val pendingSmsDao: PendingSmsDao,
    private val widgetUpdateManager: WidgetUpdateManager,
) : TransactionRepository {

    /** id → Category snapshot used to hydrate every transaction read. */
    private val categoriesById: Flow<Map<String, Category>> =
        categoryDao.observeAll().map { list -> list.associate { it.id to it.toDomain() } }

    /** Hydrates entity flows with resolved categories — reused by every read path. */
    private fun Flow<List<TransactionEntity>>.hydrated(): Flow<List<Transaction>> =
        combine(categoriesById) { entities, cats -> entities.map { it.toDomain(cats) } }

    override suspend fun insertTransaction(transaction: Transaction) {
        transactionDao.insert(transaction.toEntity())
        widgetUpdateManager.update()
    }

    override suspend fun updateTransaction(transaction: Transaction) {
        transactionDao.update(transaction.toEntity())
        widgetUpdateManager.update()
    }

    override suspend fun deleteTransaction(id: String) {
        transactionDao.deleteById(id)
        widgetUpdateManager.update()
    }

    override suspend fun deleteAllTransactions() {
        transactionDao.deleteAll()
        widgetUpdateManager.update()
    }

    override fun getTransactionById(id: String): Flow<Transaction?> =
        transactionDao.getById(id).combine(categoriesById) { entity, cats ->
            entity?.toDomain(cats)
        }

    override fun getAllTransactions(): Flow<List<Transaction>> =
        transactionDao.getAll().hydrated()

    override fun getTransactionsForDay(date: LocalDateTime): Flow<List<Transaction>> {
        val start = date.toLocalDate().atStartOfDay().toEpochMilli()
        val end = date.toLocalDate().atTime(23, 59, 59).toEpochMilli()
        return transactionDao.getByDateRange(start, end).hydrated()
    }

    override fun getTransactionsForWeek(
        startOfWeek: LocalDateTime,
        endOfWeek: LocalDateTime
    ): Flow<List<Transaction>> =
        transactionDao.getByDateRange(
            startOfWeek.toEpochMilli(),
            endOfWeek.toEpochMilli()
        ).hydrated()

    override fun getTransactionsForMonth(month: Int, year: Int): Flow<List<Transaction>> {
        val start = LocalDateTime.of(year, month, 1, 0, 0).toEpochMilli()
        val end = LocalDateTime.of(year, month, daysInMonth(month, year), 23, 59, 59).toEpochMilli()
        return transactionDao.getByDateRange(start, end).hydrated()
    }

    override fun getTransactionsForYear(year: Int): Flow<List<Transaction>> {
        val start = LocalDateTime.of(year, 1, 1, 0, 0).toEpochMilli()
        val end = LocalDateTime.of(year, 12, 31, 23, 59, 59).toEpochMilli()
        return transactionDao.getByDateRange(start, end).hydrated()
    }

    override fun getDashboardStats(
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): Flow<DashboardStats> =
        transactionDao.getIncomeExpenseTotals(
            startDate.toEpochMilli(),
            endDate.toEpochMilli()
        ).map { totals ->
            DashboardStats(
                totalIncome = totals.income,
                totalExpense = totals.expense
            )
        }

    override fun getCategoryBreakdown(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        type: TransactionType
    ): Flow<List<CategoryBreakdown>> =
        transactionDao.getCategoryTotals(
            type = type.name,
            startMs = startDate.toEpochMilli(),
            endMs = endDate.toEpochMilli()
        ).combine(categoriesById) { totals, cats -> totals.toDomainBreakdown(cats) }

    override fun getDailyAggregates(
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): Flow<List<DailyAggregate>> =
        transactionDao.getDailyAggregates(
            startDate.toEpochMilli(),
            endDate.toEpochMilli()
        ).map { list -> list.map { it.toDomain() } }

    override fun getMonthlyAggregates(year: Int): Flow<List<MonthlyAggregate>> =
        transactionDao.getMonthlyAggregates(year.toString())
            .map { list -> list.map { it.toDomain() } }

    override fun getPendingSmsTransactions(): Flow<List<PendingSmsTransaction>> =
        pendingSmsDao.getAll().map { list -> list.map { it.toDomain() } }

    override fun observePendingSmsCount(): Flow<Int> =
        pendingSmsDao.observeCount()

    override suspend fun insertPendingSmsTransaction(pending: PendingSmsTransaction) =
        pendingSmsDao.insert(pending.toEntity())

    override suspend fun deletePendingSmsTransaction(id: String) =
        pendingSmsDao.deleteById(id)

    override suspend fun clearAllPendingSms() =
        pendingSmsDao.deleteAll()

    override suspend fun getAcceptedSmsIds(): Set<String> =
        transactionDao.smsTransactionIds().toSet()

    private fun daysInMonth(month: Int, year: Int): Int = java.time.YearMonth.of(year, month).lengthOfMonth()
}
