package com.localwrapped.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Cover art captured from the media session / notification of whatever app is playing.
 * Stored only in the app's private folder. Artist "photos" are the cover of one of that
 * artist's tracks (Android doesn't give apps real artist photos).
 */
object ArtStore {
    /** Bumps whenever new art is saved, so the UI can refresh. */
    val version = MutableStateFlow(0)

    private val pending = LinkedHashMap<String, Bitmap>()
    private val memory = LruCache<String, ImageBitmap>(48)

    private fun dir(ctx: Context) = File(ctx.filesDir, "art").apply { mkdirs() }

    private fun hash(s: String): String {
        val d = MessageDigest.getInstance("SHA-1").digest(s.trim().lowercase().toByteArray())
        return d.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun trackFile(ctx: Context, title: String, artist: String) =
        File(dir(ctx), "t_${hash("$title|$artist")}.jpg")

    private fun artistFile(ctx: Context, artist: String) =
        File(dir(ctx), "a_${hash(artist)}.jpg")

    private fun fileFor(ctx: Context, title: String, artist: String, artistOnly: Boolean) =
        if (artistOnly) artistFile(ctx, artist) else trackFile(ctx, title, artist)

    private fun memKey(f: File) = "${f.name}:${f.lastModified()}"

    fun hasTrack(ctx: Context, title: String, artist: String): Boolean = trackFile(ctx, title, artist).exists()

    fun saveTrackArt(ctx: Context, title: String, artist: String, source: Bitmap) {
        if (source.width < 48 || source.height < 48) return
        val tf = trackFile(ctx, title, artist)
        if (tf.exists()) return
        val scaled = scale(source)
        write(tf, scaled)
        val af = artistFile(ctx, artist)
        if (!af.exists()) write(af, scaled)
        version.value = version.value + 1
    }

    private fun scale(b: Bitmap): Bitmap {
        val m = maxOf(b.width, b.height)
        if (m <= 360) return b
        val f = 360f / m
        return Bitmap.createScaledBitmap(
            b, (b.width * f).toInt().coerceAtLeast(1), (b.height * f).toInt().coerceAtLeast(1), true
        )
    }

    private fun write(f: File, b: Bitmap) {
        try {
            FileOutputStream(f).use { b.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        } catch (_: Exception) {
            f.delete()
        }
    }

    /** Art that arrived (e.g. via a notification) before we knew which track it belongs to. */
    fun notePending(title: String, bmp: Bitmap) {
        synchronized(pending) {
            pending[title.trim().lowercase()] = bmp
            while (pending.size > 4) pending.remove(pending.keys.first())
        }
    }

    fun takePending(title: String): Bitmap? = synchronized(pending) { pending.remove(title.trim().lowercase()) }

    fun loadRaw(ctx: Context, title: String, artist: String, artistOnly: Boolean): Bitmap? {
        val f = fileFor(ctx, title, artist, artistOnly)
        return if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }

    fun cachedOrNull(ctx: Context, title: String, artist: String, artistOnly: Boolean): ImageBitmap? {
        val f = fileFor(ctx, title, artist, artistOnly)
        return if (f.exists()) memory.get(memKey(f)) else null
    }

    fun load(ctx: Context, title: String, artist: String, artistOnly: Boolean): ImageBitmap? {
        val f = fileFor(ctx, title, artist, artistOnly)
        if (!f.exists()) return null
        val k = memKey(f)
        memory.get(k)?.let { return it }
        val bmp = BitmapFactory.decodeFile(f.absolutePath) ?: return null
        val img = bmp.asImageBitmap()
        memory.put(k, img)
        return img
    }
}
