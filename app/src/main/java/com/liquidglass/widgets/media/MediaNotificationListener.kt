package com.liquidglass.widgets.media

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.liquidglass.widgets.widgets.MediaWidgetProvider

class MediaNotificationListener : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            notifyMediaWidget(this@MediaNotificationListener)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            notifyMediaWidget(this@MediaNotificationListener)
        }
    }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachTopController(controllers)
            notifyMediaWidget(this@MediaNotificationListener)
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        sessionManager = manager
        val component = ComponentName(this, MediaNotificationListener::class.java)
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            attachTopController(manager.getActiveSessions(component))
            notifyMediaWidget(this)
        } catch (_: SecurityException) {
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshSessions()
    }

    override fun onDestroy() {
        activeController?.unregisterCallback(controllerCallback)
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    private fun refreshSessions() {
        val manager = sessionManager ?: return
        val component = ComponentName(this, MediaNotificationListener::class.java)
        try {
            attachTopController(manager.getActiveSessions(component))
            notifyMediaWidget(this)
        } catch (_: SecurityException) {
        }
    }

    private fun attachTopController(controllers: List<MediaController>?) {
        activeController?.unregisterCallback(controllerCallback)
        activeController = controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers?.firstOrNull()
        activeController?.registerCallback(controllerCallback)
    }

    companion object {
        fun notifyMediaWidget(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            listOf(
                MediaWidgetProvider::class.java,
                com.liquidglass.widgets.widgets.DashboardWidgetProvider::class.java
            ).forEach { clazz ->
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
    }
}
