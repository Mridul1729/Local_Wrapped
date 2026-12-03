package com.localwrapped.app.service

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import com.localwrapped.app.data.AppDatabase
import com.localwrapped.app.data.PlayEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Watches every media session on the phone (LastWave, YouTube Music, Spotify...)
 * and logs a play once a track has been listened to for 30+ seconds.
 * Needs "Notification access" to be granted by the user.
 */
class MediaListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trackers = mutableMapOf<MediaSession.Token, SessionTracker>()
    private var sessionManager: MediaSessionManager? = null
    private val componentName by lazy { ComponentName(this, MediaListenerService::class.java) }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            refresh(controllers ?: emptyList())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(MediaSessionManager::class.java) ?: return
        sessionManager = manager
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, componentName)
            refresh(manager.getActiveSessions(componentName))
        } catch (_: SecurityException) {
            // Notification access not granted yet.
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        cleanup()
    }

    override fun onDestroy() {
        cleanup()
        scope.cancel()
        super.onDestroy()
    }

    private fun cleanup() {
        sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        trackers.values.forEach { it.stop() }
        trackers.clear()
    }

    private fun refresh(controllers: List<MediaController>) {
        val activeTokens = controllers.map { it.sessionToken }.toSet()

        // Drop sessions that went away.
        val gone = trackers.keys.filter { it !in activeTokens }
        gone.forEach { trackers.remove(it)?.stop() }

        // Start tracking new ones (ignoring ourselves).
        controllers.forEach { controller ->
            if (controller.packageName == packageName) return@forEach
            if (controller.sessionToken !in trackers) {
                trackers[controller.sessionToken] = SessionTracker(controller) { event ->
                    scope.launch { AppDatabase.get(applicationContext).playDao().insert(event) }
                }
            }
        }
    }
}

/** Tracks listening time for one media session and emits a PlayEvent per finished track. */
private class SessionTracker(
    private val controller: MediaController,
    private val onFinished: (PlayEvent) -> Unit,
) : MediaController.Callback() {

    private var key: String? = null
    private var title = ""
    private var artist = ""
    private var album = ""
    private var durationMs = 0L
    private var startedAt = 0L

    private var playing = false
    private var playingSince = 0L
    private var listenedMs = 0L

    init {
        controller.registerCallback(this)
        onPlaybackStateChanged(controller.playbackState)
        onMetadataChanged(controller.metadata)
    }

    override fun onMetadataChanged(metadata: MediaMetadata?) {
        val newTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        if (metadata == null || newTitle.isNullOrBlank()) return
        val newArtist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: "Unknown artist"
        val newKey = "$newTitle|$newArtist"

        // Players fire this repeatedly for the same song (e.g. when art loads).
        if (newKey == key) {
            durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)
            return
        }

        finish()
        key = newKey
        title = newTitle
        artist = newArtist
        album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)
        startedAt = System.currentTimeMillis()
        listenedMs = 0L
        playingSince = if (playing) System.currentTimeMillis() else 0L
    }

    override fun onPlaybackStateChanged(state: PlaybackState?) {
        val nowPlaying = state?.state == PlaybackState.STATE_PLAYING
        val now = System.currentTimeMillis()
        if (nowPlaying && !playing) {
            playingSince = now
        } else if (!nowPlaying && playing) {
            listenedMs += now - playingSince
            playingSince = 0L
        }
        playing = nowPlaying
    }

    override fun onSessionDestroyed() {
        finish()
    }

    fun stop() {
        finish()
        try {
            controller.unregisterCallback(this)
        } catch (_: Exception) {
        }
    }

    private fun finish() {
        if (key == null) return
        if (playing && playingSince > 0L) {
            listenedMs += System.currentTimeMillis() - playingSince
        }
        if (listenedMs >= MIN_LISTEN_MS) {
            onFinished(
                PlayEvent(
                    title = title,
                    artist = artist,
                    album = album,
                    sourcePackage = controller.packageName,
                    startedAt = startedAt,
                    listenedMs = listenedMs,
                    durationMs = durationMs,
                )
            )
        }
        key = null
        listenedMs = 0L
        playingSince = 0L
    }

    private companion object {
        const val MIN_LISTEN_MS = 30_000L
    }
}
