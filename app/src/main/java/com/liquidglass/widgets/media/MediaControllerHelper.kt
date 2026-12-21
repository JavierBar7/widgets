package com.liquidglass.widgets.media

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import java.util.Locale

data class MediaSnapshot(
    val hasNotificationAccess: Boolean,
    val hasActiveSession: Boolean,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val albumArt: Bitmap?,
    val packageName: String?,
    val sourceLabel: String,
    val isSpotify: Boolean,
    val isLiked: Boolean,
    val progressPercent: Int,
    val elapsedLabel: String,
    val durationLabel: String
)

object MediaControllerHelper {

    const val SPOTIFY_PACKAGE = "com.spotify.music"

    fun hasNotificationAccess(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)

    private fun getPrimaryController(context: Context): MediaController? {
        if (!hasNotificationAccess(context)) return null
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val component = ComponentName(context, MediaNotificationListener::class.java)
        return try {
            val controllers = manager.getActiveSessions(component)
            controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
                ?: controllers.firstOrNull { it.packageName == SPOTIFY_PACKAGE }
                ?: controllers.firstOrNull()
        } catch (_: SecurityException) {
            null
        }
    }

    fun getCurrentSnapshot(context: Context): MediaSnapshot {
        val hasAccess = hasNotificationAccess(context)
        if (!hasAccess) {
            return MediaSnapshot(
                hasNotificationAccess = false,
                hasActiveSession = false,
                title = "Permiso requerido",
                artist = "Activa acceso multimedia para Spotify",
                isPlaying = false,
                albumArt = null,
                packageName = null,
                sourceLabel = "Spotify • Sin permiso",
                isSpotify = false,
                isLiked = false,
                progressPercent = 0,
                elapsedLabel = "0:00",
                durationLabel = "0:00"
            )
        }

        val controller = getPrimaryController(context)
            ?: return MediaSnapshot(
                hasNotificationAccess = true,
                hasActiveSession = false,
                title = "Spotify en espera",
                artist = "Toca para abrir o reproducir música",
                isPlaying = false,
                albumArt = null,
                packageName = null,
                sourceLabel = "Spotify",
                isSpotify = true,
                isLiked = false,
                progressPercent = 0,
                elapsedLabel = "0:00",
                durationLabel = "0:00"
            )

        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Audio activo"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: "Reproductor multimedia"
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val playback = controller.playbackState
        val playing = playback?.state == PlaybackState.STATE_PLAYING
        val pkg = controller.packageName
        val isSpotify = pkg?.contains("spotify", ignoreCase = true) == true
        val sourceLabel = when {
            isSpotify -> "Spotify"
            pkg?.contains("youtube", ignoreCase = true) == true -> "YT Music"
            !pkg.isNullOrBlank() -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            else -> "Reproductor"
        }

        val durationMs = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val rawPos = (playback?.position ?: 0L).coerceAtLeast(0L)
        val estimatedPos = if (playing && playback != null && playback.lastPositionUpdateTime > 0L) {
            val delta = SystemClock.elapsedRealtime() - playback.lastPositionUpdateTime
            (rawPos + (delta * playback.playbackSpeed).toLong()).coerceAtLeast(0L)
        } else {
            rawPos
        }
        val clampedPos = if (durationMs > 0L) estimatedPos.coerceAtMost(durationMs) else estimatedPos
        val progress = if (durationMs > 0L) ((clampedPos * 100L) / durationMs).toInt().coerceIn(0, 100) else 0

        val isLiked = playback?.customActions?.any { action ->
            val name = action.action.uppercase(Locale.US)
            val label = action.name?.toString()?.uppercase(Locale.US) ?: ""
            (name.contains("HEART") || name.contains("LIKE") || name.contains("FAV")) &&
                (name.contains("REMOVE") || name.contains("UNLIKE") || label.contains("REMOVE") || label.contains("ELIMINAR"))
        } ?: false

        return MediaSnapshot(
            hasNotificationAccess = true,
            hasActiveSession = true,
            title = title,
            artist = artist,
            isPlaying = playing,
            albumArt = art,
            packageName = pkg,
            sourceLabel = sourceLabel,
            isSpotify = isSpotify,
            isLiked = isLiked,
            progressPercent = progress,
            elapsedLabel = formatDuration(clampedPos),
            durationLabel = if (durationMs > 0L) formatDuration(durationMs) else "--:--"
        )
    }

