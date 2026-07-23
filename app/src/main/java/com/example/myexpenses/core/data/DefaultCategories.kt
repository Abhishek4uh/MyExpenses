package com.example.myexpenses.core.data

import com.example.myexpenses.core.common.Category
import com.example.myexpenses.core.common.TransactionType

/**
 * The 21 default categories seeded into the `categories` table when the
 * database is created (and healed on every open via INSERT OR IGNORE, so a
 * default can never go missing). Defaults are `isCustom = false` and
 * therefore not deletable from the management screen.
 *
 * Tones are OKLCH hues from the design handoff (CATEGORY_SYSTEM.md).
 */
object DefaultCategories {

    /** Fallback for unparseable SMS / orphaned rows after a custom delete. */
    const val FALLBACK_ID = "misc"

    val expense: List<Category> = buildList {
        var order = 0
        fun cat(id: String, label: String, emoji: String, tone: Int) =
            add(Category(id, label, emoji, tone, TransactionType.EXPENSE, isCustom = false, sortOrder = order++))
        cat("rent",          "RENT",           "🏠", 200)
        cat("commute",       "COMMUTE",        "🚋", 50)
        cat("smoke",         "SMOKE",          "🚬", 20)
        cat("food",          "FOOD",           "🍜", 25)
        cat("grocery",       "GROCERY",        "🛒", 130)
        cat("shopping",      "SHOPPING",       "🛍️", 320)
        cat("utilities",     "UTILITIES",      "💡", 80)
        cat("insurance",     "INSURANCE",      "🛡️", 220)
        cat("healthcare",    "HEALTHCARE",     "🏥", 0)
        cat("investment",    "INVESTMENT",     "📈", 150)
        cat("personal_care", "PERSONAL CARE",  "🧴", 300)
        cat("entertainment", "ENTERTAINMENT",  "🎬", 280)
        cat("emis",          "EMIS",           "🏦", 260)
        cat(FALLBACK_ID,     "MISCELLANEOUS",  "📦", 250)
    }

    val income: List<Category> = buildList {
        var order = 0
        fun cat(id: String, label: String, emoji: String, tone: Int) =
            add(Category(id, label, emoji, tone, TransactionType.INCOME, isCustom = false, sortOrder = order++))
        cat("salary",          "SALARY",          "💰", 150)
        cat("freelance",       "FREELANCE",       "💻", 230)
        cat("pocket_money",    "POCKET MONEY",    "👛", 330)
        cat("dividend",        "DIVIDEND",        "📊", 190)
        cat("cashback",        "CASHBACK",        "🔄", 90)
        cat("credit_interest", "CREDIT INTEREST", "🏛️", 60)
        cat("other_income",    "OTHER INCOME",    "✨", 280)
    }

    val all: List<Category> = expense + income

    /**
     * Fallback [Category] used when a transaction row references an id that no
     * longer resolves (should never happen — custom deletes reassign rows —
     * but the UI must not crash if it does).
     */
    val fallback: Category = expense.first { it.id == FALLBACK_ID }
}
