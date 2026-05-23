package com.example.myexpenses.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import timber.log.Timber
import java.util.concurrent.TimeUnit

class WidgetUpdateWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = runCatching {
        applicationContext.widgetEntryPoint().widgetUpdateManager().update()
        Result.success()
    }.getOrElse {
        Timber.tag("WidgetUpdateWorker").w(it, "Periodic refresh failed")
        Result.retry()
    }

    companion object {
        private const val UNIQUE_NAME = "widget_periodic_refresh"
        private const val REFRESH_INTERVAL_MINUTES = 30L

        /**
         * Schedule a periodic background refresh for both widget types.
         * Idempotent — repeated calls keep the same unique work via UPDATE
         * policy. WorkManager floors periodic intervals at 15 min and respects
         * Doze (so 30 min can stretch under heavy idle, which is the OS limit
         * for background work). Immediate updates on transaction writes (see
         * TransactionRepositoryImpl) cover real-time freshness; this worker
         * exists to keep time-dependent fields (today-bar, streak, weekly
         * window) accurate when the user hasn't logged anything in a while.
         */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WidgetUpdateWorker>(
                REFRESH_INTERVAL_MINUTES, TimeUnit.MINUTES,
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME, ExistingPeriodicWorkPolicy.UPDATE, request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME)
        }

        /**
         * True if at least one widget of either type is currently pinned.
         * Used by receivers' onDisabled to decide whether to cancel the
         * shared periodic worker — only safe to cancel when both lists are
         * empty.
         */
        fun hasAnyWidgetPinned(context: Context): Boolean {
            val mgr = AppWidgetManager.getInstance(context)
            val weekly = mgr.getAppWidgetIds(
                ComponentName(context, WeeklyStatsWidgetReceiver::class.java),
            )
            val mini = mgr.getAppWidgetIds(
                ComponentName(context, MiniStatsWidgetReceiver::class.java),
            )
            return weekly.isNotEmpty() || mini.isNotEmpty()
        }
    }
}
