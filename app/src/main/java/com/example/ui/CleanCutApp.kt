package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.EqualizerBadge
import com.example.ui.components.TrackArtwork
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CleanCutColors
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun CleanCutApp(
    viewModel: CleanCutViewModel,
    onImportAudioClick: () -> Unit,
    onShareClipFile: (File, String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var toastText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Toast -> {
                    toastText = event.message
                }
                is UiEvent.ShareClipFile -> {
                    onShareClipFile(event.file, event.title)
                }
            }
        }
    }

    LaunchedEffect(toastText) {
        if (toastText != null) {
            delay(2600L)
            toastText = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CleanCutColors.BgBlack)
    ) {
        // Centered max-600dp responsive shell (mirrors clean-cut.html shell)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Sticky Top Bar
                TopBrandBar(
                    isOnline = state.isOnline,
                    onImportAudioClick = onImportAudioClick
                )

                val bottomSpace = if (state.currentTrack != null) 140.dp else 80.dp

                // Main Content Area
                Box(modifier = Modifier.weight(1f)) {
                    when (state.activeTab) {
                        MainTab.HOME -> HomeScreen(
                            state = state,
                            onImportAudio = onImportAudioClick,
                            onGoToSearch = { viewModel.selectTab(MainTab.SEARCH) },
                            onPlayTrack = { viewModel.playTrack(it, openSheet = false) },
                            onOpenCleanCut = { viewModel.playTrack(it, openSheet = true, pane = NowPlayingPane.CLEAN_CUT) },
                            onOpenPlayer = { viewModel.playTrack(it, openSheet = true, pane = NowPlayingPane.PLAYER) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onDeleteTrack = { viewModel.deleteTrack(it) },
                            bottomPadding = bottomSpace
                        )
                        MainTab.SEARCH -> SearchScreen(
                            state = state,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSearchSubmit = viewModel::performSearch,
                            onPlayLocalTrack = { viewModel.playTrack(it, openSheet = true) },
                            onSelectOnlineTrack = viewModel::selectOnlineResult,
                            bottomPadding = bottomSpace
                        )
                        MainTab.LIBRARY -> LibraryScreen(
                            state = state,
                            onSelectFilter = viewModel::selectLibraryFilter,
                            onPlayTrack = { viewModel.playTrack(it, openSheet = true) },
                            onOpenCleanCut = { viewModel.playTrack(it, openSheet = true, pane = NowPlayingPane.CLEAN_CUT) },
                            onToggleLike = { viewModel.toggleLike(it) },
                            onDeleteTrack = { viewModel.deleteTrack(it) },
                            onSaveHelperServerUrl = viewModel::saveHelperServerUrl,
                            bottomPadding = bottomSpace
                        )
                    }
                }
            }

            // Docked Bottom Stack: Mini Player + Bottom Navigation Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = state.currentTrack != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    state.currentTrack?.let { current ->
                        MiniPlayerBar(
                            title = current.title,
                            artist = current.artist,
                            seed = current.id,
                            localCoverPath = current.localCoverPath,
                            coverUrl = current.coverUrl,
                            isPlaying = state.isPlaying,
                            progress = if (state.effectiveDuration > 0.0) {
                                (state.positionSec / state.effectiveDuration).toFloat().coerceIn(0f, 1f)
                            } else 0f,
                            onOpen = { viewModel.openNowPlaying(NowPlayingPane.PLAYER) },
                            onTogglePlay = viewModel::togglePlayPause,
                            onNext = viewModel::playNext
                        )
                    }
                }

                CleanCutBottomNav(
                    activeTab = state.activeTab,
                    onSelectTab = viewModel::selectTab
                )
            }
        }

        // Now Playing Full-Screen Overlay Sheet
        AnimatedVisibility(
            visible = state.isNowPlayingOpen && state.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            NowPlayingSheet(
                state = state,
                onClose = viewModel::closeNowPlaying,
                onSelectPane = viewModel::selectNowPlayingPane,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onNext = viewModel::playNext,
                onPrevious = viewModel::playPrevious,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleLike = { state.currentTrack?.let(viewModel::toggleLike) },
                onSetClipStart = viewModel::setClipStart,
                onNudgeClipStart = viewModel::nudgeClipStart,
                onSetClipLength = viewModel::setClipLength,
                onPreviewClip = viewModel::previewCurrentClip,
                onApplySuggestion = viewModel::applySuggestion,
                onSaveClip = viewModel::saveCurrentClip,
                onExportClip = viewModel::exportAndShareClip,
                onPreviewSavedClip = viewModel::previewSavedClip,
                onDeleteSavedClip = viewModel::deleteSavedClip,
                onFetchLrclib = { q -> viewModel.fetchLyricsForCurrentTrack(customQuery = q, silent = false) },
                onSaveManualLyrics = viewModel::saveManualLyrics,
                onToggleLineFlag = viewModel::toggleLineFlag,
                onToggleStampSync = viewModel::toggleStampSyncMode,
                onStampNextLine = viewModel::stampNextLyricLine,
                onClearTimestamps = viewModel::clearLyricsTimestamps
            )
        }

        // Floating Download / Import Pill at top
        AnimatedVisibility(
            visible = state.downloadingLabel != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(CleanCutColors.SurfaceElevated)
                    .border(1.dp, CleanCutColors.Hairline, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = CleanCutColors.AccentBlue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = state.downloadingLabel.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Floating Toast Pill at bottom
        AnimatedVisibility(
            visible = toastText != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (state.isNowPlayingOpen) 28.dp else 132.dp,
                    start = 20.dp,
                    end = 20.dp
                )
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = toastText.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.Black,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TopBrandBar(
    isOnline: Boolean,
    onImportAudioClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CleanCutColors.BgBlack.copy(alpha = 0.92f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.brand_wordmark),
                style = MaterialTheme.typography.headlineMedium,
                color = CleanCutColors.TextPrimary
            )

            if (!isOnline) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(1.dp, CleanCutColors.PickGold.copy(alpha = 0.55f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(CleanCutColors.PickGold)
                    )
                    Text(
                        text = stringResource(R.string.offline_pill),
                        style = MaterialTheme.typography.labelMedium,
                        color = CleanCutColors.PickGold
                    )
                }
            }

            IconButton(
                onClick = onImportAudioClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_add_song_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(R.string.cd_add_song),
                    tint = CleanCutColors.TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
    }
}

