package com.example.myexpenses.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class WeeklyStatsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeeklyStatsWidget()

    // onEnabled fires the first time a widget of this type is added to the
    // home screen — regardless of how (launcher picker, our in-app chooser,
    // backup restore). Scheduling here guarantees the periodic refresh runs
    // for every install, not just the in-app pin flow.
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdateWorker.schedule(context)
    }

    // Only cancel the shared worker when no widget of either type remains —
    // the user may have removed Weekly but kept Mini.
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!WidgetUpdateWorker.hasAnyWidgetPinned(context)) {
            WidgetUpdateWorker.cancel(context)
        }
    }
}
