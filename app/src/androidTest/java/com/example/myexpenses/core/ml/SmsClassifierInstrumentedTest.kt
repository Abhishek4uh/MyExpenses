package com.example.myexpenses.core.ml

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myexpenses.core.common.TransactionType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end test of the REAL bundled `sms_classifier.tflite` running on the
 * device's TFLite runtime (native lib) — no Hilt, no mocks. Exercises the full
 * path: SmsAnalyzer -> SmsTextFeaturizer -> TfliteMessageClassifier -> outcome.
 *
 * Run: ./gradlew :app:connectedDebugAndroidTest --tests "*SmsClassifierInstrumentedTest*"
 */
@RunWith(AndroidJUnit4::class)
class SmsClassifierInstrumentedTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val analyzer = SmsAnalyzer(SmsFieldExtractor(), TfliteMessageClassifier(context))

    private fun classify(body: String, sender: String = "AD-HDFCBK"): SmsAnalysis.Classified {
        val r = runBlocking { analyzer.analyze(body, sender) }
        assertTrue("Expected Classified for: $body  (got $r)", r is SmsAnalysis.Classified)
        return r as SmsAnalysis.Classified
    }

    @Test
    fun realDebit_stagedAsExpense() {
        val r = classify("Rs.499 debited from a/c **5678 to SWIGGY on 10-06. Avl Bal Rs.7,210 -HDFCBK")
        assertEquals(SmsMessageType.TRANSACTION_DEBIT, r.type)
        assertEquals(TransactionType.EXPENSE, r.type.transactionTypeOrNull)
        assertEquals(SmsOutcome.NEEDS_REVIEW, r.outcome())
        assertEquals(499.0, r.fields.amount!!, 0.001)
    }

    @Test
    fun realCredit_stagedAsIncome() {
        val r = classify("INR 45,000 credited to a/c XX1234 by ACME TECHNOLOGIES on 01-06. -ICICIB")
        assertEquals(SmsMessageType.TRANSACTION_CREDIT, r.type)
        assertEquals(TransactionType.INCOME, r.type.transactionTypeOrNull)
        assertEquals(SmsOutcome.NEEDS_REVIEW, r.outcome())
    }

    @Test
    fun otp_isDropped() {
        val r = classify("729104 is your OTP for txn of Rs.2300 at FLIPKART. Do not share. -AXISBK")
        assertEquals(SmsMessageType.OTP, r.type)
        assertEquals(SmsOutcome.DROP, r.outcome())
    }

    @Test
    fun phishingLoanOffer_isDropped() {
        // The exact failure mode of the old keyword parser: spoofed bank, contains "credited".
        val r = classify("Congrats! Pre-approved personal loan of Rs.5,00,000. Your a/c will be credited. Apply http://bit.ly/x")
        assertEquals(SmsMessageType.PROMO_SPAM, r.type)
        assertEquals(SmsOutcome.DROP, r.outcome())
    }

    @Test
    fun threatScam_isDropped() {
        val r = classify("Alert: Rs.9999 will be debited unless you update KYC. Verify http://rb.gy/k now")
        assertEquals(SmsMessageType.PROMO_SPAM, r.type)
        assertEquals(SmsOutcome.DROP, r.outcome())
    }

    @Test
    fun nonBankSender_isNotFinancial() {
        val r = runBlocking { analyzer.analyze("Rs.499 debited at SWIGGY", "AX-PROMOS") }
        assertTrue(r is SmsAnalysis.NotFinancial)
    }
}
