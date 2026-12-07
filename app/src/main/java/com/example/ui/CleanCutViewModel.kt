package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlayerController
import com.example.data.audio.NetworkMonitor
import com.example.data.local.CleanCutDatabase
import com.example.data.local.ClipEntity
import com.example.data.local.SettingsStore
import com.example.data.local.TrackEntity
import com.example.data.network.CleanCutApiClient
import com.example.data.repository.CleanCutRepository
import com.example.domain.CleanSuggestion
import com.example.domain.ClipVerdict
import com.example.domain.LyricLine
import com.example.domain.LyricSerializer
import com.example.domain.LyricsEngine
import com.example.domain.OnlineTrackResult
import com.example.domain.RepeatMode
import com.example.domain.SearchSource
import com.example.domain.formatTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.max
import kotlin.math.min

enum class MainTab { HOME, SEARCH, LIBRARY }
enum class LibraryFilter { ALL, LIKED }
enum class NowPlayingPane { PLAYER, CLEAN_CUT }

data class CleanCutUiState(
    val activeTab: MainTab = MainTab.HOME,
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val isNowPlayingOpen: Boolean = false,
    val nowPlayingPane: NowPlayingPane = NowPlayingPane.PLAYER,
    val isOnline: Boolean = true,
    val tracks: List<TrackEntity> = emptyList(),
    val allClipsCount: Int = 0,
    val currentTrack: TrackEntity? = null,
    val currentTrackClips: List<ClipEntity> = emptyList(),
    val currentLyrics: List<LyricLine> = emptyList(),
    val isPlaying: Boolean = false,
    val positionSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val clipLoopRange: Pair<Double, Double>? = null,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    // Clean Cut editor state
    val clipStartSec: Double = 0.0,
    val clipLengthSec: Double = 30.0,
    val stampSyncMode: Boolean = false,
    val isLoadingLyrics: Boolean = false,
    val isExportingClip: Boolean = false,
    // Search & Helper server state
    val searchQuery: String = "",
    val onlineResults: List<OnlineTrackResult> = emptyList(),
    val lastSearchSource: SearchSource = SearchSource.AUDIUS,
    val isSearching: Boolean = false,
    val searchError: String? = null,
    val downloadingLabel: String? = null,
    val helperServerUrl: String = "http://localhost:8000",
    val helperServerReachable: Boolean? = null
) {
    val effectiveDuration: Double
        get() = max(durationSec, currentTrack?.durationSec ?: 0.0)

    val clipEndSec: Double
        get() {
            val dur = effectiveDuration
            return if (dur > 0.0) min(dur, clipStartSec + clipLengthSec) else clipStartSec + clipLengthSec
        }

    val activeLyricIndex: Int
        get() = LyricsEngine.activeLineIndex(currentLyrics, positionSec)

    val activeLyricLine: LyricLine?
        get() = currentLyrics.getOrNull(activeLyricIndex)

    val clipVerdict: ClipVerdict
        get() = LyricsEngine.evaluateWindow(currentLyrics, clipStartSec, clipEndSec, effectiveDuration)

    val cleanSuggestions: List<CleanSuggestion>
        get() = LyricsEngine.suggestCleanCuts(currentLyrics, effectiveDuration, clipLengthSec)

    val nextUnstampedIndex: Int
        get() = currentLyrics.indexOfFirst { it.timeSec == null }
}

sealed class UiEvent {
    data class Toast(val message: String) : UiEvent()
    data class ShareClipFile(val file: File, val title: String) : UiEvent()
}

@OptIn(ExperimentalCoroutinesApi::class)
class CleanCutViewModel(application: Application) : AndroidViewModel(application) {

    private val database = CleanCutDatabase.getInstance(application)
    private val settings = SettingsStore(application)
    private val apiClient = CleanCutApiClient()
    private val repository = CleanCutRepository(application, database.dao(), apiClient)
    private val networkMonitor = NetworkMonitor(application)

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _activeTab = MutableStateFlow(MainTab.HOME)
    private val _libraryFilter = MutableStateFlow(LibraryFilter.ALL)
    private val _isNowPlayingOpen = MutableStateFlow(false)
    private val _nowPlayingPane = MutableStateFlow(NowPlayingPane.PLAYER)
    private val _currentTrackId = MutableStateFlow<String?>(null)

