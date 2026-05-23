package com.example.myexpenses.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class MiniStatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MiniStatsWidget()

    // See WeeklyStatsWidgetReceiver for rationale — schedule on first add,
    // cancel only when no widget of either type remains.
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!WidgetUpdateWorker.hasAnyWidgetPinned(context)) {
            WidgetUpdateWorker.cancel(context)
        }
    }
}
