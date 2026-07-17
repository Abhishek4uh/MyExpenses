package com.example.myexpenses.core.ml

import com.example.myexpenses.core.common.ExpenseCategory
import com.example.myexpenses.core.common.TransactionType

// ─── On-device SMS analysis result model ────────────────────────────────────
//
// Two responsibilities are kept separate (see SmsAnalyzer):
//   • EXTRACTION (facts)  → deterministic regex  → ExtractedFields
//   • CLASSIFICATION (judgment) → the model      → SmsMessageType + confidence
//
// "Facts = code, judgment = model." The result object carries everything a
// caller needs to decide whether to import, review, or drop a message.

/**
 * The four classes the on-device classifier predicts. The names (and their
 * order) are a hard contract with the training pipeline — they must match
 * `LABEL_ORDER` in ml-training/templates.py and the label map baked into
 * sms_classifier.tflite.
 */
enum class SmsMessageType {
    TRANSACTION_DEBIT,   // money left the account   → EXPENSE
    TRANSACTION_CREDIT,  // money entered the account → INCOME
    OTP,                 // verification code         → drop
    PROMO_SPAM,          // promos / scams / phishing / reminders / failed txns → drop
}

/** Deterministically extracted facts. Any field may be null if not present. */
data class ExtractedFields(
    val amount: Double?,
    val merchant: String?,
    val accountTail: String?,
    val referenceId: String?,
    val balanceAfter: Double?,
)

/** What the pipeline should do with a message once analysed. */
enum class SmsOutcome { NEEDS_REVIEW, DROP }

sealed interface SmsAnalysis {
    /** Sender is not a recognised bank/UPI service — ignore entirely. */
    data object NotFinancial : SmsAnalysis

    /** The classifier could not run (model missing/failed) — fail safe: ignore. */
    data object Unavailable : SmsAnalysis

    data class Classified(
        val type: SmsMessageType,
        val confidence: Float,
        val fields: ExtractedFields,
        val category: ExpenseCategory,
        val engine: String,            // e.g. "tflite-v1" — for debugging/telemetry
    ) : SmsAnalysis
}

// ─── Decision policy (the reliability layer) ────────────────────────────────
// Centralised so thresholds can be tuned in one place as the model improves.

object SmsClassificationPolicy {
    /**
     * Nothing is ever auto-saved — every detected transaction goes to the Inbox
     * for the user to confirm. This floor just keeps very-low-confidence noise
     * out of the Inbox; above it, the message is staged for review.
     */
    const val REVIEW_MIN = 0.50f
}

/** DEBIT→EXPENSE, CREDIT→INCOME; OTP/PROMO have no transaction type. */
val SmsMessageType.transactionTypeOrNull: TransactionType?
    get() = when (this) {
        SmsMessageType.TRANSACTION_DEBIT -> TransactionType.EXPENSE
        SmsMessageType.TRANSACTION_CREDIT -> TransactionType.INCOME
        SmsMessageType.OTP, SmsMessageType.PROMO_SPAM -> null
    }

/**
 * Maps a classified message to a concrete action. A real transaction with an
 * amount and sufficient confidence is staged in the Inbox ([SmsOutcome.NEEDS_REVIEW]);
 * everything else is dropped. Nothing is ever written to the DB without the user
 * confirming it from the Inbox.
 */
fun SmsAnalysis.Classified.outcome(): SmsOutcome {
    if (type.transactionTypeOrNull == null) return SmsOutcome.DROP   // OTP / PROMO_SPAM
    if (fields.amount == null) return SmsOutcome.DROP                // no amount → not a transaction
    if (confidence < SmsClassificationPolicy.REVIEW_MIN) return SmsOutcome.DROP
    return SmsOutcome.NEEDS_REVIEW
}
