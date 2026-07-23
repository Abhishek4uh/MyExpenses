package com.example.myexpenses.core.voice

import com.example.myexpenses.core.common.TransactionType
import java.time.LocalDateTime

// ─── Parsed Result ────────────────────────────────────────────────────────────

/**
 * Pure parse output. [categoryId] is a [com.example.myexpenses.core.common.Category]
 * id (e.g. "food", "salary") — kept as a String so this parser stays free of any
 * Room/repository dependency and remains fully unit-testable. The caller resolves
 * the id into a real Category via the CategoryRepository.
 */
data class ParsedVoiceIntent(
    val amount: Double?,
    val type: TransactionType?,
    val categoryId: String?,
    val note: String?,
    val dateTime: LocalDateTime = LocalDateTime.now(),
    val confidence: Float  // 0f–1f; show edit UI if < 0.7
)

// ─── NLP Parser ───────────────────────────────────────────────────────────────
// Pure Kotlin — no Android dependencies. Fully unit-testable.

object VoiceNLPParser {

    // ── Expense signals ───────────────────────────────────────────────────────
    private val EXPENSE_KEYWORDS = setOf(
        "spent", "spend", "paid", "pay", "bought", "buy", "purchased",
        "debited", "charged", "withdrew", "withdrawal", "expense",
        "kharcha", "diya", "liya"  // Hinglish
    )

    // ── Income signals ────────────────────────────────────────────────────────
    private val INCOME_KEYWORDS = setOf(
        "received", "got", "earned", "credited", "salary", "income", "credit", "receive",
        "payment received", "mila", "aaya"  // Hinglish
    )

