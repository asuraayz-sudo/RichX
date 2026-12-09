package com.richx.app.media

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class MediaNotificationService : NotificationListenerService() {

    private val handler = Handler(Looper.getMainLooper())
    private val controllers = mutableMapOf<MediaSession.Token, MediaController>()
    private val registered = mutableMapOf<MediaSession.Token, MediaController.Callback>()
    private val refresh = Runnable { refreshSessions() }

    private val manager: MediaSessionManager?
        get() = getSystemService(MediaSessionManager::class.java)

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshSessions()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        unregisterAll()
        MediaWatcher.clear()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        schedule()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        schedule()
    }

    override fun onDestroy() {
        handler.removeCallbacks(refresh)
        unregisterAll()
        super.onDestroy()
    }

    private fun schedule() {
        handler.removeCallbacks(refresh)
        handler.postDelayed(refresh, 300)
    }

    private fun refreshSessions() {
        val service = manager ?: return
        val component = ComponentName(this, MediaNotificationService::class.java)
        val sessions = runCatching { service.getActiveSessions(component) }.getOrNull().orEmpty()
        val tokens = sessions.map { it.sessionToken }.toSet()
        registered.keys.toList().filterNot { it in tokens }.forEach { unregister(it) }

        for (controller in sessions) {
            controllers[controller.sessionToken] = controller
            if (controller.sessionToken !in registered) {
                val callback = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
                    override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
                    override fun onSessionDestroyed() = refreshSessions()
                }
                registered[controller.sessionToken] = callback
                runCatching { controller.registerCallback(callback, handler) }
            }
        }
        publish()
    }

    private fun publish() {
        val playing = controllers.values.filter {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        val controller = playing.firstOrNull() ?: return
        val metadata = controller.metadata ?: return
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return
        val packageName = controller.packageName ?: return
        val label = runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
        MediaWatcher.update(
            NowPlaying(
                packageName = packageName,
                appLabel = label,
                title = title,
                artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
                album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
                playing = true
            )
        )
    }

    private fun unregister(token: MediaSession.Token) {
        registered.remove(token)?.let { callback ->
            runCatching { controllers[token]?.unregisterCallback(callback) }
        }
        controllers.remove(token)
    }

    private fun unregisterAll() {
        registered.keys.toList().forEach { unregister(it) }
    }
}
