package com.liquidglass.widgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.CalendarContract
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.MainActivity
import com.liquidglass.widgets.R
import com.liquidglass.widgets.calendar.CalendarRepository
import com.liquidglass.widgets.calendar.CalendarSnapshot
import com.liquidglass.widgets.theme.CalendarDisplayFormat
import com.liquidglass.widgets.theme.HorizontalSlot
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetGridBucket
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.theme.WidgetSizeTier
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CalendarWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == WidgetBroadcasts.ACTION_REFRESH_CALENDAR ||
            intent.action == WidgetBroadcasts.ACTION_REFRESH_ALL ||
            intent.action == Intent.ACTION_PROVIDER_CHANGED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, CalendarWidgetProvider::class.java)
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
            val (config, custom) = WidgetConfigStore.resolveGlassConfig(context, WidgetKind.CALENDAR)
            val dims = LiquidGlassRenderer.resolveDimensions(options, 260f, 180f)
            val cScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)

            if (custom.calendarFormat == CalendarDisplayFormat.MONTH_GRID) {
                val views = RemoteViews(context.packageName, R.layout.widget_calendar_month)
                val bgBitmap = LiquidGlassRenderer.renderGlassPanel(
                    context,
                    dims.widthDp,
                    dims.heightDp,
                    config
                )
                views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

                val monthData = CalendarRepository.loadMonthData(
                    context = context,
                    includeHolidays = custom.calendarShowHolidays
                )

                // Show upcoming events list ONLY when widget size is strictly larger than 2x2
                val isLargerThan2x2 = dims.grid == WidgetGridBucket.CELL_LARGE
                val showFooterList = isLargerThan2x2 &&
                    (monthData.upcomingEvents.isNotEmpty() || monthData.permissionMissing)

                val gridH = if (showFooterList) {
                    (dims.heightDp - 78f).coerceAtLeast(120f)
                } else {
                    (dims.heightDp - 20f).coerceAtLeast(120f)
                }

                val gridBitmap = LiquidGlassRenderer.renderMonthCalendarGrid(
                    context = context,
                    widthDp = (dims.widthDp - 24f).coerceAtLeast(180f),
                    heightDp = gridH,
                    data = monthData,
                    config = config,
                    showHolidays = custom.calendarShowHolidays,
                    contentScale = cScale
                )
                views.setImageViewBitmap(R.id.cal_month_grid_img, gridBitmap)

                views.setTextViewTextSize(R.id.cal_month_event_1, TypedValue.COMPLEX_UNIT_SP, (11.5f * cScale).coerceIn(9f, 16f))
                views.setTextViewTextSize(R.id.cal_month_event_2, TypedValue.COMPLEX_UNIT_SP, (10.5f * cScale).coerceIn(8.5f, 15f))

                if (showFooterList) {
                    views.setViewVisibility(R.id.cal_month_events_footer, View.VISIBLE)
                    if (monthData.permissionMissing) {
                        views.setTextViewText(R.id.cal_month_event_1, "Toca para permitir acceso a tus eventos")
                        views.setViewVisibility(R.id.cal_month_event_2, View.GONE)
                    } else {
                        val ev1 = monthData.upcomingEvents.getOrNull(0)
                        val ev2 = monthData.upcomingEvents.getOrNull(1)
                        if (ev1 != null) {
                            views.setViewVisibility(R.id.cal_month_event_1, View.VISIBLE)
                            views.setTextViewText(
                                R.id.cal_month_event_1,
                                if (custom.calendarShowEventTime) "${ev1.timeLabel} • ${ev1.title}" else ev1.title
                            )
                            views.setTextColor(R.id.cal_month_event_1, config.style.primaryTextColor)
                        } else {
                            views.setViewVisibility(R.id.cal_month_event_1, View.GONE)
                        }
                        if (ev2 != null) {
                            views.setViewVisibility(R.id.cal_month_event_2, View.VISIBLE)
                            views.setTextViewText(
                                R.id.cal_month_event_2,
                                if (custom.calendarShowEventTime) "${ev2.timeLabel} • ${ev2.title}" else ev2.title
                            )
                            views.setTextColor(R.id.cal_month_event_2, config.style.secondaryTextColor)
                        } else {
                            views.setViewVisibility(R.id.cal_month_event_2, View.GONE)
                        }
                    }
                } else {
                    views.setViewVisibility(R.id.cal_month_events_footer, View.GONE)
                }

                views.setViewVisibility(
                    R.id.btn_cal_refresh,
                    if (custom.calendarShowRefresh && isLargerThan2x2) View.VISIBLE else View.GONE
                )
                views.setOnClickPendingIntent(
                    R.id.btn_cal_refresh,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        CalendarWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_REFRESH_CALENDAR,
                        301
                    )
                )

                val clickIntent = if (monthData.permissionMissing) {
                    Intent(context, MainActivity::class.java)
                } else {
                    Intent(Intent.ACTION_VIEW).setData(
                        CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                    ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                }
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        302,
                        clickIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )

                appWidgetManager.updateAppWidget(appWidgetId, views)
                return
            }

            // Standard list / split-badge / focus modes
            val is2x2 = dims.grid == WidgetGridBucket.CELL_2X2
            val now = Date()
            val localeEs = Locale("es", "ES")
            val weekday = SimpleDateFormat("EEE", localeEs).format(now).replace(".", "")
            val dayNum = SimpleDateFormat("d", localeEs).format(now)
            val month = SimpleDateFormat("MMM", localeEs).format(now).replace(".", "")

            if (is2x2) {
                val views = RemoteViews(context.packageName, R.layout.widget_calendar_2x2)
                val bgBitmap = LiquidGlassRenderer.renderGlassPanel(
                    context,
                    dims.widthDp,
                    dims.heightDp,
                    config
                )
                views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

                views.setViewVisibility(
                    R.id.cal_badge_2x2,
                    if (custom.calendarShowDateBadge) View.VISIBLE else View.GONE
                )
                views.setTextViewText(R.id.cal_weekday_2x2, weekday)
                views.setTextViewText(R.id.cal_day_number_2x2, dayNum)
                views.setTextViewText(R.id.cal_month_2x2, month)
                views.setTextColor(R.id.cal_weekday_2x2, config.style.accentColor)
                views.setTextColor(R.id.cal_day_number_2x2, config.style.primaryTextColor)
                views.setTextColor(R.id.cal_month_2x2, config.style.secondaryTextColor)
                views.setViewVisibility(
                    R.id.btn_cal_refresh,
                    if (custom.calendarShowRefresh) View.VISIBLE else View.GONE
                )

                val snapshot = CalendarRepository.loadUpcomingEvents(context, limit = 1)
                when (snapshot) {
                    is CalendarSnapshot.PermissionMissing -> {
                        views.setViewVisibility(R.id.cal_row_1, View.GONE)
                        views.setViewVisibility(R.id.cal_empty_state, View.VISIBLE)
                        views.setTextViewText(R.id.cal_empty_state, "Permite Calendario")
                    }
                    is CalendarSnapshot.Loaded -> {
                        val ev = snapshot.events.firstOrNull()
                        if (ev == null) {
                            views.setViewVisibility(R.id.cal_row_1, View.GONE)
                            views.setViewVisibility(R.id.cal_empty_state, View.VISIBLE)
                            views.setTextViewText(R.id.cal_empty_state, "Sin eventos próximos")
                        } else {
                            views.setViewVisibility(R.id.cal_empty_state, View.GONE)
                            views.setViewVisibility(R.id.cal_row_1, View.VISIBLE)
                            views.setTextViewText(R.id.cal_event_1_title, ev.title)
                            views.setTextViewText(R.id.cal_event_1_time, ev.timeLabel)
                            views.setTextColor(R.id.cal_event_1_title, config.style.primaryTextColor)
                            views.setTextColor(R.id.cal_event_1_time, config.style.secondaryTextColor)
                            views.setViewVisibility(
                                R.id.cal_event_1_time,
                                if (custom.calendarShowEventTime) View.VISIBLE else View.GONE
                            )
                        }
                    }
                }

                views.setOnClickPendingIntent(
                    R.id.btn_cal_refresh,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        CalendarWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_REFRESH_CALENDAR,
                        301
                    )
                )
                val clickIntent = if (snapshot is CalendarSnapshot.PermissionMissing) {
                    Intent(context, MainActivity::class.java)
                } else {
                    Intent(Intent.ACTION_VIEW).setData(
                        CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                    ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                }
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context,
                        302,
                        clickIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
                appWidgetManager.updateAppWidget(appWidgetId, views)
                return
            }

            val tierCap = when (dims.grid) {
                WidgetGridBucket.CELL_2X2 -> 1
                WidgetGridBucket.CELL_3X2 -> 2
                WidgetGridBucket.CELL_4X2 -> 2
                WidgetGridBucket.CELL_LARGE -> 3
            }
            val isNextFocus = custom.calendarFormat == CalendarDisplayFormat.NEXT_FOCUS
            val maxEvents = if (isNextFocus) 1 else custom.calendarMaxEvents.coerceAtMost(tierCap)

            val views = RemoteViews(context.packageName, R.layout.widget_calendar)
            val bgBitmap = LiquidGlassRenderer.renderGlassPanel(
                context,
                dims.widthDp,
                dims.heightDp,
                config
            )
            views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

            val showBadge = custom.calendarShowDateBadge &&
                custom.calendarFormat != CalendarDisplayFormat.TIMELINE_ONLY
            val badgeOnRight = custom.calendarBadgePosition == HorizontalSlot.RIGHT

            views.setViewVisibility(R.id.cal_badge_left, if (showBadge && !badgeOnRight) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.cal_badge_right, if (showBadge && badgeOnRight) View.VISIBLE else View.GONE)

            listOf(
                Triple(R.id.cal_weekday_l, R.id.cal_day_number_l, R.id.cal_month_l),
                Triple(R.id.cal_weekday_r, R.id.cal_day_number_r, R.id.cal_month_r)
            ).forEach { (wId, dId, mId) ->
                views.setTextViewText(wId, weekday)
                views.setTextViewText(dId, dayNum)
                views.setTextViewText(mId, month)
                views.setTextViewTextSize(wId, TypedValue.COMPLEX_UNIT_SP, (12f * cScale).coerceIn(9f, 16f))
                views.setTextViewTextSize(dId, TypedValue.COMPLEX_UNIT_SP, (36f * cScale).coerceIn(26f, 48f))
                views.setTextViewTextSize(mId, TypedValue.COMPLEX_UNIT_SP, (11f * cScale).coerceIn(8.5f, 15f))
                views.setTextColor(wId, config.style.accentColor)
                views.setTextColor(dId, config.style.primaryTextColor)
                views.setTextColor(mId, config.style.secondaryTextColor)
            }

            views.setViewVisibility(
                R.id.btn_cal_refresh,
                if (custom.calendarShowRefresh) View.VISIBLE else View.GONE
            )
            views.setTextViewText(
                R.id.cal_header,
                if (isNextFocus) "Próximo evento" else "Agenda próxima"
            )

            val snapshot = CalendarRepository.loadUpcomingEvents(context, limit = maxEvents)
            val rows = listOf(
                Triple(R.id.cal_row_1, R.id.cal_event_1_title, R.id.cal_event_1_time),
                Triple(R.id.cal_row_2, R.id.cal_event_2_title, R.id.cal_event_2_time),
                Triple(R.id.cal_row_3, R.id.cal_event_3_title, R.id.cal_event_3_time)
            )

            when (snapshot) {
                is CalendarSnapshot.PermissionMissing -> {
                    rows.forEach { (rowId, _, _) -> views.setViewVisibility(rowId, View.GONE) }
                    views.setViewVisibility(R.id.cal_empty_state, View.VISIBLE)
                    views.setTextViewText(
                        R.id.cal_empty_state,
                        "Toca para conceder permiso de Calendario"
                    )
                }
                is CalendarSnapshot.Loaded -> {
                    if (snapshot.events.isEmpty()) {
                        rows.forEach { (rowId, _, _) -> views.setViewVisibility(rowId, View.GONE) }
                        views.setViewVisibility(R.id.cal_empty_state, View.VISIBLE)
                        views.setTextViewText(R.id.cal_empty_state, "Sin eventos próximos en 14 días")
                    } else {
                        views.setViewVisibility(R.id.cal_empty_state, View.GONE)
                        rows.forEachIndexed { idx, (rowId, titleId, timeId) ->
                            val event = if (idx < maxEvents) snapshot.events.getOrNull(idx) else null
                            if (event != null) {
                                views.setViewVisibility(rowId, View.VISIBLE)
                                views.setTextViewText(titleId, event.title)
                                views.setTextViewText(timeId, event.timeLabel)
                                views.setTextColor(titleId, config.style.primaryTextColor)
                                views.setTextColor(timeId, config.style.secondaryTextColor)
                                views.setViewVisibility(
                                    timeId,
                                    if (custom.calendarShowEventTime) View.VISIBLE else View.GONE
                                )
                                if (idx == 0 && isNextFocus) {
                                    views.setTextViewTextSize(titleId, TypedValue.COMPLEX_UNIT_SP, (17f * cScale).coerceIn(13f, 24f))
                                    views.setTextViewTextSize(timeId, TypedValue.COMPLEX_UNIT_SP, (12.5f * cScale).coerceIn(10f, 18f))
                                } else {
                                    views.setTextViewTextSize(titleId, TypedValue.COMPLEX_UNIT_SP, (14f * cScale).coerceIn(11f, 20f))
                                    views.setTextViewTextSize(timeId, TypedValue.COMPLEX_UNIT_SP, (11.5f * cScale).coerceIn(9f, 16f))
                                }
                            } else {
                                views.setViewVisibility(rowId, View.GONE)
                            }
                        }
                    }
                }
            }

            views.setOnClickPendingIntent(
                R.id.btn_cal_refresh,
                WidgetBroadcasts.broadcastAction(
                    context,
                    CalendarWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_REFRESH_CALENDAR,
                    301
                )
            )

            val clickIntent = if (snapshot is CalendarSnapshot.PermissionMissing) {
                Intent(context, MainActivity::class.java)
            } else {
                Intent(Intent.ACTION_VIEW).setData(
                    CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            }
            val pendingClick = PendingIntent.getActivity(
                context,
                302,
                clickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingClick)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
