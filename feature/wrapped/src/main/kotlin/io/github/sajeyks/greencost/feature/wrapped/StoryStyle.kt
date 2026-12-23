package io.github.sajeyks.greencost.feature.wrapped

import io.github.sajeyks.greencost.core.insights.WrappedStory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Wrapped is the one place colours may change per screen (brand rule). Each story keeps
 * its own fixed palette from the design canvas, in light and dark mode alike.
 */
internal data class StoryStyle(
    val background: Color,
    val text: Color,
    val text2: Color,
    val panel: Color,
    val roundButton: Color,
    val pill: Color,
    val onPill: Color,
    val accent: Color,
) {
    val isLight: Boolean get() = background.luminance() > 0.5f
}

private val Ink = Color(0xFF0E1A12)
private val Paper = Color(0xFFF4F5EF)
private val InkPanel = Color(0xFF17271D)
private val InkButton = Color(0xFF24362A)
private val Lilac = Color(0xFFB79CFF)
private val Plum = Color(0xFF1A1033)

internal fun WrappedStory.style(): StoryStyle = when (this) {
    WrappedStory.TOTAL -> StoryStyle(
        background = Color(0xFF2CB34A), text = Color.White, text2 = Color.White,
        panel = Color.White.copy(alpha = 0.16f), roundButton = Color.White.copy(alpha = 0.2f),
        pill = Color.White, onPill = Color(0xFF136326), accent = Color.White,
    )
    WrappedStory.PER_1000 -> StoryStyle(
        background = Ink, text = Paper, text2 = Color(0xFFC9D4CC),
        panel = InkPanel, roundButton = InkButton, pill = Paper, onPill = Ink, accent = Lilac,
    )
    WrappedStory.CATEGORIES -> StoryStyle(
        background = Color(0xFFE6DCFF), text = Plum, text2 = Color(0xFF4A3D66),
        panel = Plum.copy(alpha = 0.08f), roundButton = Plum.copy(alpha = 0.1f),
        pill = Plum, onPill = Color.White, accent = Plum,
    )
    WrappedStory.FULIZA -> StoryStyle(
        background = Color(0xFF2A1660), text = Color.White, text2 = Color(0xFFE2D8FF),
        panel = Color.White.copy(alpha = 0.1f), roundButton = Color.White.copy(alpha = 0.14f),
        pill = Color.White, onPill = Color(0xFF2A1660), accent = Color(0xFFCDB9FF),
    )
    WrappedStory.TYPICAL_MONTH -> StoryStyle(
        background = Paper, text = Ink, text2 = Color(0xFF3B4A40),
        panel = Color.White, roundButton = Ink.copy(alpha = 0.08f),
        pill = Ink, onPill = Paper, accent = Color(0xFF2CB34A),
    )
    WrappedStory.PEAKS -> StoryStyle(
        background = Ink, text = Paper, text2 = Color(0xFFC9D4CC),
        panel = InkPanel, roundButton = InkButton, pill = Color(0xFF2CB34A), onPill = Color.White, accent = Lilac,
    )
}
