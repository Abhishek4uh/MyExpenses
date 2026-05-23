package com.example.myexpenses.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetUpdateManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    suspend fun update() {
        runCatching { WeeklyStatsWidget().updateAll(context) }
            .onFailure { Timber.tag(TAG).w(it, "Failed to update weekly widget") }
        runCatching { MiniStatsWidget().updateAll(context) }
            .onFailure { Timber.tag(TAG).w(it, "Failed to update mini widget") }
    }

    private companion object { const val TAG = "WidgetUpdateManager" }
}
