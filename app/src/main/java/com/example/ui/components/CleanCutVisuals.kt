package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.domain.LyricLine
import com.example.domain.LyricsEngine
import com.example.ui.theme.CleanCutColors
import com.example.ui.theme.DisplayFontFamily
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

@Composable
fun TrackArtwork(
    title: String,
    seed: String,
    localCoverPath: String?,
    coverUrl: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    monogramSize: TextUnit = 22.sp
) {
    val gradientColors = remember(seed) { CleanCutColors.coverGradientFor(seed) }
    val monogram = remember(title) {
        title.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "♪" }
    }

    val imageModel = remember(localCoverPath, coverUrl) {
        val local = localCoverPath?.let { File(it) }
        when {
            local != null && local.exists() -> local
            !coverUrl.isNullOrBlank() -> coverUrl
            else -> null
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(gradientColors)),
        contentAlignment = Alignment.Center
    ) {
        // Subtle atmospheric rings behind monogram
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.82f, size.height * 0.2f)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.16f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.18f, size.height * 0.85f)
            )
        }
        Text(
            text = monogram,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = monogramSize,
            color = Color.White.copy(alpha = 0.9f)
        )
        if (imageModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageModel)
                    .crossfade(true)
                    .build(),
                contentDescription = "$title artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun StoryRingAvatar(
    title: String,
    seed: String,
    localCoverPath: String?,
    coverUrl: String?,
    size: Dp = 64.dp,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ring_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_angle"
    )
    val ringRotation = if (isActive && isPlaying) angle else 0f

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .rotate(ringRotation)
                .clip(CircleShape)
                .background(Brush.sweepGradient(CleanCutColors.StoryRingGradient))
        )
        Box(
            modifier = Modifier
                .size(size - 5.dp)
                .clip(CircleShape)
                .background(CleanCutColors.BgBlack)
                .padding(2.5.dp),
            contentAlignment = Alignment.Center
        ) {
            TrackArtwork(
                title = title,
                seed = seed,
                localCoverPath = localCoverPath,
                coverUrl = coverUrl,
                shape = CircleShape,
                monogramSize = (size.value * 0.30f).sp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun EqualizerBadge(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = CleanCutColors.AccentBlue
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eq_phase"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        val offsets = listOf(0f, 1.2f, 2.4f, 3.6f)
        offsets.forEach { offset ->
            val fraction = if (isPlaying) {
                0.28f + 0.72f * ((sin(phase + offset) + 1f) * 0.5f)
            } else {
                0.30f
            }
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((14f * fraction).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun SpinningVinylDisc(
    title: String,
    seed: String,
    localCoverPath: String?,
    coverUrl: String?,
    isPlaying: Boolean,
    size: Dp = 232.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "vinyl")
    val spinAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_spin"
    )
    val pulse1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse1"
    )
    val pulse2 = (pulse1 + 0.5f) % 1f

    Box(
        modifier = modifier.size(size + 32.dp),
        contentAlignment = Alignment.Center
    ) {
        // Expanding radar pulse rings when playing
        if (isPlaying) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = size.toPx() * 0.49f
                listOf(pulse1, pulse2).forEach { p ->
                    val r = baseRadius * (1.0f + p * 0.16f)
                    val alpha = (1f - p) * 0.45f
                    drawCircle(
                        color = CleanCutColors.AccentBlue.copy(alpha = alpha),
                        radius = r,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }

        // Vinyl platter + grooves + specular sheen + center artwork label
        Box(
            modifier = Modifier
                .size(size)
                .rotate(if (isPlaying) spinAngle else 0f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)

                drawCircle(
                    color = Color(0xFF0B0B0C),
                    radius = radius,
                    center = center
                )
                // Grooves
                var r = radius * 0.96f
                var toggle = false
                while (r > radius * 0.44f) {
                    drawCircle(
                        color = if (toggle) Color(0xFF1A1B1E) else Color(0xFF0E0F11),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    r -= 3.2.dp.toPx()
                    toggle = !toggle
                }
                // Specular sheen arc
                drawCircle(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.12f to Color.White.copy(alpha = 0.12f),
                        0.22f to Color.Transparent,
                        0.60f to Color.Transparent,
                        0.68f to Color.White.copy(alpha = 0.09f),
                        0.78f to Color.Transparent
                    ),
                    radius = radius,
                    center = center
                )
                // Outer rim border
                drawCircle(
                    color = Color(0xFF2D3035),
                    radius = radius - 0.5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Center artwork label
            TrackArtwork(
                title = title,
                seed = seed,
                localCoverPath = localCoverPath,
                coverUrl = coverUrl,
                shape = CircleShape,
                monogramSize = 26.sp,
                modifier = Modifier
                    .size(size * 0.42f)
                    .border(3.dp, CleanCutColors.BgBlack, CircleShape)
            )

            // Center spindle hole
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(CleanCutColors.BgBlack)
                    .border(1.5.dp, Color(0xFF3A3D41), CircleShape)
            )
        }
    }
}

@Composable
fun AudioVisualizerCanvas(
    isPlaying: Boolean,
    positionSec: Double,
    seed: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "viz")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "viz_tick"
    )
    val seedShift = remember(seed) { (abs(seed.hashCode()) % 100) / 10f }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        val barCount = 34
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val norm = i / barCount.toFloat()
            val envelope = sin(norm * Math.PI).toFloat().coerceIn(0.2f, 1f)
            val amp = if (isPlaying) {
                val wave1 = sin(tick * 2f + i * 0.45f + seedShift)
                val wave2 = sin(tick * 3.1f - i * 0.28f + positionSec.toFloat() * 1.5f)
                (0.18f + 0.82f * abs(wave1 * 0.6f + wave2 * 0.4f) * envelope).coerceIn(0.14f, 1f)
            } else {
                0.16f + 0.14f * envelope
            }

            val barHeight = size.height * amp
            val x = i * (barWidth + gap)
            val top = midY - barHeight / 2f
            val color = when {
                norm < 0.35f -> CleanCutColors.AccentBlue
                norm < 0.70f -> Color(0xFF7B61FF)
                else -> CleanCutColors.HeartMagenta
            }.copy(alpha = if (isPlaying) 0.9f else 0.38f)

            drawRoundRect(
                color = color,
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun CleanCutTimeline(
    lyrics: List<LyricLine>,
    durationSec: Double,
    positionSec: Double,
    clipStartSec: Double,
    clipEndSec: Double,
    onMoveClipStart: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestDuration by rememberUpdatedState(durationSec)
    val latestStart by rememberUpdatedState(clipStartSec)
    val latestLength by rememberUpdatedState((clipEndSec - clipStartSec).coerceAtLeast(1.0))
    val latestOnMove by rememberUpdatedState(onMoveClipStart)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CleanCutColors.BgBlack)
            .border(1.dp, CleanCutColors.Hairline, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val dur = latestDuration
                    if (dur > 0.0 && size.width > 0) {
                        val tappedSec = (offset.x / size.width.toFloat()) * dur
                        val centeredStart = tappedSec - latestLength / 2.0
                        latestOnMove(centeredStart)
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val dur = latestDuration
                    if (dur > 0.0 && size.width > 0) {
                        val deltaSec = (dragAmount / size.width.toFloat()) * dur
                        latestOnMove(latestStart + deltaSec)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dur = max(durationSec, 1.0)
            val w = size.width
            val h = size.height

            // Draw subtle baseline grid ticks
            for (i in 1..5) {
                val x = w * (i / 6f)
                drawLine(
                    color = CleanCutColors.Hairline.copy(alpha = 0.45f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // Draw clean vs flagged lyric segments
            lyrics.forEachIndexed { idx, line ->
                val startT = line.timeSec ?: return@forEachIndexed
                val endT = LyricsEngine.getLineEndSec(lyrics, idx, dur)
                val x1 = ((startT / dur).toFloat() * w).coerceIn(0f, w)
                val x2 = ((endT / dur).toFloat() * w).coerceIn(x1 + 3f, w)
                val segW = (x2 - x1).coerceAtLeast(3.dp.toPx())
                val segH = if (line.flagged) h * 0.78f else h * 0.38f
                val color = if (line.flagged) {
                    CleanCutColors.FlagCrimson
                } else {
                    CleanCutColors.CleanEmerald.copy(alpha = 0.52f)
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x1, h - segH),
                    size = Size(segW, segH),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }

            // Draw golden selection clip window
            val winX1 = ((clipStartSec / dur).toFloat() * w).coerceIn(0f, w)
            val winX2 = ((clipEndSec / dur).toFloat() * w).coerceIn(winX1 + 14.dp.toPx(), w)
            val winW = (winX2 - winX1).coerceAtLeast(14.dp.toPx())

            drawRoundRect(
                color = CleanCutColors.PickGold.copy(alpha = 0.18f),
                topLeft = Offset(winX1, 1.5.dp.toPx()),
                size = Size(winW, h - 3.dp.toPx()),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            drawRoundRect(
                color = CleanCutColors.PickGold,
                topLeft = Offset(winX1, 1.5.dp.toPx()),
                size = Size(winW, h - 3.dp.toPx()),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                style = Stroke(width = 2.8.dp.toPx())
            )

            // Draw live white playhead
            val headX = ((positionSec / dur).toFloat() * w).coerceIn(0f, w)
            drawLine(
                color = Color.White,
                start = Offset(headX, 0f),
                end = Offset(headX, h),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}
