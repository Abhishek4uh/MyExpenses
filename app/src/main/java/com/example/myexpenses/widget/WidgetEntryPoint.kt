package com.example.myexpenses.widget

import android.content.Context
import com.example.myexpenses.widget.data.WeeklyStatsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun weeklyStatsRepository(): WeeklyStatsRepository
    fun widgetUpdateManager(): WidgetUpdateManager
}

internal fun Context.widgetEntryPoint(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)
