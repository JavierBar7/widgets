package com.liquidglass.widgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.MainActivity
import com.liquidglass.widgets.R
import com.liquidglass.widgets.theme.HorizontalSlot
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.WeatherDisplayFormat
import com.liquidglass.widgets.theme.WeatherIconPack
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetGridBucket
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.theme.WidgetSizeTier
import com.liquidglass.widgets.weather.WeatherRepository
import com.liquidglass.widgets.weather.WeatherSyncWorker

class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            updateWidget(context, appWidgetManager, appWidgetId, options)
        }
        WeatherSyncWorker.triggerImmediate(context)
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
        when (intent.action) {
            WidgetBroadcasts.ACTION_REFRESH_WEATHER -> WeatherSyncWorker.triggerImmediate(context)
            WidgetBroadcasts.ACTION_REFRESH_ALL -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, WeatherWidgetProvider::class.java)
                )
                for (id in ids) {
                    updateWidget(context, manager, id, manager.getAppWidgetOptions(id))
                }
            }
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            options: Bundle?
        ) {
            val (config, custom) = WidgetConfigStore.resolveGlassConfig(context, WidgetKind.WEATHER)
            val dims = LiquidGlassRenderer.resolveDimensions(options, 240f, 150f)

            val weather = WeatherRepository.getCachedWeather(context)
            val is2x2 = dims.grid == WidgetGridBucket.CELL_2X2
            val is4x2 = dims.grid == WidgetGridBucket.CELL_4X2
            val layoutRes = when (dims.grid) {
                WidgetGridBucket.CELL_2X2 -> R.layout.widget_weather_2x2
                WidgetGridBucket.CELL_4X2 -> R.layout.widget_weather_4x2
                else -> R.layout.widget_weather
            }
            val views = RemoteViews(context.packageName, layoutRes)

            val bgBitmap = LiquidGlassRenderer.renderGlassPanel(
                context,
                dims.widthDp,
                dims.heightDp,
                config
            )
            views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

            val isHeroCenter = custom.weatherFormat == WeatherDisplayFormat.HERO_CENTER
            val isCapsuleMetrics = custom.weatherFormat == WeatherDisplayFormat.CAPSULE_METRICS
            val cScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)

            val baseTempSp = when (dims.grid) {
                WidgetGridBucket.CELL_2X2 -> 34f
                WidgetGridBucket.CELL_3X2 -> 42f
                WidgetGridBucket.CELL_4X2 -> 44f
                WidgetGridBucket.CELL_LARGE -> 54f
            }
            val finalTempSp = ((if (isHeroCenter && !is2x2 && !is4x2) baseTempSp + 6f else if (isCapsuleMetrics) baseTempSp - 4f else baseTempSp) * cScale)
                .coerceIn(26f, 72f)
            val centered = !is2x2 && !is4x2 && (isHeroCenter || custom.weatherIconPosition == HorizontalSlot.CENTER)

            val tempBmp = LiquidGlassRenderer.renderWeatherTemperatureBitmap(
                context = context,
                tempText = "${weather.temperatureC}°",
                fontFamily = custom.weatherFont,
                textColor = config.style.primaryTextColor,
                spSize = finalTempSp,
                centered = centered
            )
            views.setImageViewBitmap(R.id.weather_temp_img, tempBmp)

            views.setTextViewTextSize(R.id.weather_city, android.util.TypedValue.COMPLEX_UNIT_SP, (14f * cScale).coerceIn(11f, 20f))
            views.setTextViewTextSize(R.id.weather_condition, android.util.TypedValue.COMPLEX_UNIT_SP, (12.5f * cScale).coerceIn(10f, 18f))
            views.setTextViewTextSize(R.id.weather_high_low, android.util.TypedValue.COMPLEX_UNIT_SP, (11f * cScale).coerceIn(9f, 16f))

            if (!is2x2 && !is4x2) {
                val textGravity = if (centered) Gravity.CENTER_HORIZONTAL else Gravity.START
                views.setInt(R.id.weather_temp_col, "setGravity", textGravity)
                views.setInt(R.id.weather_condition, "setGravity", textGravity)
                views.setInt(R.id.weather_city, "setGravity", if (isHeroCenter) Gravity.CENTER_HORIZONTAL else Gravity.START)
                views.setInt(R.id.weather_locality, "setGravity", if (isHeroCenter) Gravity.CENTER_HORIZONTAL else Gravity.START)
                views.setInt(R.id.weather_pills_row, "setGravity", if (isHeroCenter) Gravity.CENTER else Gravity.START or Gravity.CENTER_VERTICAL)
            }

            // Icon rendering based on chosen WeatherIconPack
            if (custom.weatherIconPack == WeatherIconPack.CLASSIC_SOFT) {
                views.setImageViewResource(R.id.weather_icon_left, weather.iconRes)
                if (!is2x2 && !is4x2) views.setImageViewResource(R.id.weather_icon_top, weather.iconRes)
                views.setImageViewResource(R.id.weather_icon_right, weather.iconRes)
            } else {
                val illu = LiquidGlassRenderer.renderWeatherIllustration(
                    context = context,
                    weatherCode = weather.weatherCode,
                    isDay = weather.isDay,
                    pack = custom.weatherIconPack,
                    sizeDp = if (is2x2) 50f else 58f
                )
                views.setImageViewBitmap(R.id.weather_icon_left, illu)
                if (!is2x2 && !is4x2) views.setImageViewBitmap(R.id.weather_icon_top, illu)
                views.setImageViewBitmap(R.id.weather_icon_right, illu)
            }

            val showIcon = custom.weatherShowIcon
            val effectivePos = when {
                is2x2 || is4x2 -> if (custom.weatherIconPosition == HorizontalSlot.LEFT) HorizontalSlot.LEFT else HorizontalSlot.RIGHT
                isHeroCenter -> HorizontalSlot.CENTER
                else -> custom.weatherIconPosition
            }
            views.setViewVisibility(R.id.weather_icon_left, if (showIcon && effectivePos == HorizontalSlot.LEFT) View.VISIBLE else View.GONE)
            if (!is2x2 && !is4x2) {
                views.setViewVisibility(R.id.weather_icon_top, if (showIcon && effectivePos == HorizontalSlot.CENTER) View.VISIBLE else View.GONE)
            }
            views.setViewVisibility(R.id.weather_icon_right, if (showIcon && effectivePos == HorizontalSlot.RIGHT) View.VISIBLE else View.GONE)

            // Toggles
            views.setViewVisibility(R.id.weather_city, if (custom.weatherShowCity) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.btn_weather_refresh, if (custom.weatherShowRefresh) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.weather_condition, if (custom.weatherShowCondition) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.weather_high_low, if (custom.weatherShowHighLow) View.VISIBLE else View.GONE)

            views.setTextViewText(R.id.weather_city, weather.cityName)
            views.setTextViewText(R.id.weather_condition, weather.conditionLabel)
            views.setTextViewText(
                R.id.weather_high_low,
                "Máx ${weather.highC}° • Mín ${weather.lowC}°"
            )
            views.setTextColor(R.id.weather_city, config.style.primaryTextColor)
            views.setTextColor(R.id.weather_condition, config.style.secondaryTextColor)

            if (!is2x2) {
                views.setTextViewTextSize(R.id.weather_locality, android.util.TypedValue.COMPLEX_UNIT_SP, (11f * cScale).coerceIn(9f, 15f))
                views.setTextViewTextSize(R.id.weather_humidity, android.util.TypedValue.COMPLEX_UNIT_SP, (11f * cScale).coerceIn(9f, 15f))
                views.setViewVisibility(R.id.weather_locality, if (custom.weatherShowLocality) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.weather_humidity, if (custom.weatherShowHumidityWind) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.weather_locality, weather.localityLabel)
                views.setTextViewText(
                    R.id.weather_humidity,
                    "${weather.humidityPercent}% • ${weather.windKmh} km/h"
                )
                views.setTextColor(R.id.weather_locality, config.style.secondaryTextColor)
                if (!is4x2) {
                    views.setViewVisibility(
                        R.id.weather_header_row,
                        if (!custom.weatherShowCity && !custom.weatherShowLocality && !custom.weatherShowRefresh) View.GONE else View.VISIBLE
                    )
                    views.setViewVisibility(
                        R.id.weather_pills_row,
                        if (custom.weatherShowHighLow || custom.weatherShowHumidityWind) View.VISIBLE else View.GONE
                    )
                }
            } else {
                views.setViewVisibility(
                    R.id.weather_header_row,
                    if (!custom.weatherShowCity && !custom.weatherShowRefresh) View.GONE else View.VISIBLE
                )
            }

            views.setOnClickPendingIntent(
                R.id.btn_weather_refresh,
                WidgetBroadcasts.broadcastAction(
                    context,
                    WeatherWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_REFRESH_WEATHER,
                    201
                )
            )

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context,
                202,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
