package com.example.myexpenses.core.data

import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.CategoryBreakdown
import com.example.myexpenses.core.common.DailyAggregate
import com.example.myexpenses.core.common.DashboardStats
import com.example.myexpenses.core.common.MonthlyAggregate
import com.example.myexpenses.core.common.PendingSmsTransaction
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import com.example.myexpenses.core.common.UserPreferences
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

/**
 * Single source of truth for categories. Every surface that shows or picks a
 * category (Add screen, SMS suggestions, Settings management, Insights)
 * observes these flows, so a category added in Settings appears everywhere
 * immediately.
 */
interface CategoryRepository {

    fun observeAll(): Flow<List<Category>>

    fun observeByType(type: TransactionType): Flow<List<Category>>

    /** id → Category snapshot used to hydrate transactions. */
    fun observeById(): Flow<Map<String, Category>>

    suspend fun getById(id: String): Category?

    /**
     * Adds a user category. Label is trimmed + upper-cased; id is slugged from
     * the label. Returns the created [Category], or null when the label is
     * blank or collides with an existing id.
     */
    suspend fun add(type: TransactionType, label: String, emoji: String): Category?

    /**
     * Deletes a custom category, atomically reassigning its transactions to
     * MISCELLANEOUS. No-op on defaults.
     */
    suspend fun delete(id: String)
}

interface TransactionRepository {

    // ─── CRUD ────────────────────────────────────────────────────────────────

    suspend fun insertTransaction(transaction: Transaction)
    suspend fun updateTransaction(transaction: Transaction)
    suspend fun deleteTransaction(id: String)
    suspend fun deleteAllTransactions()
    fun getTransactionById(id: String): Flow<Transaction?>

    // ─── Queries ──────────────────────────────────────────────────────────────

    fun getAllTransactions(): Flow<List<Transaction>>

    fun getTransactionsForDay(date: LocalDateTime): Flow<List<Transaction>>

    fun getTransactionsForWeek(
        startOfWeek: LocalDateTime,
        endOfWeek: LocalDateTime
    ): Flow<List<Transaction>>

    fun getTransactionsForMonth(
        month: Int,
        year: Int
    ): Flow<List<Transaction>>

    fun getTransactionsForYear(year: Int): Flow<List<Transaction>>

    // ─── Aggregates ───────────────────────────────────────────────────────────

    fun getDashboardStats(
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): Flow<DashboardStats>

    fun getCategoryBreakdown(
        startDate: LocalDateTime,
        endDate: LocalDateTime,
        type: TransactionType
    ): Flow<List<CategoryBreakdown>>

    fun getDailyAggregates(
        startDate: LocalDateTime,
        endDate: LocalDateTime
    ): Flow<List<DailyAggregate>>

    fun getMonthlyAggregates(year: Int): Flow<List<MonthlyAggregate>>

    // ─── Pending SMS Transactions ─────────────────────────────────────────────

    fun getPendingSmsTransactions(): Flow<List<PendingSmsTransaction>>
    fun observePendingSmsCount(): Flow<Int>
    suspend fun insertPendingSmsTransaction(pending: PendingSmsTransaction)
    suspend fun deletePendingSmsTransaction(id: String)
    suspend fun clearAllPendingSms()

    /** Ids of SMS already accepted into the ledger — used to suppress re-staging. */
    suspend fun getAcceptedSmsIds(): Set<String>
}

interface PreferencesRepository {
    fun getUserPreferences(): Flow<UserPreferences>
    suspend fun updateDarkTheme(isDark: Boolean)
    suspend fun updateSmsReaderEnabled(enabled: Boolean)
    suspend fun updateRemindersEnabled(enabled: Boolean)
    suspend fun updateName(name: String)
    suspend fun setOnboardingComplete()

    /**
     * Epoch-milliseconds when the user completed onboarding.
     * Returns 0L if the key is absent (should never happen for new installs).
     * SMS sync must only import messages with [timestamp >= this value].
     */
    fun getRegistrationEpochMs(): Flow<Long>

    // ─── Insights screen range ─────────────────────────────────────────────────
    /**
     * Triple of (rangeKey, customStartEpochDay?, customEndEpochDay?). Custom
     * dates are populated only when [rangeKey] equals "custom".
     */
    fun getInsightsRange(): Flow<Triple<String, Long?, Long?>>
    suspend fun updateInsightsRange(rangeKey: String, customStartEpochDay: Long?, customEndEpochDay: Long?)

    // ─── Dismissed pending-SMS ids ──────────────────────────────────────────────
    /**
     * Stable ids of SMS the user dismissed or cleared from the pending inbox.
     * [SmsSyncService] consults this set so those messages are never re-staged.
     */
    suspend fun getDismissedSmsIds(): Set<String>
    suspend fun addDismissedSmsIds(ids: Collection<String>)
    suspend fun clearDismissedSmsIds()
}
