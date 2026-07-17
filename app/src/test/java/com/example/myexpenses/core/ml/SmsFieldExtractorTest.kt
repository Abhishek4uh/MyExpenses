package com.example.myexpenses.core.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmsFieldExtractorTest {

    private val extractor = SmsFieldExtractor()

    @Test
    fun `picks transaction amount, not the balance`() {
        val body = "Rs.499 debited from a/c **5678 on 10-06-25 to SWIGGY. Avl Bal Rs.7,210.50 -HDFCBK"
        val f = extractor.extract(body)
        assertEquals(499.0, f.amount!!, 0.001)
        assertEquals(7210.50, f.balanceAfter!!, 0.001)
    }

    @Test
    fun `parses INR with indian comma grouping`() {
        val f = extractor.extract("INR 45,000 credited to your a/c XX1234 by ACME on 01-06-25")
        assertEquals(45000.0, f.amount!!, 0.001)
    }

    @Test
    fun `extracts merchant after 'at'`() {
        val f = extractor.extract("Rs.250 spent at SWIGGY on 10-06 via card")
        assertEquals("SWIGGY", f.merchant)
    }

    @Test
    fun `prefers UPI VPA as merchant`() {
        val f = extractor.extract("Sent Rs.200 to rahul@okhdfcbank on 1-Jan. Ref 123456789")
        assertEquals("rahul@okhdfcbank", f.merchant)
    }

    @Test
    fun `extracts masked account tail`() {
        val f = extractor.extract("Rs.10 debited from a/c XX4521 on 1-Jan")
        assertEquals("4521", f.accountTail)
    }

    @Test
    fun `returns null amount when none present`() {
        val f = extractor.extract("Your OTP is 482931. Do not share.")
        assertNull(f.amount)
    }
}
