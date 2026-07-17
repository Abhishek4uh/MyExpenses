package com.example.myexpenses.core.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.myexpenses.core.data.PreferencesRepository
import com.example.myexpenses.core.data.TransactionRepository
import com.example.myexpenses.core.ml.SmsAnalysis
import com.example.myexpenses.core.ml.SmsAnalyzer
import com.example.myexpenses.core.ml.SmsOutcome
import com.example.myexpenses.core.ml.outcome
import com.example.myexpenses.core.ml.smsStableId
import com.example.myexpenses.core.ml.toPendingTransaction
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

private const val TAG = "SmsReceiver"

/**
 * Intercepts incoming SMS and stages detected transactions in the **Inbox**
 * (pending review). Nothing is written to the transactions DB here — the user
 * confirms each item from the Inbox first. OTP/promo/phishing are dropped.
 */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject lateinit var repository: TransactionRepository
    @Inject lateinit var preferencesRepository: PreferencesRepository
    @Inject lateinit var analyzer: SmsAnalyzer

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        Timber.tag(TAG).d("Got ${messages.size} message(s)")
        val pendingResult = goAsync()

        scope.launch {
            try {
                val prefs = preferencesRepository.getUserPreferences().first()
                if (!prefs.isSmsReaderEnabled) return@launch

                val registrationEpochMs = preferencesRepository.getRegistrationEpochMs().first()

                messages.forEach { sms ->
                    if (sms.timestampMillis < registrationEpochMs) return@forEach
                    handleMessage(
                        body = sms.messageBody ?: "",
                        sender = sms.originatingAddress ?: "Unknown",
                        timestampMillis = sms.timestampMillis,
                    )
                }
            } catch (t: Throwable) {
                Timber.tag(TAG).e(t, "Error processing SMS")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleMessage(body: String, sender: String, timestampMillis: Long) {
        val analysis = analyzer.analyze(body, sender)
        if (analysis !is SmsAnalysis.Classified || analysis.outcome() != SmsOutcome.NEEDS_REVIEW) {
            return
        }
        val amount = analysis.fields.amount ?: return
        val id = smsStableId(timestampMillis, amount)

        // Skip anything the user already saved or dismissed.
        if (repository.isTransactionSaved(id) || repository.isSmsDismissed(id)) return

        val dateTime = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(timestampMillis), ZoneId.systemDefault(),
        )
        repository.insertPendingSmsTransaction(
            analysis.toPendingTransaction(id = id, rawBody = body, senderName = sender, receivedAt = dateTime)
        )
        Timber.tag(TAG).d("Staged to inbox: ${analysis.type} amount=$amount")
    }
}
