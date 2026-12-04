package com.localwrapped.app.stats

import com.localwrapped.app.data.PlayEvent
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class Ranked(val name: String, val sub: String, val count: Int, val minutes: Long = 0)
data class Personality(val title: String, val blurb: String, val emoji: String)

data class WrappedStats(
    val totalPlays: Int,
    val minutes: Long,
    val uniqueTracks: Int,
    val uniqueArtists: Int,
    val topTracks: List<Ranked>,
    val topArtists: List<Ranked>,
    val rotation: List<Ranked>,
    val hourCounts: List<Int>,
    val peakHourLabel: String,
    val peakTimeLabel: String,
    val busiestDay: String,
    val longestStreak: Int,
    val nightShare: Int,
    val lateMinutesShare: Int,
    val phaseName: String,
    val phaseLit: Float,
    val personality: Personality,
)

fun fmtInt(n: Long): String = String.format(Locale.US, "%,d", n)

/** 0 = this lunar cycle (29.5 days), 1 = this calendar year, 2 = all time. */
fun filterPlays(plays: List<PlayEvent>, kind: Int): List<PlayEvent> = when (kind) {
    0 -> {
        val cutoff = System.currentTimeMillis() - (29.53 * 86_400_000.0).toLong()
        plays.filter { it.startedAt >= cutoff }
    }
    1 -> {
        val year = LocalDate.now().year
        val zone = ZoneId.systemDefault()
        plays.filter { Instant.ofEpochMilli(it.startedAt).atZone(zone).year == year }
    }
    else -> plays
}

private fun phaseFor(nightShare: Int): String = when {
    nightShare < 5 -> "New Moon"
    nightShare < 45 -> "Waxing Crescent"
    nightShare < 56 -> "First Quarter"
    nightShare < 95 -> "Waxing Gibbous"
    else -> "Full Moon"
}

fun computeStats(plays: List<PlayEvent>): WrappedStats {
    val zone = ZoneId.systemDefault()
    val times = plays.map { Instant.ofEpochMilli(it.startedAt).atZone(zone) }

    val hourCounts = IntArray(24)
    times.forEach { hourCounts[it.hour]++ }
    val peak = hourCounts.indices.maxByOrNull { hourCounts[it] } ?: 0
    val h12 = if (peak % 12 == 0) 12 else peak % 12
    val ampm = if (peak < 12) "AM" else "PM"
    val peakLabel = "$h12 $ampm"
    val avgMinute = times.filter { it.hour == peak }.map { it.minute }.average().let {
        if (it.isNaN()) 0 else it.toInt()
    }
    val peakTime = "$h12:${avgMinute.toString().padStart(2, '0')} $ampm"

    val busiestDay = times.groupingBy { it.dayOfWeek }.eachCount()
        .maxByOrNull { it.value }?.key
        ?.getDisplayName(TextStyle.FULL, Locale.getDefault()) ?: "-"

    val days = times.map { it.toLocalDate().toEpochDay() }.distinct().sorted()
    var longest = 0
    var run = 0
    var prev = Long.MIN_VALUE
    for (d in days) {
        run = if (d == prev + 1) run + 1 else 1
        longest = maxOf(longest, run)
        prev = d
    }

    val trackGroups = plays.groupBy { it.title to it.artist }
    val topTracks = trackGroups
        .map { Ranked(it.key.first, it.key.second, it.value.size, it.value.sumOf { p -> p.listenedMs } / 60_000L) }
        .sortedByDescending { it.count }
        .take(5)
    val rotation = trackGroups
        .map { Ranked(it.key.first, it.key.second, it.value.size, it.value.sumOf { p -> p.listenedMs } / 60_000L) }
        .sortedByDescending { it.minutes }
        .take(5)
    val topArtists = plays.groupBy { it.artist }
        .map { Ranked(it.key, "", it.value.size, it.value.sumOf { p -> p.listenedMs } / 60_000L) }
        .sortedByDescending { it.minutes }
        .take(5)

    val total = plays.size
    val totalMs = plays.sumOf { it.listenedMs }.coerceAtLeast(1L)
    val uniqueArtists = plays.map { it.artist }.distinct().size
    val topArtistShare = if (total > 0 && topArtists.isNotEmpty()) {
        plays.count { it.artist == topArtists[0].name }.toFloat() / total
    } else 0f

    val nightPlays = times.count { it.hour >= 18 || it.hour < 5 }
    val nightShare = if (total > 0) nightPlays * 100 / total else 0
    val lateMs = plays.indices.filter { times[it].hour >= 21 || times[it].hour < 5 }.sumOf { plays[it].listenedMs }
    val lateShare = (lateMs * 100 / totalMs).toInt()

    val personality = when {
        total >= 10 && topArtistShare >= 0.4f ->
            Personality("The Devoted Fan", "Nearly half your plays belong to one artist.", "💜")
        total >= 10 && uniqueArtists.toFloat() / total > 0.7f ->
            Personality("The Explorer", "You rarely replay anyone. Always hunting for something new.", "🧭")
        peak in 0..4 -> Personality("The Night Owl", "Your best listening happens after midnight.", "🦉")
        peak in 5..8 -> Personality("The Early Bird", "Music is part of your morning ritual.", "🌅")
        peak in 9..16 -> Personality("The Daytime Drifter", "Soundtracking your day, one song at a time.", "☀️")
        peak in 17..21 -> Personality("The Golden Hour Listener", "Evenings are when your playlists come alive.", "🌇")
        else -> Personality("The Late Night Dreamer", "You wind down with music while the world sleeps.", "🌙")
    }

    return WrappedStats(
        totalPlays = total,
        minutes = totalMs / 60_000L,
        uniqueTracks = trackGroups.size,
        uniqueArtists = uniqueArtists,
        topTracks = topTracks,
        topArtists = topArtists,
        rotation = rotation,
        hourCounts = hourCounts.toList(),
        peakHourLabel = peakLabel,
        peakTimeLabel = peakTime,
        busiestDay = busiestDay,
        longestStreak = longest,
        nightShare = nightShare,
        lateMinutesShare = lateShare,
        phaseName = phaseFor(nightShare),
        phaseLit = nightShare / 100f,
        personality = personality,
    )
}
