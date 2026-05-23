package com.example.myexpenses.widget.ui

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val indianLocale = Locale("en", "IN")
private val grouping: NumberFormat = NumberFormat.getInstance(indianLocale)

/** "4,250" · "1,42,850" — full grouping for the 4×2 widget. */
fun formatRupees(amount: Long): String = grouping.format(amount)

/** "₹7.7k" · "₹1.4L" — compact, used on the 2×2 widget. */
fun formatRupeesCompact(amount: Long): String {
    val abs = abs(amount)
    val sign = if (amount < 0) "−" else ""
    return when {
        abs >= 10_000_000L -> "$sign₹${"%.1f".format(abs / 1.0e7)}Cr"
        abs >= 100_000L -> "$sign₹${"%.1f".format(abs / 1.0e5)}L"
        abs >= 1_000L -> "$sign₹${"%.1f".format(abs / 1.0e3)}k"
        else -> "$sign₹${grouping.format(abs)}"
    }
}

