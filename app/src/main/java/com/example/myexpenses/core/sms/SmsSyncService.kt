package com.example.myexpenses.core.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.myexpenses.core.data.PreferencesRepository
import com.example.myexpenses.core.data.TransactionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import timber.log.Timber
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SmsSyncService"

/**
 * Stable staging id for an SMS, derived from its received time + sender so the
 * SAME physical message maps to the SAME id whether it was staged live by
 * [SmsReceiver] or by an inbox [SmsSyncService.syncInbox] scan. This is what
 * lets us dedup and suppress already-handled (accepted/dismissed) messages.
 */
fun pendingSmsId(timestampMs: Long, sender: String): String = "sms_${timestampMs}_$sender"

/**
 * Reads the device SMS inbox and saves any detected financial transactions.
 *
 * Uses "sms_<sms_id>" as the transaction ID so re-syncing is idempotent —
 * Room's REPLACE strategy will overwrite the same row without creating duplicates.
 */
@Singleton
class SmsSyncService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TransactionRepository,
    private val preferencesRepository: PreferencesRepository,
) {
    /**
     * Scans the SMS inbox starting from the user's registration timestamp
     * (stored in DataStore when onboarding completes), parses financial ones,
     * and upserts them as confirmed transactions.
     * Returns the number of transactions inserted or updated.
     */
    suspend fun syncInbox(): Int {
        if (!hasPermission()) {
            Timber.tag(TAG).w("syncInbox: READ_SMS permission NOT granted")
            return 0
        }
        val since = preferencesRepository.getRegistrationEpochMs().first()
        // Don't re-stage messages the user already handled: accepted ones live
        // in the ledger (source = SMS), dismissed/cleared ones in DataStore.
        val handled = repository.getAcceptedSmsIds() +
            preferencesRepository.getDismissedSmsIds()
        Timber.tag(TAG).d("syncInbox: starting (since=${Instant.ofEpochMilli(since)}, handled=${handled.size})")
        var scanned = 0
        var inserted = 0

        val cursor = context.contentResolver.query(
            "content://sms/inbox".toUri(),
            arrayOf("address", "body", "date"),
            "date > ?",
            arrayOf(since.toString()),
            "date DESC"
        )
        if (cursor == null) {
            Timber.tag(TAG).w("syncInbox: cursor was null — content://sms/inbox query failed")
            return 0
        }

        cursor.use {
            val idxAddr = it.getColumnIndex("address")
            val idxBody = it.getColumnIndex("body")
            val idxDate = it.getColumnIndex("date")

            while (it.moveToNext()) {
                scanned++
                val address = it.getString(idxAddr) ?: continue
                val body    = it.getString(idxBody) ?: continue
                val dateMs  = it.getLong(idxDate)

                val id = pendingSmsId(dateMs, address)
                // Skip anything the user already accepted or dismissed.
                if (id in handled) continue

                val parsed = SmsBankingParser.parse(body, address)
                if (parsed == null) continue
                parsed.parsedAmount ?: continue

                val dateTime = Instant.ofEpochMilli(dateMs)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime()

                // Stage into the pending inbox (idempotent by stable sms id). The
                // user reviews + accepts before anything reaches the ledger.
                repository.insertPendingSmsTransaction(
                    parsed.copy(id = id, receivedAt = dateTime)
                )
                inserted++
            }
        }
        Timber.tag(TAG).d("syncInbox: scanned=$scanned inserted=$inserted")
        return inserted
    }

    private fun hasPermission() = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED
}
