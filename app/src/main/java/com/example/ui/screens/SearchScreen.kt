package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.TrackEntity
import com.example.domain.OnlineTrackResult
import com.example.domain.SearchSource
import com.example.domain.formatTime
import com.example.ui.CleanCutUiState
import com.example.ui.components.TrackArtwork
import com.example.ui.theme.CleanCutColors
import com.example.ui.theme.MonoFontFamily

@Composable
fun SearchScreen(
    state: CleanCutUiState,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onPlayLocalTrack: (TrackEntity) -> Unit,
    onSelectOnlineTrack: (OnlineTrackResult) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val trimmed = state.searchQuery.trim().lowercase()

    val localMatches = remember(state.tracks, trimmed) {
        if (trimmed.isBlank()) emptyList()
        else state.tracks.filter {
            it.title.lowercase().contains(trimmed) || it.artist.lowercase().contains(trimmed)
        }
    }

    val savedExternalIds = remember(state.tracks) {
        state.tracks.mapNotNull { it.externalId }.toSet()
    }

    val sourceHint = when {
        !state.isOnline -> "Offline · searching saved songs on this device only"
        state.helperServerReachable == true -> "Connected to Helper Server (YouTube search + download)"
        else -> "Searching Audius catalog · Configure Helper Server in On device for YouTube"
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sticky Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CleanCutColors.BgBlack)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        color = CleanCutColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = CleanCutColors.TextMuted
                    )
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = CleanCutColors.TextMuted
                            )
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CleanCutColors.SurfaceDark,
                    unfocusedContainerColor = CleanCutColors.SurfaceDark,
                    focusedBorderColor = CleanCutColors.AccentBlue,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = CleanCutColors.TextPrimary,
                    unfocusedTextColor = CleanCutColors.TextPrimary,
                    cursorColor = CleanCutColors.AccentBlue
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        focusManager.clearFocus()
                        onSearchSubmit()
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_input")
            )

            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSearchSubmit()
                },
                enabled = state.searchQuery.isNotBlank() && !state.isSearching,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CleanCutColors.AccentBlue,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 18.dp),
                modifier = Modifier
                    .height(50.dp)
                    .testTag("search_submit_button")
            ) {
                Text(
                    text = stringResource(R.string.search_button),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = sourceHint,
            style = MaterialTheme.typography.bodySmall,
            color = CleanCutColors.TextMuted,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding)
        ) {
            if (localMatches.isNotEmpty()) {
                item(key = "sec_local") {
                    SectionHeader(
                        title = "On this device",
                        subtitle = "${localMatches.size} saved"
                    )
                }
                items(localMatches, key = { "loc_${it.id}" }) { track ->
                    SearchLocalRow(
                        track = track,
                        onClick = { onPlayLocalTrack(track) }
                    )
                }
            }

            if (state.isSearching) {
                item(key = "search_loading") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = CleanCutColors.AccentBlue,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Searching catalog...",
                            color = CleanCutColors.TextMuted
                        )
                    }
                }
            }

            if (state.onlineResults.isNotEmpty()) {
                item(key = "sec_online") {
                    SectionHeader(
                        title = if (state.lastSearchSource == SearchSource.HELPER_SERVER) {
                            "YouTube via Helper Server"
                        } else {
                            "Audius Catalog"
                        },
                        subtitle = "Tap to save offline & play"
                    )
                }
                items(state.onlineResults, key = { "web_${it.externalId}" }) { item ->
                    val alreadySaved = item.externalId in savedExternalIds
                    SearchOnlineRow(
                        item = item,
                        alreadySaved = alreadySaved,
                        enabled = state.downloadingLabel == null,
                        onClick = { onSelectOnlineTrack(item) }
                    )
                }
            } else if (!state.isSearching && state.searchError != null) {
                item(key = "search_error") {
                    Text(
                        text = state.searchError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CleanCutColors.TextMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                    )
                }
            } else if (!state.isSearching && trimmed.isBlank()) {
                item(key = "search_suggestions") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        Text(
                            text = "Try searching",
                            style = MaterialTheme.typography.titleMedium,
                            color = CleanCutColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val quickQueries = listOf("lofi beats", "synthwave", "chill hop", "acoustic guitar", "ambient piano")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            quickQueries.take(3).forEach { chip ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(1.dp, CleanCutColors.Hairline, CircleShape)
                                        .clickable {
                                            onQueryChange(chip)
                                            onSearchSubmit()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CleanCutColors.TextPrimary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            quickQueries.drop(3).forEach { chip ->
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .border(1.dp, CleanCutColors.Hairline, CircleShape)
                                        .clickable {
                                            onQueryChange(chip)
                                            onSearchSubmit()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CleanCutColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = CleanCutColors.TextPrimary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = CleanCutColors.TextMuted
        )
    }
}

@Composable
private fun SearchLocalRow(
    track: TrackEntity,
    onClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TrackArtwork(
                title = track.title,
                seed = track.id,
                localCoverPath = track.localCoverPath,
                coverUrl = track.coverUrl,
                shape = RoundedCornerShape(10.dp),
                monogramSize = 18.sp,
                modifier = Modifier.size(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = CleanCutColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · ${formatTime(track.durationSec)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SavedBadge()
        }
        HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
    }
}

@Composable
private fun SearchOnlineRow(
    item: OnlineTrackResult,
    alreadySaved: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("search_result_${item.externalId}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TrackArtwork(
                title = item.title,
                seed = item.externalId,
                localCoverPath = null,
                coverUrl = item.thumbUrl,
                shape = RoundedCornerShape(10.dp),
                monogramSize = 18.sp,
                modifier = Modifier.size(52.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = CleanCutColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val durStr = item.durationSec?.let { " · ${formatTime(it)}" } ?: ""
                Text(
                    text = "${item.artist}$durStr",
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (alreadySaved) {
                SavedBadge()
            } else {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Save offline",
                    tint = CleanCutColors.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
    }
}

@Composable
private fun SavedBadge() {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .border(1.dp, CleanCutColors.CleanEmerald.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = CleanCutColors.CleanEmerald,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "Saved",
            fontFamily = MonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = CleanCutColors.CleanEmerald
        )
    }
}
