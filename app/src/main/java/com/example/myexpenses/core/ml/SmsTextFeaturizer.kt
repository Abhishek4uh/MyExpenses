package com.example.myexpenses.core.ml

import kotlin.math.sqrt

/**
 * Deterministic text → fixed-length feature vector (the "hashing trick").
 *
 * MUST stay byte-for-byte identical to `ml-training/featurizer.py` — the model
 * is trained on vectors produced by that Python code and runs inference on
 * vectors produced here. Any divergence = garbage predictions.
 *
 * Contract: lowercase + collapse whitespace → char n-grams (3,4,5) →
 * FNV-1a-32 hashed into [NUM_BUCKETS] → L2-normalised. No vocab file needed.
 */
object SmsTextFeaturizer {

    const val NUM_BUCKETS = 4096
    private val NGRAMS = intArrayOf(3, 4, 5)
    private val WHITESPACE = Regex("\\s+")

    fun featurize(text: String): FloatArray {
        val s = WHITESPACE.replace(text.trim().lowercase(), " ")
        val vec = FloatArray(NUM_BUCKETS)
        for (n in NGRAMS) {
            if (s.length < n) continue
            for (i in 0..s.length - n) {
                val bucket = (fnv1a32(s.substring(i, i + n)) % NUM_BUCKETS).toInt()
                vec[bucket] += 1f
            }
        }
        var sumSq = 0.0
        for (v in vec) sumSq += (v * v).toDouble()
        val norm = sqrt(sumSq)
        if (norm > 0.0) {
            val inv = (1.0 / norm).toFloat()
            for (i in vec.indices) vec[i] *= inv
        }
        return vec
    }

    /** 32-bit FNV-1a over UTF-8 bytes. Long arithmetic masked to 32 bits to
     *  mirror Python's `& 0xFFFFFFFF` exactly (unsigned wraparound). */
    private fun fnv1a32(s: String): Long {
        var h = 2166136261L
        for (b in s.toByteArray(Charsets.UTF_8)) {
            h = h xor (b.toLong() and 0xFF)
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h
    }
}
