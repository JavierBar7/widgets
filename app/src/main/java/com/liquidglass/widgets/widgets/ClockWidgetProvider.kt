package com.liquidglass.widgets.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.MainActivity
import com.liquidglass.widgets.R
import com.liquidglass.widgets.theme.ClockDisplayFormat
import com.liquidglass.widgets.theme.HorizontalSlot
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.VerticalSlot
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetGridBucket
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.theme.WidgetSizeTier
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            updateWidget(context, appWidgetManager, appWidgetId, options)
        }
        if (appWidgetIds.isNotEmpty()) {
            scheduleNextMinuteTick(context)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == WidgetBroadcasts.ACTION_CLOCK_TICK ||
            intent.action == WidgetBroadcasts.ACTION_REFRESH_ALL
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, ClockWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(tickPendingIntent(context))
    }

    companion object {
        private fun tickPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, ClockWidgetProvider::class.java).apply {
                action = WidgetBroadcasts.ACTION_CLOCK_TICK
            }
            return PendingIntent.getBroadcast(
                context,
                199,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun scheduleNextMinuteTick(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val nextMin = Calendar.getInstance().apply {
                add(Calendar.MINUTE, 1)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 100)
            }.timeInMillis
            am.set(AlarmManager.RTC, nextMin, tickPendingIntent(context))
        }

        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            options: Bundle?
        ) {
            val (config, custom) = WidgetConfigStore.resolveGlassConfig(context, WidgetKind.CLOCK)
            val dims = LiquidGlassRenderer.resolveDimensions(options, 240f, 130f)

            val is2x2 = dims.grid == WidgetGridBucket.CELL_2X2
            val layoutRes = if (is2x2) R.layout.widget_clock_2x2 else R.layout.widget_clock
            val views = RemoteViews(context.packageName, layoutRes)

            val bgBitmap = LiquidGlassRenderer.renderGlassPanel(
                context,
                dims.widthDp,
                dims.heightDp,
                config
            )
            views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

            val effectiveAlign = if (is2x2) HorizontalSlot.CENTER else custom.clockAlignment
            val horizontalGravity = when (effectiveAlign) {
                HorizontalSlot.LEFT -> Gravity.START or Gravity.CENTER_VERTICAL
                HorizontalSlot.CENTER -> Gravity.CENTER
                HorizontalSlot.RIGHT -> Gravity.END or Gravity.CENTER_VERTICAL
            }
            val textGravity = when (effectiveAlign) {
                HorizontalSlot.LEFT -> Gravity.START
                HorizontalSlot.CENTER -> Gravity.CENTER_HORIZONTAL
                HorizontalSlot.RIGHT -> Gravity.END
            }
            views.setInt(R.id.clock_content_container, "setGravity", horizontalGravity)
            if (!is2x2) {
                views.setInt(R.id.clock_seconds_ampm, "setGravity", textGravity)
            }

            val isAnalog = custom.clockFormat == ClockDisplayFormat.ANALOG_GLASS
            val cScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)

            views.setViewVisibility(R.id.clock_time, View.GONE)
            views.setViewVisibility(R.id.clock_digits_image, if (isAnalog) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.clock_analog_dial, if (isAnalog) View.VISIBLE else View.GONE)

            if (isAnalog) {
                val dialSize = (when (dims.grid) {
                    WidgetGridBucket.CELL_2X2 -> 78f
                    WidgetGridBucket.CELL_3X2 -> 96f
                    WidgetGridBucket.CELL_4X2 -> 106f
                    WidgetGridBucket.CELL_LARGE -> 132f
                } * cScale).coerceIn(60f, 170f)
                val analogBitmap = LiquidGlassRenderer.renderAnalogClock(context, dialSize, config)
                views.setImageViewBitmap(R.id.clock_analog_dial, analogBitmap)
                if (!is2x2) {
                    views.setViewVisibility(R.id.clock_seconds_ampm, View.GONE)
                }
            } else {
                val showAnyMeta = custom.clockShowDate || custom.clockShowAlarm
                val horizChrome = if (is2x2) 28f else 32f
                val vertChrome = if (showAnyMeta) 56f else 28f
                val availH = (dims.heightDp - vertChrome).coerceAtLeast(52f)
                val digitsCustom = if (is2x2) custom.copy(clockAlignment = HorizontalSlot.CENTER) else custom
                val digitsBmp = LiquidGlassRenderer.renderClockDigitsBitmap(
                    context = context,
                    widthDp = (dims.widthDp - horizChrome).coerceAtLeast(110f),
                    heightDp = availH,
                    custom = digitsCustom
                )
                views.setImageViewBitmap(R.id.clock_digits_image, digitsBmp)

                if (!is2x2) {
                    val showSec = custom.clockShowSeconds && dims.tier != WidgetSizeTier.COMPACT
                    views.setViewVisibility(R.id.clock_seconds_ampm, if (showSec) View.VISIBLE else View.GONE)
                    views.setTextViewTextSize(
                        R.id.clock_seconds_ampm,
                        android.util.TypedValue.COMPLEX_UNIT_SP,
                        (11f * cScale).coerceIn(9f, 16f)
                    )
                }
            }

            val dateSp = (12f * cScale).coerceIn(10f, 18f)
            val alarmSp = (11f * cScale).coerceIn(9f, 16f)
            views.setTextViewTextSize(R.id.clock_date_top, android.util.TypedValue.COMPLEX_UNIT_SP, dateSp)
            views.setTextViewTextSize(R.id.clock_alarm_text_bottom, android.util.TypedValue.COMPLEX_UNIT_SP, alarmSp)
            views.setTextColor(R.id.clock_date_top, config.style.secondaryTextColor)
            views.setTextColor(R.id.clock_alarm_text_bottom, config.style.primaryTextColor)

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val nextAlarm = alarmManager.nextAlarmClock
            val alarmText = if (nextAlarm != null) {
                val pattern = if (custom.clockUse24h) "HH:mm" else "h:mm a"
                SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nextAlarm.triggerTime))
            } else {
                "Sin alarma"
            }

            if (is2x2) {
                // Dedicated 2x2 disposition: Date always on top, Alarm pill always on bottom
                views.setViewVisibility(R.id.clock_meta_top, if (custom.clockShowDate) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.clock_date_top, if (custom.clockShowDate) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.clock_meta_bottom, if (custom.clockShowAlarm) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.alarm_pill_bottom, if (custom.clockShowAlarm) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.clock_alarm_text_bottom, alarmText)
            } else {
                views.setTextViewTextSize(R.id.clock_date_bottom, android.util.TypedValue.COMPLEX_UNIT_SP, dateSp)
                views.setTextViewTextSize(R.id.clock_alarm_text_top, android.util.TypedValue.COMPLEX_UNIT_SP, alarmSp)

                val showAnyMeta = custom.clockShowDate || custom.clockShowAlarm
                val putTop = custom.clockMetaPosition != VerticalSlot.BOTTOM
                views.setViewVisibility(R.id.clock_meta_top, if (showAnyMeta && putTop) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.clock_meta_bottom, if (showAnyMeta && !putTop) View.VISIBLE else View.GONE)

                val showDate = custom.clockShowDate
                val showAlarm = custom.clockShowAlarm
                views.setViewVisibility(R.id.clock_date_top, if (showDate) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.clock_date_bottom, if (showDate) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.alarm_pill_top, if (showAlarm) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.alarm_pill_bottom, if (showAlarm) View.VISIBLE else View.GONE)

                views.setTextColor(R.id.clock_date_bottom, config.style.secondaryTextColor)
                views.setTextColor(R.id.clock_alarm_text_top, config.style.primaryTextColor)
                views.setTextViewText(R.id.clock_alarm_text_top, alarmText)
                views.setTextViewText(R.id.clock_alarm_text_bottom, alarmText)
            }

            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val fallbackIntent = Intent(context, MainActivity::class.java)
            val resolvedIntent = if (alarmIntent.resolveActivity(context.packageManager) != null) {
                alarmIntent
            } else {
                fallbackIntent
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                101,
                resolvedIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
