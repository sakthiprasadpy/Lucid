package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.TrackEntity
import com.example.domain.formatFileSize
import com.example.domain.formatTime
import com.example.ui.CleanCutUiState
import com.example.ui.LibraryFilter
import com.example.ui.components.EqualizerBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.CleanCutColors

@Composable
fun LibraryScreen(
    state: CleanCutUiState,
    onSelectFilter: (LibraryFilter) -> Unit,
    onPlayTrack: (TrackEntity) -> Unit,
    onOpenCleanCut: (TrackEntity) -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit,
    onSaveHelperServerUrl: (String) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val displayedTracks = remember(state.tracks, state.libraryFilter) {
        when (state.libraryFilter) {
            LibraryFilter.ALL -> state.tracks
            LibraryFilter.LIKED -> state.tracks.filter { it.liked }
        }
    }

    val totalBytes = remember(state.tracks) {
        state.tracks.sumOf { it.fileSizeBytes }
    }

    var helperExpanded by remember { mutableStateOf(false) }
    var serverUrlDraft by remember { mutableStateOf(state.helperServerUrl) }
    LaunchedEffect(state.helperServerUrl) {
        serverUrlDraft = state.helperServerUrl
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding)
    ) {
        // Header
        item(key = "lib_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = CleanCutColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.tracks.size} songs · ${formatFileSize(totalBytes)} cached · ${state.allClipsCount} saved clips",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Stored privately on this phone for instant offline playback and Clean Cut trimming.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted
                )
            }
        }

        // Saved / Liked Tabs
        item(key = "lib_tabs") {
            Row(modifier = Modifier.fillMaxWidth()) {
                LibraryTabButton(
                    label = stringResource(R.string.tab_saved),
                    selected = state.libraryFilter == LibraryFilter.ALL,
                    onClick = { onSelectFilter(LibraryFilter.ALL) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lib_tab_saved")
                )
                LibraryTabButton(
                    label = stringResource(R.string.tab_liked),
                    selected = state.libraryFilter == LibraryFilter.LIKED,
                    onClick = { onSelectFilter(LibraryFilter.LIKED) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lib_tab_liked")
                )
            }
            HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
        }

        // Track Rows
        if (displayedTracks.isEmpty()) {
            item(key = "lib_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.libraryFilter == LibraryFilter.LIKED) {
                            "No liked songs yet. Tap the heart on any track to keep it here."
                        } else {
                            "No saved songs yet. Tap + above to import an audio file or search online."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CleanCutColors.TextMuted
                    )
                }
            }
        } else {
            items(displayedTracks, key = { "lib_${it.id}" }) { track ->
                val isNow = state.currentTrack?.id == track.id
                LibraryTrackRow(
                    track = track,
                    isNow = isNow,
                    isPlaying = isNow && state.isPlaying,
                    onClick = { onPlayTrack(track) },
                    onCleanCut = { onOpenCleanCut(track) },
                    onToggleLike = { onToggleLike(track) },
                    onDelete = { onDeleteTrack(track) }
                )
            }
        }

        // Collapsible Helper Server Settings Card
        item(key = "helper_settings") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(16.dp))
                    .background(CleanCutColors.BgBlack)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { helperExpanded = !helperExpanded }
                        .padding(vertical = 4.dp)
                        .testTag("helper_server_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.helper_server_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = CleanCutColors.TextPrimary
                        )
                        val dotColor = when (state.helperServerReachable) {
                            true -> CleanCutColors.CleanEmerald
                            false -> CleanCutColors.TextMuted
                            null -> CleanCutColors.PickGold
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Icon(
                        imageVector = if (helperExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Toggle helper server settings",
                        tint = CleanCutColors.TextMuted
                    )
                }

                AnimatedVisibility(visible = helperExpanded) {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Text(
                            text = stringResource(R.string.helper_server_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = CleanCutColors.TextMuted
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = serverUrlDraft,
                                onValueChange = { serverUrlDraft = it },
                                placeholder = { Text("http://192.168.1.20:8000", color = CleanCutColors.TextMuted) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = CleanCutColors.BgBlack,
                                    unfocusedContainerColor = CleanCutColors.BgBlack,
                                    focusedBorderColor = CleanCutColors.AccentBlue,
                                    unfocusedBorderColor = CleanCutColors.Hairline,
                                    focusedTextColor = CleanCutColors.TextPrimary,
                                    unfocusedTextColor = CleanCutColors.TextPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("helper_server_input")
                            )
                            Button(
                                onClick = { onSaveHelperServerUrl(serverUrlDraft) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CleanCutColors.AccentBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("helper_server_save")
                            ) {
                                Text("Save", fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val statusText = when (state.helperServerReachable) {
                            true -> "Connected · YouTube search & download active"
                            false -> "Not reachable · Using Audius public catalog fallback"
                            null -> "Checking helper server..."
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.helperServerReachable == true) {
                                CleanCutColors.CleanEmerald
                            } else {
                                CleanCutColors.TextMuted
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) CleanCutColors.TextPrimary else CleanCutColors.TextMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(3.5.dp)
                .clip(CircleShape)
                .background(if (selected) CleanCutColors.AccentBlue else Color.Transparent)
        )
    }
}

@Composable
private fun LibraryTrackRow(
    track: TrackEntity,
    isNow: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onCleanCut: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(
                title = track.title,
                seed = track.id,
                localCoverPath = track.localCoverPath,
                coverUrl = track.coverUrl,
                shape = RoundedCornerShape(10.dp),
                monogramSize = 18.sp,
                modifier = Modifier.size(50.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isNow) CleanCutColors.AccentBlue else CleanCutColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isNow) {
                        EqualizerBadge(isPlaying = isPlaying)
                    }
                }
                Text(
                    text = "${track.artist} · ${formatTime(track.durationSec)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCleanCut, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Filled.ContentCut,
                    contentDescription = stringResource(R.string.cd_clean_cut),
                    tint = CleanCutColors.PickGold,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onToggleLike, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = if (track.liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (track.liked) stringResource(R.string.cd_unlike) else stringResource(R.string.cd_like),
                    tint = if (track.liked) CleanCutColors.HeartMagenta else CleanCutColors.TextMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete),
                    tint = CleanCutColors.TextMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
    }
}
