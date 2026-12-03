package com.localwrapped.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class TopTrack(val title: String, val artist: String, val plays: Int)
data class TopArtist(val artist: String, val plays: Int)

@Dao
interface PlayDao {
    @Insert
    suspend fun insert(event: PlayEvent)

    @Query("SELECT * FROM plays ORDER BY startedAt DESC LIMIT :limit")
    fun recent(limit: Int): Flow<List<PlayEvent>>

    @Query("SELECT COUNT(*) FROM plays")
    fun totalPlays(): Flow<Int>

    @Query("SELECT COALESCE(SUM(listenedMs), 0) FROM plays")
    fun totalListenedMs(): Flow<Long>

    @Query(
        "SELECT title, artist, COUNT(*) AS plays FROM plays " +
            "GROUP BY title, artist ORDER BY plays DESC LIMIT :limit"
    )
    fun topTracks(limit: Int): Flow<List<TopTrack>>

    @Query(
        "SELECT artist, COUNT(*) AS plays FROM plays " +
            "GROUP BY artist ORDER BY plays DESC LIMIT :limit"
    )
    fun topArtists(limit: Int): Flow<List<TopArtist>>
}
