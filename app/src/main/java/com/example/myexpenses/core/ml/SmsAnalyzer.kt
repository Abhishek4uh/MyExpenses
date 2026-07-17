package com.example.myexpenses.core.ml

import com.example.myexpenses.core.sms.SmsBankingParser
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Orchestrates SMS analysis: sender gate → extract facts → classify → assemble.
 *
 * Composition over inheritance — it depends only on a [SmsFieldExtractor] and the
 * [MessageClassifier] interface, so the underlying engine (TFLite today, an LLM
 * tomorrow) is swapped purely via DI.
 */
@Singleton
class SmsAnalyzer @Inject constructor(
    private val extractor: SmsFieldExtractor,
    private val classifier: MessageClassifier,
) {
    suspend fun analyze(body: String, sender: String): SmsAnalysis {
        // 1. Cheap deterministic gate — non-bank senders never reach the model.
        if (!SmsBankingParser.isFinancialSender(sender)) return SmsAnalysis.NotFinancial

        // 2. Judgment (model). Null = engine unavailable → fail safe.
        val result = classifier.classify(body) ?: return SmsAnalysis.Unavailable

        // 3. Facts (deterministic).
        val fields = extractor.extract(body)

        // 4. Category from the existing rule-based merchant map (v1).
        val category = SmsBankingParser.guessCategory(
            body.lowercase(),
            result.type.transactionTypeOrNull,
        )

        return SmsAnalysis.Classified(
            type = result.type,
            confidence = result.confidence,
            fields = fields,
            category = category,
            engine = ENGINE,
        )
    }

    private companion object {
        const val ENGINE = "tflite-v1"
    }
}
