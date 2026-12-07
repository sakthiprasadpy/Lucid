package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.TrackEntity
import com.example.domain.formatTime
import com.example.ui.CleanCutUiState
import com.example.ui.NowPlayingPane
import com.example.ui.components.EqualizerBadge
import com.example.ui.components.SpinningVinylDisc
import com.example.ui.components.StoryRingAvatar
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.CleanCutColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun HomeScreen(
    state: CleanCutUiState,
    onImportAudio: () -> Unit,
    onGoToSearch: () -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onOpenCleanCut: (TrackEntity) -> Unit,
    onOpenPlayer: (TrackEntity) -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    bottomPadding: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    var pendingDeleteTrack by remember { mutableStateOf<TrackEntity?>(null) }

    val storyTracks = remember(state.tracks) {
        state.tracks.sortedByDescending { maxOf(it.lastPlayedAt, it.addedAt) }.take(15)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        // Stories strip
        item(key = "stories_strip") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "story_add") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onImportAudio)
                            .testTag("story_add_song")
                    ) {
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = CleanCutColors.TextMuted,
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = stringResource(R.string.cd_add_song),
                                tint = CleanCutColors.AccentBlue,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add file",
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanCutColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                items(storyTracks, key = { "story_${it.id}" }) { track ->
                    val isNow = state.currentTrack?.id == track.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPlayTrack(track) }
                            .testTag("story_track_${track.id}")
                    ) {
                        StoryRingAvatar(
                            title = track.title,
                            seed = track.id,
                            localCoverPath = track.localCoverPath,
                            coverUrl = track.coverUrl,
                            size = 64.dp,
                            isActive = isNow,
                            isPlaying = state.isPlaying
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isNow) CleanCutColors.TextPrimary else CleanCutColors.TextMuted,
                            fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
        }

        // Empty Hero State
        if (state.tracks.isEmpty()) {
            item(key = "empty_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    SpinningVinylDisc(
                        title = "CC",
                        seed = "clean_cut_empty",
                        localCoverPath = null,
                        coverUrl = null,
                        isPlaying = true,
                        size = 134.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.empty_home_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = CleanCutColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.empty_home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CleanCutColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onImportAudio,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CleanCutColors.AccentBlue,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("empty_import_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_import_audio),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = onGoToSearch,
                            shape = CircleShape,
                            border = androidx.compose.foundation.BorderStroke(1.dp, CleanCutColors.Hairline),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("empty_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = CleanCutColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_search_music),
                                color = CleanCutColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            // Feed posts (X-style post layout + IG 16:10 media card)
            items(state.tracks, key = { it.id }) { track ->
                val isNow = state.currentTrack?.id == track.id
                FeedTrackPost(
                    track = track,
                    isNow = isNow,
                    isPlaying = isNow && state.isPlaying,
                    onPlayToggle = { onPlayTrack(track) },
                    onOpenPlayer = { onOpenPlayer(track) },
                    onOpenCleanCut = { onOpenCleanCut(track) },
                    onToggleLike = { onToggleLike(track) },
                    onRequestDelete = { pendingDeleteTrack = track }
                )
            }
        }
    }

    pendingDeleteTrack?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTrack = null },
            containerColor = CleanCutColors.SurfaceElevated,
            title = { Text("Remove song from device?") },
            text = {
                Text(
                    "\"${toDelete.title}\" and its saved clean clips will be removed from this device.",
                    color = CleanCutColors.TextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTrack(toDelete)
                        pendingDeleteTrack = null
                    }
                ) {
                    Text("Remove", color = CleanCutColors.FlagCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTrack = null }) {
                    Text("Cancel", color = CleanCutColors.TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun FeedTrackPost(
    track: TrackEntity,
    isNow: Boolean,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenCleanCut: () -> Unit,
    onToggleLike: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val heartScale by animateFloatAsState(
        targetValue = if (track.liked) 1.15f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "heart_pop"
    )

    val captionText = when {
        track.lyricsJson.isBlank() -> "Saved offline · Open Clean Cut to scan lyrics"
        track.flaggedCount == 0 -> "Clean track · 0 flagged lyric lines"
        track.flaggedCount == 1 -> "1 explicit line detected · Clean cuts ready"
        else -> "${track.flaggedCount} explicit lines detected · Clean cuts ready"
    }
    val captionColor = when {
        track.lyricsJson.isBlank() -> CleanCutColors.TextMuted
        track.flaggedCount == 0 -> CleanCutColors.CleanEmerald
        else -> CleanCutColors.PickGold
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feed_post_${track.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left avatar column
            StoryRingAvatar(
                title = track.title,
                seed = track.id,
                localCoverPath = track.localCoverPath,
                coverUrl = track.coverUrl,
                size = 48.dp,
                isActive = isNow,
                isPlaying = isPlaying,
                modifier = Modifier.clickable(onClick = onOpenPlayer)
            )

            // Right content column
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CleanCutColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isNow) {
                        EqualizerBadge(isPlaying = isPlaying)
                    }
                }
                Text(
                    text = "${track.artist} · ${track.source.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = captionText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = captionColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 16:10 Media Artwork Card
                val cardShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .then(
                            if (isNow) {
                                Modifier.shadow(
                                    elevation = 16.dp,
                                    shape = cardShape,
                                    ambientColor = CleanCutColors.AccentBlue,
                                    spotColor = CleanCutColors.AccentBlue
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(cardShape)
                        .border(
                            width = if (isNow) 1.5.dp else 1.dp,
                            color = if (isNow) CleanCutColors.AccentBlue else CleanCutColors.Hairline,
                            shape = cardShape
                        )
                        .clickable(onClick = onOpenPlayer)
                ) {
                    TrackArtwork(
                        title = track.title,
                        seed = track.id,
                        localCoverPath = track.localCoverPath,
                        coverUrl = track.coverUrl,
                        shape = cardShape,
                        monogramSize = 54.sp,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Duration chip bottom-left
                    if (track.durationSec > 0.0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.68f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = formatTime(track.durationSec),
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    // Frosted Play/Pause button bottom-right
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            .clickable(onClick = onPlayToggle)
                            .testTag("feed_play_${track.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Action Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenCleanCut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("feed_cut_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCut,
                            contentDescription = stringResource(R.string.cd_clean_cut),
                            tint = CleanCutColors.PickGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("feed_like_${track.id}")
                    ) {
                        Icon(
                            imageVector = if (track.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (track.liked) stringResource(R.string.cd_unlike) else stringResource(R.string.cd_like),
                            tint = if (track.liked) CleanCutColors.HeartMagenta else CleanCutColors.TextMuted,
                            modifier = Modifier
                                .size(21.dp)
                                .scale(heartScale)
                        )
                    }

                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("feed_delete_${track.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = CleanCutColors.TextMuted,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
    }
}
