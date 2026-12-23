package io.github.sajeyks.greencost.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sajeyks.greencost.core.designsystem.theme.GcDimens
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme

/** The main action on a screen: brand green, white bold text. One per screen. */
@Composable
fun GcPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = GcTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = GcDimens.buttonHeight),
        shape = RoundedCornerShape(GcDimens.radiusControl),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.green,
            contentColor = c.onGreen,
            disabledContainerColor = c.surface2,
            disabledContentColor = c.text2,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) { Text(text, style = GcTheme.type.button, textAlign = TextAlign.Center) }
}

/** A second choice next to a primary action. */
@Composable
fun GcSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = GcTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = GcDimens.buttonHeight),
        shape = RoundedCornerShape(GcDimens.radiusControl),
        border = BorderStroke(1.5.dp, c.border),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = c.surface, contentColor = c.text),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
    ) { Text(text, style = GcTheme.type.button, textAlign = TextAlign.Center) }
}

/** A quiet action, e.g. "Skip". */
@Composable
fun GcTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = GcDimens.touchTarget),
        colors = ButtonDefaults.textButtonColors(contentColor = GcTheme.colors.greenText),
    ) { Text(text, style = GcTheme.type.button) }
}
