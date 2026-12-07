package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val durationSec: Double,
    val filePath: String,
    val fileSizeBytes: Long,
    val coverUrl: String? = null,
    val localCoverPath: String? = null,
    val source: String = "local", // "local", "youtube", "audius"
    val externalId: String? = null,
    val liked: Boolean = false,
    val addedAt: Long = System.currentTimeMillis(),
    val lastPlayedAt: Long = 0L,
    val lyricsJson: String = "",
    val lyricsSource: String = "none", // "none", "lrclib", "manual"
    val flaggedCount: Int = 0
)

@Entity(
    tableName = "clips",
    foreignKeys = [
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId")]
)
data class ClipEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val trackId: String,
    val startSec: Double,
    val endSec: Double,
    val label: String,
    val isClean: Boolean,
    val createdAt: Long = System.currentTimeMillis()
)
