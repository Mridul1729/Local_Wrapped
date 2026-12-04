package com.localwrapped.app.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.localwrapped.app.data.AppDatabase
import com.localwrapped.app.data.PlayEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.zip.ZipInputStream

/**
 * Imports listening history from:
 *  - Spotify "Extended streaming history" (Streaming_History_Audio_*.json) and the older
 *    "Account data" export (StreamingHistory*.json), as .zip or single .json
 *  - YouTube Music via Google Takeout (watch-history.json), as .zip or .json
 *  - Any CSV with artist / track / time columns (Last.fm exporters and similar)
 * Everything is parsed on the device. Nothing is uploaded.
 */
object HistoryImporter {

    data class Result(val added: Int, val duplicates: Int, val filesRead: Int)

    private const val MIN_MS = 30_000L
    private const val ESTIMATED_MS = 180_000L

    suspend fun import(context: Context, uri: Uri): Result = withContext(Dispatchers.IO) {
        val parsed = ArrayList<PlayEvent>()
        var files = 0
        val name = displayName(context, uri).lowercase()

        context.contentResolver.openInputStream(uri)?.use { raw ->
            val stream = BufferedInputStream(raw)
            if (isZip(name, stream)) {
                ZipInputStream(stream).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val n = entry.name.lowercase()
                        if (!entry.isDirectory && (n.endsWith(".json") || n.endsWith(".csv"))) {
                            val text = zip.readBytes().toString(Charsets.UTF_8)
                            val events = safeParse(text)
                            if (events.isNotEmpty()) files++
                            parsed.addAll(events)
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } else {
                val events = safeParse(stream.readBytes().toString(Charsets.UTF_8))
                if (events.isNotEmpty()) files++
                parsed.addAll(events)
            }
        }

        // Skip anything already imported earlier (same source, same start time and title).
        val dao = AppDatabase.get(context).playDao()
        val fresh = ArrayList<PlayEvent>()
        var duplicates = 0
        for ((source, group) in parsed.groupBy { it.sourcePackage }) {
            val known = dao.importKeys(source).map { "${it.startedAt}|${it.title}" }.toHashSet()
            for (e in group) {
                if (known.add("${e.startedAt}|${e.title}")) fresh.add(e) else duplicates++
            }
        }
        fresh.chunked(500).forEach { dao.insertAll(it) }
        Result(fresh.size, duplicates, files)
    }

    private fun displayName(context: Context, uri: Uri): String = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: ""
    } catch (_: Exception) {
        ""
    }

    private fun isZip(name: String, s: BufferedInputStream): Boolean {
        if (name.endsWith(".zip")) return true
        s.mark(4)
        val b1 = s.read()
        val b2 = s.read()
        s.reset()
        return b1 == 0x50 && b2 == 0x4B
    }

    private fun safeParse(raw: String): List<PlayEvent> = try {
        val t = raw.trimStart('\uFEFF', ' ', '\n', '\r', '\t')
        when {
            t.startsWith("[") -> parseJson(t)
            t.startsWith("{") -> emptyList()
            else -> parseCsv(t)
        }
    } catch (_: Exception) {
        emptyList()
    }

    // ------------------------------------------------------------------- JSON

