package io.github.sajeyks.greencost.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.sajeyks.greencost.core.designsystem.component.GcEyebrow
import io.github.sajeyks.greencost.core.designsystem.component.GcHeroCard
import io.github.sajeyks.greencost.core.designsystem.component.GcPrimaryButton
import io.github.sajeyks.greencost.core.designsystem.component.GcScreen
import io.github.sajeyks.greencost.core.designsystem.component.GcStatTile
import io.github.sajeyks.greencost.core.designsystem.component.GcTextButton
import io.github.sajeyks.greencost.core.designsystem.theme.GcTheme
import io.github.sajeyks.greencost.core.ui.Format
import java.time.LocalDate

@Composable
internal fun ReadyScreen(
    onFinished: (playWrapped: Boolean) -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.ready.collectAsStateWithLifecycle()
    GcScreen(
        bottomBar = {
            GcPrimaryButton("Play my Wrapped", onClick = { viewModel.finish { onFinished(true) } })
            GcTextButton(
                "Skip to my numbers",
                onClick = { viewModel.finish { onFinished(false) } },
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        },
    ) {
        val ready = state ?: return@GcScreen
        val s = ready.summary
        val first = s.firstDate
        val span = first?.let { Format.span(it, LocalDate.now()) }
        Spacer(Modifier.height(24.dp))
        GcEyebrow("All read", color = GcTheme.colors.greenText)
        Text(
            span?.let { "${it.replaceFirstChar(Char::uppercase)} of M-Pesa, read." } ?: "Your M-Pesa, read.",
            style = GcTheme.type.display,
            color = GcTheme.colors.text,
        )
        Text(
            buildString {
                append("${Format.count(ready.transactions)} transactions")
                if (first != null) append(" from ${Format.monthYear(first)} to today")
                append(". Your Wrapped is ready. It takes about a minute.")
            },
            style = GcTheme.type.body,
            color = GcTheme.colors.text2,
        )
        GcHeroCard {
            GcEyebrow("Spent on M-Pesa fees", color = GcTheme.colors.onHero2)
            Text(Format.ksh(s.allInCost), style = GcTheme.type.numberLarge, color = GcTheme.colors.onHero)
            Text(
                if (s.fuliza.timesUsed > 0) "Transaction fees plus Fuliza charges" else "Transaction fees",
                style = GcTheme.type.bodySmall,
                color = GcTheme.colors.onHero2,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GcStatTile("Time covered", span?.replaceFirstChar(Char::uppercase) ?: "–", Modifier.weight(1f), valueStyle = GcTheme.type.title.copy(fontSize = GcTheme.type.number.fontSize))
            GcStatTile(
                "Not understood",
                Format.count(ready.notUnderstood),
                Modifier.weight(1f),
                supporting = if (ready.notUnderstood > 0) "Help read them in Settings" else null,
            )
        }
    }
}
