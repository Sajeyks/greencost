package io.github.sajeyks.greencost.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.model.Transaction

/** One line per transaction: who, what and when on the left, the fee in violet on the right. */
@Composable
fun TransactionRow(t: Transaction, modifier: Modifier = Modifier, withYear: Boolean = true, onClick: (() -> Unit)? = null) {
    val c = GcTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = GcDimens.touchTarget)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(TransactionText.title(t), style = GcTheme.type.heading, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(TransactionText.meta(t, withYear), style = GcTheme.type.caption, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val paid = t.fee?.isPositive == true
        Text(TransactionText.fee(t), style = GcTheme.type.numberSmall, color = if (paid) c.feeText else c.text2)
    }
}
