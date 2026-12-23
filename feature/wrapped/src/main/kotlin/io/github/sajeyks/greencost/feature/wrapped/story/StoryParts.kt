package io.github.sajeyks.greencost.feature.wrapped.story

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.designsystem.theme.GcFonts
import io.github.sajeyks.greencost.feature.wrapped.StoryStyle

/** Build text where `**this**` parts are bold. Keeps story copy readable in one string. */
internal fun bold(text: String, boldColor: Color? = null): AnnotatedString = buildAnnotatedString {
    text.split("**").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor ?: Color.Unspecified)) { append(part) } else append(part)
    }
}

internal val leadStyle = TextStyle(fontFamily = GcFonts.Body, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
internal val bodyStyle = TextStyle(fontFamily = GcFonts.Body, fontSize = 15.sp, lineHeight = 22.sp)
internal val smallStyle = TextStyle(fontFamily = GcFonts.Body, fontSize = 13.sp, lineHeight = 18.sp)
internal val monoStyle = TextStyle(fontFamily = GcFonts.Numbers, fontSize = 14.sp)
internal val eyebrowStyle = TextStyle(fontFamily = GcFonts.Body, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.08.em)

@Composable
internal fun Lead(text: AnnotatedString, color: Color, modifier: Modifier = Modifier) =
    Text(text, style = leadStyle, color = color, modifier = modifier)

@Composable
internal fun Lead(text: String, color: Color, modifier: Modifier = Modifier) = Lead(bold(text), color, modifier)

/** The story's big number. Shrinks to fit rather than wrapping or clipping. */
@Composable
internal fun BigText(
    text: String,
    color: Color,
    maxSize: TextUnit = 72.sp,
    maxLines: Int = 1,
    modifier: Modifier = Modifier,
) {
    BasicText(
        text,
        modifier = modifier.fillMaxWidth(),
        style = TextStyle(
            fontFamily = GcFonts.Display,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.03).em,
            lineHeight = 1.0.em,
            color = color,
        ),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 28.sp, maxFontSize = maxSize, stepSize = 2.sp),
    )
}

@Composable
internal fun Panel(style: StoryStyle, modifier: Modifier = Modifier, radius: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(radius)).background(style.panel).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** Small tile: a number over a label. */
@Composable
internal fun Tile(value: String, label: String, style: StoryStyle, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(style.panel).padding(12.dp)) {
        Text(value, style = monoStyle.copy(fontSize = 18.sp), color = style.text, maxLines = 1)
        Text(label, style = smallStyle.copy(fontWeight = FontWeight.SemiBold), color = style.text2)
    }
}

/** Label left, value right. */
@Composable
internal fun ValueRow(label: String, value: String, labelColor: Color, valueColor: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = bodyStyle.copy(fontSize = 14.sp), color = labelColor, modifier = Modifier.weight(1f))
        Text(value, style = monoStyle, color = valueColor)
    }
}

/** Horizontal bar, rounded at the data end, on a faint track. */
@Composable
internal fun Bar(fraction: Float, fill: Color, track: Color, height: Dp = 14.dp) {
    Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(4.dp)).background(track)) {
        if (fraction > 0f) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0.015f, 1f)).height(height).clip(RoundedCornerShape(4.dp)).background(fill))
        }
    }
}

@Composable
internal fun LegendDot(color: Color, label: String, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = smallStyle, color = textColor)
    }
}
