package com.example.myexpenses.core.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.myexpenses.core.data.PreferencesRepository
import com.example.myexpenses.core.data.TransactionRepository
import com.example.myexpenses.core.ml.SmsAnalysis
import com.example.myexpenses.core.ml.SmsAnalyzer
import com.example.myexpenses.core.ml.SmsOutcome
import com.example.myexpenses.core.ml.outcome
import com.example.myexpenses.core.ml.smsStableId
import com.example.myexpenses.core.ml.toPendingTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SmsSyncService"

/**
 * Scans the SMS inbox and STAGES detected transactions into the app's Inbox
 * (pending review) — it never writes to the transactions DB directly. Re-scans
 * top up the Inbox: already-saved or already-dismissed messages are skipped, and
 * the same content-derived id keeps it idempotent (no duplicates).
 */
@Singleton
class SmsSyncService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TransactionRepository,
    private val preferencesRepository: PreferencesRepository,
    private val analyzer: SmsAnalyzer,
) {
    /** Returns the number of new items staged into the Inbox. */
    suspend fun syncInbox(): Int {
        if (!hasPermission()) {
            Timber.tag(TAG).w("syncInbox: READ_SMS permission NOT granted")
            return 0
        }
        val since = preferencesRepository.getRegistrationEpochMs().first()
        Timber.tag(TAG).d("syncInbox: starting (since=${Instant.ofEpochMilli(since)})")
        var scanned = 0
        var staged = 0

        val cursor = context.contentResolver.query(
            "content://sms/inbox".toUri(),
            arrayOf("_id", "address", "body", "date"),
            "date > ?",
            arrayOf(since.toString()),
            "date DESC",
        ) ?: run {
            Timber.tag(TAG).w("syncInbox: cursor null — content://sms/inbox query failed")
            return 0
        }

        cursor.use {
            val idxAddr = it.getColumnIndex("address")
            val idxBody = it.getColumnIndex("body")
            val idxDate = it.getColumnIndex("date")

            while (it.moveToNext()) {
                scanned++
                val address = it.getString(idxAddr) ?: continue
                val body = it.getString(idxBody) ?: continue
                val dateMs = it.getLong(idxDate)

                val analysis = analyzer.analyze(body, address)
                if (analysis !is SmsAnalysis.Classified || analysis.outcome() != SmsOutcome.NEEDS_REVIEW) continue
                val amount = analysis.fields.amount ?: continue

                val id = smsStableId(dateMs, amount)
                if (repository.isTransactionSaved(id) || repository.isSmsDismissed(id)) continue

                val dateTime = Instant.ofEpochMilli(dateMs).atZone(ZoneId.systemDefault()).toLocalDateTime()
                repository.insertPendingSmsTransaction(
                    analysis.toPendingTransaction(id = id, rawBody = body, senderName = address, receivedAt = dateTime)
                )
                staged++
            }
        }
        Timber.tag(TAG).d("syncInbox: scanned=$scanned staged=$staged")
        return staged
    }

    private fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_SMS,
    ) == PackageManager.PERMISSION_GRANTED
}