    private val _clipStartSec = MutableStateFlow(0.0)
    private val _clipLengthSec = MutableStateFlow(30.0)
    private val _stampSyncMode = MutableStateFlow(false)
    private val _isLoadingLyrics = MutableStateFlow(false)
    private val _isExportingClip = MutableStateFlow(false)

    private val _searchQuery = MutableStateFlow("")
    private val _onlineResults = MutableStateFlow<List<OnlineTrackResult>>(emptyList())
    private val _lastSearchSource = MutableStateFlow(SearchSource.AUDIUS)
    private val _isSearching = MutableStateFlow(false)
    private val _searchError = MutableStateFlow<String?>(null)
    private val _downloadingLabel = MutableStateFlow<String?>(null)
    private val _helperServerReachable = MutableStateFlow<Boolean?>(null)

    private val player = AudioPlayerController(
        onTrackCompleted = { handleTrackCompleted() },
        onDurationKnown = { dur ->
            val id = _currentTrackId.value ?: return@AudioPlayerController
            viewModelScope.launch { repository.updateDuration(id, dur) }
        }
    )

    private val allTracksFlow = repository.allTracks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val allClipsFlow = repository.allClips
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val currentTrackClipsFlow = _currentTrackId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else repository.observeClipsForTrack(id)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val helperUrlFlow = settings.helperServerUrl
        .stateIn(viewModelScope, SharingStarted.Eagerly, "http://localhost:8000")