    // ── Amount patterns ───────────────────────────────────────────────────────
    private val AMOUNT_REGEX = Regex(
        """(?:₹|rs\.?|inr)?\s*([\d,]+(?:\.\d{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    // ── Category keyword map — keyed by default Category.id ────────────────────
    // Values are seeded default ids (see DefaultCategories). The old redundant
    // food buckets (breakfast/lunch/dinner/dine-in/online) all fold into "food".
    private val CATEGORY_KEYWORDS: Map<String, Set<String>> = mapOf(
        "rent" to setOf("rent", "house rent", "pg", "accommodation", "kiraya"),
        "commute" to setOf(
            "commute", "travel", "metro", "bus", "auto", "cab", "uber",
            "ola", "petrol", "fuel", "train", "ticket", "transport"
        ),
        "smoke" to setOf("smoke", "cigarette", "cigarettes", "tobacco", "vape"),
        "food" to setOf(
            "breakfast", "naashta", "nashta", "morning food",
            "lunch", "tiffin", "midday meal",
            "dinner", "supper", "raat ka khana",
            "dine in", "dinein", "dine-in", "restaurant", "meal", "khana", "cafe", "diner",
            "swiggy", "zomato", "online food", "delivery", "ordered food", "food"
        ),
        "grocery" to setOf(
            "grocery", "groceries", "vegetables", "sabzi", "kirana",
            "bigbasket", "blinkit", "zepto", "grofers", "supermarket"
        ),
        "shopping" to setOf(
            "shopping", "clothes", "kapde", "fashion", "amazon order",
            "flipkart", "myntra", "ajio", "shoes", "accessories"
        ),
        "utilities" to setOf(
            "utility", "utilities", "electricity", "water bill", "gas bill",
            "wifi", "broadband", "recharge", "mobile bill", "dth", "bill",
            "utensil", "utensils", "appliance", "appliances", "household"
        ),
        "insurance" to setOf(
            "insurance", "policy", "premium", "lic", "health insurance", "term plan"
        ),
        "healthcare" to setOf(
            "medicine", "doctor", "hospital", "pharmacy", "medical",
            "health", "clinic", "dava", "dawai", "checkup"
        ),
        "investment" to setOf(
            "investment", "invest", "saving", "savings",
            "mutual fund", "sip", "fd", "bachat", "stocks", "shares", "ppf"
        ),
        "emis" to setOf("emi", "emis", "loan", "installment", "instalment", "repayment"),
        "personal_care" to setOf(
            "salon", "haircut", "grooming", "spa", "beauty",
            "personal", "personal care", "hygiene", "skincare"
        ),
        "entertainment" to setOf(
            "movie", "netflix", "spotify", "amazon prime", "hotstar",
            "concert", "game", "entertainment", "outing", "party",
            "subscription", "ott"
        ),
        // Income
        "salary" to setOf("salary", "stipend", "paycheck", "tankha"),
        "freelance" to setOf("freelance", "project payment", "client payment"),
        "pocket_money" to setOf("pocket money", "pocketmoney", "allowance"),
        "dividend" to setOf("dividend", "dividends", "stock payout", "mutual fund payout"),
        "cashback" to setOf("cashback", "cash back", "reward credit"),
        "credit_interest" to setOf(
            "credit interest", "savings interest", "interest credited",
            "fd interest", "fixed deposit interest"
        ),
        "other_income" to setOf("refund", "bonus", "gift"),
        "misc" to setOf("misc", "other", "random", "sundry")
    )

    /** Category ids that imply INCOME when the utterance has no explicit signal. */
    private val INCOME_CATEGORY_IDS = setOf(
        "salary", "freelance", "pocket_money", "dividend",
        "cashback", "credit_interest", "other_income",
    )

    // ── Date resolution ───────────────────────────────────────────────────────
    private val TODAY_KEYWORDS = setOf("today", "aaj", "abhi", "now", "just now")
    private val YESTERDAY_KEYWORDS = setOf("yesterday", "kal", "last night")
    private val DAY_KEYWORDS = mapOf(
        "monday" to 1, "tuesday" to 2, "wednesday" to 3,
        "thursday" to 4, "friday" to 5, "saturday" to 6, "sunday" to 7
    )

    // ── Word-to-number (basic Indian English) ─────────────────────────────────
    private val WORD_NUMBERS = mapOf(
        "zero" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4,
        "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9,
        "ten" to 10, "eleven" to 11, "twelve" to 12, "thirteen" to 13,
        "fourteen" to 14, "fifteen" to 15, "sixteen" to 16, "seventeen" to 17,
        "eighteen" to 18, "nineteen" to 19, "twenty" to 20, "thirty" to 30,
        "forty" to 40, "fifty" to 50, "sixty" to 60, "seventy" to 70,
        "eighty" to 80, "ninety" to 90, "hundred" to 100, "thousand" to 1000,
        "lakh" to 100_000, "lac" to 100_000
    )

    // ─── Main Parse Entry Point ───────────────────────────────────────────────

    fun parse(rawInput: String): ParsedVoiceIntent {
        val input = rawInput.trim().lowercase()

        val amount = extractAmount(input)
        val type = extractType(input)
        val categoryId = extractCategoryId(input)
        val dateTime = extractDateTime(input)

        val confidence = listOf(amount, type, categoryId).count { it != null } / 3f

        return ParsedVoiceIntent(
            amount = amount,
            type = type ?: defaultTypeForCategory(categoryId),
            categoryId = categoryId ?: "misc",
            note = buildNote(input),
            dateTime = dateTime,
            confidence = confidence
        )
    }

    // ─── Extraction Helpers ───────────────────────────────────────────────────

    private fun extractAmount(input: String): Double? {
        AMOUNT_REGEX.find(input)?.groupValues?.get(1)?.let { raw ->
            val cleaned = raw.replace(",", "")
            return cleaned.toDoubleOrNull()
        }
        return parseWordNumber(input)
    }

    private fun parseWordNumber(input: String): Double? {
        var total = 0
        var current = 0
        val words = input.split(" ")
        var found = false

        for (word in words) {
            val num = WORD_NUMBERS[word] ?: continue
            found = true
            when {
                num >= 100_000 -> { total += current * num; current = 0 }
                num >= 1_000 -> { total += current * num; current = 0 }
                num == 100 -> current *= num
                else -> current += num
            }
        }
        total += current
        return if (found && total > 0) total.toDouble() else null
    }

    private fun extractType(input: String): TransactionType? = when {
        EXPENSE_KEYWORDS.any { input.contains(it) } -> TransactionType.EXPENSE
        INCOME_KEYWORDS.any { input.contains(it) } -> TransactionType.INCOME
        else -> null
    }

    private fun defaultTypeForCategory(categoryId: String?): TransactionType =
        if (categoryId in INCOME_CATEGORY_IDS) TransactionType.INCOME
        else TransactionType.EXPENSE

    private fun extractCategoryId(input: String): String? {
        var bestMatch: String? = null
        var bestScore = 0

        CATEGORY_KEYWORDS.forEach { (categoryId, keywords) ->
            val score = keywords.count { keyword -> input.contains(keyword) }
            if (score > bestScore) {
                bestScore = score
                bestMatch = categoryId
            }
        }

        return bestMatch
    }

    private fun extractDateTime(input: String): LocalDateTime {
        val now = LocalDateTime.now()
        return when {
            TODAY_KEYWORDS.any { input.contains(it) } -> now
            YESTERDAY_KEYWORDS.any { input.contains(it) } -> now.minusDays(1)
            else -> {
                DAY_KEYWORDS.entries.firstOrNull { (day, _) -> input.contains(day) }
                    ?.let { (_, dayOfWeek) ->
                        val todayDow = now.dayOfWeek.value
                        val daysBack = ((todayDow - dayOfWeek + 7) % 7).let {
                            if (it == 0) 7 else it
                        }
                        now.minusDays(daysBack.toLong())
                    } ?: now
            }
        }
    }

    private fun buildNote(input: String): String {
        return input.replaceFirstChar { it.uppercase() }.take(100)
    }
}
