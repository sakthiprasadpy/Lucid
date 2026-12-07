package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

data class LyricLine(
    val id: Int,
    val timeSec: Double?,
    val text: String,
    val flagged: Boolean,
    val manualOverride: Boolean = false
)

enum class RepeatMode {
    OFF, ALL, ONE;

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

sealed class ClipVerdict {
    data object NoTimedLyrics : ClipVerdict()
    data class Clean(val linesInWindow: List<LyricLine>) : ClipVerdict()
    data class Flagged(
        val flaggedLines: List<LyricLine>,
        val linesInWindow: List<LyricLine>
    ) : ClipVerdict()
}

data class CleanSuggestion(
    val startSec: Double,
    val endSec: Double,
    val previewLine: String,
    val lineCount: Int
)

enum class SearchSource {
    HELPER_SERVER,
    AUDIUS
}

data class OnlineTrackResult(
    val externalId: String,
    val title: String,
    val artist: String,
    val durationSec: Double?,
    val thumbUrl: String?,
    val source: SearchSource,
    val streamUrl: String? = null
)

object LyricSerializer {
    fun encode(lines: List<LyricLine>): String {
        val arr = JSONArray()
        lines.forEach { line ->
            val obj = JSONObject()
            obj.put("id", line.id)
            if (line.timeSec != null) {
                obj.put("t", line.timeSec)
            } else {
                obj.put("t", JSONObject.NULL)
            }
            obj.put("tx", line.text)
            obj.put("f", line.flagged)
            obj.put("m", line.manualOverride)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(json: String?): List<LyricLine> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            val result = ArrayList<LyricLine>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val time = if (obj.isNull("t")) null else obj.optDouble("t")
                result.add(
                    LyricLine(
                        id = obj.optInt("id", i),
                        timeSec = time?.takeIf { !it.isNaN() },
                        text = obj.optString("tx", ""),
                        flagged = obj.optBoolean("f", false),
                        manualOverride = obj.optBoolean("m", false)
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}

fun formatTime(seconds: Double): String {
    val safe = seconds.coerceAtLeast(0.0).toInt()
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 100) "%.0f MB".format(mb) else "%.1f MB".format(mb)
}
