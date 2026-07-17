package com.example.myexpenses.core.ml

import com.example.myexpenses.core.common.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Stubs the model so the orchestrator logic is tested in isolation. */
private class FakeClassifier(private val result: ClassificationResult?) : MessageClassifier {
    override suspend fun classify(text: String): ClassificationResult? = result
}

class SmsAnalyzerTest {

    private val sender = "AD-HDFCBK"           // recognised bank sender
    private val debitBody = "Rs.499 debited from a/c **5678 to SWIGGY. Avl Bal Rs.7,210"
    private val creditBody = "Rs.45,000 credited to a/c XX1234. Salary -HDFCBK"

    private fun analyzer(result: ClassificationResult?) =
        SmsAnalyzer(SmsFieldExtractor(), FakeClassifier(result))

    @Test
    fun `non-bank sender is NotFinancial`() = runBlocking {
        val a = analyzer(ClassificationResult(SmsMessageType.TRANSACTION_DEBIT, 0.99f))
        assertTrue(a.analyze(debitBody, "AX-PROMOS") is SmsAnalysis.NotFinancial)
    }

    @Test
    fun `unavailable model fails safe`() = runBlocking {
        val result = analyzer(null).analyze(debitBody, sender)
        assertTrue(result is SmsAnalysis.Unavailable)
    }

    @Test
    fun `debit is staged for review as expense`() = runBlocking {
        val a = analyzer(ClassificationResult(SmsMessageType.TRANSACTION_DEBIT, 0.95f))
        val r = a.analyze(debitBody, sender) as SmsAnalysis.Classified
        assertEquals(SmsOutcome.NEEDS_REVIEW, r.outcome())
        assertEquals(TransactionType.EXPENSE, r.type.transactionTypeOrNull)
        assertEquals(499.0, r.fields.amount!!, 0.001)
    }

    @Test
    fun `credit is staged for review as income`() = runBlocking {
        val a = analyzer(ClassificationResult(SmsMessageType.TRANSACTION_CREDIT, 0.92f))
        val r = a.analyze(creditBody, sender) as SmsAnalysis.Classified
        assertEquals(SmsOutcome.NEEDS_REVIEW, r.outcome())
        assertEquals(TransactionType.INCOME, r.type.transactionTypeOrNull)
    }

    @Test
    fun `very low confidence is dropped`() = runBlocking {
        val a = analyzer(ClassificationResult(SmsMessageType.TRANSACTION_DEBIT, 0.30f))
        val r = a.analyze(debitBody, sender) as SmsAnalysis.Classified
        assertEquals(SmsOutcome.DROP, r.outcome())
    }

    @Test
    fun `phishing classified as promo is dropped`() = runBlocking {
        val phishing = "Rs.5,00,000 pre-approved loan! Your a/c will be credited. Apply now http://bit.ly/x"
        val a = analyzer(ClassificationResult(SmsMessageType.PROMO_SPAM, 0.97f))
        val r = a.analyze(phishing, sender) as SmsAnalysis.Classified
        assertEquals(SmsOutcome.DROP, r.outcome())
    }

    @Test
    fun `otp is dropped`() = runBlocking {
        val a = analyzer(ClassificationResult(SmsMessageType.OTP, 0.99f))
        val r = a.analyze("482931 is your OTP for Rs.999 at AMAZON", sender) as SmsAnalysis.Classified
        assertEquals(SmsOutcome.DROP, r.outcome())
    }

    @Test
    fun `transaction without an amount is dropped`() = runBlocking {
        val a = analyzer(ClassificationResult(SmsMessageType.TRANSACTION_DEBIT, 0.99f))
        val r = a.analyze("Your account was debited at SWIGGY today -HDFCBK", sender) as SmsAnalysis.Classified
        assertEquals(SmsOutcome.DROP, r.outcome())
    }
}
