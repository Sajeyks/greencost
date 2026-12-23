package io.github.sajeyks.greencost.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme

/** A 48dp round icon button. [label] is what TalkBack reads. */
@Composable
fun GcIconButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = GcTheme.colors.text) {
    Box(
        modifier.size(GcDimens.touchTarget).clip(CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp)) }
}

/** Top of a tab: a small line above the title, and room for actions on the right. */
@Composable
fun GcHeader(title: String, modifier: Modifier = Modifier, eyebrow: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) Text(eyebrow, style = GcTheme.type.caption, color = GcTheme.colors.text2)
            Text(title, style = GcTheme.type.title, color = GcTheme.colors.text, modifier = Modifier.semantics { heading() })
        }
        actions()
    }
}

/** A card heading with an optional quiet note on the right ("Tap a bar"). */
@Composable
fun GcSectionTitle(title: String, modifier: Modifier = Modifier, note: String? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = GcTheme.type.heading, color = GcTheme.colors.text, modifier = Modifier.weight(1f).semantics { heading() })
        if (note != null) Text(note, style = GcTheme.type.caption, color = GcTheme.colors.text2)
    }
}

/** Whole row toggles; the switch is decoration for sighted users. */
@Composable
fun GcSwitchRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, supporting: String? = null, enabled: Boolean = true) {
    val c = GcTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = GcDimens.touchTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = GcTheme.type.heading, color = if (enabled) c.text else c.text2)
            if (supporting != null) Text(supporting, style = GcTheme.type.caption, color = c.text2)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = c.green,
                checkedThumbColor = c.onGreen,
                checkedBorderColor = c.green,
                uncheckedTrackColor = c.surface,
                uncheckedThumbColor = c.text2,
                uncheckedBorderColor = c.text2,
            ),
        )
    }
}

/** A tappable row inside a card: title, optional detail, chevron. */
@Composable
fun GcLinkRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, supporting: String? = null, titleColor: Color = GcTheme.colors.text) {
    val c = GcTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = GcDimens.touchTarget)
            .clip(RoundedCornerShape(GcDimens.radiusControl - 4.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = GcTheme.type.heading, color = titleColor)
            if (supporting != null) Text(supporting, style = GcTheme.type.caption, color = c.text2)
        }
        Icon(GcIcons.Chevron, contentDescription = null, tint = c.text2, modifier = Modifier.size(18.dp))
    }
}

/** One item of the bottom bar. */
@Composable
fun RowScope.GcBottomBarItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    val c = GcTheme.colors
    val tint = if (selected) c.greenText else c.text2
    Column(
        Modifier
            .weight(1f)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(50)).background(if (selected) c.tint else Color.Transparent).padding(horizontal = 16.dp, vertical = 3.dp),
        ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp)) }
        Text(label, style = GcTheme.type.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = tint)
    }
}

/** A pill that can be picked from a group, e.g. one-tap answers. Green with white text when on. */
@Composable
fun GcChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = GcTheme.colors
    Box(
        modifier
            .heightIn(min = GcDimens.touchTarget)
            .clip(RoundedCornerShape(50))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = GcTheme.type.bodySmall,
            color = if (selected) c.onGreen else c.text,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) c.green else c.surface2)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
