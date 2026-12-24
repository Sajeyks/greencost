package io.github.sajeyks.greencost.core.share

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sajeyks.greencost.core.designsystem.component.LogoMark
import io.github.sajeyks.greencost.core.designsystem.theme.GcFonts
import io.github.sajeyks.greencost.core.designsystem.theme.GcPalette

/** Cards are laid out in "card dp": 360 wide for Story/Square, 400 for Post. */
internal fun CardFormat.widthDp(): Float = if (this == CardFormat.POST) 400f else 360f

/** The density that makes one card dp map onto the image's pixels, whatever the phone. */
internal fun CardFormat.density(): Density = Density(density = widthPx / widthDp(), fontScale = 1f)

private fun CardTone.background(): Color = when (this) {
    CardTone.GREEN -> GcPalette.BrandGreen
    CardTone.VIOLET -> GcPalette.Violet
}

/**
 * One share card, drawn at exactly [format]'s pixel size. Text is white on brand green or violet,
 * and the footer always carries the download link and its QR code.
 */
@Composable
fun ShareCardView(card: ShareCard, format: CardFormat, hideAmounts: Boolean, link: String, modifier: Modifier = Modifier) {
    val density = format.density()
    CompositionLocalProvider(LocalDensity provides density) {
        val w = (format.widthPx / density.density).dp
        val h = (format.heightPx / density.density).dp
        Box(modifier.size(w, h).background(card.tone.background())) {
            when (format) {
                CardFormat.STORY -> Tall(card, hideAmounts, link, compact = false)
                CardFormat.SQUARE -> Tall(card, hideAmounts, link, compact = true)
                CardFormat.POST -> Wide(card, hideAmounts, link)
            }
        }
    }
}

private val White = Color.White
private val Tile = Color.White.copy(alpha = 0.14f)

@Composable
private fun Tall(card: ShareCard, hide: Boolean, link: String, compact: Boolean) {
    Column(
        Modifier.fillMaxSize().padding(if (compact) 26.dp else 30.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
    ) {
        Eyebrow(card.eyebrow)
        if (!compact) Spacer(Modifier.height(10.dp))
        Headline(card.headline.pick(hide), size = headlineSize(card.headline.pick(hide), if (compact) 54 else 68))
        Text(card.sub.pick(hide), style = body(if (compact) 16 else 20), color = White, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f))
        if (!compact && card.bars.isNotEmpty()) Bars(card.bars, Modifier.fillMaxWidth().height(104.dp))
        Stats(card.stats, hide)
        Footer(link, qrSize = if (compact) 56.dp else 72.dp)
    }
}

@Composable
private fun Wide(card: ShareCard, hide: Boolean, link: String) {
    // 400 x 225 card dp: the sentence takes whatever height is left, so the link always fits.
    Row(Modifier.fillMaxSize().padding(22.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        Column(Modifier.weight(1.3f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Eyebrow(card.eyebrow, maxLines = 2, size = 12)
            Headline(card.headline.pick(hide), size = headlineSize(card.headline.pick(hide), 40))
            Text(card.sub.pick(hide), style = body(13), color = White, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Column {
                Text("Find out yours, free", style = body(11).copy(fontWeight = FontWeight.SemiBold), color = White, maxLines = 1)
                Text(link, style = mono(11), color = White, maxLines = 1)
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            card.stats.take(2).forEach { StatTile(it, hide, Modifier.fillMaxWidth(), compact = true) }
            Spacer(Modifier.weight(1f))
            Qr(link, 44.dp, Modifier.align(Alignment.End))
        }
    }
}

@Composable
private fun Eyebrow(text: String, maxLines: Int = 1, size: Int = 14) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LogoMark(size = 22.dp, coin = White, slice = White.copy(alpha = 0.7f), tile = null)
        Text(text, style = TextStyle(fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = size.sp), color = White, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
    }
}

/** Keeps headlines like "KSh 12,655" on one line: longer text gets a smaller size. */
private fun headlineSize(text: String, max: Int): Int = when {
    text.length <= 6 -> max
    text.length <= 9 -> max * 4 / 5
    text.length <= 12 -> max * 2 / 3
    else -> max / 2
}

@Composable
private fun Headline(text: String, size: Int) {
    Text(
        text,
        style = TextStyle(fontFamily = GcFonts.Display, fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size * 1.0).sp, letterSpacing = (-0.03).em),
        color = White,
        maxLines = 2,
        softWrap = true,
    )
}

@Composable
private fun ColumnScope.Stats(stats: List<CardStat>, hide: Boolean) {
    if (stats.isEmpty()) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.take(2).forEach { StatTile(it, hide, Modifier.weight(1f)) }
    }
}

@Composable
private fun StatTile(stat: CardStat, hide: Boolean, modifier: Modifier, compact: Boolean = false) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Tile).padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 10.dp)) {
        Text(stat.value.pick(hide), style = mono(if (compact) 14 else 18), color = White, maxLines = 1)
        Text(stat.label(hide), style = body(if (compact) 11 else 12), color = White, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Footer(link: String, qrSize: Dp) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(White.copy(alpha = 0.25f)))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text("Find out yours, free", style = body(13).copy(fontWeight = FontWeight.SemiBold), color = White)
            Text(link, style = mono(13), color = White)
        }
        Qr(link, qrSize)
    }
}

@Composable
private fun Bars(bars: List<Float>, modifier: Modifier) {
    Canvas(modifier) {
        val gap = 4.dp.toPx()
        val w = (size.width - gap * (bars.size - 1)) / bars.size
        val r = minOf(4.dp.toPx(), w / 2)
        bars.forEachIndexed { i, v ->
            val h = (size.height * v).coerceAtLeast(2.dp.toPx())
            drawRoundRect(White, Offset(i * (w + gap), size.height - h), Size(w, h), CornerRadius(r, r))
            // Square the bottom corners so bars sit on the baseline.
            drawRect(White, Offset(i * (w + gap), size.height - minOf(h, r)), Size(w, minOf(h, r)))
        }
    }
}

/** Dark modules on a white tile, with a quiet zone, so phone cameras read it. */
@Composable
private fun Qr(text: String, size: Dp, modifier: Modifier = Modifier) {
    val modules = remember(text) { qrModules("https://$text") }
    Box(modifier.requiredSize(size).clip(RoundedCornerShape(8.dp)).background(White).padding(size / 14)) {
        Canvas(Modifier.fillMaxSize()) {
            val cell = this.size.minDimension / modules.size
            modules.forEachIndexed { y, row ->
                row.forEachIndexed { x, dark ->
                    if (dark) drawRect(GcPalette.Ink, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
}

private fun body(size: Int) = TextStyle(fontFamily = GcFonts.Body, fontSize = size.sp, lineHeight = (size * 1.35).sp)
private fun mono(size: Int) = TextStyle(fontFamily = GcFonts.Numbers, fontWeight = FontWeight.Medium, fontSize = size.sp)
