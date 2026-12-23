package io.github.sajeyks.greencost.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme

/** One choice out of a few, e.g. System / Light / Dark. */
@Composable
fun <T> GcSegmented(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = GcTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GcDimens.radiusControl))
            .background(c.surface2)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isOn = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = GcDimens.touchTarget - 4.dp)
                    .clip(RoundedCornerShape(GcDimens.radiusControl - 4.dp))
                    .background(if (isOn) c.green else Color.Transparent)
                    .selectable(selected = isOn, role = Role.RadioButton, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(label(option), style = GcTheme.type.button, color = if (isOn) c.onGreen else c.text2)
            }
        }
    }
}
