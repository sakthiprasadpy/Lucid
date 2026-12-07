package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.audio.AudioClipExporter
import com.example.data.local.CleanCutDao
import com.example.data.local.ClipEntity
import com.example.data.local.TrackEntity
import com.example.data.network.CleanCutApiClient
import com.example.data.network.LrclibResult
import com.example.domain.LyricLine
import com.example.domain.LyricSerializer
import com.example.domain.LyricsEngine
import com.example.domain.OnlineTrackResult
import com.example.domain.SearchSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class CleanCutRepository(
    private val context: Context,
    private val dao: CleanCutDao,
    private val api: CleanCutApiClient
) {
    private val audioDir: File get() = File(context.filesDir, "audio").apply { mkdirs() }
    private val coversDir: File get() = File(context.filesDir, "covers").apply { mkdirs() }
    private val clipsDir: File get() = File(context.filesDir, "clips").apply { mkdirs() }

    val allTracks: Flow<List<TrackEntity>> = dao.observeAllTracks()
    val allClips: Flow<List<ClipEntity>> = dao.observeAllClips()

    fun observeClipsForTrack(trackId: String): Flow<List<ClipEntity>> =
        dao.observeClipsForTrack(trackId)

    suspend fun getTrackById(id: String): TrackEntity? = dao.getTrackById(id)

    suspend fun toggleLiked(track: TrackEntity) {
        dao.updateLiked(track.id, !track.liked)
    }

    suspend fun markPlayed(trackId: String) {
        dao.updateLastPlayed(trackId, System.currentTimeMillis())
    }

    suspend fun updateDuration(trackId: String, durationSec: Double) {
        if (durationSec > 0.0) {
            dao.updateDuration(trackId, durationSec)
        }
    }

    suspend fun saveLyrics(trackId: String, lines: List<LyricLine>, source: String) {
        val json = LyricSerializer.encode(lines)
        val flaggedCount = lines.count { it.flagged }
        dao.updateLyrics(trackId, json, source, flaggedCount)
    }

    suspend fun deleteTrack(track: TrackEntity) = withContext(Dispatchers.IO) {
        dao.deleteTrackById(track.id)
        runCatching { File(track.filePath).delete() }
        track.localCoverPath?.let { runCatching { File(it).delete() } }
    }

    suspend fun saveClip(
        trackId: String,
        startSec: Double,
        endSec: Double,
        label: String,
        isClean: Boolean
    ): Long {
        return dao.insertClip(
            ClipEntity(
                trackId = trackId,
                startSec = startSec,
                endSec = endSec,
                label = label,
                isClean = isClean
            )
        )
    }

    suspend fun deleteClip(clipId: Long) {
        dao.deleteClipById(clipId)
    }

    suspend fun exportClipAudio(track: TrackEntity, startSec: Double, endSec: Double): File {
        return AudioClipExporter.exportClip(
            sourceFile = File(track.filePath),
            startSec = startSec,
            endSec = endSec,
            safeTitle = track.title,
            outputDir = clipsDir
        )
    }

    suspend fun importLocalAudioUri(uri: Uri): TrackEntity = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "Imported Song"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    displayName = cursor.getString(idx) ?: displayName
                }
            }
        }

        val ext = displayName.substringAfterLast('.', "mp3")
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .ifBlank { "mp3" }
        val trackId = "local_${UUID.randomUUID().toString().take(12)}"
        val destFile = File(audioDir, "$trackId.$ext")

        resolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        } ?: throw IllegalStateException("Could not read selected audio file")

        var title = displayName.substringBeforeLast('.').ifBlank { "Untitled" }
        var artist = "Unknown Artist"
        var durationSec = 0.0
        var localCoverPath: String? = null

        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(destFile.absolutePath)
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it }
            mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.let { durationSec = it / 1000.0 }

            mmr.embeddedPicture?.let { artBytes ->
                val coverFile = File(coversDir, "$trackId.jpg")
                coverFile.writeBytes(artBytes)
                localCoverPath = coverFile.absolutePath
            }
        } catch (_: Exception) {
            // Keep filename fallback
        } finally {
            runCatching { mmr.release() }
        }

        // Parse "Artist - Title" filenames if artist tag was absent
        if (artist == "Unknown Artist" && title.contains(" - ")) {
            val parts = title.split(" - ", limit = 2)
            if (parts[0].isNotBlank() && parts[1].isNotBlank()) {
                artist = parts[0].trim()
                title = parts[1].trim()
            }
        }

        val entity = TrackEntity(
            id = trackId,
            title = title,
            artist = artist,
            durationSec = durationSec,
            filePath = destFile.absolutePath,
            fileSizeBytes = destFile.length(),
            localCoverPath = localCoverPath,
            source = "local"
        )
        dao.upsertTrack(entity)
        entity
    }

    suspend fun checkHelperServer(baseUrl: String): Boolean = api.pingHelperServer(baseUrl)

    suspend fun searchOnline(
        query: String,
        helperServerUrl: String
    ): Pair<SearchSource, List<OnlineTrackResult>> {
        val cleanUrl = helperServerUrl.trim().trimEnd('/')
        if (cleanUrl.isNotBlank()) {
            val helperResults = runCatching {
                api.searchHelperServer(cleanUrl, query)
            }.getOrNull()
            if (helperResults != null) {
                return SearchSource.HELPER_SERVER to helperResults
            }
        }
        val audiusResults = api.searchAudius(query)
        return SearchSource.AUDIUS to audiusResults
    }

    suspend fun downloadOnlineTrack(
        item: OnlineTrackResult,
        helperServerUrl: String
    ): TrackEntity = withContext(Dispatchers.IO) {
        // Return cached track if already on device
        dao.getTrackByExternalId(item.externalId)?.let { existing ->
            if (File(existing.filePath).exists()) return@withContext existing
        }

        val trackId = item.externalId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        var finalTitle = item.title
        var finalArtist = item.artist
        var finalDuration = item.durationSec ?: 0.0
        val destFile: File

        if (item.source == SearchSource.HELPER_SERVER) {
            val meta = api.fetchFromHelperServer(helperServerUrl, item.externalId)
            finalTitle = meta.title.ifBlank { item.title }
            finalArtist = meta.artist.ifBlank { item.artist }
            if (meta.durationSec > 0.0) finalDuration = meta.durationSec
            val ext = meta.mediaUrl.substringAfterLast('.', "m4a")
                .substringBefore('?')
                .lowercase()
                .takeIf { it in setOf("m4a", "mp4", "mp3", "webm", "opus", "ogg") }
                ?: "m4a"
            destFile = File(audioDir, "$trackId.$ext")
            api.downloadFile(meta.mediaUrl, destFile)
        } else {
            val streamUrl = item.streamUrl ?: throw IllegalStateException("Missing stream URL")
            destFile = File(audioDir, "$trackId.mp3")
            api.downloadFile(streamUrl, destFile)
        }

        // Probe actual duration if missing
        if (finalDuration <= 0.0) {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(destFile.absolutePath)
                mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.let { finalDuration = it / 1000.0 }
            } catch (_: Exception) {
            } finally {
                runCatching { mmr.release() }
            }
        }

        // Cache thumbnail locally for offline display
        var localCoverPath: String? = null
        if (!item.thumbUrl.isNullOrBlank()) {
            runCatching {
                val coverFile = File(coversDir, "$trackId.jpg")
                api.downloadFile(item.thumbUrl, coverFile)
                if (coverFile.exists() && coverFile.length() > 0L) {
                    localCoverPath = coverFile.absolutePath
                }
            }
        }

        val entity = TrackEntity(
            id = trackId,
            title = finalTitle,
            artist = finalArtist,
            durationSec = finalDuration,
            filePath = destFile.absolutePath,
            fileSizeBytes = destFile.length(),
            coverUrl = item.thumbUrl,
            localCoverPath = localCoverPath,
            source = if (item.source == SearchSource.HELPER_SERVER) "youtube" else "audius",
            externalId = item.externalId
        )
        dao.upsertTrack(entity)
        entity
    }

    suspend fun fetchLyricsFromLrclib(
        track: TrackEntity,
        customQuery: String? = null
    ): List<LyricLine>? {
        val matches: List<LrclibResult> = runCatching {
            api.searchLrclib(track.title, track.artist, customQuery)
        }.getOrDefault(emptyList())

        val best = matches.firstOrNull() ?: return null
        val raw = best.syncedLyrics ?: best.plainLyrics ?: return null
        val parsed = LyricsEngine.parseLyrics(raw)
        if (parsed.isEmpty()) return null
        saveLyrics(track.id, parsed, "lrclib")
        return parsed
    }
}
