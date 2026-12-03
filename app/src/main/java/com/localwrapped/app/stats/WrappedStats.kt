package com.localwrapped.app.stats

import com.localwrapped.app.data.PlayEvent
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class Ranked(val name: String, val sub: String, val count: Int)
data class Personality(val title: String, val blurb: String, val emoji: String)

data class WrappedStats(
    val totalPlays: Int,
    val minutes: Long,
    val uniqueTracks: Int,
    val uniqueArtists: Int,
    val topTracks: List<Ranked>,
    val topArtists: List<Ranked>,
    val peakHourLabel: String,
    val busiestDay: String,
    val longestStreak: Int,
    val personality: Personality,
)

fun computeStats(plays: List<PlayEvent>): WrappedStats {
    val zone = ZoneId.systemDefault()
    val times = plays.map { Instant.ofEpochMilli(it.startedAt).atZone(zone) }

    val hourCounts = IntArray(24)
    times.forEach { hourCounts[it.hour]++ }
    val peak = hourCounts.indices.maxByOrNull { hourCounts[it] } ?: 0
    val h12 = if (peak % 12 == 0) 12 else peak % 12
    val peakLabel = "$h12 ${if (peak < 12) "AM" else "PM"}"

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

    val topTracks = plays.groupBy { it.title to it.artist }
        .map { Ranked(it.key.first, it.key.second, it.value.size) }
        .sortedByDescending { it.count }
        .take(5)
    val topArtists = plays.groupBy { it.artist }
        .map { Ranked(it.key, "", it.value.size) }
        .sortedByDescending { it.count }
        .take(5)

    val total = plays.size
    val uniqueArtists = plays.map { it.artist }.distinct().size
    val topArtistShare = if (total > 0 && topArtists.isNotEmpty()) topArtists[0].count.toFloat() / total else 0f

    val personality = when {
        total >= 10 && topArtistShare >= 0.4f ->
            Personality("The Devoted Fan", "Nearly half your plays belong to one artist. That's loyalty.", "💜")
        total >= 10 && uniqueArtists.toFloat() / total > 0.7f ->
            Personality("The Explorer", "You rarely replay anyone. Always hunting for something new.", "🧭")
        peak in 0..4 ->
            Personality("The Night Owl", "Your best listening happens after midnight.", "🦉")
        peak in 5..8 ->
            Personality("The Early Bird", "Music is part of your morning ritual.", "🌅")
        peak in 9..16 ->
            Personality("The Daytime Drifter", "Soundtracking your day, one song at a time.", "☀️")
        peak in 17..21 ->
            Personality("The Golden Hour Listener", "Evenings are when your playlists come alive.", "🌇")
        else ->
            Personality("The Late Night Dreamer", "You wind down with music while the world sleeps.", "🌙")
    }

    return WrappedStats(
        totalPlays = total,
        minutes = plays.sumOf { it.listenedMs } / 60_000L,
        uniqueTracks = plays.map { it.title to it.artist }.distinct().size,
        uniqueArtists = uniqueArtists,
        topTracks = topTracks,
        topArtists = topArtists,
        peakHourLabel = peakLabel,
        busiestDay = busiestDay,
        longestStreak = longest,
        personality = personality,
    )
}
