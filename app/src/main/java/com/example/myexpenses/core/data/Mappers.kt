package com.example.myexpenses.core.data

import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.CategoryBreakdown
import com.example.myexpenses.core.common.DailyAggregate
import com.example.myexpenses.core.common.EntrySource
import com.example.myexpenses.core.common.MonthlyAggregate
import com.example.myexpenses.core.common.PendingSmsTransaction
import com.example.myexpenses.core.common.Transaction
import com.example.myexpenses.core.common.TransactionType
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

// ─── Category ─────────────────────────────────────────────────────────────────

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    label = label,
    emoji = emoji,
    tone = tone,
    type = TransactionType.valueOf(type),
    isCustom = isCustom,
    sortOrder = sortOrder,
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    label = label,
    emoji = emoji,
    tone = tone,
    type = type.name,
    isCustom = isCustom,
    sortOrder = sortOrder,
)

// ─── Transaction ──────────────────────────────────────────────────────────────

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    amount = amount,
    type = type.name,
    category = category.id,
    note = note,
    source = source.name,
    timestamp = dateTime.toEpochMilli(),
    isConfirmed = isConfirmed,
    smsBody = smsBody,
    sender = sender,
)

/**
 * Rows reference categories by id; the repository supplies the resolved
 * id → [Category] map so every domain [Transaction] carries a full category.
 * Unresolvable ids (should never happen — deletes reassign first) fall back
 * to MISCELLANEOUS instead of crashing.
 */
fun TransactionEntity.toDomain(categories: Map<String, Category>): Transaction = Transaction(
    id = id,
    amount = amount,
    type = TransactionType.valueOf(type),
    category = categories[category] ?: DefaultCategories.fallback,
    note = note,
    source = EntrySource.valueOf(source),
    dateTime = timestamp.toLocalDateTime(),
    isConfirmed = isConfirmed,
    smsBody = smsBody,
    sender = sender,
)

// ─── Pending SMS ──────────────────────────────────────────────────────────────

fun PendingSmsTransaction.toEntity(): PendingSmsEntity = PendingSmsEntity(
    id = id,
    rawSmsBody = rawSmsBody,
    parsedAmount = parsedAmount,
    parsedType = parsedType?.name,
    suggestedCategory = suggestedCategoryId,
    senderName = senderName,
    receivedAt = receivedAt.toEpochMilli()
)

fun PendingSmsEntity.toDomain(): PendingSmsTransaction = PendingSmsTransaction(
    id = id,
    rawSmsBody = rawSmsBody,
    parsedAmount = parsedAmount,
    parsedType = parsedType?.let { TransactionType.valueOf(it) },
    suggestedCategoryId = suggestedCategory,
    senderName = senderName,
    receivedAt = receivedAt.toLocalDateTime()
)

// ─── Aggregate Mappers ────────────────────────────────────────────────────────

fun DailyTotal.toDomain(): DailyAggregate = DailyAggregate(
    date = dayTimestamp.toLocalDateTime(),
    income = incomeTotal,
    expense = expenseTotal
)

fun MonthlyTotal.toDomain(): MonthlyAggregate = MonthlyAggregate(
    month = month,
    year = year,
    income = incomeTotal,
    expense = expenseTotal
)

fun List<CategoryTotal>.toDomainBreakdown(
    categories: Map<String, Category>,
): List<CategoryBreakdown> {
    val grandTotal = sumOf { it.total }.takeIf { it > 0 } ?: 1.0
    return map { raw ->
        CategoryBreakdown(
            category = categories[raw.category] ?: DefaultCategories.fallback,
            amount = raw.total,
            percentage = (raw.total / grandTotal * 100).toFloat(),
            transactionCount = raw.txCount
        )
    }
}

// ─── Time Helpers ─────────────────────────────────────────────────────────────

private val defaultZone: ZoneId = ZoneId.systemDefault()

fun LocalDateTime.toEpochMilli(): Long =
    atZone(defaultZone).toInstant().toEpochMilli()

fun Long.toLocalDateTime(): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(defaultZone).toLocalDateTime()
