package com.example.myexpenses.feature.analytics.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.myexpenses.core.common.Category

enum class InsightTone { WARN, GOOD, INFO }

data class Insight(
    val tone: InsightTone,
    val icon: ImageVector,
    val title: String,
    val body: String,
)

/**
 * Aggregated stats for one period — fed into [InsightEngine.generate].
 * All amounts are integer rupees (rounded for display). [byCategory] is keyed
 * by the resolved [Category] so titles can read the CAPS label directly.
 */
data class PeriodStats(
    val totalExpense: Long,
    val totalIncome: Long,
    val transactionCount: Int,
    val daysInRange: Int,
    val byCategory: Map<Category, Long>,
)

/**
 * Generates the 2 most actionable observations for the current period.
 *
 * Rules in priority order — first 2 that fire, render. If fewer than 2
 * fire, the last fallback ("Avg daily spend") is always emitted.
 *
 * 1. WARN — any category up ≥ 25% vs previous period
 * 2. WARN — total up ≥ 15% vs previous period
 * 3. GOOD — income > expense → "You saved ₹X"
 * 4. GOOD — any category down ≥ 15%
 * 5. INFO — any category ≥ 50% of total expenses
 * 6. INFO — fallback "Avg daily spend"
 *
 * Returns empty list if [current.transactionCount] < 5 (per spec section 10:
 * "hide section entirely when < 5 transactions in range").
 *
 * Previous-period lookups match by category id, since [Category] equality also
 * covers mutable fields like sortOrder that can differ across snapshots.
 */
object InsightEngine {

    fun generate(
        rangeLabel: String,         // e.g. "this month", "this week"
        current: PeriodStats,
        previous: PeriodStats,
    ): List<Insight> {
        if (current.transactionCount < 5) return emptyList()

        val prevById = previous.byCategory.mapKeys { it.key.id }

        val candidates = buildList {
            // Rule 1 — category sharply up
            current.byCategory.entries
                .mapNotNull { (category, amount) ->
                    val prev = prevById[category.id] ?: 0L
                    if (prev <= 0L) return@mapNotNull null
                    val pct = ((amount - prev) * 100f / prev)
                    if (pct >= 25f) Triple(category, amount - prev, pct) else null
                }
                .maxByOrNull { it.third }
                ?.let { (category, delta, pct) ->
                    add(Insight(
                        tone = InsightTone.WARN,
                        icon = Icons.Outlined.ArrowUpward,
                        title = "${category.label} up ${pct.toInt()}%",
                        body = "₹${delta.abs().formatRupees()} more than last period."
                    ))
                }

            // Rule 2 — total sharply up
            if (previous.totalExpense > 0) {
                val pct = ((current.totalExpense - previous.totalExpense) * 100f / previous.totalExpense)
                if (pct >= 15f) {
                    add(Insight(
                        tone = InsightTone.WARN,
                        icon = Icons.Outlined.ArrowUpward,
                        title = "Spending up ${pct.toInt()}% $rangeLabel",
                        body = "₹${(current.totalExpense - previous.totalExpense).formatRupees()} more than the previous period."
                    ))
                }
            }

            // Rule 3 — saving (income > expense)
            if (current.totalIncome > current.totalExpense && current.totalIncome > 0) {
                val saved = current.totalIncome - current.totalExpense
                val ratio = if (current.totalExpense > 0) current.totalIncome.toFloat() / current.totalExpense else 0f
                add(Insight(
                    tone = InsightTone.GOOD,
                    icon = Icons.Outlined.Savings,
                    title = "You saved ₹${saved.formatRupees()} $rangeLabel",
                    body = if (ratio > 0)
                        "Income outpaced spending by ${"%.1f".format(ratio)}×. On track for your savings goal."
                    else
                        "Income exceeded spending. Keep it up."
                ))
            }

            // Rule 4 — category sharply down
            current.byCategory.entries
                .mapNotNull { (category, amount) ->
                    val prev = prevById[category.id] ?: 0L
                    if (prev <= 0L) return@mapNotNull null
                    val pct = ((amount - prev) * 100f / prev)
                    if (pct <= -15f) Triple(category, prev - amount, pct) else null
                }
                .minByOrNull { it.third }
                ?.let { (category, delta, pct) ->
                    add(Insight(
                        tone = InsightTone.GOOD,
                        icon = Icons.Outlined.TrendingDown,
                        title = "${category.label} down ${(-pct).toInt()}%",
                        body = "₹${delta.abs().formatRupees()} less than the previous period."
                    ))
                }

            // Rule 5 — single category dominates
            if (current.totalExpense > 0) {
                current.byCategory.entries
                    .firstOrNull { (_, amount) -> amount * 100f / current.totalExpense >= 50f }
                    ?.let { (category, amount) ->
                        val pct = (amount * 100f / current.totalExpense).toInt()
                        add(Insight(
                            tone = InsightTone.INFO,
                            icon = Icons.Outlined.AutoAwesome,
                            title = "${category.label} is $pct% of expenses",
                            body = "₹${amount.formatRupees()} of your ₹${current.totalExpense.formatRupees()} total spend $rangeLabel."
                        ))
                    }
            }

            // Rule 6 — always-available fallback
            val avgDaily = if (current.daysInRange > 0)
                current.totalExpense / current.daysInRange else 0L
            add(Insight(
                tone = InsightTone.INFO,
                icon = Icons.Outlined.AutoAwesome,
                title = "Avg daily spend: ₹${avgDaily.formatRupees()}",
                body = "Across ${current.daysInRange} day${if (current.daysInRange == 1) "" else "s"} in this period."
            ))
        }

        return candidates.take(2)
    }

    private fun Long.formatRupees(): String = "%,d".format(this)
    private fun Long.abs(): Long = if (this < 0L) -this else this
}
