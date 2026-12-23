package io.github.sajeyks.greencost.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme

/** A bordered surface card. */
@Composable
fun GcCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = GcTheme.colors
    val shape = RoundedCornerShape(GcDimens.radiusCard)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface)
            .border(BorderStroke(1.dp, c.border), shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(GcDimens.cardPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

/** The dark headline card that carries the biggest number on a screen. */
@Composable
fun GcHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(GcDimens.radiusCard + 4.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GcTheme.colors.hero)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

/** Small uppercase label above a value. */
@Composable
fun GcEyebrow(text: String, modifier: Modifier = Modifier, color: Color = GcTheme.colors.text2) {
    Text(text.uppercase(), style = GcTheme.type.label, color = color, modifier = modifier)
}

/** A label and a number, e.g. "Fee per KSh 1,000 · KSh 12.60". */
@Composable
fun GcStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    valueColor: Color = GcTheme.colors.text,
    /** Numbers use the mono face; pass a text style for words like "3 years". */
    valueStyle: TextStyle = GcTheme.type.number,
) {
    GcCard(modifier) {
        Text(label, style = GcTheme.type.caption, color = GcTheme.colors.text2)
        Text(value, style = valueStyle, color = valueColor)
        if (supporting != null) Text(supporting, style = GcTheme.type.caption, color = GcTheme.colors.text2)
    }
}

/** A short pill, e.g. "Estimate" or "Coming soon". */
@Composable
fun GcChip(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = GcTheme.colors.tint,
    content: Color = GcTheme.colors.greenText,
) {
    Text(
        text,
        style = GcTheme.type.caption.copy(fontWeight = FontWeight.SemiBold),
        color = content,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** A numbered row, used for "This usually means" lists. */
@Composable
fun GcNumberedRow(number: Int, text: String, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(GcTheme.colors.tint),
            contentAlignment = Alignment.Center,
        ) { Text("$number", style = GcTheme.type.caption.copy(fontWeight = FontWeight.Bold), color = GcTheme.colors.greenText) }
        Text(text, style = GcTheme.type.bodySmall, color = GcTheme.colors.text, modifier = Modifier.weight(1f))
    }
}

/** A thin rounded progress bar. */
@Composable
fun GcProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    track: Color = GcTheme.colors.surface2,
    fill: Color = GcTheme.colors.green,
) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(track)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(fill),
        )
    }
}
