package com.localwrapped.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import com.localwrapped.app.data.ArtStore
import com.localwrapped.app.data.AppDatabase
import com.localwrapped.app.data.PlayDao
import com.localwrapped.app.data.PlayEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Watches every media session on the phone (LastWave, YouTube Music, Spotify...)
 * and logs a play as soon as a track has been listened to for 30 seconds.
 * Needs "Notification access" to be granted by the user.
 */
class MediaListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val trackers = mutableMapOf<MediaSession.Token, SessionTracker>()
    private var sessionManager: MediaSessionManager? = null
    private val componentName by lazy { ComponentName(this, MediaListenerService::class.java) }
    private val dao: PlayDao by lazy { AppDatabase.get(applicationContext).playDao() }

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

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val n = sbn?.notification ?: return
        if (sbn.packageName == packageName) return
        val extras = n.extras ?: return
        val isMedia = n.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        if (!isMedia) return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        if (title.isEmpty()) return
        val bmp = notificationArt(n) ?: return
        ArtStore.notePending(title, bmp)
        val now = NowPlaying.state.value ?: return
        if (now.title.trim().equals(title, ignoreCase = true) &&
            !ArtStore.hasTrack(applicationContext, now.title, now.artist)
        ) {
            ArtStore.takePending(title)?.let { b ->
                scope.launch { ArtStore.saveTrackArt(applicationContext, now.title, now.artist, b) }
            }
        }
    }

    private fun notificationArt(n: Notification): Bitmap? = try {
        n.getLargeIcon()?.loadDrawable(this)?.toBitmap(360, 360)
    } catch (_: Throwable) {
        null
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

        val gone = trackers.keys.filter { it !in activeTokens }
        gone.forEach { trackers.remove(it)?.stop() }

        controllers.forEach { controller ->
            if (controller.packageName == packageName) return@forEach
            if (controller.sessionToken !in trackers) {
                trackers[controller.sessionToken] = SessionTracker(controller, scope, dao, applicationContext)
            }
        }
    }
}

/**
 * Tracks listening time for one media session.
 * A play is saved the moment 30s of real listening is reached; when the track
 * ends or changes, the saved row is updated with the final listened time.
 */
private class SessionTracker(
    private val controller: MediaController,
    private val scope: CoroutineScope,
    private val dao: PlayDao,
    private val context: Context,
) : MediaController.Callback() {

    private val handler = Handler(Looper.getMainLooper())
    private val checkRunnable = Runnable { maybeLog() }

    private var key: String? = null
    private var title = ""
    private var artist = ""
    private var album = ""
    private var durationMs = 0L
    private var startedAt = 0L

    private var playing = false
    private var playingSince = 0L
    private var listenedMs = 0L

    private var logged = false
    private var rowId: Deferred<Long>? = null

    init {
        controller.registerCallback(this)
        onPlaybackStateChanged(controller.playbackState)
        onMetadataChanged(controller.metadata)
    }

    private fun currentListened(): Long =
        listenedMs + if (playing && playingSince > 0L) System.currentTimeMillis() - playingSince else 0L

    private fun scheduleCheck() {
        handler.removeCallbacks(checkRunnable)
        if (key != null && !logged && playing) {
            val wait = (MIN_LISTEN_MS - currentListened()).coerceAtLeast(0L)
            handler.postDelayed(checkRunnable, wait)
        }
    }

    private fun maybeLog() {
        if (key == null || logged || !playing) return
        val listened = currentListened()
        if (listened < MIN_LISTEN_MS) {
            scheduleCheck()
            return
        }
        logged = true
        val event = PlayEvent(
            title = title,
            artist = artist,
            album = album,
            sourcePackage = controller.packageName,
            startedAt = startedAt,
            listenedMs = listened,
            durationMs = durationMs,
        )
        rowId = scope.async { dao.insert(event) }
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
            maybeSaveArt(metadata)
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
        logged = false
        rowId = null
        playingSince = if (playing) System.currentTimeMillis() else 0L
        scheduleCheck()
        publishNow()
        maybeSaveArt(metadata)
    }

    private fun maybeSaveArt(metadata: MediaMetadata) {
        if (key == null || ArtStore.hasTrack(context, title, artist)) return
        val bmp = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: ArtStore.takePending(title)
            ?: return
        val t = title
        val a = artist
        scope.launch { ArtStore.saveTrackArt(context, t, a, bmp) }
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
        scheduleCheck()
        publishNow()
    }

    private fun publishNow() {
        if (key != null) NowPlaying.state.value = NowTrack(title, artist, playing)
    }

    override fun onSessionDestroyed() {
        finish()
        NowPlaying.state.value = null
    }

    fun stop() {
        finish()
        NowPlaying.state.value = null
        try {
            controller.unregisterCallback(this)
        } catch (_: Exception) {
        }
    }

    private fun finish() {
        handler.removeCallbacks(checkRunnable)
        if (key == null) return
        val finalListened = currentListened()
        val pending = rowId
        if (logged && pending != null) {
            // Update the already-saved row with the final listened time.
            scope.launch {
                val id = pending.await()
                dao.updateListened(id, finalListened)
            }
        }
        key = null
        listenedMs = 0L
        playingSince = 0L
        logged = false
        rowId = null
    }

    private companion object {
        const val MIN_LISTEN_MS = 30_000L
    }
}
