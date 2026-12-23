package io.github.sajeyks.greencost.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.designsystem.R

private fun variable(res: Int, vararg weights: Int) = FontFamily(
    weights.map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

/** Headlines: Space Grotesk. Body: Inter. Numbers: JetBrains Mono. */
object GcFonts {
    val Display = variable(R.font.gc_space_grotesk, 500, 700)
    val Body = variable(R.font.gc_inter, 400, 500, 600, 700)
    val Numbers = variable(R.font.gc_jetbrains_mono, 500)
}

@Immutable
data class GcTypography(
    val hero: TextStyle = TextStyle(fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp, letterSpacing = (-0.03).em),
    val display: TextStyle = TextStyle(fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.02).em),
    val title: TextStyle = TextStyle(fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp),
    val heading: TextStyle = TextStyle(fontFamily = GcFonts.Body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    val body: TextStyle = TextStyle(fontFamily = GcFonts.Body, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    val bodySmall: TextStyle = TextStyle(fontFamily = GcFonts.Body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    val caption: TextStyle = TextStyle(fontFamily = GcFonts.Body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    val label: TextStyle = TextStyle(fontFamily = GcFonts.Body, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.08.em),
    val button: TextStyle = TextStyle(fontFamily = GcFonts.Body, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp),
    val numberLarge: TextStyle = TextStyle(fontFamily = GcFonts.Numbers, fontWeight = FontWeight.Medium, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-0.02).em),
    val number: TextStyle = TextStyle(fontFamily = GcFonts.Numbers, fontWeight = FontWeight.Medium, fontSize = 20.sp, lineHeight = 24.sp),
    val numberSmall: TextStyle = TextStyle(fontFamily = GcFonts.Numbers, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
)

val LocalGcTypography = staticCompositionLocalOf { GcTypography() }
