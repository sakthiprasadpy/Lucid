package com.example.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object LyricsEngine {

    private val lrcTagRegex = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    // Word-boundary profanity & explicit language detector with suffix awareness
    private val profanityRegex = Regex(
        pattern = """\b(?:f+u+c+k+(?:in[g']?|ed|er|ers|s|a)?|m+o+t+h+e+r+f+u+c+k+(?:er|ers|in[g']?)?|s+h+i+t+(?:ty|s|tin[g']?|ted|head)?|b+i+t+c+h+(?:es|in[g']?|y|ed)?|a+s+s+h+o+l+e+s?|b+a+s+t+a+r+d+s?|c+u+n+t+s?|d+i+c+k+(?:s|head|heads)?|c+o+c+k+(?:s|sucker)?|p+u+s+s+y|p+u+s+s+i+e+s|w+h+o+r+e+s?|s+l+u+t+s?|d+a+m+n+(?:ed|it)?|g+o+d+d+a+m+n+|b+u+l+l+s+h+i+t+|h+o+e+s|n+i+g+g+(?:a+s?|e+r+s?)|f+a+g+(?:s|g+o+t+s?)?|r+e+t+a+r+d+(?:ed|s)?|p+i+s+s+(?:ed|in[g']?)?|c+r+a+p+|t+i+t+t+(?:y|ies)|t+i+t+s|b+o+o+b+s|c+u+m+(?:min[g']?)?|j+i+z+z+|w+a+n+k+(?:er|ers)?|t+w+a+t+s?|p+r+i+c+k+s?|s+c+r+e+w+e+d|f\*+k|s\*+t|b\*+h|n\*+a)\b""",
        option = RegexOption.IGNORE_CASE
    )

    fun containsProfanity(text: String): Boolean {
        if (text.isBlank()) return false
        return profanityRegex.containsMatchIn(text)
    }

    fun parseLyrics(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val timed = mutableListOf<Pair<Double, String>>()
        val rawLines = raw.lines()
        var hasAnyTimestamp = false

        for (rawLine in rawLines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) continue
            val matches = lrcTagRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                hasAnyTimestamp = true
                val text = lrcTagRegex.replace(trimmed, "").trim()
                if (text.isEmpty()) continue
                for (m in matches) {
                    val mins = m.groupValues[1].toIntOrNull() ?: 0
                    val secs = m.groupValues[2].toIntOrNull() ?: 0
                    val fracStr = m.groupValues[3]
                    val frac = when (fracStr.length) {
                        1 -> (fracStr.toDoubleOrNull() ?: 0.0) / 10.0
                        2 -> (fracStr.toDoubleOrNull() ?: 0.0) / 100.0
                        3 -> (fracStr.toDoubleOrNull() ?: 0.0) / 1000.0
                        else -> 0.0
                    }
                    timed.add((mins * 60.0 + secs + frac) to text)
                }
            }
        }

        if (hasAnyTimestamp && timed.isNotEmpty()) {
            return timed.sortedBy { it.first }.mapIndexed { idx, (time, text) ->
                LyricLine(
                    id = idx,
                    timeSec = time,
                    text = text,
                    flagged = containsProfanity(text),
                    manualOverride = false
                )
            }
        }

        // Plain untimed lyrics
        return rawLines
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("[") }
            .mapIndexed { idx, text ->
                LyricLine(
                    id = idx,
                    timeSec = null,
                    text = text,
                    flagged = containsProfanity(text),
                    manualOverride = false
                )
            }
    }

    fun toRawText(lines: List<LyricLine>): String {
        return lines.joinToString("\n") { line ->
            val t = line.timeSec
            if (t != null) {
                val mins = (t / 60).toInt()
                val secs = t - mins * 60
                "[%02d:%05.2f] %s".format(mins, secs, line.text)
            } else {
                line.text
            }
        }
    }

    fun getLineEndSec(lines: List<LyricLine>, index: Int, durationSec: Double): Double {
        val start = lines[index].timeSec ?: return 0.0
        for (j in (index + 1) until lines.size) {
            val nextT = lines[j].timeSec
            if (nextT != null && nextT > start) {
                return min(nextT, start + 6.5)
            }
        }
        return min(if (durationSec > 0) durationSec else start + 4.5, start + 4.5)
    }

    fun activeLineIndex(lines: List<LyricLine>, currentSec: Double): Int {
        var active = -1
        for (i in lines.indices) {
            val t = lines[i].timeSec ?: continue
            if (t <= currentSec + 0.12) {
                active = i
            } else {
                break
            }
        }
        return active
    }

    fun evaluateWindow(
        lines: List<LyricLine>,
        startSec: Double,
        endSec: Double,
        durationSec: Double
    ): ClipVerdict {
        val timedIndices = lines.indices.filter { lines[it].timeSec != null }
        if (timedIndices.isEmpty()) return ClipVerdict.NoTimedLyrics

        val inWindow = mutableListOf<LyricLine>()
        val flagged = mutableListOf<LyricLine>()

        for (i in timedIndices) {
            val line = lines[i]
            val lineStart = line.timeSec ?: continue
            val lineEnd = getLineEndSec(lines, i, durationSec)
            // Overlaps [startSec, endSec]
            if (lineEnd > startSec + 0.15 && lineStart < endSec - 0.15) {
                inWindow.add(line)
                if (line.flagged) {
                    flagged.add(line)
                }
            }
        }

        return if (flagged.isEmpty()) {
            ClipVerdict.Clean(inWindow)
        } else {
            ClipVerdict.Flagged(flagged, inWindow)
        }
    }

    fun suggestCleanCuts(
        lines: List<LyricLine>,
        durationSec: Double,
        clipLengthSec: Double,
        maxResults: Int = 5
    ): List<CleanSuggestion> {
        if (durationSec <= 2.0) return emptyList()
        val effectiveLen = min(clipLengthSec, durationSec).coerceAtLeast(5.0)
        val timedIndices = lines.indices.filter { lines[it].timeSec != null }
        if (timedIndices.isEmpty()) return emptyList()

        // Build forbidden intervals around flagged lines (with 0.6s guard)
        val badIntervals = timedIndices
            .filter { lines[it].flagged }
            .map { i ->
                val s = (lines[i].timeSec!! - 0.6).coerceAtLeast(0.0)
                val e = (getLineEndSec(lines, i, durationSec) + 0.6).coerceAtMost(durationSec)
                s to e
            }

        // Candidate start positions: clean lyric line starts + regular grid every 3 seconds
        val candidateStarts = mutableSetOf<Double>()
        for (i in timedIndices) {
            val t = lines[i].timeSec ?: continue
            if (!lines[i].flagged && t + effectiveLen <= durationSec + 0.5) {
                candidateStarts.add(t.coerceIn(0.0, max(0.0, durationSec - effectiveLen)))
            }
        }
        var t = 0.0
        while (t <= durationSec - effectiveLen) {
            candidateStarts.add(t)
            t += 3.0
        }

        data class ScoredCandidate(
            val start: Double,
            val end: Double,
            val lineCount: Int,
            val preview: String,
            val score: Double
        )

        val scored = mutableListOf<ScoredCandidate>()
        for (start in candidateStarts) {
            val end = min(durationSec, start + effectiveLen)
            if (end - start < effectiveLen * 0.85) continue

            val hitsBad = badIntervals.any { (bs, be) -> be > start && bs < end }
            if (hitsBad) continue

            val windowLines = timedIndices.mapNotNull { i ->
                val line = lines[i]
                val ls = line.timeSec ?: return@mapNotNull null
                if (ls >= start - 0.1 && ls < end - 0.3) line else null
            }

            // Prefer sections with rich clean lyrics (like choruses/verses) over empty tails
            val lyricDensityScore = windowLines.size * 10.0
            val middleBonus = if (start > durationSec * 0.1 && end < durationSec * 0.92) 6.0 else 0.0
            val preview = windowLines.firstOrNull()?.text ?: "Instrumental clean section"
            scored.add(
                ScoredCandidate(
                    start = start,
                    end = end,
                    lineCount = windowLines.size,
                    preview = preview,
                    score = lyricDensityScore + middleBonus
                )
            )
        }

        // Pick diverse non-overlapping top suggestions
        val selected = mutableListOf<CleanSuggestion>()
        for (cand in scored.sortedByDescending { it.score }) {
            if (selected.size >= maxResults) break
            val tooClose = selected.any { abs(it.startSec - cand.start) < effectiveLen * 0.6 }
            if (!tooClose) {
                selected.add(
                    CleanSuggestion(
                        startSec = cand.start,
                        endSec = cand.end,
                        previewLine = cand.preview,
                        lineCount = cand.lineCount
                    )
                )
            }
        }

        return selected.sortedBy { it.startSec }
    }
}
