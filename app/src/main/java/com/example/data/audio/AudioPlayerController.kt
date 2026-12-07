package com.example.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class AudioPlayerController(
    private val onTrackCompleted: () -> Unit,
    private val onDurationKnown: (Double) -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var currentFilePath: String? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionSec = MutableStateFlow(0.0)
    val positionSec: StateFlow<Double> = _positionSec.asStateFlow()

    private val _durationSec = MutableStateFlow(0.0)
    val durationSec: StateFlow<Double> = _durationSec.asStateFlow()

    private val _clipLoopRange = MutableStateFlow<Pair<Double, Double>?>(null)
    val clipLoopRange: StateFlow<Pair<Double, Double>?> = _clipLoopRange.asStateFlow()

    fun loadAndPlay(filePath: String, autoPlay: Boolean = true, startSec: Double = 0.0): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false

        _clipLoopRange.value = null
        releasePlayerOnly()
        currentFilePath = filePath

        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(filePath)
                prepare()
                val dur = (duration / 1000.0).coerceAtLeast(0.0)
                _durationSec.value = dur
                if (dur > 0.0) onDurationKnown(dur)

                if (startSec > 0.0) {
                    seekTo((startSec * 1000).toInt().coerceIn(0, duration.coerceAtLeast(0)))
                }
                _positionSec.value = currentPosition / 1000.0

                setOnCompletionListener {
                    val loop = _clipLoopRange.value
                    if (loop != null) {
                        seekTo((loop.first * 1000).toInt())
                        start()
                    } else {
                        _isPlaying.value = false
                        _positionSec.value = _durationSec.value
                        stopTicker()
                        onTrackCompleted()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    _isPlaying.value = false
                    stopTicker()
                    true
                }
            }
            mediaPlayer = mp
            if (autoPlay) {
                mp.start()
                _isPlaying.value = true
                startTicker()
            } else {
                _isPlaying.value = false
            }
            true
        } catch (_: Exception) {
            releasePlayerOnly()
            false
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            _isPlaying.value = false
            stopTicker()
        } else {
            mp.start()
            _isPlaying.value = true
            startTicker()
        }
    }

    fun play() {
        val mp = mediaPlayer ?: return
        if (!mp.isPlaying) {
            mp.start()
            _isPlaying.value = true
            startTicker()
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            _isPlaying.value = false
            stopTicker()
        }
    }

    fun seekTo(sec: Double) {
        val mp = mediaPlayer ?: return
        val maxMs = mp.duration.coerceAtLeast(0)
        val targetMs = (sec * 1000.0).toInt().coerceIn(0, maxMs)
        mp.seekTo(targetMs)
        _positionSec.value = targetMs / 1000.0
    }

    fun previewClip(startSec: Double, endSec: Double) {
        val mp = mediaPlayer ?: return
        val safeStart = startSec.coerceAtLeast(0.0)
        val safeEnd = endSec.coerceAtLeast(safeStart + 1.0)
        _clipLoopRange.value = safeStart to safeEnd
        seekTo(safeStart)
        if (!mp.isPlaying) {
            mp.start()
            _isPlaying.value = true
        }
        startTicker()
    }

    fun clearClipPreview() {
        _clipLoopRange.value = null
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && mp.isPlaying) {
                    val pos = mp.currentPosition / 1000.0
                    _positionSec.value = pos
                    val loop = _clipLoopRange.value
                    if (loop != null && pos >= loop.second) {
                        mp.pause()
                        mp.seekTo((loop.first * 1000).toInt())
                        _positionSec.value = loop.first
                        _isPlaying.value = false
                        _clipLoopRange.value = null
                        break
                    }
                }
                delay(80L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun releasePlayerOnly() {
        stopTicker()
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _isPlaying.value = false
    }

    fun release() {
        releasePlayerOnly()
        currentFilePath = null
        _positionSec.value = 0.0
        _durationSec.value = 0.0
        _clipLoopRange.value = null
    }
}
