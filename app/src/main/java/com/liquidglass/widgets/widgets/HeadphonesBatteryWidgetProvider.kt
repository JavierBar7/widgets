package com.liquidglass.widgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import com.liquidglass.widgets.MainActivity
import com.liquidglass.widgets.R
import com.liquidglass.widgets.bluetooth.BluetoothBatteryMonitor
import com.liquidglass.widgets.theme.HeadphonesDisplayFormat
import com.liquidglass.widgets.theme.HorizontalSlot
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetGridBucket
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.theme.WidgetSizeTier

class HeadphonesBatteryWidgetProvider : AppWidgetProvider() {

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
        if (intent.action == WidgetBroadcasts.ACTION_REFRESH_HEADPHONES ||
            intent.action == WidgetBroadcasts.ACTION_REFRESH_ALL
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, HeadphonesBatteryWidgetProvider::class.java)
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
            val (config, custom) = WidgetConfigStore.resolveGlassConfig(context, WidgetKind.HEADPHONES)
            val dims = LiquidGlassRenderer.resolveDimensions(options, 240f, 120f)
            val is2x2 = dims.grid == WidgetGridBucket.CELL_2X2
            val cScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)
            val ringSizeDp = (when (dims.grid) {
                WidgetGridBucket.CELL_2X2 -> 74f
                WidgetGridBucket.CELL_3X2 -> 86f
                WidgetGridBucket.CELL_4X2 -> 92f
                WidgetGridBucket.CELL_LARGE -> 106f
            } * cScale).coerceIn(60f, 130f)

            val pctSp = (14f * cScale).coerceIn(11f, 20f)
            val nameSp = (15f * cScale).coerceIn(12f, 21f)
            val statusSp = (11.5f * cScale).coerceIn(9.5f, 15f)

            val status = BluetoothBatteryMonitor.getHeadphonesStatus(context)
            val layoutRes = if (is2x2) R.layout.widget_headphones_2x2 else R.layout.widget_headphones
            val views = RemoteViews(context.packageName, layoutRes)

            val bgBitmap = LiquidGlassRenderer.renderGlassPanel(
                context,
                dims.widthDp,
                dims.heightDp,
                config
            )
            views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

            val innerText = when {
                !custom.headphonesShowPercent -> ""
                status.batteryPercent != null -> "${status.batteryPercent}%"
                status.isConnected -> "ON"
                else -> "--%"
            }

            if (is2x2) {
                val ringBitmap = LiquidGlassRenderer.renderBatteryRing(
                    context = context,
                    sizeDp = ringSizeDp,
                    batteryPercent = status.batteryPercent,
                    isConnected = status.isConnected,
                    config = config
                )
                views.setImageViewBitmap(R.id.headphones_ring_center, ringBitmap)
                views.setTextViewText(R.id.headphones_percent_center, innerText)
                views.setTextViewTextSize(R.id.headphones_percent_center, android.util.TypedValue.COMPLEX_UNIT_SP, pctSp)
                views.setViewVisibility(
                    R.id.headphones_percent_center,
                    if (custom.headphonesShowPercent) View.VISIBLE else View.GONE
                )
                views.setTextViewText(R.id.headphones_name_center, status.deviceName)
                views.setTextViewTextSize(R.id.headphones_name_center, android.util.TypedValue.COMPLEX_UNIT_SP, nameSp)
                views.setViewVisibility(
                    R.id.headphones_name_center,
                    if (custom.headphonesShowName) View.VISIBLE else View.GONE
                )
                val badgeLabel = when {
                    status.isDemo -> "DEMO"
                    status.isConnected -> "ACTIVO"
                    else -> "AUDÍFONOS"
                }
                views.setTextViewText(R.id.headphones_badge, badgeLabel)
                views.setViewVisibility(
                    R.id.headphones_badge,
                    if (custom.headphonesShowBadge) View.VISIBLE else View.INVISIBLE
                )
                views.setViewVisibility(
                    R.id.btn_headphones_refresh,
                    if (custom.headphonesShowRefresh) View.VISIBLE else View.GONE
                )
                views.setTextColor(R.id.headphones_percent_center, config.style.primaryTextColor)
                views.setTextColor(R.id.headphones_name_center, config.style.primaryTextColor)
                views.setTextColor(R.id.headphones_badge, config.style.accentColor)
            } else {
                views.setTextViewTextSize(R.id.headphones_percent_left, android.util.TypedValue.COMPLEX_UNIT_SP, pctSp)
                views.setTextViewTextSize(R.id.headphones_percent_right, android.util.TypedValue.COMPLEX_UNIT_SP, pctSp)
                views.setTextViewTextSize(R.id.headphones_percent_center, android.util.TypedValue.COMPLEX_UNIT_SP, pctSp)
                views.setTextViewTextSize(R.id.headphones_name, android.util.TypedValue.COMPLEX_UNIT_SP, nameSp)
                views.setTextViewTextSize(R.id.headphones_name_center, android.util.TypedValue.COMPLEX_UNIT_SP, nameSp)
                views.setTextViewTextSize(R.id.headphones_status, android.util.TypedValue.COMPLEX_UNIT_SP, statusSp)
                views.setTextViewTextSize(R.id.headphones_status_center, android.util.TypedValue.COMPLEX_UNIT_SP, statusSp)

                val isCenteredMode = custom.headphonesFormat == HeadphonesDisplayFormat.RING_CENTERED ||
                    (custom.headphonesFormat == HeadphonesDisplayFormat.RING_SPLIT &&
                        custom.headphonesRingPosition == HorizontalSlot.CENTER)

                if (isCenteredMode) {
                views.setViewVisibility(R.id.hp_mode_split, View.GONE)
                views.setViewVisibility(R.id.hp_mode_center, View.VISIBLE)

                val ringBitmap = LiquidGlassRenderer.renderBatteryRing(
                    context = context,
                    sizeDp = ringSizeDp,
                    batteryPercent = status.batteryPercent,
                    isConnected = status.isConnected,
                    config = config
                )
                views.setImageViewBitmap(R.id.headphones_ring_center, ringBitmap)
                views.setTextViewText(R.id.headphones_percent_center, innerText)
                views.setViewVisibility(
                    R.id.headphones_percent_center,
                    if (custom.headphonesShowPercent) View.VISIBLE else View.GONE
                )
                views.setTextViewText(R.id.headphones_name_center, status.deviceName)
                views.setViewVisibility(
                    R.id.headphones_name_center,
                    if (custom.headphonesShowName) View.VISIBLE else View.GONE
                )
                views.setTextViewText(R.id.headphones_status_center, status.connectionTypeLabel)
                views.setViewVisibility(
                    R.id.headphones_status_center,
                    if (custom.headphonesShowStatus) View.VISIBLE else View.GONE
                )
                views.setTextColor(R.id.headphones_percent_center, config.style.primaryTextColor)
                views.setTextColor(R.id.headphones_name_center, config.style.primaryTextColor)
                views.setTextColor(R.id.headphones_status_center, config.style.secondaryTextColor)
            } else {
                views.setViewVisibility(R.id.hp_mode_split, View.VISIBLE)
                views.setViewVisibility(R.id.hp_mode_center, View.GONE)

                val isBarMode = custom.headphonesFormat == HeadphonesDisplayFormat.LIQUID_BAR
                val ringOnRight = custom.headphonesRingPosition == HorizontalSlot.RIGHT

                views.setViewVisibility(R.id.hp_ring_left_box, if (!isBarMode && !ringOnRight) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.hp_ring_right_box, if (!isBarMode && ringOnRight) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.hp_bar_image, if (isBarMode) View.VISIBLE else View.GONE)

                if (isBarMode) {
                    val barBmp = LiquidGlassRenderer.renderBatteryBar(
                        context = context,
                        widthDp = (dims.widthDp - 40f).coerceAtLeast(140f),
                        heightDp = 18f,
                        batteryPercent = status.batteryPercent,
                        isConnected = status.isConnected,
                        config = config
                    )
                    views.setImageViewBitmap(R.id.hp_bar_image, barBmp)
                } else {
                    val ringBitmap = LiquidGlassRenderer.renderBatteryRing(
                        context = context,
                        sizeDp = ringSizeDp,
                        batteryPercent = status.batteryPercent,
                        isConnected = status.isConnected,
                        config = config
                    )
                    views.setImageViewBitmap(R.id.headphones_ring_left, ringBitmap)
                    views.setImageViewBitmap(R.id.headphones_ring_right, ringBitmap)
                }

                views.setTextViewText(R.id.headphones_percent_left, innerText)
                views.setTextViewText(R.id.headphones_percent_right, innerText)
                views.setViewVisibility(
                    R.id.headphones_percent_left,
                    if (custom.headphonesShowPercent) View.VISIBLE else View.GONE
                )
                views.setViewVisibility(
                    R.id.headphones_percent_right,
                    if (custom.headphonesShowPercent) View.VISIBLE else View.GONE
                )

                val badgeLabel = when {
                    isBarMode && custom.headphonesShowPercent && status.batteryPercent != null ->
                        "${status.batteryPercent}% • ${if (status.isConnected) "ACTIVO" else "AUDÍFONOS"}"
                    status.isDemo -> "DEMO"
                    status.isConnected -> "ACTIVO"
                    else -> "AUDÍFONOS"
                }
                views.setTextViewText(R.id.headphones_badge, badgeLabel)
                views.setViewVisibility(
                    R.id.headphones_badge,
                    if (custom.headphonesShowBadge) View.VISIBLE else View.INVISIBLE
                )
                views.setViewVisibility(
                    R.id.btn_headphones_refresh,
                    if (custom.headphonesShowRefresh) View.VISIBLE else View.GONE
                )

                views.setTextViewText(R.id.headphones_name, status.deviceName)
                views.setViewVisibility(
                    R.id.headphones_name,
                    if (custom.headphonesShowName) View.VISIBLE else View.GONE
                )
                views.setTextViewText(R.id.headphones_status, status.connectionTypeLabel)
                views.setViewVisibility(
                    R.id.headphones_status,
                    if (custom.headphonesShowStatus && !(dims.tier == WidgetSizeTier.COMPACT && dims.widthDp < 175f)) {
                        View.VISIBLE
                    } else {
                        View.GONE
                    }
                )

                views.setTextColor(R.id.headphones_percent_left, config.style.primaryTextColor)
                views.setTextColor(R.id.headphones_percent_right, config.style.primaryTextColor)
                views.setTextColor(R.id.headphones_name, config.style.primaryTextColor)
                views.setTextColor(R.id.headphones_status, config.style.secondaryTextColor)
                views.setTextColor(R.id.headphones_badge, config.style.accentColor)
            }
            }

            views.setOnClickPendingIntent(
                R.id.btn_headphones_refresh,
                WidgetBroadcasts.broadcastAction(
                    context,
                    HeadphonesBatteryWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_REFRESH_HEADPHONES,
                    501
                )
            )

            val clickIntent = if (status.permissionMissing) {
                Intent(context, MainActivity::class.java)
            } else {
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            }
            val pendingClick = PendingIntent.getActivity(
                context,
                502,
                clickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingClick)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
