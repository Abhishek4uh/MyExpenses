package com.example.myexpenses.core.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        PendingSmsEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun pendingSmsDao(): PendingSmsDao

    companion object {
        const val DATABASE_NAME = "expense_manager.db"

        /**
         * Seeds the 21 default categories. Runs on every open with
         * INSERT OR IGNORE — a no-op once seeded, and self-healing if a
         * default ever goes missing. Synchronous by design: the seed must be
         * visible before the first query, and 21 tiny inserts are cheaper
         * than the coroutine machinery to defer them.
         */
        val SEED_CALLBACK = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                db.beginTransaction()
                try {
                    DefaultCategories.all.forEach { c ->
                        db.execSQL(
                            """INSERT OR IGNORE INTO categories
                               (id, label, emoji, tone, type, isCustom, sortOrder)
                               VALUES (?, ?, ?, ?, ?, 0, ?)""",
                            arrayOf<Any?>(c.id, c.label, c.emoji, c.tone, c.type.name, c.sortOrder),
                        )
                    }
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
            }
        }
    }
}
