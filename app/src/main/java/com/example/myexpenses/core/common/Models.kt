package com.example.myexpenses.core.common

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

// ─── Transaction Type ───────────────────────────────────────────────────────

enum class TransactionType {
    INCOME, EXPENSE
}

// ─── Entry Source ───────────────────────────────────────────────────────────

enum class EntrySource {
    MANUAL,   //User typed it in
    VOICE,    //Parsed from speech (reserved for future re-introduction)
    SMS       //Auto-read from bank SMS
}

// ─── Category ───────────────────────────────────────────────────────────────

/**
 * A spending/income category. Room-backed and user-extensible — the 21
 * defaults are seeded on first launch and custom ones are added from
 * Settings ▸ Categories. Labels are stored and displayed in CAPS.
 *
 * [tone] is an OKLCH hue (0..360) that drives every tint of this category
 * across the app (list glyphs, picker tiles, charts, drill-downs) so custom
 * categories get consistent theming for free.
 */
data class Category(
    val id: String,            // "food", "pocket_money", …
    val label: String,         // "FOOD" — always CAPS
    val emoji: String,         // "🍜"
    val tone: Int,             // OKLCH hue 0..360
    val type: TransactionType,
    val isCustom: Boolean = false,  // user-created ⇒ deletable
    val sortOrder: Int = 0,
)

// ─── Core Transaction Model ──────────────────────────────────────────────────

data class Transaction(
    val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val type: TransactionType,
    val category: Category,
    val note: String = "",
    val source: EntrySource = EntrySource.MANUAL,
    val dateTime: LocalDateTime = LocalDateTime.now(),
    val isConfirmed: Boolean = true,  // false = pending SMS confirm
    // Raw SMS retained only for SMS-sourced rows → shown on the detail screen.
    val smsBody: String? = null,
    val sender: String? = null,
)

// ─── Dashboard Stats ──────────────────────────────────────────────────────────

data class DashboardStats(
    val totalIncome: Double,
    val totalExpense: Double,
    val netBalance: Double = totalIncome - totalExpense,
    val savingsRate: Float = if (totalIncome > 0) ((totalIncome - totalExpense) / totalIncome * 100).toFloat() else 0f
)

data class CategoryBreakdown(
    val category: Category,
    val amount: Double,
    val percentage: Float,
    val transactionCount: Int
)

data class DailyAggregate(
    val date: LocalDateTime,
    val income: Double,
    val expense: Double
)

data class MonthlyAggregate(
    val month: Int,
    val year: Int,
    val income: Double,
    val expense: Double
)

// ─── Pending SMS Transaction (needs user confirm) ────────────────────────────

data class PendingSmsTransaction(
    val id: String = UUID.randomUUID().toString(),
    val rawSmsBody: String,
    val parsedAmount: Double?,
    val parsedType: TransactionType?,
    val suggestedCategoryId: String?,   // Category.id — resolved lazily
    val senderName: String,
    val receivedAt: LocalDateTime = LocalDateTime.now()
)

// ─── Streak ──────────────────────────────────────────────────────────────────

enum class DayStatus { COMPLETED, MISSED, TODAY, FUTURE }

data class StreakData(
    val currentStreak: Int,
    val activeDays: Set<LocalDate>,
    val onboardingDate: LocalDate,
)

// ─── User Preferences ────────────────────────────────────────────────────────

data class UserPreferences(
    val isDarkTheme: Boolean = true,
    val isSmsReaderEnabled: Boolean = false,
    val isRemindersEnabled: Boolean = true,
    val currency: String = "₹",
    val onboardingComplete: Boolean = false,
    val name: String = "",
)
