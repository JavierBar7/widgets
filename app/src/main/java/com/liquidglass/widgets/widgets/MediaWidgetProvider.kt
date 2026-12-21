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
import com.liquidglass.widgets.media.MediaControllerHelper
import com.liquidglass.widgets.theme.LiquidGlassRenderer
import com.liquidglass.widgets.theme.MediaDisplayFormat
import com.liquidglass.widgets.theme.WidgetConfigStore
import com.liquidglass.widgets.theme.WidgetGridBucket
import com.liquidglass.widgets.theme.WidgetKind
import com.liquidglass.widgets.theme.WidgetSizeTier

class MediaWidgetProvider : AppWidgetProvider() {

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
            WidgetBroadcasts.ACTION_MEDIA_SEEK_BACK -> MediaControllerHelper.seekBy(context, -15_000L)
            WidgetBroadcasts.ACTION_MEDIA_SEEK_FWD -> MediaControllerHelper.seekBy(context, 15_000L)
            WidgetBroadcasts.ACTION_MEDIA_LIKE -> MediaControllerHelper.triggerLike(context)
            WidgetBroadcasts.ACTION_MEDIA_SHUFFLE -> MediaControllerHelper.triggerShuffle(context)
            WidgetBroadcasts.ACTION_MEDIA_REPEAT -> MediaControllerHelper.triggerRepeat(context)
        }

        if (intent.action in setOf(
                WidgetBroadcasts.ACTION_MEDIA_PLAY_PAUSE,
                WidgetBroadcasts.ACTION_MEDIA_NEXT,
                WidgetBroadcasts.ACTION_MEDIA_PREV,
                WidgetBroadcasts.ACTION_MEDIA_SEEK_BACK,
                WidgetBroadcasts.ACTION_MEDIA_SEEK_FWD,
                WidgetBroadcasts.ACTION_MEDIA_LIKE,
                WidgetBroadcasts.ACTION_MEDIA_SHUFFLE,
                WidgetBroadcasts.ACTION_MEDIA_REPEAT,
                WidgetBroadcasts.ACTION_REFRESH_ALL
            )
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MediaWidgetProvider::class.java)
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
            val (config, custom) = WidgetConfigStore.resolveGlassConfig(context, WidgetKind.MEDIA)
            val dims = LiquidGlassRenderer.resolveDimensions(options, 300f, 135f)
            val is2x2 = dims.grid == WidgetGridBucket.CELL_2X2
            val isExpanded = dims.grid == WidgetGridBucket.CELL_LARGE

            val isFullArtFrame = custom.mediaFormat == MediaDisplayFormat.FULL_ART_FRAME
            val isSideCover = !is2x2 && !isFullArtFrame && !isExpanded && (
                custom.mediaFormat == MediaDisplayFormat.LEFT_COVER ||
                    custom.mediaFormat == MediaDisplayFormat.RIGHT_COVER ||
                    custom.mediaFormat == MediaDisplayFormat.MINIMAL_BAR
                )

            val layoutRes = when {
                is2x2 -> R.layout.widget_media_2x2
                isFullArtFrame -> R.layout.widget_media_full_art
                isExpanded -> R.layout.widget_media_expanded
                isSideCover -> R.layout.widget_media_cover_side
                else -> R.layout.widget_media
            }
            val views = RemoteViews(context.packageName, layoutRes)

            val snapshot = MediaControllerHelper.getCurrentSnapshot(context)
            val cScale = (custom.contentScalePercent / 100f).coerceIn(0.75f, 1.50f)
            val bgBitmap = if (isFullArtFrame || is2x2) {
                LiquidGlassRenderer.renderAlbumArtGlassBackground(
                    context = context,
                    widthDp = dims.widthDp,
                    heightDp = dims.heightDp,
                    albumArt = if (custom.mediaShowAlbumArt) snapshot.albumArt else null,
                    isPlaying = snapshot.isPlaying,
                    isSpotify = snapshot.isSpotify,
                    config = config
                )
            } else {
                LiquidGlassRenderer.renderGlassPanel(
                    context,
                    dims.widthDp,
                    dims.heightDp,
                    config
                )
            }
            views.setImageViewBitmap(R.id.glass_bg, bgBitmap)

            views.setTextViewText(R.id.media_title, snapshot.title)
            views.setTextViewText(R.id.media_artist, snapshot.artist)
            views.setTextViewText(R.id.media_source_label, snapshot.sourceLabel)
            views.setTextViewTextSize(
                R.id.media_title,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                ((if (isFullArtFrame || isExpanded) 16.5f else 14f) * cScale).coerceIn(12f, 22f)
            )
            views.setTextViewTextSize(
                R.id.media_artist,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                ((if (isFullArtFrame || isExpanded) 13f else 11.5f) * cScale).coerceIn(9.5f, 17f)
            )
            views.setTextViewTextSize(
                R.id.media_source_label,
                android.util.TypedValue.COMPLEX_UNIT_SP,
                (11f * cScale).coerceIn(9f, 15f)
            )
            views.setTextColor(R.id.media_title, config.style.primaryTextColor)
            views.setTextColor(R.id.media_artist, config.style.secondaryTextColor)
            views.setTextColor(R.id.media_source_label, config.style.primaryTextColor)
            views.setProgressBar(R.id.media_progress, 100, snapshot.progressPercent, false)

            views.setViewVisibility(
                R.id.btn_spotify_home,
                if (custom.mediaShowSourceBadge) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.media_artist,
                if (custom.mediaShowArtist) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.media_progress,
                if (custom.mediaShowProgress) View.VISIBLE else View.GONE
            )
            if (!is2x2) {
                views.setViewVisibility(
                    R.id.media_shortcuts_row,
                    if (custom.mediaShowSpotifyShortcuts) View.VISIBLE else View.GONE
                )
            }

            if (is2x2) {
                views.setViewVisibility(
                    R.id.btn_spotify_like,
                    if (custom.mediaShowSpotifyShortcuts) View.VISIBLE else View.GONE
                )
            } else if (isFullArtFrame) {
                views.setTextViewTextSize(
                    R.id.media_elapsed_full,
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    (11f * cScale).coerceIn(9f, 15f)
                )
                views.setTextViewText(
                    R.id.media_elapsed_full,
                    "${snapshot.elapsedLabel} / ${snapshot.durationLabel}"
                )
                val showSeek = custom.mediaShowSeekButtons && dims.grid != WidgetGridBucket.CELL_2X2
                views.setViewVisibility(R.id.btn_media_seek_back, if (showSeek) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.btn_media_seek_fwd, if (showSeek) View.VISIBLE else View.GONE)

                val shortcutVis = if (custom.mediaShowSpotifyShortcuts) View.VISIBLE else View.GONE
                views.setViewVisibility(R.id.btn_spotify_like, shortcutVis)
                views.setViewVisibility(R.id.btn_spotify_search, shortcutVis)

                views.setOnClickPendingIntent(
                    R.id.btn_media_seek_back,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_SEEK_BACK,
                        410
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_media_seek_fwd,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_SEEK_FWD,
                        411
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_spotify_shuffle,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_SHUFFLE,
                        412
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_spotify_repeat,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_REPEAT,
                        413
                    )
                )
            } else {
                val showArt = custom.mediaShowAlbumArt && custom.mediaFormat != MediaDisplayFormat.MINIMAL_BAR
                val orbSize = if (isExpanded) 86f else 70f
                val centeredOrb = LiquidGlassRenderer.renderCenteredSongOrb(
                    context = context,
                    source = snapshot.albumArt,
                    isPlaying = snapshot.isPlaying,
                    isSpotify = snapshot.isSpotify,
                    config = config,
                    sizeDp = orbSize
                )

                if (isSideCover) {
                    val showLeft = showArt && custom.mediaFormat == MediaDisplayFormat.LEFT_COVER
                    val showRight = showArt && custom.mediaFormat == MediaDisplayFormat.RIGHT_COVER
                    views.setViewVisibility(R.id.media_art_left_box, if (showLeft) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.media_art_right_box, if (showRight) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.media_album_art_left, centeredOrb)
                    views.setImageViewBitmap(R.id.media_album_art_right, centeredOrb)
                    val placeholderVis = if (snapshot.albumArt == null) View.VISIBLE else View.GONE
                    views.setViewVisibility(R.id.media_placeholder_left, placeholderVis)
                    views.setViewVisibility(R.id.media_placeholder_right, placeholderVis)
                } else {
                    views.setViewVisibility(
                        R.id.media_art_container,
                        if (showArt) View.VISIBLE else View.GONE
                    )
                    views.setImageViewBitmap(R.id.media_album_art, centeredOrb)
                    views.setViewVisibility(
                        R.id.media_art_placeholder_icon,
                        if (snapshot.albumArt == null) View.VISIBLE else View.GONE
                    )
                }
            }

            views.setImageViewResource(
                R.id.btn_media_play_pause,
                if (snapshot.isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play
            )
            views.setImageViewResource(
                R.id.btn_spotify_like,
                if (snapshot.isLiked) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline
            )

            views.setOnClickPendingIntent(
                R.id.btn_media_prev,
                WidgetBroadcasts.broadcastAction(
                    context,
                    MediaWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_MEDIA_PREV,
                    401
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_media_play_pause,
                WidgetBroadcasts.broadcastAction(
                    context,
                    MediaWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_MEDIA_PLAY_PAUSE,
                    402
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_media_next,
                WidgetBroadcasts.broadcastAction(
                    context,
                    MediaWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_MEDIA_NEXT,
                    403
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_spotify_like,
                WidgetBroadcasts.broadcastAction(
                    context,
                    MediaWidgetProvider::class.java,
                    WidgetBroadcasts.ACTION_MEDIA_LIKE,
                    405
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_spotify_search,
                MediaControllerHelper.buildSpotifyPendingIntent(
                    context,
                    "spotify:search",
                    "https://open.spotify.com/search",
                    406
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_spotify_library,
                MediaControllerHelper.buildSpotifyPendingIntent(
                    context,
                    "spotify:collection",
                    "https://open.spotify.com/collection",
                    407
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_spotify_home,
                MediaControllerHelper.buildSpotifyPendingIntent(
                    context,
                    "spotify:home",
                    "https://open.spotify.com",
                    408
                )
            )

            if (isExpanded && !isFullArtFrame) {
                views.setViewVisibility(
                    R.id.media_progress_row,
                    if (custom.mediaShowProgress) View.VISIBLE else View.GONE
                )
                views.setViewVisibility(
                    R.id.btn_media_seek_back,
                    if (custom.mediaShowSeekButtons) View.VISIBLE else View.GONE
                )
                views.setViewVisibility(
                    R.id.btn_media_seek_fwd,
                    if (custom.mediaShowSeekButtons) View.VISIBLE else View.GONE
                )
                views.setTextViewText(R.id.media_elapsed, snapshot.elapsedLabel)
                views.setTextViewText(R.id.media_duration, snapshot.durationLabel)

                val btStatus = BluetoothBatteryMonitor.getHeadphonesStatus(context)
                val audioLabel = when {
                    btStatus.isConnected && btStatus.batteryPercent != null ->
                        "${btStatus.deviceName.take(12)} ${btStatus.batteryPercent}%"
                    btStatus.isConnected -> btStatus.deviceName.take(14)
                    else -> "Salida Audio"
                }
                views.setTextViewText(R.id.media_audio_label, audioLabel)

                val btIntent = PendingIntent.getActivity(
                    context,
                    409,
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.media_audio_pill, btIntent)

                views.setOnClickPendingIntent(
                    R.id.btn_media_seek_back,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_SEEK_BACK,
                        410
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_media_seek_fwd,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_SEEK_FWD,
                        411
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_spotify_shuffle,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_SHUFFLE,
                        412
                    )
                )
                views.setOnClickPendingIntent(
                    R.id.btn_spotify_repeat,
                    WidgetBroadcasts.broadcastAction(
                        context,
                        MediaWidgetProvider::class.java,
                        WidgetBroadcasts.ACTION_MEDIA_REPEAT,
                        413
                    )
                )
            }

            val launchIntent = if (!snapshot.hasNotificationAccess) {
                Intent(context, MainActivity::class.java)
            } else {
                snapshot.packageName?.let { context.packageManager.getLaunchIntentForPackage(it) }
                    ?: context.packageManager.getLaunchIntentForPackage(MediaControllerHelper.SPOTIFY_PACKAGE)
                    ?: Intent(context, MainActivity::class.java)
            }
            val openPending = PendingIntent.getActivity(
                context,
                404,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)
            if (!isSideCover && !isFullArtFrame) {
                views.setOnClickPendingIntent(R.id.media_art_container, openPending)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
