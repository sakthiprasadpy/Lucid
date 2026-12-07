package com.example.data.network

import com.example.domain.OnlineTrackResult
import com.example.domain.SearchSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class FetchedHelperTrack(
    val title: String,
    val artist: String,
    val durationSec: Double,
    val mediaUrl: String
)

data class LrclibResult(
    val trackName: String,
    val artistName: String,
    val syncedLyrics: String?,
    val plainLyrics: String?
)

class CleanCutApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val pingClient = OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()

    @Volatile
    private var cachedAudiusHost: String? = null

    private val fallbackAudiusHosts = listOf(
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
        "https://audius-discovery-1.cultur3stake.com"
    )

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun isValidHttpUrl(url: String): Boolean {
        val trimmed = url.trim().lowercase()
        return trimmed.startsWith("http://") || trimmed.startsWith("https://")
    }

    suspend fun pingHelperServer(baseUrl: String): Boolean = withContext(Dispatchers.IO) {
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (!isValidHttpUrl(cleanBase)) return@withContext false
        try {
            val req = Request.Builder()
                .url("$cleanBase/api/ping")
                .header("User-Agent", "CleanCut/1.0")
                .build()
            pingClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 404) {
                    // Verify it actually looks like our helper server or responds on root
                    val rootReq = Request.Builder()
                        .url("$cleanBase/")
                        .header("User-Agent", "CleanCut/1.0")
                        .build()
                    pingClient.newCall(rootReq).execute().use { r ->
                        r.code in 200..499
                    }
                } else {
                    false
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun searchHelperServer(baseUrl: String, query: String): List<OnlineTrackResult> =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (!isValidHttpUrl(cleanBase)) throw IOException("Invalid helper server URL")
            val req = Request.Builder()
                .url("$cleanBase/api/search?q=${encode(query)}")
                .header("User-Agent", "CleanCut/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Helper server returned ${resp.code}")
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                val out = ArrayList<OnlineTrackResult>(arr.length())
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    val dur = if (item.isNull("duration")) null else item.optDouble("duration").takeIf { !it.isNaN() }
                    out.add(
                        OnlineTrackResult(
                            externalId = "yt_$id",
                            title = item.optString("title", "Untitled"),
                            artist = item.optString("channel", "YouTube"),
                            durationSec = dur,
                            thumbUrl = item.optString("thumb").takeIf { it.isNotBlank() },
                            source = SearchSource.HELPER_SERVER
                        )
                    )
                }
                out
            }
        }

    suspend fun fetchFromHelperServer(baseUrl: String, rawVideoId: String): FetchedHelperTrack =
        withContext(Dispatchers.IO) {
            val cleanBase = baseUrl.trim().trimEnd('/')
            val vid = rawVideoId.removePrefix("yt_")
            val req = Request.Builder()
                .url("$cleanBase/api/fetch?id=${encode(vid)}")
                .header("User-Agent", "CleanCut/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val errText = resp.body?.string().orEmpty()
                    throw IOException("Download failed (${resp.code}): ${errText.take(120)}")
                }
                val obj = JSONObject(resp.body?.string().orEmpty())
                val relUrl = obj.optString("url")
                if (relUrl.isBlank()) throw IOException("Helper server returned no media URL")
                val fullUrl = if (relUrl.startsWith("http")) relUrl else "$cleanBase$relUrl"
                FetchedHelperTrack(
                    title = obj.optString("title", "Untitled"),
                    artist = obj.optString("channel", "YouTube"),
                    durationSec = obj.optDouble("duration", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                    mediaUrl = fullUrl
                )
            }
        }

    private fun resolveAudiusHost(): String {
        cachedAudiusHost?.let { return it }
        try {
            val req = Request.Builder()
                .url("https://api.audius.co")
                .header("User-Agent", "CleanCut/1.0")
                .build()
            pingClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val arr = obj.optJSONArray("data")
                    if (arr != null && arr.length() > 0) {
                        val host = arr.optString(0).trimEnd('/')
                        if (host.startsWith("https://")) {
                            cachedAudiusHost = host
                            return host
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to curated discovery hosts
        }
        return fallbackAudiusHosts.first()
    }

    suspend fun searchAudius(query: String): List<OnlineTrackResult> = withContext(Dispatchers.IO) {
        val hostsToTry = buildList {
            add(resolveAudiusHost())
            fallbackAudiusHosts.forEach { if (it !in this) add(it) }
        }
        var lastError: Exception? = null
        for (host in hostsToTry) {
            try {
                val url = "$host/v1/tracks/search?query=${encode(query)}&limit=15&app_name=CleanCut"
                val req = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "CleanCut/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IOException("Audius HTTP ${resp.code}")
                    val obj = JSONObject(resp.body?.string().orEmpty())
                    val data = obj.optJSONArray("data") ?: JSONArray()
                    cachedAudiusHost = host
                    val results = ArrayList<OnlineTrackResult>(data.length())
                    for (i in 0 until data.length()) {
                        val item = data.getJSONObject(i)
                        val id = item.optString("id")
                        if (id.isBlank()) continue
                        if (!item.optBoolean("is_streamable", true)) continue
                        val title = item.optString("title", "Untitled")
                        val userObj = item.optJSONObject("user")
                        val artist = userObj?.optString("name")?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
                        val duration = item.optDouble("duration", 0.0).takeIf { !it.isNaN() && it > 0 }
                        val artworkObj = item.optJSONObject("artwork")
                        val thumb = artworkObj?.optString("480x480")?.takeIf { it.isNotBlank() }
                            ?: artworkObj?.optString("150x150")?.takeIf { it.isNotBlank() }
                        val streamUrl = "$host/v1/tracks/$id/stream?app_name=CleanCut"
                        results.add(
                            OnlineTrackResult(
                                externalId = "audius_$id",
                                title = title,
                                artist = artist,
                                durationSec = duration,
                                thumbUrl = thumb,
                                source = SearchSource.AUDIUS,
                                streamUrl = streamUrl
                            )
                        )
                    }
                    return@withContext results
                }
            } catch (e: Exception) {
                lastError = e
                cachedAudiusHost = null
            }
        }
        throw lastError ?: IOException("Unable to reach Audius")
    }

    suspend fun downloadFile(url: String, destFile: File): Long = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "CleanCut/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Audio download failed (${resp.code})")
            val body = resp.body ?: throw IOException("Empty audio response")
            destFile.parentFile?.mkdirs()
            val tempFile = File(destFile.parentFile, "${destFile.name}.part")
            body.byteStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            }
            if (tempFile.length() == 0L) {
                tempFile.delete()
                throw IOException("Downloaded file was empty")
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            destFile.length()
        }
    }

    suspend fun searchLrclib(
        title: String,
        artist: String,
        customQuery: String? = null
    ): List<LrclibResult> = withContext(Dispatchers.IO) {
        val cleanedTitle = cleanSearchTitle(title)
        val cleanedArtist = cleanSearchArtist(artist)
        val queryString = if (!customQuery.isNullOrBlank()) {
            "q=${encode(customQuery.trim())}"
        } else if (cleanedArtist.isNotBlank() && cleanedArtist.lowercase() != "unknown artist") {
            "track_name=${encode(cleanedTitle)}&artist_name=${encode(cleanedArtist)}"
        } else {
            "q=${encode(cleanedTitle)}"
        }

        val firstTry = queryLrclibUrl("https://lrclib.net/api/search?$queryString")
        if (firstTry.isNotEmpty() || !customQuery.isNullOrBlank()) {
            return@withContext firstTry
        }
        // Fallback broader query using combined q=
        val broad = listOf(cleanedTitle, cleanedArtist)
            .filter { it.isNotBlank() && it.lowercase() != "unknown artist" }
            .joinToString(" ")
        if (broad.isBlank()) return@withContext emptyList()
        queryLrclibUrl("https://lrclib.net/api/search?q=${encode(broad)}")
    }

    private fun queryLrclibUrl(url: String): List<LrclibResult> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "CleanCut/1.0")
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val arr = JSONArray(resp.body?.string().orEmpty())
            val out = ArrayList<LrclibResult>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
                if (synced == null && plain == null) continue
                out.add(
                    LrclibResult(
                        trackName = obj.optString("trackName", ""),
                        artistName = obj.optString("artistName", ""),
                        syncedLyrics = synced,
                        plainLyrics = plain
                    )
                )
            }
            // Prefer synced lyrics first
            out.sortedByDescending { !it.syncedLyrics.isNullOrBlank() }
        }
    }

    private fun cleanSearchTitle(raw: String): String {
        return raw
            .replace(Regex("""\s*[\(\[](?:official|lyric|lyrics|audio|video|hd|4k|visualizer|clean|explicit|remix|feat\.?[^)\]]*|ft\.?[^)\]]*)[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*-\s*(?:official|audio|lyric).*""", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { raw }
    }

    private fun cleanSearchArtist(raw: String): String {
        return raw
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }
}