@Composable
private fun MiniPlayerBar(
    title: String,
    artist: String,
    seed: String,
    localCoverPath: String?,
    coverUrl: String?,
    isPlaying: Boolean,
    progress: Float,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "mini_art")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mini_spin"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CleanCutColors.SurfaceDark.copy(alpha = 0.97f))
            .clickable(onClick = onOpen)
            .testTag("mini_player_bar")
    ) {
        // Gradient hairline progress indicator at top edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(CleanCutColors.Hairline)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(CleanCutColors.MiniProgressGradient))
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrackArtwork(
                title = title,
                seed = seed,
                localCoverPath = localCoverPath,
                coverUrl = coverUrl,
                shape = CircleShape,
                monogramSize = 15.sp,
                modifier = Modifier
                    .size(42.dp)
                    .rotate(if (isPlaying) spin else 0f)
                    .border(1.5.dp, CleanCutColors.Hairline, CircleShape)
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = CleanCutColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    EqualizerBadge(isPlaying = isPlaying)
                }
                Text(
                    text = artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = CleanCutColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mini_play_pause")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                    tint = CleanCutColors.TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mini_next")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.cd_next),
                    tint = CleanCutColors.TextPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun CleanCutBottomNav(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CleanCutColors.BgBlack.copy(alpha = 0.94f))
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = CleanCutColors.Hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = stringResource(R.string.nav_home),
                icon = if (activeTab == MainTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                selected = activeTab == MainTab.HOME,
                onClick = { onSelectTab(MainTab.HOME) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_home")
            )
            BottomNavItem(
                label = stringResource(R.string.nav_search),
                icon = if (activeTab == MainTab.SEARCH) Icons.Filled.Search else Icons.Outlined.Search,
                selected = activeTab == MainTab.SEARCH,
                onClick = { onSelectTab(MainTab.SEARCH) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_search")
            )
            BottomNavItem(
                label = stringResource(R.string.nav_library),
                icon = if (activeTab == MainTab.LIBRARY) Icons.Filled.Smartphone else Icons.Outlined.Smartphone,
                selected = activeTab == MainTab.LIBRARY,
                onClick = { onSelectTab(MainTab.LIBRARY) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("nav_library")
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) Color.White else CleanCutColors.TextMuted,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else CleanCutColors.TextMuted
        )
    }
}