    private val shuffleFlow = settings.shuffleEnabled
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val repeatFlow = settings.repeatMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, RepeatMode.OFF)

    private data class NavSlice(
        val tab: MainTab,
        val libFilter: LibraryFilter,
        val npOpen: Boolean,
        val npPane: NowPlayingPane,
        val isOnline: Boolean
    )

    private data class MediaSlice(
        val tracks: List<TrackEntity>,
        val clipsCount: Int,
        val currentTrackId: String?,
        val currentTrackClips: List<ClipEntity>,
        val isPlaying: Boolean
    )

    private data class PlaybackSlice(
        val positionSec: Double,
        val durationSec: Double,
        val clipLoopRange: Pair<Double, Double>?,
        val shuffle: Boolean,
        val repeat: RepeatMode
    )

    private data class EditorSlice(
        val clipStart: Double,
        val clipLen: Double,
        val stampSync: Boolean,
        val loadingLyrics: Boolean,
        val exportingClip: Boolean
    )

    private data class SearchSlice(
        val query: String,
        val results: List<OnlineTrackResult>,
        val source: SearchSource,
        val searching: Boolean,
        val error: String?,
        val downloading: String?,
        val helperUrl: String,
        val helperReachable: Boolean?
    )

    private val navSlice = combine(
        _activeTab, _libraryFilter, _isNowPlayingOpen, _nowPlayingPane, networkMonitor.isOnline
    ) { tab, libFilter, npOpen, npPane, online ->
        NavSlice(tab, libFilter, npOpen, npPane, online)
    }

    private val mediaSlice = combine(
        allTracksFlow, allClipsFlow, _currentTrackId, currentTrackClipsFlow, player.isPlaying
    ) { tracks, allClips, curId, curClips, playing ->
        MediaSlice(tracks, allClips.size, curId, curClips, playing)
    }

    private val playbackSlice = combine(
        player.positionSec, player.durationSec, player.clipLoopRange, shuffleFlow, repeatFlow
    ) { pos, dur, loop, shuffle, repeat ->
        PlaybackSlice(pos, dur, loop, shuffle, repeat)
    }

    private val editorSlice = combine(
        _clipStartSec, _clipLengthSec, _stampSyncMode, _isLoadingLyrics, _isExportingClip
    ) { start, len, sync, loadingLyr, exporting ->
        EditorSlice(start, len, sync, loadingLyr, exporting)
    }

    private val searchSliceA = combine(
        _searchQuery, _onlineResults, _lastSearchSource, _isSearching, _searchError
    ) { q, res, src, busy, err ->
        SearchSlice(q, res, src, busy, err, null, "", null)
    }

    private val searchSlice = combine(
        searchSliceA, _downloadingLabel, helperUrlFlow, _helperServerReachable
    ) { base, dl, url, ok ->
        base.copy(downloading = dl, helperUrl = url, helperReachable = ok)
    }

    val uiState: StateFlow<CleanCutUiState> = combine(
        navSlice, mediaSlice, playbackSlice, editorSlice, searchSlice
    ) { nav, media, pb, ed, search ->
        val currentTrack = media.tracks.firstOrNull { it.id == media.currentTrackId }
        val parsedLyrics = currentTrack?.let { LyricSerializer.decode(it.lyricsJson) } ?: emptyList()
        val effectiveDur = max(pb.durationSec, currentTrack?.durationSec ?: 0.0)
        val clampedStart = if (effectiveDur > 0.0) {
            ed.clipStart.coerceIn(0.0, max(0.0, effectiveDur - 2.0))
        } else {
            ed.clipStart.coerceAtLeast(0.0)
        }
        CleanCutUiState(
            activeTab = nav.tab,
            libraryFilter = nav.libFilter,
            isNowPlayingOpen = nav.npOpen,
            nowPlayingPane = nav.npPane,
            isOnline = nav.isOnline,
            tracks = media.tracks,
            allClipsCount = media.clipsCount,
            currentTrack = currentTrack,
            currentTrackClips = media.currentTrackClips,
            currentLyrics = parsedLyrics,
            isPlaying = media.isPlaying,
            positionSec = pb.positionSec,
            durationSec = pb.durationSec,
            clipLoopRange = pb.clipLoopRange,
            shuffleEnabled = pb.shuffle,
            repeatMode = pb.repeat,
            clipStartSec = clampedStart,
            clipLengthSec = ed.clipLen,
            stampSyncMode = ed.stampSync,
            isLoadingLyrics = ed.loadingLyrics,
            isExportingClip = ed.exportingClip,
            searchQuery = search.query,
            onlineResults = search.results,
            lastSearchSource = search.source,
            isSearching = search.searching,
            searchError = search.error,
            downloadingLabel = search.downloading,
            helperServerUrl = search.helperUrl,
            helperServerReachable = search.helperReachable
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CleanCutUiState())

    init {
        viewModelScope.launch {
            val url = helperUrlFlow.value
            if (networkMonitor.isOnline.value && url.isNotBlank()) {
                _helperServerReachable.value = repository.checkHelperServer(url)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        _libraryFilter.value = filter
    }

    fun openNowPlaying(pane: NowPlayingPane = NowPlayingPane.PLAYER) {
        if (uiState.value.currentTrack == null) {
            val first = uiState.value.tracks.firstOrNull()
            if (first != null) {
                playTrack(first, openSheet = true, pane = pane)
            } else {
                emitToast("Add or search for a song first")
            }
            return
        }
        _nowPlayingPane.value = pane
        _isNowPlayingOpen.value = true
    }

    fun closeNowPlaying() {
        _isNowPlayingOpen.value = false
        _stampSyncMode.value = false
    }

    fun selectNowPlayingPane(pane: NowPlayingPane) {
        _nowPlayingPane.value = pane
        if (pane == NowPlayingPane.CLEAN_CUT) {
            val track = uiState.value.currentTrack
            if (track != null && track.lyricsJson.isBlank() && uiState.value.isOnline) {
                fetchLyricsForCurrentTrack(silent = true)
            }
        }
    }

    fun playTrack(
        track: TrackEntity,
        openSheet: Boolean = false,
        pane: NowPlayingPane = NowPlayingPane.PLAYER
    ) {
        val sameTrack = _currentTrackId.value == track.id
        if (sameTrack && !openSheet) {
            player.togglePlayPause()
            return
        }

        if (!sameTrack) {
            _currentTrackId.value = track.id
            _clipStartSec.value = 0.0
            _stampSyncMode.value = false
            val ok = player.loadAndPlay(track.filePath, autoPlay = true)
            if (!ok) {
                emitToast("Audio file is missing on this device")
                return
            }
            viewModelScope.launch {
                repository.markPlayed(track.id)
                if (track.lyricsJson.isBlank() && networkMonitor.isOnline.value) {
                    fetchLyricsForTrackInternal(track, silent = true)
                }
            }
        } else if (!player.isPlaying.value && !openSheet) {
            player.play()
        }

        if (openSheet) {
            _nowPlayingPane.value = pane
            _isNowPlayingOpen.value = true
        }
    }

    fun togglePlayPause() {
        val current = uiState.value.currentTrack
        if (current == null) {
            uiState.value.tracks.firstOrNull()?.let { playTrack(it) }
            return
        }
        player.clearClipPreview()
        player.togglePlayPause()
    }

    fun seekTo(sec: Double) {
        player.clearClipPreview()
        player.seekTo(sec)
    }

    fun playNext() {
        val list = uiState.value.tracks
        if (list.isEmpty()) return
        val curId = _currentTrackId.value
        val curIdx = list.indexOfFirst { it.id == curId }
        val nextTrack = if (uiState.value.shuffleEnabled && list.size > 1) {
            list.filter { it.id != curId }.random()
        } else {
            list[(curIdx + 1).mod(list.size)]
        }
        playTrack(nextTrack, openSheet = _isNowPlayingOpen.value, pane = _nowPlayingPane.value)
    }

    fun playPrevious() {
        if (player.positionSec.value > 3.5) {
            player.seekTo(0.0)
            return
        }
        val list = uiState.value.tracks
        if (list.isEmpty()) return
        val curId = _currentTrackId.value
        val curIdx = list.indexOfFirst { it.id == curId }
        val prevIdx = if (curIdx <= 0) list.lastIndex else curIdx - 1
        playTrack(list[prevIdx], openSheet = _isNowPlayingOpen.value, pane = _nowPlayingPane.value)
    }

    private fun handleTrackCompleted() {
        when (uiState.value.repeatMode) {
            RepeatMode.ONE -> {
                player.seekTo(0.0)
                player.play()
            }
            RepeatMode.ALL -> playNext()
            RepeatMode.OFF -> {
                val list = uiState.value.tracks
                val curIdx = list.indexOfFirst { it.id == _currentTrackId.value }
                if (curIdx in 0 until list.lastIndex || uiState.value.shuffleEnabled) {
                    playNext()
                }
            }
        }
    }

    fun toggleShuffle() {
        viewModelScope.launch {
            settings.setShuffle(!uiState.value.shuffleEnabled)
        }
    }

    fun cycleRepeatMode() {
        viewModelScope.launch {
            settings.setRepeatMode(uiState.value.repeatMode.next())
        }
    }

    fun toggleLike(track: TrackEntity) {
        viewModelScope.launch {
            repository.toggleLiked(track)
        }
    }

    fun deleteTrack(track: TrackEntity) {
        viewModelScope.launch {
            if (_currentTrackId.value == track.id) {
                player.release()
                _currentTrackId.value = null
                _isNowPlayingOpen.value = false
            }
            repository.deleteTrack(track)
            emitToast("Removed \"${track.title}\" from device")
        }
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            _downloadingLabel.value = "Importing audio file..."
            runCatching {
                repository.importLocalAudioUri(uri)
            }.onSuccess { track ->
                _downloadingLabel.value = null
                emitToast("Saved \"${track.title}\" on device")
                playTrack(track, openSheet = true, pane = NowPlayingPane.PLAYER)
            }.onFailure { err ->
                _downloadingLabel.value = null
                emitToast(err.message ?: "Could not import audio file")
            }
        }
    }

    // --- Search & Helper Server ---

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _onlineResults.value = emptyList()
            _searchError.value = null
        }
    }

    fun performSearch() {
        val q = _searchQuery.value.trim()
        if (q.isBlank()) return
        if (!networkMonitor.isOnline.value) {
            _onlineResults.value = emptyList()
            _searchError.value = "Offline — showing saved songs only"
            return
        }
        viewModelScope.launch {
            _isSearching.value = true
            _searchError.value = null
            runCatching {
                repository.searchOnline(q, helperUrlFlow.value)
            }.onSuccess { (source, results) ->
                _lastSearchSource.value = source
                _helperServerReachable.value = (source == SearchSource.HELPER_SERVER)
                _onlineResults.value = results
                if (results.isEmpty()) {
                    _searchError.value = "No tracks found for \"$q\""
                }
            }.onFailure { err ->
                _onlineResults.value = emptyList()
                _searchError.value = err.message ?: "Search failed"
            }
            _isSearching.value = false
        }
    }

    fun selectOnlineResult(item: OnlineTrackResult) {
        // If already cached locally, play immediately!
        val existing = uiState.value.tracks.firstOrNull { it.externalId == item.externalId }
        if (existing != null && File(existing.filePath).exists()) {
            playTrack(existing, openSheet = true)
            return
        }
        if (!networkMonitor.isOnline.value) {
            emitToast("You are offline")
            return
        }
        viewModelScope.launch {
            _downloadingLabel.value = "Saving \"${item.title}\"..."
            runCatching {
                repository.downloadOnlineTrack(item, helperUrlFlow.value)
            }.onSuccess { savedTrack ->
                _downloadingLabel.value = null
                emitToast("Saved \"${savedTrack.title}\" for offline play")
                playTrack(savedTrack, openSheet = true)
            }.onFailure { err ->
                _downloadingLabel.value = null
                emitToast(err.message ?: "Download failed")
            }
        }
    }

    fun saveHelperServerUrl(url: String) {
        viewModelScope.launch {
            settings.setHelperServerUrl(url)
            val cleaned = url.trim().trimEnd('/')
            if (cleaned.isBlank()) {
                _helperServerReachable.value = false
                emitToast("Cleared helper server — using Audius")
                return@launch
            }
            _helperServerReachable.value = null
            val ok = repository.checkHelperServer(cleaned)
            _helperServerReachable.value = ok
            emitToast(
                if (ok) "Connected to Helper Server"
                else "Server unreachable — Audius fallback active"
            )
        }
    }

    // --- Clean Cut & Lyrics ---

    fun setClipStart(startSec: Double) {
        val dur = uiState.value.effectiveDuration
        val maxStart = max(0.0, dur - min(uiState.value.clipLengthSec, dur))
        _clipStartSec.value = startSec.coerceIn(0.0, maxStart)
    }

    fun nudgeClipStart(deltaSec: Double) {
        setClipStart(_clipStartSec.value + deltaSec)
    }

    fun setClipLength(lengthSec: Double) {
        val dur = uiState.value.effectiveDuration
        val clampedLen = if (dur > 0.0) lengthSec.coerceIn(5.0, dur) else lengthSec.coerceAtLeast(5.0)
        _clipLengthSec.value = clampedLen
        if (dur > 0.0 && _clipStartSec.value + clampedLen > dur) {
            _clipStartSec.value = max(0.0, dur - clampedLen)
        }
    }

    fun applySuggestion(suggestion: CleanSuggestion) {
        _clipLengthSec.value = (suggestion.endSec - suggestion.startSec).coerceAtLeast(5.0)
        _clipStartSec.value = suggestion.startSec
        previewCurrentClip()
    }

    fun previewCurrentClip() {
        val s = uiState.value.clipStartSec
        val e = uiState.value.clipEndSec
        player.previewClip(s, e)
    }

    fun previewSavedClip(clip: ClipEntity) {
        _clipStartSec.value = clip.startSec
        _clipLengthSec.value = (clip.endSec - clip.startSec).coerceAtLeast(5.0)
        player.previewClip(clip.startSec, clip.endSec)
    }

    fun fetchLyricsForCurrentTrack(customQuery: String? = null, silent: Boolean = false) {
        val track = uiState.value.currentTrack ?: return
        viewModelScope.launch {
            fetchLyricsForTrackInternal(track, customQuery, silent)
        }
    }

    private suspend fun fetchLyricsForTrackInternal(
        track: TrackEntity,
        customQuery: String? = null,
        silent: Boolean = false
    ) {
        if (!networkMonitor.isOnline.value) {
            if (!silent) emitToast("Offline — paste lyrics manually to scan")
            return
        }
        _isLoadingLyrics.value = true
        val found = repository.fetchLyricsFromLrclib(track, customQuery)
        _isLoadingLyrics.value = false
        if (found != null) {
            val flagged = found.count { it.flagged }
            if (!silent) {
                emitToast(
                    if (flagged == 0) "Loaded lyrics · 0 explicit lines"
                    else "Loaded lyrics · $flagged flagged line${if (flagged == 1) "" else "s"}"
                )
            }
        } else if (!silent) {
            emitToast("No lyrics found on LRCLIB — try custom search or paste lyrics")
        }
    }

    fun saveManualLyrics(rawText: String) {
        val track = uiState.value.currentTrack ?: return
        viewModelScope.launch {
            val parsed = LyricsEngine.parseLyrics(rawText)
            repository.saveLyrics(track.id, parsed, "manual")
            _stampSyncMode.value = parsed.any { it.timeSec == null }
            emitToast("Saved ${parsed.size} lyric lines (${parsed.count { it.flagged }} flagged)")
        }
    }

    fun toggleLineFlag(lineIndex: Int) {
        val track = uiState.value.currentTrack ?: return
        val current = uiState.value.currentLyrics
        if (lineIndex !in current.indices) return
        val updated = current.mapIndexed { idx, line ->
            if (idx == lineIndex) line.copy(flagged = !line.flagged, manualOverride = true)
            else line
        }
        viewModelScope.launch {
            repository.saveLyrics(track.id, updated, track.lyricsSource.ifBlank { "manual" })
        }
    }

    fun toggleStampSyncMode() {
        _stampSyncMode.value = !_stampSyncMode.value
    }

    fun stampNextLyricLine() {
        val track = uiState.value.currentTrack ?: return
        val current = uiState.value.currentLyrics
        val nextIdx = current.indexOfFirst { it.timeSec == null }
        if (nextIdx < 0) {
            _stampSyncMode.value = false
            emitToast("All lines are timestamped!")
            return
        }
        val stampTime = player.positionSec.value
        val updated = current.mapIndexed { idx, line ->
            if (idx == nextIdx) line.copy(timeSec = stampTime) else line
        }
        viewModelScope.launch {
            repository.saveLyrics(track.id, updated, "manual")
            if (updated.none { it.timeSec == null }) {
                _stampSyncMode.value = false
                emitToast("Sync complete!")
            }
        }
    }

    fun clearLyricsTimestamps() {
        val track = uiState.value.currentTrack ?: return
        val current = uiState.value.currentLyrics
        val updated = current.map { it.copy(timeSec = null) }
        viewModelScope.launch {
            repository.saveLyrics(track.id, updated, "manual")
            _stampSyncMode.value = true
            emitToast("Cleared timestamps — play and tap Stamp")
        }
    }

    fun saveCurrentClip() {
        val state = uiState.value
        val track = state.currentTrack ?: return
        val start = state.clipStartSec
        val end = state.clipEndSec
        if (end <= start + 1.0) {
            emitToast("Clip must be at least 1 second long")
            return
        }
        val verdict = state.clipVerdict
        val isClean = verdict is ClipVerdict.Clean
        val snippet = when (verdict) {
            is ClipVerdict.Clean -> verdict.linesInWindow.firstOrNull()?.text ?: "Clean instrumental cut"
            is ClipVerdict.Flagged -> "${verdict.flaggedLines.size} flagged line(s)"
            ClipVerdict.NoTimedLyrics -> "Custom clip (${formatTime(start)}–${formatTime(end)})"
        }
        viewModelScope.launch {
            repository.saveClip(
                trackId = track.id,
                startSec = start,
                endSec = end,
                label = snippet,
                isClean = isClean
            )
            emitToast("Saved clip ${formatTime(start)} – ${formatTime(end)}")
        }
    }

    fun deleteSavedClip(clipId: Long) {
        viewModelScope.launch {
            repository.deleteClip(clipId)
            emitToast("Clip deleted")
        }
    }

    fun exportAndShareClip(startSec: Double, endSec: Double) {
        val track = uiState.value.currentTrack ?: return
        viewModelScope.launch {
            _isExportingClip.value = true
            runCatching {
                repository.exportClipAudio(track, startSec, endSec)
            }.onSuccess { outFile ->
                _isExportingClip.value = false
                _events.tryEmit(UiEvent.ShareClipFile(outFile, "${track.title} (Clean Cut)"))
            }.onFailure { err ->
                _isExportingClip.value = false
                emitToast(err.message ?: "Could not export audio clip")
            }
        }
    }

    private fun emitToast(msg: String) {
        _events.tryEmit(UiEvent.Toast(msg))
    }

    override fun onCleared() {
        super.onCleared()
        player.release()
        networkMonitor.unregister()
    }
}
