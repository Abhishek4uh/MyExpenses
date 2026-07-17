package com.example.myexpenses.core.ml

/**
 * The swappable classification engine — the future-proof seam.
 *
 * v1 is [TfliteMessageClassifier] (on-device MediaPipe). A later
 * `LlmMessageClassifier` (Gemma / Gemini Nano) can implement this same
 * interface and be bound in [com.example.myexpenses.core.di.MlModule] with
 * zero changes to [SmsAnalyzer], the SMS receiver, the repository, or the UI.
 */
interface MessageClassifier {
    /**
     * Classifies the SMS body.
     * @return the predicted type with its confidence in [0,1], or `null` if the
     *         engine is unavailable (e.g. model not loaded) — callers must
     *         treat `null` as "do not import" (fail safe).
     */
    suspend fun classify(text: String): ClassificationResult?
}

data class ClassificationResult(
    val type: SmsMessageType,
    val confidence: Float,
)
