package com.example.myexpenses.core.ml

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import timber.log.Timber
import java.io.FileInputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On-device [MessageClassifier] backed by a TensorFlow Lite model in
 * `assets/sms_classifier.tflite`.
 *
 * The model is a small feed-forward net over hashed char-n-gram features
 * (see [SmsTextFeaturizer]) — input float[1][NUM_BUCKETS], output a softmax
 * over the [SmsMessageType] classes in enum-ordinal order (the training script
 * uses the same label order).
 *
 * Design notes:
 *  • Lazy one-time load; [Interpreter] reused across calls.
 *  • [Mutex]-guarded — TFLite's Interpreter is not thread-safe and both
 *    SmsReceiver and SmsSyncService may call it.
 *  • Fail safe — missing model or any error returns `null` so SMS auto-import
 *    is simply disabled; the app keeps working and nothing is mis-classified.
 */
@Singleton
class TfliteMessageClassifier @Inject constructor(
    @ApplicationContext private val context: Context,
) : MessageClassifier {

    private val mutex = Mutex()

    @Volatile private var interpreter: Interpreter? = null
    @Volatile private var initFailed = false

    private suspend fun ensureLoaded(): Interpreter? {
        interpreter?.let { return it }
        if (initFailed) return null
        return mutex.withLock {
            interpreter?.let { return it }
            if (initFailed) return null
            try {
                Interpreter(loadModel(), Interpreter.Options()).also {
                    interpreter = it
                    Timber.tag(TAG).d("Loaded %s", MODEL_ASSET)
                }
            } catch (t: Throwable) {
                // Most common cause: model not bundled yet (see ml-training/README.md)
                Timber.tag(TAG).w(t, "Could not load %s — SMS auto-import disabled", MODEL_ASSET)
                initFailed = true
                null
            }
        }
    }

    private fun loadModel(): MappedByteBuffer =
        context.assets.openFd(MODEL_ASSET).use { afd ->
            FileInputStream(afd.fileDescriptor).channel.use { channel ->
                channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
            }
        }

    override suspend fun classify(text: String): ClassificationResult? =
        withContext(Dispatchers.Default) {
            val interp = ensureLoaded() ?: return@withContext null
            try {
                val input = arrayOf(SmsTextFeaturizer.featurize(text))
                val classes = SmsMessageType.entries.size
                val output = Array(1) { FloatArray(classes) }
                mutex.withLock { interp.run(input, output) }

                val probs = output[0]
                var best = 0
                for (i in probs.indices) if (probs[i] > probs[best]) best = i
                if (best !in SmsMessageType.entries.indices) return@withContext null

                ClassificationResult(SmsMessageType.entries[best], probs[best])
            } catch (t: Throwable) {
                Timber.tag(TAG).e(t, "classify failed")
                null
            }
        }

    private companion object {
        const val TAG = "TfliteMsgClassifier"
        const val MODEL_ASSET = "sms_classifier.tflite"
    }
}