    fun togglePlayPause(context: Context) {
        val controller = getPrimaryController(context)
        if (controller != null) {
            val state = controller.playbackState?.state
            if (state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } else {
            dispatchGlobalMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
    }

    fun skipNext(context: Context) {
        val controller = getPrimaryController(context)
        if (controller != null) {
            controller.transportControls.skipToNext()
        } else {
            dispatchGlobalMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    fun skipPrevious(context: Context) {
        val controller = getPrimaryController(context)
        if (controller != null) {
            controller.transportControls.skipToPrevious()
        } else {
            dispatchGlobalMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    fun seekBy(context: Context, deltaMs: Long) {
        val controller = getPrimaryController(context) ?: return
        val playback = controller.playbackState ?: return
        val currentPos = playback.position.coerceAtLeast(0L)
        val duration = controller.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: Long.MAX_VALUE
        val target = (currentPos + deltaMs).coerceIn(0L, duration)
        controller.transportControls.seekTo(target)
    }

    fun triggerLike(context: Context) {
        val executed = sendMatchingCustomAction(
            context,
            listOf("HEART", "LIKE", "FAV", "SAVE", "THUMBS_UP", "ADD_TO_COLLECTION")
        )
        if (!executed) {
            openSpotifyUri(context, "spotify:collection:tracks", "https://open.spotify.com/collection/tracks")
        }
    }

    fun triggerShuffle(context: Context) {
        val executed = sendMatchingCustomAction(context, listOf("SHUFFLE"))
        if (!executed) {
            openSpotifyUri(context, "spotify:home", "https://open.spotify.com")
        }
    }

    fun triggerRepeat(context: Context) {
        val executed = sendMatchingCustomAction(context, listOf("REPEAT"))
        if (!executed) {
            openSpotifyUri(context, "spotify:home", "https://open.spotify.com")
        }
    }

    private fun sendMatchingCustomAction(context: Context, keywords: List<String>): Boolean {
        val controller = getPrimaryController(context) ?: return false
        val actions = controller.playbackState?.customActions ?: return false
        val match = actions.firstOrNull { custom ->
            val id = custom.action.uppercase(Locale.US)
            val label = custom.name?.toString()?.uppercase(Locale.US) ?: ""
            keywords.any { kw -> id.contains(kw) || label.contains(kw) }
        } ?: return false
        controller.transportControls.sendCustomAction(match, match.extras)
        return true
    }

    fun buildSpotifyPendingIntent(
        context: Context,
        spotifyUri: String,
        webFallback: String,
        requestCode: Int
    ): PendingIntent {
        val intent = createSpotifyIntent(context, spotifyUri, webFallback)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun openSpotifyUri(context: Context, spotifyUri: String, webFallback: String) {
        val intent = createSpotifyIntent(context, spotifyUri, webFallback)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun createSpotifyIntent(
        context: Context,
        spotifyUri: String,
        webFallback: String
    ): Intent {
        val pm = context.packageManager
        val direct = Intent(Intent.ACTION_VIEW, Uri.parse(spotifyUri)).apply {
            setPackage(SPOTIFY_PACKAGE)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (direct.resolveActivity(pm) != null) return direct

        val launchSpotify = pm.getLaunchIntentForPackage(SPOTIFY_PACKAGE)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (launchSpotify != null) return launchSpotify

        return Intent(Intent.ACTION_VIEW, Uri.parse(webFallback)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }

    private fun dispatchGlobalMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    private fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}
