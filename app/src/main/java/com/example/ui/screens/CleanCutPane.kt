package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ClipEntity
import com.example.domain.CleanSuggestion
import com.example.domain.ClipVerdict
import com.example.domain.LyricLine
import com.example.domain.LyricsEngine
import com.example.domain.formatTime
import com.example.ui.CleanCutUiState
import com.example.ui.components.CleanCutTimeline
import com.example.ui.theme.CleanCutColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun CleanCutPane(
    state: CleanCutUiState,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Double) -> Unit,
    onSetClipStart: (Double) -> Unit,
    onNudgeClipStart: (Double) -> Unit,
    onSetClipLength: (Double) -> Unit,
    onPreviewClip: () -> Unit,
    onApplySuggestion: (CleanSuggestion) -> Unit,
    onSaveClip: () -> Unit,
    onExportClip: (Double, Double) -> Unit,
    onPreviewSavedClip: (ClipEntity) -> Unit,
    onDeleteSavedClip: (Long) -> Unit,
    onFetchLrclib: (String?) -> Unit,
    onSaveManualLyrics: (String) -> Unit,
    onToggleLineFlag: (Int) -> Unit,
    onToggleStampSync: () -> Unit,
    onStampNextLine: () -> Unit,
    onClearTimestamps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    var showPasteDialog by remember { mutableStateOf(false) }
    var showLrclibDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Intro + Mini Transport
        Column {
            Text(
                text = "Clean Cut",
                style = MaterialTheme.typography.headlineMedium,
                color = CleanCutColors.TextPrimary
            )
            Text(
                text = "Drag the golden window to find a profanity-free clip, preview it, or export audio.",
                style = MaterialTheme.typography.bodySmall,
                color = CleanCutColors.TextMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("cc_play_pause"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (state.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = CleanCutColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatTime(state.positionSec)} / ${formatTime(state.effectiveDuration)}",
                        fontFamily = MonoFontFamily,
                        fontSize = 13.sp,
                        color = CleanCutColors.TextMuted
                    )
                }
                OutlinedButton(
                    onClick = onPreviewClip,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CleanCutColors.PickGold),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("cc_preview_clip")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = CleanCutColors.PickGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Preview",
                        color = CleanCutColors.PickGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Timeline Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(16.dp))
                .background(CleanCutColors.BgBlack)
                .padding(14.dp)
        ) {
            CleanCutTimeline(
                lyrics = state.currentLyrics,
                durationSec = state.effectiveDuration,
                positionSec = state.positionSec,
                clipStartSec = state.clipStartSec,
                clipEndSec = state.clipEndSec,
                onMoveClipStart = onSetClipStart,
                modifier = Modifier.testTag("cc_timeline")
            )

            // Legend
            Row(
                modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = CleanCutColors.CleanEmerald, label = "Clean")
                LegendDot(color = CleanCutColors.FlagCrimson, label = "Flagged")
                LegendDot(color = CleanCutColors.PickGold, label = "Clip window")
            }

            // Clip length chips
            val presets = listOf(15.0, 30.0, 45.0, 60.0)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                presets.forEach { preset ->
                    val selected = kotlin.math.abs(state.clipLengthSec - preset) < 0.5
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) CleanCutColors.TextPrimary else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) CleanCutColors.TextPrimary else CleanCutColors.Hairline,
                                CircleShape
                            )
                            .clickable { onSetClipLength(preset) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("cc_preset_${preset.toInt()}s")
                    ) {
                        Text(
                            text = "${preset.toInt()}s",
                            fontFamily = MonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.Black else CleanCutColors.TextPrimary
                        )
                    }
                }
            }

            // Exact Range + Nudge row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${formatTime(state.clipStartSec)} – ${formatTime(state.clipEndSec)}",
                    fontFamily = MonoFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = CleanCutColors.TextPrimary
                )
                Text(
                    text = "${(state.clipEndSec - state.clipStartSec).toInt()}s cut",
                    fontFamily = MonoFontFamily,
                    fontSize = 13.sp,
                    color = CleanCutColors.PickGold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-5.0 to "-5s", -1.0 to "-1s", 1.0 to "+1s", 5.0 to "+5s").forEach { (delta, label) ->
                    OutlinedButton(
                        onClick = { onNudgeClipStart(delta) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CleanCutColors.Hairline),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    ) {
                        Text(
                            text = label,
                            fontFamily = MonoFontFamily,
                            fontSize = 12.5.sp,
                            color = CleanCutColors.TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Verdict Banner
            VerdictCard(verdict = state.clipVerdict)

            Spacer(modifier = Modifier.height(10.dp))

            // Save + Export Audio buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveClip,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CleanCutColors.Hairline),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("cc_save_clip")
                ) {
                    Icon(
                        imageVector = Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        tint = CleanCutColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save clip", color = CleanCutColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { onExportClip(state.clipStartSec, state.clipEndSec) },
                    enabled = !state.isExportingClip,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CleanCutColors.AccentBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("cc_export_clip")
                ) {
                    if (state.isExportingClip) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isExportingClip) "Exporting..." else "Export audio",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Smart Clean Suggestions Card
        if (state.cleanSuggestions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(16.dp))
                    .background(CleanCutColors.BgBlack)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Clean cut suggestions",
                    style = MaterialTheme.typography.titleMedium,
                    color = CleanCutColors.TextPrimary
                )
                state.cleanSuggestions.forEachIndexed { idx, sug ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(12.dp))
                            .clickable { onApplySuggestion(sug) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("cc_suggestion_$idx"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${formatTime(sug.startSec)} – ${formatTime(sug.endSec)}",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = CleanCutColors.CleanEmerald
                            )
                            Text(
                                text = sug.previewLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = CleanCutColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${sug.lineCount} lines",
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            color = CleanCutColors.TextMuted
                        )
                    }
                }
            }
        }

        // Lyrics & Sync Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(16.dp))
                .background(CleanCutColors.BgBlack)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lyrics & flags",
                    style = MaterialTheme.typography.titleMedium,
                    color = CleanCutColors.TextPrimary
                )
                if (state.isLoadingLyrics) {
                    CircularProgressIndicator(
                        color = CleanCutColors.AccentBlue,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Lyric toolbar actions
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { showLrclibDialog = true },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CleanCutColors.Hairline),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("cc_fetch_lyrics")
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = CleanCutColors.TextPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("LRCLIB", fontSize = 12.5.sp, color = CleanCutColors.TextPrimary, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showPasteDialog = true },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CleanCutColors.Hairline),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag("cc_paste_lyrics")
                ) {
                    Icon(Icons.Outlined.EditNote, contentDescription = null, modifier = Modifier.size(16.dp), tint = CleanCutColors.TextPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Paste", fontSize = 12.5.sp, color = CleanCutColors.TextPrimary, maxLines = 1)
                }
                if (state.currentLyrics.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onToggleStampSync,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (state.stampSyncMode) CleanCutColors.PickGold else CleanCutColors.Hairline
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("cc_sync_mode")
                    ) {
                        Icon(
                            Icons.Filled.TouchApp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (state.stampSyncMode) CleanCutColors.PickGold else CleanCutColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Sync",
                            fontSize = 12.5.sp,
                            color = if (state.stampSyncMode) CleanCutColors.PickGold else CleanCutColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Tap-to-stamp sync box
            if (state.stampSyncMode && state.currentLyrics.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, CleanCutColors.PickGold, RoundedCornerShape(14.dp))
                        .background(CleanCutColors.PickGold.copy(alpha = 0.08f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tap-to-stamp sync · play the song and tap Stamp as each line begins.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanCutColors.PickGold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onStampNextLine,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CleanCutColors.PickGold,
                                contentColor = CleanCutColors.OnPickDark
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("cc_stamp_button")
                        ) {
                            Text(
                                text = "Stamp (${formatTime(state.positionSec)})",
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onClearTimestamps,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CleanCutColors.Hairline),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Reset stamps", tint = CleanCutColors.TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (state.currentLyrics.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Lyrics, contentDescription = null, tint = CleanCutColors.TextMuted)
                    Text(
                        text = "No lyrics loaded yet. Tap LRCLIB to fetch synced lyrics automatically or Paste your own.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanCutColors.TextMuted
                    )
                }
            } else {
                val flaggedCount = state.currentLyrics.count { it.flagged }
                Text(
                    text = "${state.currentLyrics.size} lines · $flaggedCount flagged · tap a line to seek or tap OK/Flag to override",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(14.dp))
                        .background(CleanCutColors.BgBlack)
                        .verticalScroll(rememberScrollState())
                ) {
                    val activeIdx = state.activeLyricIndex
                    val nextStampIdx = if (state.stampSyncMode) state.nextUnstampedIndex else -1

                    state.currentLyrics.forEachIndexed { idx, line ->
                        val lineT = line.timeSec
                        val inClip = if (lineT != null) {
                            val lineEnd = LyricsEngine.getLineEndSec(state.currentLyrics, idx, state.effectiveDuration)
                            lineEnd > state.clipStartSec + 0.15 && lineT < state.clipEndSec - 0.15
                        } else {
                            false
                        }
                        LyricLineRow(
                            line = line,
                            inClip = inClip,
                            isNow = idx == activeIdx,
                            isNextStamp = idx == nextStampIdx,
                            onSeek = { lineT?.let(onSeekTo) },
                            onToggleFlag = { onToggleLineFlag(idx) }
                        )
                        if (idx < state.currentLyrics.lastIndex) {
                            HorizontalDivider(color = CleanCutColors.Hairline.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }

        // Saved Clips Card
        if (state.currentTrackClips.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(16.dp))
                    .background(CleanCutColors.BgBlack)
                    .padding(14.dp)
            ) {
                Text(
                    text = "Saved clips (${state.currentTrackClips.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = CleanCutColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                state.currentTrackClips.forEachIndexed { idx, clip ->
                    if (idx > 0) HorizontalDivider(color = CleanCutColors.Hairline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${formatTime(clip.startSec)} – ${formatTime(clip.endSec)}",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = CleanCutColors.TextPrimary
                                )
                                if (clip.isClean) {
                                    Text(
                                        text = "CLEAN",
                                        fontFamily = MonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CleanCutColors.CleanEmerald
                                    )
                                }
                            }
                            Text(
                                text = clip.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = CleanCutColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onPreviewSavedClip(clip) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play),
                                tint = CleanCutColors.PickGold
                            )
                        }
                        IconButton(
                            onClick = { onExportClip(clip.startSec, clip.endSec) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.cd_share_clip),
                                tint = CleanCutColors.AccentBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onDeleteSavedClip(clip.id) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = CleanCutColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showPasteDialog) {
        var draft by remember(state.currentLyrics) {
            mutableStateOf(LyricsEngine.toRawText(state.currentLyrics))
        }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = CleanCutColors.SurfaceElevated,
            title = { Text("Paste or edit lyrics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Supports [mm:ss.xx] LRC timestamps or plain text lines (use Sync to tap timestamps).",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanCutColors.TextMuted
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("[00:12.50] Paste lyrics here...", color = CleanCutColors.TextMuted) },
                        minLines = 6,
                        maxLines = 10,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CleanCutColors.AccentBlue,
                            unfocusedBorderColor = CleanCutColors.Hairline,
                            focusedTextColor = CleanCutColors.TextPrimary,
                            unfocusedTextColor = CleanCutColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveManualLyrics(draft)
                        showPasteDialog = false
                    }
                ) {
                    Text("Save & scan", color = CleanCutColors.AccentBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel", color = CleanCutColors.TextMuted)
                }
            }
        )
    }

    if (showLrclibDialog) {
        var queryDraft by remember(track.id) {
            mutableStateOf(
                listOf(track.title, track.artist)
                    .filter { it.isNotBlank() && it != "Unknown Artist" }
                    .joinToString(" ")
            )
        }
        AlertDialog(
            onDismissRequest = { showLrclibDialog = false },
            containerColor = CleanCutColors.SurfaceElevated,
            title = { Text("Search LRCLIB lyrics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Search synced lyrics by track and artist name.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanCutColors.TextMuted
                    )
                    OutlinedTextField(
                        value = queryDraft,
                        onValueChange = { queryDraft = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CleanCutColors.AccentBlue,
                            unfocusedBorderColor = CleanCutColors.Hairline,
                            focusedTextColor = CleanCutColors.TextPrimary,
                            unfocusedTextColor = CleanCutColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onFetchLrclib(queryDraft.trim().takeIf { it.isNotBlank() })
                        showLrclibDialog = false
                    }
                ) {
                    Text("Fetch", color = CleanCutColors.AccentBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLrclibDialog = false }) {
                    Text("Cancel", color = CleanCutColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = CleanCutColors.TextMuted
        )
    }
}

@Composable
private fun VerdictCard(verdict: ClipVerdict) {
    val borderColor = when (verdict) {
        is ClipVerdict.Clean -> CleanCutColors.CleanEmerald
        is ClipVerdict.Flagged -> CleanCutColors.FlagCrimson
        ClipVerdict.NoTimedLyrics -> CleanCutColors.Hairline
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .background(borderColor.copy(alpha = 0.08f))
            .padding(12.dp)
            .testTag("cc_verdict_card")
    ) {
        when (verdict) {
            is ClipVerdict.Clean -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = CleanCutColors.CleanEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Clean cut! 0 explicit lines in this window.",
                        style = MaterialTheme.typography.titleSmall,
                        color = CleanCutColors.CleanEmerald
                    )
                }
            }
            is ClipVerdict.Flagged -> {
                Text(
                    text = "Flagged · ${verdict.flaggedLines.size} explicit line${if (verdict.flaggedLines.size == 1) "" else "s"} inside window",
                    style = MaterialTheme.typography.titleSmall,
                    color = CleanCutColors.FlagCrimson
                )
                Spacer(modifier = Modifier.height(4.dp))
                verdict.flaggedLines.take(3).forEach { line ->
                    Text(
                        text = "• ${line.timeSec?.let { formatTime(it) } ?: "--:--"}  ${line.text}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CleanCutColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ClipVerdict.NoTimedLyrics -> {
                Text(
                    text = "No timed lyrics yet — fetch from LRCLIB or paste & sync lyrics below to scan this window.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted
                )
            }
        }
    }
}

@Composable
private fun LyricLineRow(
    line: LyricLine,
    inClip: Boolean,
    isNow: Boolean,
    isNextStamp: Boolean,
    onSeek: () -> Unit,
    onToggleFlag: () -> Unit
) {
    val bgColor = when {
        inClip -> CleanCutColors.PickGold.copy(alpha = 0.11f)
        isNow -> CleanCutColors.SurfaceElevated
        else -> Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .clickable(enabled = line.timeSec != null, onClick = onSeek)
            .padding(end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Gold left selection bar when inside clip
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(44.dp)
                .background(if (inClip) CleanCutColors.PickGold else Color.Transparent)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = line.timeSec?.let { formatTime(it) } ?: "--:--",
            fontFamily = MonoFontFamily,
            fontSize = 12.sp,
            color = CleanCutColors.TextMuted,
            modifier = Modifier.width(44.dp)
        )
        Text(
            text = if (isNextStamp) "${line.text}  ← stamp" else line.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isNow || isNextStamp) FontWeight.Bold else FontWeight.Normal,
            color = when {
                line.flagged -> CleanCutColors.FlagCrimson
                isNextStamp -> CleanCutColors.PickGold
                else -> CleanCutColors.TextPrimary
            },
            textDecoration = if (line.flagged) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .border(
                    1.dp,
                    if (line.flagged) CleanCutColors.FlagCrimson else CleanCutColors.Hairline,
                    CircleShape
                )
                .clickable(onClick = onToggleFlag)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (line.flagged) "Flagged" else "OK",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (line.flagged) CleanCutColors.FlagCrimson else CleanCutColors.TextMuted
            )
        }
    }
}
