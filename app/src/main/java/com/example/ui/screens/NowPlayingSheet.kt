package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.ClipEntity
import com.example.domain.CleanSuggestion
import com.example.domain.RepeatMode
import com.example.domain.formatTime
import com.example.ui.CleanCutUiState
import com.example.ui.NowPlayingPane
import com.example.ui.components.AudioVisualizerCanvas
import com.example.ui.components.SpinningVinylDisc
import com.example.ui.theme.CleanCutColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun NowPlayingSheet(
    state: CleanCutUiState,
    onClose: () -> Unit,
    onSelectPane: (NowPlayingPane) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Double) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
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
    BackHandler(onBack = onClose)

    val track = state.currentTrack
    val ambientPalette = remember(track?.id) {
        CleanCutColors.coverGradientFor(track?.id ?: "default")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CleanCutColors.BgBlack)
    ) {
        // Ambient radial color glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ambientPalette.first().copy(alpha = 0.42f),
                        0.38f to ambientPalette[1].copy(alpha = 0.22f),
                        0.76f to CleanCutColors.BgBlack,
                        1.0f to CleanCutColors.BgBlack
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar: Close chevron + Player | Clean Cut tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("np_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_close_player),
                        tint = CleanCutColors.TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Row(modifier = Modifier.weight(1f)) {
                    SheetTabButton(
                        label = stringResource(R.string.tab_player),
                        selected = state.nowPlayingPane == NowPlayingPane.PLAYER,
                        onClick = { onSelectPane(NowPlayingPane.PLAYER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("np_tab_player")
                    )
                    SheetTabButton(
                        label = stringResource(R.string.tab_clean_cut),
                        selected = state.nowPlayingPane == NowPlayingPane.CLEAN_CUT,
                        onClick = { onSelectPane(NowPlayingPane.CLEAN_CUT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("np_tab_clean_cut")
                    )
                }

                Spacer(modifier = Modifier.width(48.dp))
            }

            if (state.nowPlayingPane == NowPlayingPane.PLAYER) {
                PlayerPaneContent(
                    state = state,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekTo = onSeekTo,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                    onToggleLike = onToggleLike,
                    onOpenCleanCut = { onSelectPane(NowPlayingPane.CLEAN_CUT) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                CleanCutPane(
                    state = state,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekTo = onSeekTo,
                    onSetClipStart = onSetClipStart,
                    onNudgeClipStart = onNudgeClipStart,
                    onSetClipLength = onSetClipLength,
                    onPreviewClip = onPreviewClip,
                    onApplySuggestion = onApplySuggestion,
                    onSaveClip = onSaveClip,
                    onExportClip = onExportClip,
                    onPreviewSavedClip = onPreviewSavedClip,
                    onDeleteSavedClip = onDeleteSavedClip,
                    onFetchLrclib = onFetchLrclib,
                    onSaveManualLyrics = onSaveManualLyrics,
                    onToggleLineFlag = onToggleLineFlag,
                    onToggleStampSync = onToggleStampSync,
                    onStampNextLine = onStampNextLine,
                    onClearTimestamps = onClearTimestamps,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SheetTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) Color.White else CleanCutColors.TextMuted
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(3.5.dp)
                .clip(CircleShape)
                .background(if (selected) CleanCutColors.AccentBlue else Color.Transparent)
        )
    }
}

@Composable
private fun PlayerPaneContent(
    state: CleanCutUiState,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Double) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenCleanCut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    val activeLine = state.activeLyricLine
    val isFlaggedNow = activeLine?.flagged == true

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }

    val duration = state.effectiveDuration.coerceAtLeast(1.0)
    val displayPos = if (isScrubbing) scrubValue * duration else state.positionSec
    val sliderPos = if (isScrubbing) scrubValue else (state.positionSec / duration).toFloat().coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // IG Notes Live Lyrics Thought-Bubble
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenCleanCut)
                .testTag("np_lyrics_bubble")
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 180.dp, max = 420.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CleanCutColors.NoteBubbleBg)
                    .border(
                        width = 2.dp,
                        color = if (isFlaggedNow) CleanCutColors.FlagCrimson else Color.Transparent,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val bubbleText = when {
                        activeLine != null -> activeLine.text
                        state.isLoadingLyrics -> "Fetching synced lyrics..."
                        state.currentLyrics.isNotEmpty() -> "♫ Listening..."
                        else -> "Tap to load synced lyrics & scan clean cuts"
                    }
                    AnimatedContent(
                        targetState = bubbleText,
                        transitionSpec = {
                            (fadeIn() + slideInVertically { it / 3 }) togetherWith fadeOut()
                        },
                        label = "lyric_line_anim"
                    ) { lineText ->
                        Text(
                            text = lineText,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = if (activeLine != null) 17.sp else 14.5.sp,
                            fontWeight = if (activeLine != null) FontWeight.Bold else FontWeight.Medium,
                            color = if (activeLine != null) CleanCutColors.NoteBubbleText else CleanCutColors.TextMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isFlaggedNow) "⚠ Flagged explicit line" else "♫ Clean Cut",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (isFlaggedNow) FontWeight.Bold else FontWeight.Normal,
                        color = if (isFlaggedNow) CleanCutColors.FlagCrimson else CleanCutColors.TextMuted
                    )
                }
            }
            // Thought bubble descending tail dots
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .offset(x = (-18).dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(CleanCutColors.NoteBubbleBg)
            )
            Box(
                modifier = Modifier
                    .padding(top = 3.dp)
                    .offset(x = (-28).dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(CleanCutColors.NoteBubbleBg)
            )
        }

        // Spinning Vinyl Stage
        SpinningVinylDisc(
            title = track.title,
            seed = track.id,
            localCoverPath = track.localCoverPath,
            coverUrl = track.coverUrl,
            isPlaying = state.isPlaying,
            size = 216.dp,
            modifier = Modifier.padding(vertical = 2.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Meta row: Title + Artist + Heart
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = CleanCutColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CleanCutColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleLike,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("np_like_button")
            ) {
                Icon(
                    imageVector = if (track.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (track.liked) stringResource(R.string.cd_unlike) else stringResource(R.string.cd_like),
                    tint = if (track.liked) CleanCutColors.HeartMagenta else CleanCutColors.TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Real-time Audio Visualizer
        AudioVisualizerCanvas(
            isPlaying = state.isPlaying,
            positionSec = state.positionSec,
            seed = track.id
        )

        // Seek Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = formatTime(displayPos),
                fontFamily = MonoFontFamily,
                fontSize = 12.sp,
                color = CleanCutColors.TextMuted
            )
            Slider(
                value = sliderPos,
                onValueChange = {
                    isScrubbing = true
                    scrubValue = it
                },
                onValueChangeFinished = {
                    isScrubbing = false
                    onSeekTo(scrubValue * duration)
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = CleanCutColors.AccentBlue,
                    inactiveTrackColor = Color(0xFF3A3D41)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("np_seek_slider")
            )
            Text(
                text = formatTime(state.effectiveDuration),
                fontFamily = MonoFontFamily,
                fontSize = 12.sp,
                color = CleanCutColors.TextMuted
            )
        }

        // Transport Controls Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("np_shuffle_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Shuffle,
                    contentDescription = stringResource(R.string.cd_shuffle),
                    tint = if (state.shuffleEnabled) CleanCutColors.AccentBlue else CleanCutColors.TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }

            IconButton(
                onClick = onPrevious,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("np_prev_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(R.string.cd_prev),
                    tint = CleanCutColors.TextPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("np_play_pause_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                    tint = Color.Black,
                    modifier = Modifier.size(34.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("np_next_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = CleanCutColors.TextPrimary,
                    modifier = Modifier.size(32.dp)
                )
            }

            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("np_repeat_button")
            ) {
                Icon(
                    imageVector = if (state.repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                    contentDescription = stringResource(R.string.cd_repeat),
                    tint = if (state.repeatMode != RepeatMode.OFF) CleanCutColors.AccentBlue else CleanCutColors.TextMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Footer: Saved chip + Clean Cut shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = CleanCutColors.CleanEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Saved on device",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.CleanEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onOpenCleanCut,
                shape = CircleShape,
                border = BorderStroke(1.dp, CleanCutColors.PickGold.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("np_open_clean_cut")
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCut,
                    contentDescription = null,
                    tint = CleanCutColors.PickGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Clean Cut",
                    color = CleanCutColors.PickGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
