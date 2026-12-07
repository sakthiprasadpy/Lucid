package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs

object CleanCutColors {
    val BgBlack = Color(0xFF000000)
    val SurfaceDark = Color(0xFF16181C)
    val SurfaceElevated = Color(0xFF1D1F23)
    val Hairline = Color(0xFF2F3336)
    val TextPrimary = Color(0xFFE7E9EA)
    val TextMuted = Color(0xFF71767B)

    val AccentBlue = Color(0xFF1D9BF0)
    val HeartMagenta = Color(0xFFF91880)
    val CleanEmerald = Color(0xFF00BA7C)
    val FlagCrimson = Color(0xFFF4212E)
    val PickGold = Color(0xFFFFD400)
    val OnPickDark = Color(0xFF161200)

    val NoteBubbleBg = Color(0xFF262A2F)
    val NoteBubbleText = Color(0xFFF1F3F4)

    val StoryRingGradient = listOf(
        Color(0xFFFEDA75),
        Color(0xFFFA7E1E),
        Color(0xFFD62976),
        Color(0xFF962FBF),
        Color(0xFF4F5BD5),
        Color(0xFFFEDA75)
    )

    val MiniProgressGradient = listOf(
        Color(0xFFFEDA75),
        Color(0xFFD62976),
        Color(0xFF4F5BD5)
    )

    private val coverPalettes = listOf(
        listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED), Color(0xFF0F172A)),
        listOf(Color(0xFFBE185D), Color(0xFFEA580C), Color(0xFF1C1917)),
        listOf(Color(0xFF047857), Color(0xFF0284C7), Color(0xFF06202A)),
        listOf(Color(0xFF9333EA), Color(0xFFDB2777), Color(0xFF1E102B)),
        listOf(Color(0xFFD97706), Color(0xFFDC2626), Color(0xFF1F120D)),
        listOf(Color(0xFF0E7490), Color(0xFF4F46E5), Color(0xFF0A1429)),
        listOf(Color(0xFF15803D), Color(0xFFCA8A04), Color(0xFF0E1C12)),
        listOf(Color(0xFF6D28D9), Color(0xFF0891B2), Color(0xFF101324))
    )

    fun coverGradientFor(seed: String): List<Color> {
        val idx = abs(seed.hashCode()) % coverPalettes.size
        return coverPalettes[idx]
    }
}
