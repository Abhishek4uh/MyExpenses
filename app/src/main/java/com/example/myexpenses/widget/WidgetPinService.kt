package com.example.myexpenses.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

enum class WidgetVariant(val componentClass: Class<*>) {
    Weekly4x2(WeeklyStatsWidgetReceiver::class.java),
    Mini2x2(MiniStatsWidgetReceiver::class.java),
}

object WidgetPinService {

    fun requestPin(context: Context, variant: WidgetVariant): Boolean {
        val mgr = AppWidgetManager.getInstance(context)
        if (!mgr.isRequestPinAppWidgetSupported) return false
        val component = ComponentName(context, variant.componentClass)
        return mgr.requestPinAppWidget(component, null, null)
    }
}
