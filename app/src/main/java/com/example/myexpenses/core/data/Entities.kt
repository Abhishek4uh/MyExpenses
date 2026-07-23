package com.example.myexpenses.core.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index("timestamp"),   // every read path filters/sorts on time
        Index("category"),    // breakdown GROUP BY + custom-delete reassign
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val amount: Double,
    val type: String,          // TransactionType.name
    val category: String,      // Category.id ("food", "salary", …)
    val note: String,
    val source: String,        // EntrySource.name
    val timestamp: Long,       // epochMilli from LocalDateTime
    val isConfirmed: Boolean = true,
    // Only populated for SMS-sourced rows (accepted from the pending inbox) so
    // the detail screen can show the original message. Null for manual/voice.
    val smsBody: String? = null,
    val sender: String? = null,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,   // "food", slugged from label for custom rows
    val label: String,            // CAPS
    val emoji: String,
    val tone: Int,                // OKLCH hue 0..360
    val type: String,             // TransactionType.name
    val isCustom: Boolean,
    val sortOrder: Int,
)

@Entity(tableName = "pending_sms")
data class PendingSmsEntity(
    @PrimaryKey val id: String,
    val rawSmsBody: String,
    val parsedAmount: Double?,
    val parsedType: String?,
    val suggestedCategory: String?,   // Category.id
    val senderName: String,
    val receivedAt: Long
)
