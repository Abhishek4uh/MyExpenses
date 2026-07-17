package com.example.myexpenses.core.ml

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/**
 * Guards the cross-language contract with `ml-training/featurizer.py`. The bucket
 * indices below were computed by the Python FNV-1a featurizer — if these drift,
 * the on-device features no longer match what the model was trained on.
 */
class SmsTextFeaturizerTest {

    @Test
    fun `single trigram lands in the python-computed bucket`() {
        // python: fnv1a('abc') % 4096 == 2315  (single n-gram -> L2-normalised to 1.0)
        val v = SmsTextFeaturizer.featurize("abc")
        assertEquals(1f, v[2315], 1e-6f)
        assertEquals(1, v.count { it > 0f })
    }

    @Test
    fun `known trigrams match python buckets`() {
        assertEquals(1f, SmsTextFeaturizer.featurize("rs.")[1780], 1e-6f)
        assertEquals(1f, SmsTextFeaturizer.featurize("499")[1717], 1e-6f)
        assertEquals(1f, SmsTextFeaturizer.featurize("deb")[2112], 1e-6f)
    }

    @Test
    fun `vector is L2 normalised with the expected nonzero count`() {
        // python: featurize('Rs.499 debited') -> 33 nonzero buckets, L2 norm 1.0
        val v = SmsTextFeaturizer.featurize("Rs.499 debited")
        assertEquals(SmsTextFeaturizer.NUM_BUCKETS, v.size)
        assertEquals(33, v.count { it > 0f })
        val norm = sqrt(v.fold(0.0) { acc, x -> acc + x * x })
        assertEquals(1.0, norm, 1e-4)
    }

    @Test
    fun `lowercasing and whitespace collapse are applied`() {
        assertTrue(
            SmsTextFeaturizer.featurize("RS.  499").contentEquals(
                SmsTextFeaturizer.featurize("rs. 499")
            )
        )
    }
}
