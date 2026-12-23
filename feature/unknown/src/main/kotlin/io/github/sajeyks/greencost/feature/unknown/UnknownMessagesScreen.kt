package io.github.sajeyks.greencost.feature.unknown

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcCard
import io.github.sajeyks.greencost.core.designsystem.component.GcChip
import io.github.sajeyks.greencost.core.designsystem.component.GcChoiceChip
import io.github.sajeyks.greencost.core.designsystem.component.GcIconButton
import io.github.sajeyks.greencost.core.designsystem.component.GcIcons
import io.github.sajeyks.greencost.core.designsystem.component.GcNumberedRow
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.GcSecondaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.model.MessageLabel
import io.github.sajeyks.greencost.core.model.UnknownMessage
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val received = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.US)

@Composable
internal fun UnknownMessagesScreen(onBack: () -> Unit, viewModel: UnknownMessagesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val c = GcTheme.colors
    BackHandler(onBack = onBack)

    GcScreen {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GcIconButton(GcIcons.Back, "Back", onClick = onBack)
            Text(
                "Help GreenCost read these",
                style = GcTheme.type.title,
                color = c.text,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        }
        Text(
            "These look like M-Pesa transactions, but GreenCost doesn't know their format yet, so their fees aren't counted.",
            style = GcTheme.type.body,
            color = c.text2,
        )
        GcCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GcNumberedRow(1, "Tap what each message is.")
                GcNumberedRow(2, "Send it. Names, numbers and codes are already removed, and you can edit the text first.")
                GcNumberedRow(3, "A later update reads it, and its fees are added to your totals.")
            }
        }
        if (!state.loading && state.items.isEmpty()) {
            Text("Nothing left to read. Thank you!", style = GcTheme.type.heading, color = c.text)
        }
        state.items.forEach { item -> UnknownCard(item, viewModel) }
    }
}

@Composable
private fun UnknownCard(item: UnknownItem, viewModel: UnknownMessagesViewModel) {
    val c = GcTheme.colors
    val context = LocalContext.current
    var label by rememberSaveable(item.smsId) { mutableStateOf(item.label) }
    var text by rememberSaveable(item.smsId) { mutableStateOf(item.redacted) }
    val sent = item.status == UnknownMessage.Status.REPORTED

    GcCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.receivedAt.atZone(ZoneId.systemDefault()).format(received),
                    style = GcTheme.type.caption,
                    color = c.text2,
                    modifier = Modifier.weight(1f),
                )
                if (sent) GcChip("Sent · thanks")
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = GcTheme.type.bodySmall.copy(color = c.text),
                cursorBrush = SolidColor(c.green),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(BorderStroke(1.dp, c.border), RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .semantics { contentDescription = "Message, redacted. Edit to remove anything personal." },
            )
            if (sent) return@Column

            Text("What is this?", style = GcTheme.type.heading, color = c.text)
            FlowRow(
                Modifier.selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MessageLabel.entries.forEach { option ->
                    GcChoiceChip(option.title, selected = option == label, onClick = { label = option })
                }
            }
            when (val chosen = label) {
                null -> Unit
                MessageLabel.NOT_A_TRANSACTION -> {
                    GcPrimaryButton("Hide it", onClick = { viewModel.dismiss(item) }, modifier = Modifier.fillMaxWidth())
                    GcTextButton("Also tell the developers to skip it", onClick = {
                        context.openUrl(viewModel.issueUrl(chosen, text))
                        viewModel.dismiss(item)
                    })
                }
                else -> {
                    GcPrimaryButton("Send on GitHub", onClick = {
                        if (context.openUrl(viewModel.issueUrl(chosen, text))) viewModel.markSent(item, chosen)
                    }, modifier = Modifier.fillMaxWidth())
                    GcSecondaryButton("Send another way", onClick = {
                        context.shareText(viewModel.shareText(chosen, text))
                        viewModel.markSent(item, chosen)
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

private fun Context.openUrl(url: String): Boolean = try {
    startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, "Send the message format").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
