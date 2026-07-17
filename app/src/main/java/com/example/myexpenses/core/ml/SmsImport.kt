package com.example.myexpenses.core.ml

import com.example.myexpenses.core.common.PendingSmsTransaction
import java.time.LocalDateTime
import kotlin.math.roundToLong

// Helpers that turn a classified SMS into the app's domain models. Shared by
// SmsReceiver (real-time) and SmsSyncService (full scan) so the mapping — and
// crucially the stable id — lives in exactly one place.

/**
 * Content-derived stable id for a detected SMS transaction. Both the real-time
 * receiver and the full scan compute the SAME id for the same message
 * (timestamp + amount), so the Inbox de-dupes across both paths, and a confirmed
 * or dismissed item can be recognised and skipped on re-scan.
 */
fun smsStableId(epochMillis: Long, amount: Double): String =
    "sms_${epochMillis}_${(amount * 100).roundToLong()}"

/** Builds a [PendingSmsTransaction] (an Inbox staging item) from a classification. */
fun SmsAnalysis.Classified.toPendingTransaction(
    id: String,
    rawBody: String,
    senderName: String,
    receivedAt: LocalDateTime,
): PendingSmsTransaction = PendingSmsTransaction(
    id = id,
    rawSmsBody = rawBody,
    parsedAmount = fields.amount,
    parsedType = type.transactionTypeOrNull,
    suggestedCategory = category,
    senderName = senderName,
    receivedAt = receivedAt,
)
