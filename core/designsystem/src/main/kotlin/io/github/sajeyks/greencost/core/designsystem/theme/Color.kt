package io.github.sajeyks.greencost.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Every colour an app screen may use. Screens read these, never raw hex values.
 * Values match the Theme board on the design canvas.
 */
@Immutable
data class GcColors(
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val border: Color,
    val text: Color,
    val text2: Color,
    /** Brand green. Text on it is [onGreen] (white), bold, 15sp and up. */
    val green: Color,
    val onGreen: Color,
    /** Green used as text on [background]/[surface]. */
    val greenText: Color,
    /** The fee colour (violet). */
    val fee: Color,
    val feeText: Color,
    val feeTint: Color,
    val onFeeTint: Color,
    val tint: Color,
    val hero: Color,
    val onHero: Color,
    val onHero2: Color,
    val heroInset: Color,
    val scrim: Color,
    /** Categorical chart colours, fixed order (validated for colour-blind separation). */
    val chart: List<Color>,
    /** Sequential heatmap ramp, low to high. In dark mode "more" is lighter. */
    val heat: List<Color>,
    val isDark: Boolean,
)

object GcPalette {
    val BrandGreen = Color(0xFF2CB34A)
    val Ink = Color(0xFF0E1A12)
    val Violet = Color(0xFF7A3FD1)
    val White = Color(0xFFFFFFFF)
}

val LightGcColors = GcColors(
    background = Color(0xFFF4F5EF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFEEF0E8),
    border = Color(0xFFE2E5DA),
    text = GcPalette.Ink,
    text2 = Color(0xFF4F5F54),
    green = GcPalette.BrandGreen,
    onGreen = GcPalette.White,
    greenText = Color(0xFF1A7F32),
    fee = GcPalette.Violet,
    feeText = Color(0xFF6A35C2),
    feeTint = Color(0xFFEDE5FF),
    onFeeTint = Color(0xFF4B2296),
    tint = Color(0xFFDDF3E1),
    hero = GcPalette.Ink,
    onHero = Color(0xFFF4F5EF),
    onHero2 = Color(0xFFA9B8AD),
    heroInset = Color(0x14FFFFFF),
    scrim = Color(0x8C0E1A12),
    chart = listOf(Color(0xFF257DE0), Color(0xFFF47230), Color(0xFF00B894), Color(0xFFF2A600), Color(0xFFEE7FAC)),
    heat = listOf(Color(0xFF84B9F3), Color(0xFF519CED), Color(0xFF2370CD), Color(0xFF1757AC), Color(0xFF0E3D7E)),
    isDark = false,
)

val DarkGcColors = GcColors(
    background = Color(0xFF0B120D),
    surface = Color(0xFF141E17),
    surface2 = Color(0xFF1C2A20),
    border = Color(0xFF26382C),
    text = Color(0xFFEDF2EE),
    text2 = Color(0xFFA7B5AB),
    green = GcPalette.BrandGreen,
    onGreen = GcPalette.White,
    greenText = Color(0xFF5BD176),
    fee = Color(0xFF9B6BFF),
    feeText = Color(0xFFB79CFF),
    feeTint = Color(0xFF2A1E45),
    onFeeTint = Color(0xFFCDB9FF),
    tint = Color(0xFF15301D),
    hero = Color(0xFF18301F),
    onHero = Color(0xFFEDF2EE),
    onHero2 = Color(0xFFA9C2B0),
    heroInset = Color(0x14FFFFFF),
    scrim = Color(0x99000000),
    chart = listOf(Color(0xFF338CED), Color(0xFFE76624), Color(0xFF00A888), Color(0xFFD28E05), Color(0xFFE24D8B)),
    heat = listOf(Color(0xFF1757AC), Color(0xFF2370CD), Color(0xFF338CED), Color(0xFF6AABF1), Color(0xFFB6D5F8)),
    isDark = true,
)

val LocalGcColors = staticCompositionLocalOf { LightGcColors }
