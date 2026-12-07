package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CleanCutDao {

    @Query("SELECT * FROM tracks ORDER BY addedAt DESC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :id LIMIT 1")
    suspend fun getTrackById(id: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE externalId = :externalId LIMIT 1")
    suspend fun getTrackByExternalId(externalId: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Query("UPDATE tracks SET liked = :liked WHERE id = :id")
    suspend fun updateLiked(id: String, liked: Boolean)

    @Query("UPDATE tracks SET lastPlayedAt = :timestamp WHERE id = :id")
    suspend fun updateLastPlayed(id: String, timestamp: Long)

    @Query("UPDATE tracks SET durationSec = :durationSec WHERE id = :id")
    suspend fun updateDuration(id: String, durationSec: Double)

    @Query("UPDATE tracks SET lyricsJson = :lyricsJson, lyricsSource = :lyricsSource, flaggedCount = :flaggedCount WHERE id = :id")
    suspend fun updateLyrics(id: String, lyricsJson: String, lyricsSource: String, flaggedCount: Int)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrackById(id: String)

    @Query("SELECT * FROM clips WHERE trackId = :trackId ORDER BY createdAt DESC")
    fun observeClipsForTrack(trackId: String): Flow<List<ClipEntity>>

    @Query("SELECT * FROM clips ORDER BY createdAt DESC")
    fun observeAllClips(): Flow<List<ClipEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClip(clip: ClipEntity): Long

    @Query("DELETE FROM clips WHERE id = :clipId")
    suspend fun deleteClipById(clipId: Long)
}
