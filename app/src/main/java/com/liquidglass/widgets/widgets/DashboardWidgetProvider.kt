package com.liquidglass.widgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.MainActivity
import com.liquidglass.widgets.R
import com.liquidglass.widgets.bluetooth.BluetoothBatteryMonitor
import com.liquidglass.widgets.calendar.CalendarRepository
import com.liquidglass.widgets.calendar.CalendarSnapshot
import com.liquidglass.widgets.media.MediaControllerHelper
import com.liquidglass.widgets.theme.DashboardDisplayFormat
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetGridBucket
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.weather.WeatherRepository
import com.liquidglass.widgets.weather.WeatherSyncWorker

class DashboardWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(
                context,
                appWidgetManager,
                appWidgetId,
                appWidgetManager.getAppWidgetOptions(appWidgetId)
            )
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
        when (intent.action) {
            WidgetBroadcasts.ACTION_MEDIA_PLAY_PAUSE -> MediaControllerHelper.togglePlayPause(context)
            WidgetBroadcasts.ACTION_MEDIA_NEXT -> MediaControllerHelper.skipNext(context)
            WidgetBroadcasts.ACTION_MEDIA_PREV -> MediaControllerHelper.skipPrevious(context)
            WidgetBroadcasts.ACTION_MEDIA_LIKE -> MediaControllerHelper.triggerLike(context)
            WidgetBroadcasts.ACTION_MEDIA_SHUFFLE -> MediaControllerHelper.triggerShuffle(context)
            WidgetBroadcasts.ACTION_REFRESH_DASHBOARD -> WeatherSyncWorker.triggerImmediate(context)
        }

        if (intent.action in setOf(
                WidgetBroadcasts.ACTION_MEDIA_PLAY_PAUSE,
                WidgetBroadcasts.ACTION_MEDIA_NEXT,
                WidgetBroadcasts.ACTION_MEDIA_PREV,
                WidgetBroadcasts.ACTION_MEDIA_LIKE,
                WidgetBroadcasts.ACTION_MEDIA_SHUFFLE,
                WidgetBroadcasts.ACTION_REFRESH_DASHBOARD,
                WidgetBroadcasts.ACTION_REFRESH_ALL
            )
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, DashboardWidgetProvider::class.java)
            )
            onUpdate(context, manager, ids)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            options: Bundle?
        ) {
            val (config, custom) = WidgetConfigStore.resolveGlassConfig(context, WidgetKind.DASHBOARD)
            val dims = LiquidGlassRenderer.resolveDimensions(options, 320f, 240f)
            val cScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)
            val is2x2 = dims.grid == WidgetGridBucket.CELL_2X2
            val isExpandedSize = dims.grid == WidgetGridBucket.CELL_LARGE

            val isCompactLayout = is2x2 || !isExpandedSize ||
                custom.dashboardFormat == DashboardDisplayFormat.TOP_HEADER_COMPACT
            val isMediaTop = isExpandedSize &&
                custom.dashboardFormat == DashboardDisplayFormat.MEDIA_TOP_BENTO

            val layoutRes = when {
                is2x2 -> R.layout.widget_dashboard_2x2
                isCompactLayout -> R.layout.widget_dashboard_compact
                isMediaTop -> R.layout.widget_dashboard_media_top
                else -> R.layout.widget_dashboard_expanded
            }
            val views = RemoteViews(context.packageName, layoutRes)

            val bgBitmap = LiquidGlassRenderer.renderGlassPanel(
                context,
                dims.widthDp,
                dims.heightDp,
                config
            )
            views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

            // Section visibility toggles
            views.setViewVisibility(
                R.id.dash_clock_area,
                if (custom.dashboardShowClock) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.dash_weather_pill,
                if (custom.dashboardShowWeather) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.dash_headphones_pill,
                if (custom.dashboardShowHeadphones) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.dash_top_row,
                if (custom.dashboardShowClock || custom.dashboardShowWeather || custom.dashboardShowHeadphones) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
            )
            views.setViewVisibility(
                R.id.dash_media_section,
                if (custom.dashboardShowMedia) View.VISIBLE else View.GONE
            )

            // Clock 12h / 24h
            val clock24h = config.use24HourClock
            if (clock24h) {
                views.setCharSequence(R.id.dash_clock, "setFormat12Hour", "HH:mm")
                views.setCharSequence(R.id.dash_clock, "setFormat24Hour", "HH:mm")
            } else {
                views.setCharSequence(R.id.dash_clock, "setFormat12Hour", "h:mm")
                views.setCharSequence(R.id.dash_clock, "setFormat24Hour", "h:mm")
            }
            views.setTextColor(R.id.dash_clock, config.style.primaryTextColor)
            views.setTextColor(R.id.dash_date, config.style.secondaryTextColor)
            views.setTextViewTextSize(
                R.id.dash_clock,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                ((if (isCompactLayout) 22f else 32f) * cScale).coerceIn(18f, 44f)
            )
            views.setTextViewTextSize(
                R.id.dash_date,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                (11f * cScale).coerceIn(9f, 15f)
            )

            // Weather
            val weather = WeatherRepository.getCachedWeather(context)
            views.setTextViewText(R.id.dash_weather_temp, "${weather.temperatureC}°")
            views.setTextViewTextSize(
                R.id.dash_weather_temp,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                ((if (isCompactLayout) 13f else 15.5f) * cScale).coerceIn(11f, 21f)
            )
            views.setImageViewResource(R.id.dash_weather_icon, weather.iconRes)
            views.setTextColor(R.id.dash_weather_temp, config.style.primaryTextColor)

            // Headphones Battery
            val btStatus = BluetoothBatteryMonitor.getHeadphonesStatus(context)
            val btText = when {
                btStatus.batteryPercent != null -> "${btStatus.batteryPercent}%"
                btStatus.isConnected -> "ON"
                else -> "--%"
            }
            views.setTextViewText(R.id.dash_headphones_pct, btText)
            views.setTextViewTextSize(
                R.id.dash_headphones_pct,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                (12.5f * cScale).coerceIn(10f, 17f)
            )

            // Calendar summary
            val calText = when (val cal = CalendarRepository.loadUpcomingEvents(context, limit = 2)) {
                is CalendarSnapshot.PermissionMissing -> "Permitir Calendario en la app"
                is CalendarSnapshot.Loaded -> {
                    if (cal.events.isEmpty()) {
                        "Sin eventos próximos"
                    } else {
                        cal.events.joinToString("  •  ") { "${it.timeLabel}: ${it.title}" }
                    }
                }
            }
            views.setTextViewText(R.id.dash_cal_next, calText)
            views.setTextViewTextSize(
                R.id.dash_cal_next,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                (11.5f * cScale).coerceIn(9f, 16f)
            )

            // Media Player + Spotify
            val media = MediaControllerHelper.getCurrentSnapshot(context)
            views.setTextViewText(R.id.dash_media_title, media.title)
            views.setTextViewText(R.id.dash_media_artist, media.artist)
            views.setTextViewTextSize(
                R.id.dash_media_title,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                ((if (isCompactLayout) 13.5f else 15.5f) * cScale).coerceIn(11f, 21f)
            )
            views.setTextViewTextSize(
                R.id.dash_media_artist,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                (11.5f * cScale).coerceIn(9.5f, 16f)
            )
            views.setTextColor(R.id.dash_media_title, config.style.primaryTextColor)
            views.setTextColor(R.id.dash_media_artist, config.style.secondaryTextColor)

            val orbSize = when {
                is2x2 -> (52f * cScale).coerceIn(44f, 68f)
                isCompactLayout -> (62f * cScale).coerceIn(48f, 84f)
                else -> (78f * cScale).coerceIn(58f, 108f)
            }
            val centeredOrb = LiquidGlassRenderer.renderCenteredSongOrb(
                context = context,
                source = media.albumArt,
                isPlaying = media.isPlaying,
                isSpotify = media.isSpotify,
                config = config,
                sizeDp = orbSize
            )
            views.setImageViewBitmap(R.id.dash_media_art, centeredOrb)
            views.setViewVisibility(
                R.id.dash_media_placeholder,
                if (media.albumArt == null) View.VISIBLE else View.GONE
            )
            views.setImageViewResource(
                R.id.dash_btn_play_pause,
                if (media.isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            )
            if (!is2x2) {
                views.setImageViewResource(
                    R.id.dash_btn_like,
                    if (media.isLiked) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
                )
            }

            // Common actions
            views.setOnClickPendingIntent(
                R.id.dash_btn_prev,
                WidgetBroadcasts.broadcastAction(
                    context,
                    DashboardWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_MEDIA_PREV,
                    601
                )
            )
            views.setOnClickPendingIntent(
                R.id.dash_btn_play_pause,
                WidgetBroadcasts.broadcastAction(
                    context,
                    DashboardWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_MEDIA_PLAY_PAUSE,
                    602
                )
            )
            views.setOnClickPendingIntent(
                R.id.dash_btn_next,
                WidgetBroadcasts.broadcastAction(
                    context,
                    DashboardWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_MEDIA_NEXT,
                    603
                )
            )
            if (!is2x2) {
                views.setOnClickPendingIntent(
                    R.id.dash_btn_like,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        DashboardWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_LIKE,
                        604
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.dash_btn_search,
                    MediaControllerHelper.buildSpotifyPendingIntent(
                        context,
                        "spotify:search",
                        "https://open.spotify.com/search",
                        605
                    )
                )
            }

            val artIntent = if (!media.hasNotificationAccess) {
                PendingIntent.getActivity(
                    context,
                    606,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                MediaControllerHelper.buildSpotifyPendingIntent(
                    context,
                    "spotify:home",
                    "https://open.spotify.com",
                    606
                )
            }
            views.setOnClickPendingIntent(R.id.dash_media_art_container, artIntent)

            val btIntent = PendingIntent.getActivity(
                context,
                607,
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.dash_headphones_pill, btIntent)

            views.setOnClickPendingIntent(
                R.id.dash_weather_pill,
                WidgetBroadcasts.broadcastAction(
                    context,
                    DashboardWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_REFRESH_DASHBOARD,
                    608
                )
            )

            val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val resolvedClock = if (alarmIntent.resolveActivity(context.packageManager) != null) {
                alarmIntent
            } else {
                Intent(context, MainActivity::class.java)
            }
            views.setOnClickPendingIntent(
                R.id.dash_clock_area,
                PendingIntent.getActivity(
                    context,
                    612,
                    resolvedClock,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            if (is2x2) {
                views.setViewVisibility(R.id.dash_cal_next, View.GONE)
            } else if (isCompactLayout) {
                views.setViewVisibility(
                    R.id.dash_cal_next,
                    if (custom.dashboardShowCalendar) View.VISIBLE else View.GONE
                )
                views.setViewVisibility(
                    R.id.dash_spotify_shortcuts,
                    if (custom.dashboardShowSpotifyShortcuts) View.VISIBLE else View.GONE
                )
            } else {
                views.setViewVisibility(
                    R.id.dash_calendar_pill,
                    if (custom.dashboardShowCalendar) View.VISIBLE else View.GONE
                )
                views.setViewVisibility(
                    R.id.dash_media_progress,
                    if (custom.dashboardShowProgress) View.VISIBLE else View.GONE
                )
                val shortcutVis = if (custom.dashboardShowSpotifyShortcuts) View.VISIBLE else View.GONE
                views.setViewVisibility(R.id.dash_btn_like, shortcutVis)
                views.setViewVisibility(R.id.dash_btn_shuffle, shortcutVis)
                views.setViewVisibility(R.id.dash_btn_search, shortcutVis)
                views.setViewVisibility(R.id.dash_btn_library, shortcutVis)

                views.setTextViewText(R.id.dash_weather_city, weather.cityName)
                views.setProgressBar(R.id.dash_media_progress, 100, media.progressPercent, false)

                val ring = LiquidGlassRenderer.renderBatteryRing(
                    context = context,
                    sizeDp = 34f,
                    batteryPercent = btStatus.batteryPercent,
                    isConnected = btStatus.isConnected,
                    config = config
                )
                views.setImageViewBitmap(R.id.dash_headphones_ring, ring)

                views.setOnClickPendingIntent(
                    R.id.dash_btn_shuffle,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        DashboardWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_SHUFFLE,
                        609
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.dash_btn_library,
                    MediaControllerHelper.buildSpotifyPendingIntent(
                        context,
                        "spotify:collection",
                        "https://open.spotify.com/collection",
                        610
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.dash_btn_refresh,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        DashboardWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_REFRESH_DASHBOARD,
                        611
                    )
                )

                val calIntent = Intent(Intent.ACTION_VIEW).setData(
                    CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                views.setOnClickPendingIntent(
                    R.id.dash_calendar_pill,
                    PendingIntent.getActivity(
                        context,
                        613,
                        calIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }

            val rootOpen = PendingIntent.getActivity(
                context,
                614,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, rootOpen)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
