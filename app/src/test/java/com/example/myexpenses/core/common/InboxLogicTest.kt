package com.example.myexpenses.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Locks the income/expense category palette used by the Inbox confirm card. */
class InboxLogicTest {

    @Test
    fun `categoriesFor returns the right palette per type`() {
        val expense = categoriesFor(TransactionType.EXPENSE)
        val income = categoriesFor(TransactionType.INCOME)
        assertTrue(ExpenseCategory.GROCERY in expense)
        assertFalse(ExpenseCategory.SALARY in expense)
        assertTrue(ExpenseCategory.SALARY in income)
        assertTrue(ExpenseCategory.OTHER_INCOME in income)
        assertEquals(ExpenseCategory.entries.size, expense.size + income.size)
    }
}