    private fun parseJson(text: String): List<PlayEvent> {
        val arr = JSONArray(text)
        val out = ArrayList<PlayEvent>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val e = spotifyExtended(o) ?: spotifyAccount(o) ?: youtubeMusic(o)
            if (e != null) out.add(e)
        }
        return out
    }

    private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key, "")

    private fun spotifyExtended(o: JSONObject): PlayEvent? {
        if (!o.has("master_metadata_track_name")) return null
        val title = o.str("master_metadata_track_name")
        if (title.isBlank()) return null
        val ms = o.optLong("ms_played")
        if (ms < MIN_MS) return null
        val end = try { Instant.parse(o.str("ts")).toEpochMilli() } catch (_: Exception) { return null }
        return PlayEvent(
            title = title,
            artist = o.str("master_metadata_album_artist_name").ifBlank { "Unknown artist" },
            album = o.str("master_metadata_album_album_name"),
            sourcePackage = "import:spotify",
            startedAt = end - ms,
            listenedMs = ms,
            durationMs = 0L,
        )
    }

    private val accountFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH)

    private fun spotifyAccount(o: JSONObject): PlayEvent? {
        if (!o.has("trackName") || !o.has("endTime")) return null
        val title = o.str("trackName")
        if (title.isBlank()) return null
        val ms = o.optLong("msPlayed")
        if (ms < MIN_MS) return null
        val end = try {
            LocalDateTime.parse(o.str("endTime"), accountFormat).toInstant(ZoneOffset.UTC).toEpochMilli()
        } catch (_: Exception) {
            return null
        }
        return PlayEvent(
            title = title,
            artist = o.str("artistName").ifBlank { "Unknown artist" },
            album = "",
            sourcePackage = "import:spotify",
            startedAt = end - ms,
            listenedMs = ms,
            durationMs = 0L,
        )
    }

    private fun youtubeMusic(o: JSONObject): PlayEvent? {
        if (o.str("header") != "YouTube Music") return null
        val title = o.str("title").removePrefix("Watched ").trim()
        if (title.isBlank()) return null
        val subs = o.optJSONArray("subtitles") ?: return null
        val artist = (subs.optJSONObject(0)?.str("name") ?: "").removeSuffix(" - Topic").trim()
        if (artist.isBlank()) return null
        val at = try { Instant.parse(o.str("time")).toEpochMilli() } catch (_: Exception) { return null }
        return PlayEvent(
            title = title,
            artist = artist,
            album = "",
            sourcePackage = "import:youtube-music",
            startedAt = at,
            listenedMs = ESTIMATED_MS, // Takeout doesn't record how long you listened
            durationMs = 0L,
        )
    }

    // -------------------------------------------------------------------- CSV

    private fun parseCsv(text: String): List<PlayEvent> {
        val lines = text.lineSequence().filter { it.isNotBlank() }.iterator()
        if (!lines.hasNext()) return emptyList()
        val header = splitCsv(lines.next()).map { it.trim().lowercase() }

        fun idx(vararg names: String): Int {
            for (n in names) {
                val i = header.indexOf(n)
                if (i >= 0) return i
            }
            return -1
        }

        val artistI = idx("artist", "artist name", "artistname", "album artist")
        val trackI = idx("track", "track name", "trackname", "song name", "title", "name")
        val albumI = idx("album", "album name")
        val timeI = idx("uts", "utc_time", "timestamp", "date", "time", "event start timestamp", "endtime", "played at")
        val msI = idx("ms_played", "msplayed", "play duration milliseconds", "duration_ms")
        if (artistI < 0 || trackI < 0 || timeI < 0) return emptyList()
        val needed = maxOf(artistI, trackI, timeI)

        val out = ArrayList<PlayEvent>()
        while (lines.hasNext()) {
            val cols = splitCsv(lines.next())
            if (cols.size <= needed) continue
            val title = cols[trackI].trim()
            val artist = cols[artistI].trim()
            if (title.isBlank() || artist.isBlank()) continue
            val at = parseTime(cols[timeI]) ?: continue
            var listened = ESTIMATED_MS
            if (msI >= 0 && msI < cols.size) {
                val ms = cols[msI].trim().toLongOrNull() ?: 0L
                if (ms < MIN_MS) continue
                listened = ms
            }
            out.add(
                PlayEvent(
                    title = title,
                    artist = artist,
                    album = if (albumI >= 0 && albumI < cols.size) cols[albumI].trim() else "",
                    sourcePackage = "import:csv",
                    startedAt = at,
                    listenedMs = listened,
                    durationMs = 0L,
                )
            )
        }
        return out
    }

    private fun splitCsv(line: String): List<String> {
        val out = ArrayList<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> { out.add(sb.toString()); sb.setLength(0) }
                else -> sb.append(ch)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    private val timePatterns = listOf(
        "dd MMM yyyy, HH:mm",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd HH:mm",
        "yyyy-MM-dd'T'HH:mm:ss",
    ).map { DateTimeFormatter.ofPattern(it, Locale.ENGLISH) }

    private fun parseTime(raw: String): Long? {
        val s = raw.trim().trim('"')
        s.toLongOrNull()?.let { return if (it < 100_000_000_000L) it * 1000L else it }
        try { return Instant.parse(s).toEpochMilli() } catch (_: Exception) { }
        for (f in timePatterns) {
            try { return LocalDateTime.parse(s, f).toInstant(ZoneOffset.UTC).toEpochMilli() } catch (_: Exception) { }
        }
        return null
    }
}
