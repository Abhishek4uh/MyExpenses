package com.example.myexpenses.core.ml

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Deterministic fact extraction from a bank SMS body.
 *
 * This is intentionally NOT the model's job — we never want a classifier
 * "hallucinating" an amount. Amounts, balances, account tails, references and
 * merchant names are pulled with regex so they are exact and reproducible.
 */
@Singleton
class SmsFieldExtractor @Inject constructor() {

    fun extract(body: String): ExtractedFields = ExtractedFields(
        amount = extractPrimaryAmount(body),
        merchant = extractMerchant(body),
        accountTail = extractAccountTail(body),
        referenceId = extractReference(body),
        balanceAfter = extractBalance(body),
    )

    /**
     * The transaction amount — the FIRST currency-anchored figure in the body.
     * In Indian bank SMS the txn amount precedes any "Avl Bal"/"limit" figure,
     * so taking the first match avoids picking up the balance by mistake.
     */
    private fun extractPrimaryAmount(body: String): Double? {
        val match = AMOUNT_CURRENCY_FIRST.find(body)?.groupValues?.get(1)
            ?: AMOUNT_AMOUNT_FIRST.find(body)?.groupValues?.get(1)
            ?: return null
        val value = match.replace(",", "").toDoubleOrNull() ?: return null
        return value.takeIf { it > 0 && it <= 10_000_000 }
    }

    private fun extractBalance(body: String): Double? {
        val raw = BALANCE_REGEX.find(body)?.groupValues?.get(1) ?: return null
        return raw.replace(",", "").toDoubleOrNull()
    }

    private fun extractMerchant(body: String): String? {
        // Prefer an explicit UPI VPA (most precise), else an "at/to/towards X" phrase.
        VPA_REGEX.find(body)?.groupValues?.get(1)?.let { return it }
        val raw = MERCHANT_REGEX.find(body)?.groupValues?.get(1)?.trim() ?: return null
        return raw.trim(' ', '.', ',', '-').ifBlank { null }
    }

    private fun extractAccountTail(body: String): String? =
        ACCOUNT_TAIL_REGEX.find(body)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }

    private fun extractReference(body: String): String? =
        REFERENCE_REGEX.find(body)?.groupValues?.get(1)

    private companion object {
        // Matches "Rs", "Rs.", "INR", "₹", "rupees"
        const val CURRENCY = """(?:rs\.?|inr|₹|rupees)"""
        const val AMOUNT = """([\d,]+(?:\.\d{1,2})?)"""

        val AMOUNT_CURRENCY_FIRST = Regex("""$CURRENCY\.?\s*$AMOUNT""", RegexOption.IGNORE_CASE)
        val AMOUNT_AMOUNT_FIRST = Regex("""$AMOUNT\s*$CURRENCY""", RegexOption.IGNORE_CASE)

        val BALANCE_REGEX = Regex(
            """(?:avl\s*bal|avbl\s*bal|available\s*balance|avl\s*limit|bal)\.?\s*:?\s*$CURRENCY?\.?\s*$AMOUNT""",
            RegexOption.IGNORE_CASE,
        )

        // UPI handle, e.g. rahul@okhdfcbank
        val VPA_REGEX = Regex("""\b([\w.\-]{2,}@[a-z]{2,})\b""", RegexOption.IGNORE_CASE)

        // "at SWIGGY", "to Mr Sharma", "towards IRCTC", "for NetMeds" — stop at the
        // next structural token (on/upi/ref/avl/bal/punctuation/end).
        val MERCHANT_REGEX = Regex(
            """\b(?:at|to|towards|for)\s+([A-Za-z0-9][\w &.\-]{1,30}?)(?=\s+(?:on|upi|ref|avl|avbl|bal|dated|using)\b|[.,;]|$)""",
            RegexOption.IGNORE_CASE,
        )

        // Masked account/card tail: "XX1234", "****5678", "ending 1234"
        val ACCOUNT_TAIL_REGEX = Regex(
            """(?:[xX*]{2,}|ending)\s*(\d{3,6})\b""",
        )

        // UPI/UTR/IMPS/Ref ids — alnum, 6+ chars
        val REFERENCE_REGEX = Regex(
            """(?:ref(?:erence)?|utr|upi|imps|neft|txn)\s*(?:no\.?|id|:|#|/)?\s*([A-Za-z0-9]{6,})""",
            RegexOption.IGNORE_CASE,
        )
    }
}
