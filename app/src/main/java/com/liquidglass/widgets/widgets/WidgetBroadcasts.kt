package com.liquidglass.widgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object WidgetBroadcasts {
    const val ACTION_REFRESH_ALL = "com.liquidglass.widgets.ACTION_REFRESH_ALL"
    const val ACTION_REFRESH_WEATHER = "com.liquidglass.widgets.ACTION_REFRESH_WEATHER"
    const val ACTION_REFRESH_CALENDAR = "com.liquidglass.widgets.ACTION_REFRESH_CALENDAR"
    const val ACTION_REFRESH_HEADPHONES = "com.liquidglass.widgets.ACTION_REFRESH_HEADPHONES"
    const val ACTION_REFRESH_DASHBOARD = "com.liquidglass.widgets.ACTION_REFRESH_DASHBOARD"
    const val ACTION_CLOCK_TICK = "com.liquidglass.widgets.ACTION_CLOCK_TICK"

    const val ACTION_MEDIA_PLAY_PAUSE = "com.liquidglass.widgets.ACTION_MEDIA_PLAY_PAUSE"
    const val ACTION_MEDIA_NEXT = "com.liquidglass.widgets.ACTION_MEDIA_NEXT"
    const val ACTION_MEDIA_PREV = "com.liquidglass.widgets.ACTION_MEDIA_PREV"
    const val ACTION_MEDIA_SEEK_BACK = "com.liquidglass.widgets.ACTION_MEDIA_SEEK_BACK"
    const val ACTION_MEDIA_SEEK_FWD = "com.liquidglass.widgets.ACTION_MEDIA_SEEK_FWD"
    const val ACTION_MEDIA_LIKE = "com.liquidglass.widgets.ACTION_MEDIA_LIKE"
    const val ACTION_MEDIA_SHUFFLE = "com.liquidglass.widgets.ACTION_MEDIA_SHUFFLE"
    const val ACTION_MEDIA_REPEAT = "com.liquidglass.widgets.ACTION_MEDIA_REPEAT"

    fun refreshAllWidgets(context: Context) {
        val providers = listOf(
            ClockWidgetProvider::class.java,
            WeatherWidgetProvider::class.java,
            CalendarWidgetProvider::class.java,
            MediaWidgetProvider::class.java,
            HeadphonesBatteryWidgetProvider::class.java,
            DashboardWidgetProvider::class.java
        )
        val manager = AppWidgetManager.getInstance(context)
        providers.forEach { clazz ->
            val ids = manager.getAppWidgetIds(ComponentName(context, clazz))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, clazz).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    fun broadcastAction(
        context: Context,
        receiverClass: Class<*>,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, receiverClass).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
